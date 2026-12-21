package com.sreeselvanindustries.invoices;

import com.sreeselvanindustries.audit.AuditService;
import com.sreeselvanindustries.common.CodeGenerator;
import com.sreeselvanindustries.common.ConflictException;
import com.sreeselvanindustries.common.ResourceNotFoundException;
import com.sreeselvanindustries.customers.CustomerAddressEntity;
import com.sreeselvanindustries.customers.CustomerAddressRepository;
import com.sreeselvanindustries.customers.CustomerEntity;
import com.sreeselvanindustries.customers.CustomerRepository;
import com.sreeselvanindustries.invoices.InvoiceDtos.CreateInvoiceFromOrderRequest;
import com.sreeselvanindustries.invoices.InvoiceDtos.InvoiceItemResponse;
import com.sreeselvanindustries.invoices.InvoiceDtos.InvoiceResponse;
import com.sreeselvanindustries.notifications.NotificationService;
import com.sreeselvanindustries.orders.OrderEntity;
import com.sreeselvanindustries.orders.OrderItemEntity;
import com.sreeselvanindustries.orders.OrderItemRepository;
import com.sreeselvanindustries.orders.OrderRepository;
import com.sreeselvanindustries.quotations.QuotationEntity;
import com.sreeselvanindustries.quotations.QuotationRepository;
import com.sreeselvanindustries.security.SecurityUserPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final InvoiceItemRepository invoiceItemRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final QuotationRepository quotationRepository;
    private final CustomerRepository customerRepository;
    private final CustomerAddressRepository addressRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public InvoiceService(
            InvoiceRepository invoiceRepository,
            InvoiceItemRepository invoiceItemRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            QuotationRepository quotationRepository,
            CustomerRepository customerRepository,
            CustomerAddressRepository addressRepository,
            NotificationService notificationService,
            AuditService auditService
    ) {
        this.invoiceRepository = invoiceRepository;
        this.invoiceItemRepository = invoiceItemRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.quotationRepository = quotationRepository;
        this.customerRepository = customerRepository;
        this.addressRepository = addressRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> listInvoices(SecurityUserPrincipal principal) {
        List<InvoiceEntity> list;
        if (principal.hasAnyRole("OWNER", "ADMIN", "MANAGER", "ACCOUNTANT")) {
            list = invoiceRepository.findAllByOrderByCreatedAtDesc();
        } else {
            CustomerEntity customer = customerRepository.findByUserIdAndDeletedAtIsNull(principal.getUserId())
                    .orElseThrow(() -> new AccessDeniedException("Customer profile required"));
            list = invoiceRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId());
        }
        return list.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoice(UUID id, SecurityUserPrincipal principal) {
        InvoiceEntity invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
        if (!principal.hasAnyRole("OWNER", "ADMIN", "MANAGER", "ACCOUNTANT")) {
            CustomerEntity customer = customerRepository.findByUserIdAndDeletedAtIsNull(principal.getUserId())
                    .orElseThrow(() -> new AccessDeniedException("Customer profile required"));
            if (!customer.getId().equals(invoice.getCustomerId())) {
                throw new AccessDeniedException("Cannot access another customer's invoice");
            }
        }
        return toResponse(invoice);
    }

    @Transactional
    public InvoiceResponse generateFromOrder(
            UUID orderId,
            CreateInvoiceFromOrderRequest req,
            SecurityUserPrincipal actor
    ) {
        if (!invoiceRepository.findByOrderId(orderId).isEmpty()) {
            throw new ConflictException("Tax invoice has already been generated for this order");
        }
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        CustomerEntity customer = customerRepository.findByIdAndDeletedAtIsNull(order.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        QuotationEntity quote = quotationRepository.findById(order.getQuotationId()).orElse(null);

        String addr = addressRepository.findByCustomerIdAndIsActiveTrueOrderByIsDefaultDescCreatedAtAsc(customer.getId())
                .stream()
                .findFirst()
                .map(this::formatAddress)
                .orElse("Erode / Tamil Nadu, India");

        BigDecimal adj = req != null && req.adjustmentAmount() != null ? req.adjustmentAmount() : BigDecimal.ZERO;
        BigDecimal totalGst = order.getGstAmount() != null ? order.getGstAmount() : BigDecimal.ZERO;
        boolean igst = req != null && req.interStateIgst();
        BigDecimal halfGst = totalGst.divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP);
        BigDecimal cgst = igst ? BigDecimal.ZERO : halfGst;
        BigDecimal sgst = igst ? BigDecimal.ZERO : totalGst.subtract(halfGst).setScale(2, RoundingMode.HALF_UP);
        BigDecimal igstAmt = igst ? totalGst : BigDecimal.ZERO;
        BigDecimal total = order.getTotalAmount().add(adj).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        InvoiceEntity inv = new InvoiceEntity();
        inv.setInvoiceNumber(CodeGenerator.nextCode("INV"));
        inv.setOrderId(order.getId());
        inv.setCustomerId(customer.getId());
        inv.setInvoiceDate(LocalDate.now());
        inv.setDueDate(req != null && req.dueDate() != null ? req.dueDate() : LocalDate.now().plusDays(15));
        inv.setStatus("ISSUED");
        inv.setCustomerName(customer.getBusinessName() != null && !customer.getBusinessName().isBlank()
                ? customer.getBusinessName() + " (" + customer.getFullName() + ")"
                : customer.getFullName());
        inv.setCustomerAddress(addr);
        inv.setCustomerGst(customer.getGstNumber());
        inv.setMaterialCost(quote != null ? quote.getMaterialCost() : order.getSubtotalAmount());
        inv.setFinishingCost(quote != null ? quote.getFinishingCost() : BigDecimal.ZERO);
        inv.setTransportCost(quote != null ? quote.getTransportCost() : BigDecimal.ZERO);
        inv.setSubtotalAmount(order.getSubtotalAmount());
        inv.setDiscountAmount(order.getDiscountAmount());
        inv.setAdjustmentAmount(adj);
        inv.setGstRatePercent(quote != null ? quote.getGstRatePercent() : new BigDecimal("18.00"));
        inv.setCgstAmount(cgst);
        inv.setSgstAmount(sgst);
        inv.setIgstAmount(igstAmt);
        inv.setTotalGstAmount(totalGst);
        inv.setTotalAmount(total);
        inv.setTotalPaid(BigDecimal.ZERO);
        inv.setOutstandingBalance(total);
        inv.setPaymentTerms(req != null && req.paymentTerms() != null ? req.paymentTerms() : "Due within 15 days from invoice date");
        inv.setCreatedBy(actor.getUserId());

        InvoiceEntity savedInv = invoiceRepository.save(inv);
        List<OrderItemEntity> orderItems = orderItemRepository.findByOrderIdOrderByCreatedAtAsc(order.getId());
        for (OrderItemEntity oi : orderItems) {
            InvoiceItemEntity ii = new InvoiceItemEntity();
            ii.setInvoiceId(savedInv.getId());
            ii.setItemName(oi.getItemName());
            ii.setDescription(oi.getDescription());
            ii.setHsnSacCode("73089090");
            ii.setQuantity(oi.getQuantity());
            BigDecimal qty = oi.getQuantity().compareTo(BigDecimal.ZERO) > 0 ? oi.getQuantity() : BigDecimal.ONE;
            ii.setUnitPrice(oi.getLineTotal().divide(qty, 2, RoundingMode.HALF_UP));
            ii.setGstPercent(savedInv.getGstRatePercent());
            BigDecimal tax = oi.getLineTotal().multiply(savedInv.getGstRatePercent()).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
            ii.setTaxAmount(tax);
            ii.setLineTotal(oi.getLineTotal().add(tax).setScale(2, RoundingMode.HALF_UP));
            invoiceItemRepository.save(ii);
        }

        notificationService.notifyUser(
                customer.getUserId(),
                "INVOICE",
                "GST Tax Invoice Issued: " + savedInv.getInvoiceNumber(),
                "Amount INR " + savedInv.getTotalAmount() + " for Order " + order.getOrderNumber(),
                "INVOICE",
                savedInv.getId(),
                "/customer/invoices"
        );
        auditService.record(
                actor.getUserId(),
                actor.getRoleCodes().stream().findFirst().orElse("SYSTEM"),
                "INVOICE_GENERATED",
                "INVOICE",
                savedInv.getId(),
                null,
                Map.of("invoiceNumber", savedInv.getInvoiceNumber(), "totalAmount", savedInv.getTotalAmount()),
                "Issued GST invoice " + savedInv.getInvoiceNumber()
        );
        return toResponse(savedInv);
    }

    private String formatAddress(CustomerAddressEntity a) {
        return String.join(", ", java.util.Arrays.stream(
                new String[]{a.getLine1(), a.getLine2(), a.getCity(), a.getState(), a.getPostalCode()}
        ).filter(s -> s != null && !s.isBlank()).toList());
    }

    private InvoiceResponse toResponse(InvoiceEntity i) {
        String orderNumber = orderRepository.findById(i.getOrderId())
                .map(OrderEntity::getOrderNumber)
                .orElse("-");
        List<InvoiceItemResponse> items = invoiceItemRepository.findByInvoiceIdOrderByCreatedAtAsc(i.getId()).stream()
                .map(ii -> new InvoiceItemResponse(ii.getId(), ii.getItemName(), ii.getDescription(), ii.getHsnSacCode(),
                        ii.getQuantity(), ii.getUnitPrice(), ii.getGstPercent(), ii.getTaxAmount(), ii.getLineTotal()))
                .toList();
        return new InvoiceResponse(
                i.getId(), i.getInvoiceNumber(), i.getOrderId(), orderNumber, i.getCustomerId(),
                i.getCustomerName(), i.getCustomerAddress(), i.getCustomerGst(), i.getInvoiceDate(), i.getDueDate(),
                i.getStatus(), i.getSubtotalAmount(), i.getDiscountAmount(), i.getAdjustmentAmount(),
                i.getGstRatePercent(), i.getCgstAmount(), i.getSgstAmount(), i.getIgstAmount(),
                i.getTotalGstAmount(), i.getTotalAmount(), i.getTotalPaid(), i.getOutstandingBalance(),
                i.getPaymentTerms(), i.getCreatedAt(), items
        );
    }
}
