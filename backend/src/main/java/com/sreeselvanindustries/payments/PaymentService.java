package com.sreeselvanindustries.payments;

import com.sreeselvanindustries.audit.AuditService;
import com.sreeselvanindustries.common.BusinessRuleException;
import com.sreeselvanindustries.common.CodeGenerator;
import com.sreeselvanindustries.common.ResourceNotFoundException;
import com.sreeselvanindustries.customers.CustomerEntity;
import com.sreeselvanindustries.customers.CustomerRepository;
import com.sreeselvanindustries.invoices.InvoiceEntity;
import com.sreeselvanindustries.invoices.InvoiceRepository;
import com.sreeselvanindustries.notifications.NotificationService;
import com.sreeselvanindustries.payments.PaymentDtos.PaymentResponse;
import com.sreeselvanindustries.payments.PaymentDtos.RecordPaymentRequest;
import com.sreeselvanindustries.security.SecurityUserPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

    private static final Set<String> VALID_TYPES = Set.of("ADVANCE", "PARTIAL", "FULL", "ADJUSTMENT");
    private static final Set<String> VALID_METHODS = Set.of("RAZORPAY_UPI", "RAZORPAY_CARD", "RAZORPAY_NETBANKING", "CASH", "BANK_TRANSFER");

    private final PaymentRepository paymentRepository;
    private final CashReceiptRepository cashReceiptRepository;
    private final InvoiceRepository invoiceRepository;
    private final CustomerRepository customerRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public PaymentService(
            PaymentRepository paymentRepository,
            CashReceiptRepository cashReceiptRepository,
            InvoiceRepository invoiceRepository,
            CustomerRepository customerRepository,
            NotificationService notificationService,
            AuditService auditService
    ) {
        this.paymentRepository = paymentRepository;
        this.cashReceiptRepository = cashReceiptRepository;
        this.invoiceRepository = invoiceRepository;
        this.customerRepository = customerRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> listPayments(SecurityUserPrincipal principal) {
        List<PaymentEntity> list;
        if (principal.hasAnyRole("OWNER", "ADMIN", "MANAGER", "ACCOUNTANT")) {
            list = paymentRepository.findAllByOrderByCreatedAtDesc();
        } else {
            CustomerEntity customer = customerRepository.findByUserIdAndDeletedAtIsNull(principal.getUserId())
                    .orElseThrow(() -> new AccessDeniedException("Customer profile required"));
            list = paymentRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId());
        }
        return list.stream().map(this::toResponse).toList();
    }

    @Transactional
    public PaymentResponse recordPayment(RecordPaymentRequest req, SecurityUserPrincipal actor) {
        InvoiceEntity invoice = invoiceRepository.findById(req.invoiceId())
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));

        boolean isPrivileged = actor.hasAnyRole("OWNER", "ADMIN", "MANAGER", "ACCOUNTANT");
        if (!isPrivileged) {
            CustomerEntity customer = customerRepository.findByUserIdAndDeletedAtIsNull(actor.getUserId())
                    .orElseThrow(() -> new AccessDeniedException("Customer profile required"));
            if (!customer.getId().equals(invoice.getCustomerId())) {
                throw new AccessDeniedException("Cannot pay another customer's invoice");
            }
        }

        String type = req.paymentType().trim().toUpperCase(Locale.ROOT);
        String method = req.paymentMethod().trim().toUpperCase(Locale.ROOT);
        if (!VALID_TYPES.contains(type)) {
            throw new BusinessRuleException("Invalid paymentType: " + type);
        }
        if (!VALID_METHODS.contains(method)) {
            throw new BusinessRuleException("Invalid paymentMethod: " + method);
        }
        if (invoice.getOutstandingBalance().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Invoice is already fully settled");
        }
        if (req.amount().compareTo(invoice.getOutstandingBalance()) > 0) {
            throw new BusinessRuleException("Payment amount exceeds invoice outstanding balance of INR " + invoice.getOutstandingBalance());
        }

        boolean isCod = req.notes() != null && req.notes().toUpperCase(Locale.ROOT).contains("CASH ON DELIVERY");
        boolean confirmNow = isPrivileged ? (req.confirmImmediately() && !isCod) : method.startsWith("RAZORPAY");

        PaymentEntity payment = new PaymentEntity();
        payment.setPaymentReference(CodeGenerator.nextCode("PAY"));
        payment.setInvoiceId(invoice.getId());
        payment.setOrderId(invoice.getOrderId());
        payment.setCustomerId(invoice.getCustomerId());
        payment.setPaymentType(type);
        payment.setPaymentMethod(method);
        payment.setAmount(req.amount().setScale(2, RoundingMode.HALF_UP));
        payment.setCurrency("INR");
        payment.setStatus(confirmNow ? "CONFIRMED" : "PENDING");
        payment.setPaidAt(confirmNow ? Instant.now() : null);
        payment.setVerifiedBy(confirmNow ? actor.getUserId() : null);
        payment.setNotes(req.notes());
        PaymentEntity saved = paymentRepository.save(payment);

        if ("CASH".equals(method)) {
            CashReceiptEntity receipt = new CashReceiptEntity();
            receipt.setReceiptNumber(CodeGenerator.nextCode("RCPT"));
            receipt.setPaymentId(saved.getId());
            receipt.setAmountReceived(saved.getAmount());
            receipt.setCollectedBy(actor.getUserId());
            receipt.setConfirmedBy(confirmNow ? actor.getUserId() : null);
            receipt.setConfirmedAt(confirmNow ? Instant.now() : null);
            receipt.setRemarks(req.notes());
            cashReceiptRepository.save(receipt);
        }

        if (confirmNow) {
            applyPaymentToInvoice(invoice, saved);
        }

        notificationService.notifyRoleStaff(
                List.of("OWNER", "ADMIN", "ACCOUNTANT"),
                "PAYMENT",
                "Payment Recorded: " + saved.getPaymentReference(),
                "INR " + saved.getAmount() + " via " + saved.getPaymentMethod() + " (" + saved.getStatus() + ")",
                "PAYMENT",
                saved.getId(),
                "/payments"
        );
        auditService.record(
                actor.getUserId(),
                actor.getRoleCodes().stream().findFirst().orElse("SYSTEM"),
                "PAYMENT_RECORDED",
                "PAYMENT",
                saved.getId(),
                null,
                Map.of("reference", saved.getPaymentReference(), "amount", saved.getAmount(), "status", saved.getStatus()),
                "Recorded payment " + saved.getPaymentReference()
        );
        return toResponse(saved);
    }

    @Transactional
    public PaymentResponse confirmPayment(UUID id, SecurityUserPrincipal actor) {
        PaymentEntity payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        if ("CONFIRMED".equals(payment.getStatus())) {
            return toResponse(payment);
        }
        payment.setStatus("CONFIRMED");
        payment.setPaidAt(Instant.now());
        payment.setVerifiedBy(actor.getUserId());
        PaymentEntity saved = paymentRepository.save(payment);

        InvoiceEntity invoice = invoiceRepository.findById(saved.getInvoiceId())
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
        applyPaymentToInvoice(invoice, saved);

        customerRepository.findByIdAndDeletedAtIsNull(saved.getCustomerId()).ifPresent(c ->
                notificationService.notifyUser(
                        c.getUserId(),
                        "PAYMENT",
                        "Payment Confirmed: " + saved.getPaymentReference(),
                        "INR " + saved.getAmount() + " credited to Invoice " + invoice.getInvoiceNumber(),
                        "PAYMENT",
                        saved.getId(),
                        "/customer/payments"
                )
        );
        return toResponse(saved);
    }

    private void applyPaymentToInvoice(InvoiceEntity invoice, PaymentEntity payment) {
        BigDecimal paid = invoice.getTotalPaid().add(payment.getAmount()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal outstanding = invoice.getTotalAmount().subtract(paid).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        invoice.setTotalPaid(paid);
        invoice.setOutstandingBalance(outstanding);
        invoice.setStatus(outstanding.compareTo(BigDecimal.ZERO) <= 0 ? "PAID" : "PARTIALLY_PAID");
        invoiceRepository.save(invoice);
    }

    private PaymentResponse toResponse(PaymentEntity p) {
        String invNumber = invoiceRepository.findById(p.getInvoiceId())
                .map(InvoiceEntity::getInvoiceNumber).orElse("-");
        String customerName = customerRepository.findByIdAndDeletedAtIsNull(p.getCustomerId())
                .map(CustomerEntity::getFullName).orElse("Customer");
        String receiptNo = cashReceiptRepository.findByPaymentId(p.getId())
                .map(CashReceiptEntity::getReceiptNumber).orElse(null);
        return new PaymentResponse(
                p.getId(), p.getPaymentReference(), p.getInvoiceId(), invNumber, p.getOrderId(),
                p.getCustomerId(), customerName, p.getPaymentType(), p.getPaymentMethod(),
                p.getAmount(), p.getCurrency(), p.getStatus(), p.getPaidAt(), receiptNo,
                p.getNotes(), p.getCreatedAt()
        );
    }
}
