package com.sreeselvanindustries.orders;

import com.sreeselvanindustries.common.BusinessRuleException;
import com.sreeselvanindustries.common.CodeGenerator;
import com.sreeselvanindustries.common.ResourceNotFoundException;
import com.sreeselvanindustries.customers.CustomerEntity;
import com.sreeselvanindustries.customers.CustomerRepository;
import com.sreeselvanindustries.deliveries.DeliveryEntity;
import com.sreeselvanindustries.deliveries.DeliveryRepository;
import com.sreeselvanindustries.deliveries.DeliveryStatusHistoryEntity;
import com.sreeselvanindustries.deliveries.DeliveryStatusHistoryRepository;
import com.sreeselvanindustries.inventory.MaterialEntity;
import com.sreeselvanindustries.inventory.MaterialRepository;
import com.sreeselvanindustries.invoices.InvoiceDtos.CreateInvoiceFromOrderRequest;
import com.sreeselvanindustries.invoices.InvoiceDtos.InvoiceResponse;
import com.sreeselvanindustries.invoices.InvoiceService;
import com.sreeselvanindustries.notifications.NotificationService;
import com.sreeselvanindustries.orders.OrderDtos.CartCheckoutItemRequest;
import com.sreeselvanindustries.orders.OrderDtos.CartCheckoutRequest;
import com.sreeselvanindustries.orders.OrderDtos.CartCheckoutResponse;
import com.sreeselvanindustries.orders.OrderDtos.CreateOrderFromQuotationRequest;
import com.sreeselvanindustries.orders.OrderDtos.OrderResponse;
import com.sreeselvanindustries.payments.PaymentDtos.PaymentResponse;
import com.sreeselvanindustries.payments.PaymentDtos.RecordPaymentRequest;
import com.sreeselvanindustries.payments.PaymentService;
import com.sreeselvanindustries.production.WorkUpdateEntity;
import com.sreeselvanindustries.production.WorkUpdateRepository;
import com.sreeselvanindustries.products.ProductEntity;
import com.sreeselvanindustries.products.ProductRepository;
import com.sreeselvanindustries.quotations.QuotationEntity;
import com.sreeselvanindustries.quotations.QuotationItemEntity;
import com.sreeselvanindustries.quotations.QuotationItemRepository;
import com.sreeselvanindustries.quotations.QuotationRepository;
import com.sreeselvanindustries.security.SecurityUserPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CartCheckoutService {

    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final MaterialRepository materialRepository;
    private final QuotationRepository quotationRepository;
    private final QuotationItemRepository quotationItemRepository;
    private final OrderService orderService;
    private final InvoiceService invoiceService;
    private final PaymentService paymentService;
    private final DeliveryRepository deliveryRepository;
    private final DeliveryStatusHistoryRepository deliveryHistoryRepository;
    private final WorkUpdateRepository workUpdateRepository;
    private final NotificationService notificationService;

    public CartCheckoutService(
            CustomerRepository customerRepository,
            ProductRepository productRepository,
            MaterialRepository materialRepository,
            QuotationRepository quotationRepository,
            QuotationItemRepository quotationItemRepository,
            OrderService orderService,
            InvoiceService invoiceService,
            PaymentService paymentService,
            DeliveryRepository deliveryRepository,
            DeliveryStatusHistoryRepository deliveryHistoryRepository,
            WorkUpdateRepository workUpdateRepository,
            NotificationService notificationService
    ) {
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
        this.materialRepository = materialRepository;
        this.quotationRepository = quotationRepository;
        this.quotationItemRepository = quotationItemRepository;
        this.orderService = orderService;
        this.invoiceService = invoiceService;
        this.paymentService = paymentService;
        this.deliveryRepository = deliveryRepository;
        this.deliveryHistoryRepository = deliveryHistoryRepository;
        this.workUpdateRepository = workUpdateRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public CartCheckoutResponse checkoutAndPay(CartCheckoutRequest req, SecurityUserPrincipal actor) {
        CustomerEntity customer = resolveCustomer(req, actor);

        QuotationEntity quote = new QuotationEntity();
        quote.setQuotationNumber(CodeGenerator.nextCode("QT"));
        quote.setCustomerId(customer.getId());
        quote.setStatus("ACCEPTED");
        quote.setPricingSummaryMode("HYBRID");
        quote.setCustomerNotes(req.customerNotes());
        quote.setInternalNotes("Created via Products Catalog Cart Checkout");
        quote.setValidUntil(LocalDate.now().plusDays(15));
        quote.setCreatedBy(actor.getUserId());
        quote.setApprovedBy(actor.getUserId());
        quote.setApprovedAt(Instant.now());
        quote.setCustomerRespondedAt(Instant.now());

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal totalGst = BigDecimal.ZERO;
        BigDecimal totalWeightKg = BigDecimal.ZERO;
        List<QuotationItemEntity> itemsToSave = new ArrayList<>();

        for (CartCheckoutItemRequest item : req.items()) {
            QuotationItemEntity qi = buildQuotationItem(item);
            itemsToSave.add(qi);
            subtotal = subtotal.add(qi.getLineTotal());

            BigDecimal itemGstRate = extractGstRate(qi);
            BigDecimal itemGst = qi.getLineTotal()
                    .multiply(itemGstRate)
                    .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
            totalGst = totalGst.add(itemGst);

            if (qi.getEstimatedWeightKg() != null) {
                totalWeightKg = totalWeightKg.add(qi.getEstimatedWeightKg());
            }
        }

        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        totalGst = totalGst.setScale(2, RoundingMode.HALF_UP);
        BigDecimal grandTotal = subtotal.add(totalGst).setScale(2, RoundingMode.HALF_UP);
        if (grandTotal.compareTo(BigDecimal.ONE) < 0) {
            throw new BusinessRuleException("Checkout total must be at least INR 1.00");
        }

        quote.setMaterialCost(subtotal);
        quote.setEstimatedTotalWeightKg(totalWeightKg.setScale(2, RoundingMode.HALF_UP));
        quote.setSubtotalAmount(subtotal);
        quote.setTaxableAmount(subtotal);
        quote.setGstRatePercent(new BigDecimal("18.00"));
        quote.setGstAmount(totalGst);
        quote.setTotalAmount(grandTotal);
        quote.setRateSnapshotJson(Map.of("source", "PRODUCTS_CART", "itemCount", itemsToSave.size()));

        QuotationEntity savedQuote = quotationRepository.save(quote);
        for (QuotationItemEntity qi : itemsToSave) {
            qi.setQuotationId(savedQuote.getId());
            quotationItemRepository.save(qi);
        }

        OrderResponse order = orderService.createFromQuotation(
                savedQuote.getId(),
                new CreateOrderFromQuotationRequest(LocalDate.now().plusDays(10), req.customerNotes()),
                actor
        );

        String rawMethod = req.paymentMethod().trim().toUpperCase(Locale.ROOT);
        boolean isCod = "CASH_ON_DELIVERY".equals(rawMethod) || "COD".equals(rawMethod) || "CASH".equals(rawMethod);
        String resolvedMethod = isCod ? "CASH" : rawMethod;

        InvoiceResponse invoice = invoiceService.generateFromOrder(
                order.id(),
                new CreateInvoiceFromOrderRequest(
                        req.interStateIgst(),
                        LocalDate.now().plusDays(15),
                        isCod ? "Cash on Delivery (Payable at site delivery)" : "Pay Online via Product Catalog Checkout",
                        BigDecimal.ZERO
                ),
                actor
        );

        String payType = isCod
                ? "FULL"
                : (req.paymentType() != null && !req.paymentType().isBlank()
                        ? req.paymentType().trim().toUpperCase(Locale.ROOT)
                        : "FULL");
        BigDecimal payAmount = isCod
                ? invoice.outstandingBalance()
                : resolvePaymentAmount(req.paymentAmount(), payType, invoice.outstandingBalance());

        PaymentResponse payment = paymentService.recordPayment(
                new RecordPaymentRequest(
                        invoice.id(),
                        payType,
                        resolvedMethod,
                        payAmount,
                        isCod
                                ? "Cash on Delivery (COD) — Collect cash upon delivery (" + itemsToSave.size() + " item(s))"
                                : "Pay Online (" + resolvedMethod + ") — catalog checkout (" + itemsToSave.size() + " item(s))",
                        !isCod
                ),
                actor
        );

        InvoiceResponse updatedInvoice = invoiceService.getInvoice(invoice.id(), actor);

        if (order.workOrderId() != null) {
            WorkUpdateEntity upd = new WorkUpdateEntity();
            upd.setWorkOrderId(order.workOrderId());
            upd.setStageName("ORDER_CONFIRMED");
            upd.setProgressPct(15);
            upd.setNotes((isCod ? "[Cash on Delivery Booked] " : "[Paid Online] ")
                    + itemsToSave.size() + " product(s) booked — queued for cutting & fabrication");
            upd.setUpdatedBy(actor.getUserId());
            workUpdateRepository.save(upd);
        }

        DeliveryEntity delivery = new DeliveryEntity();
        delivery.setDeliveryNumber(CodeGenerator.nextCode("DLV"));
        delivery.setOrderId(order.id());
        delivery.setCustomerId(customer.getId());
        delivery.setStatus("PENDING_DISPATCH");
        delivery.setEstimatedWeightKg(totalWeightKg.setScale(2, RoundingMode.HALF_UP));
        delivery.setExpectedDeliveryDate(LocalDate.now().plusDays(10));
        delivery.setDeliveryNotes(isCod
                ? "Cash on Delivery (COD) — Collect INR " + updatedInvoice.outstandingBalance() + " upon delivery"
                : "Booked online checkout — awaiting production completion & dispatch");
        DeliveryEntity savedDelivery = deliveryRepository.save(delivery);

        DeliveryStatusHistoryEntity hist = new DeliveryStatusHistoryEntity();
        hist.setDeliveryId(savedDelivery.getId());
        hist.setStatus("PENDING_DISPATCH");
        hist.setNotes(savedDelivery.getDeliveryNotes());
        hist.setChangedBy(actor.getUserId());
        hist.setChangedAt(Instant.now());
        deliveryHistoryRepository.save(hist);

        notificationService.notifyUser(
                customer.getUserId(),
                "DELIVERY",
                (isCod ? "Cash on Delivery Booked: " : "Order & Dispatch Booked: ") + order.orderNumber(),
                "Invoice " + updatedInvoice.invoiceNumber() + " • Delivery " + savedDelivery.getDeliveryNumber()
                        + (isCod ? " • Cash due on delivery: INR " + updatedInvoice.outstandingBalance() : ""),
                "ORDER",
                order.id(),
                "/customer/deliveries"
        );
        notificationService.notifyRoleStaff(
                List.of("OWNER", "ADMIN", "MANAGER", "PRODUCTION_SUPERVISOR"),
                "DELIVERY",
                (isCod ? "New COD Booking: " : "New Paid Catalog Order: ") + order.orderNumber(),
                "Delivery " + savedDelivery.getDeliveryNumber() + " queued • Total INR " + updatedInvoice.totalAmount(),
                "ORDER",
                order.id(),
                "/production"
        );

        return new CartCheckoutResponse(
                savedQuote.getId(),
                savedQuote.getQuotationNumber(),
                order.id(),
                order.orderNumber(),
                updatedInvoice.id(),
                updatedInvoice.invoiceNumber(),
                payment.id(),
                payment.paymentReference(),
                payment.receiptNumber(),
                payment.status(),
                savedDelivery.getId(),
                savedDelivery.getDeliveryNumber(),
                order.subtotalAmount(),
                order.gstAmount(),
                order.totalAmount(),
                updatedInvoice.totalPaid(),
                updatedInvoice.outstandingBalance(),
                order.items()
        );
    }

    private CustomerEntity resolveCustomer(CartCheckoutRequest req, SecurityUserPrincipal actor) {
        if (actor.hasRole("CUSTOMER")) {
            return customerRepository.findByUserIdAndDeletedAtIsNull(actor.getUserId())
                    .orElseThrow(() -> new AccessDeniedException("Customer profile required"));
        }
        if (req.customerId() != null) {
            return customerRepository.findByIdAndDeletedAtIsNull(req.customerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        }
        return customerRepository.findByUserIdAndDeletedAtIsNull(actor.getUserId())
                .orElseGet(() -> customerRepository.findAll().stream()
                        .filter(c -> c.getDeletedAt() == null)
                        .findFirst()
                        .orElseThrow(() -> new BusinessRuleException("Select or sign in with a customer account to complete checkout")));
    }

    private QuotationItemEntity buildQuotationItem(CartCheckoutItemRequest item) {
        boolean hasSkuOrCode = item.skuOrCode() != null && !item.skuOrCode().isBlank();
        if (item.productId() == null && item.materialId() == null && !hasSkuOrCode) {
            throw new BusinessRuleException("Each cart item must reference a productId or materialId");
        }
        String unit = item.pricingUnit().trim().toUpperCase(Locale.ROOT);
        BigDecimal qty = item.quantity() != null && item.quantity().compareTo(BigDecimal.ZERO) > 0
                ? item.quantity()
                : BigDecimal.ONE;

        QuotationItemEntity qi = new QuotationItemEntity();
        qi.setQuantity(qty);
        qi.setFinishSpec(item.finishSpec() != null ? item.finishSpec() : "Standard Finish");

        boolean treatAsProduct = item.productId() != null
                || (item.materialId() == null && hasSkuOrCode
                && productRepository.findBySkuIgnoreCaseAndDeletedAtIsNull(item.skuOrCode().trim()).isPresent());

        if (treatAsProduct) {
            ProductEntity product = resolveProduct(item);

            qi.setProductId(product.getId());
            qi.setMaterialPreference(product.getMaterialType());
            qi.setDescription(product.getShortDescription());
            BigDecimal gstPct = product.getGstRatePercent() != null ? product.getGstRatePercent() : new BigDecimal("18.00");

            if ("KG".equals(unit)) {
                BigDecimal kgPerUnit = positiveOrFallback(item.weightKg(),
                        product.getEstimatedWeightKg() != null ? product.getEstimatedWeightKg() : new BigDecimal("25"));
                BigDecimal rate = positiveOrFallback(product.getPricePerKg(), product.getSellingPrice());
                BigDecimal totalKg = kgPerUnit.multiply(qty).setScale(2, RoundingMode.HALF_UP);
                BigDecimal lineTotal = totalKg.multiply(rate).setScale(2, RoundingMode.HALF_UP);

                qi.setPricingMethod("MATERIAL_BASED");
                qi.setItemName(product.getName() + " (" + totalKg.stripTrailingZeros().toPlainString() + " Kg)");
                qi.setEstimatedWeightKg(totalKg);
                qi.setUnitRate(rate);
                qi.setMaterialCost(lineTotal);
                qi.setLineTotal(lineTotal);
                qi.setRateSnapshotJson(Map.of("pricingUnit", "KG", "kgPerUnit", kgPerUnit, "ratePerKg", rate, "gstRatePercent", gstPct));
            } else if ("SQFT".equals(unit)) {
                BigDecimal w = positiveOrFallback(item.widthFt(), product.getDefaultWidthFt());
                BigDecimal h = positiveOrFallback(item.heightFt(), product.getDefaultHeightFt());
                BigDecimal areaPerUnit = item.areaSqft() != null && item.areaSqft().compareTo(BigDecimal.ZERO) > 0
                        ? item.areaSqft()
                        : (w.compareTo(BigDecimal.ZERO) > 0 && h.compareTo(BigDecimal.ZERO) > 0
                            ? w.multiply(h)
                            : BigDecimal.ONE);
                BigDecimal totalSqft = areaPerUnit.multiply(qty).setScale(2, RoundingMode.HALF_UP);
                BigDecimal rate = positiveOrFallback(product.getPricePerSqft(), product.getSellingPrice());
                BigDecimal lineTotal = totalSqft.multiply(rate).setScale(2, RoundingMode.HALF_UP);

                qi.setPricingMethod("AREA_BASED");
                qi.setItemName(product.getName() + " (" + totalSqft.stripTrailingZeros().toPlainString() + " Sq.ft.)");
                qi.setWidthFt(w.compareTo(BigDecimal.ZERO) > 0 ? w : null);
                qi.setHeightFt(h.compareTo(BigDecimal.ZERO) > 0 ? h : null);
                qi.setAreaSqftPerUnit(areaPerUnit.setScale(2, RoundingMode.HALF_UP));
                qi.setTotalAreaSqft(totalSqft);
                qi.setEstimatedWeightKg(totalSqft.multiply(new BigDecimal("4.2")).setScale(2, RoundingMode.HALF_UP));
                qi.setUnitRate(rate);
                qi.setMaterialCost(lineTotal);
                qi.setLineTotal(lineTotal);
                qi.setRateSnapshotJson(Map.of("pricingUnit", "SQFT", "totalAreaSqft", totalSqft, "ratePerSqft", rate, "gstRatePercent", gstPct));
            } else if ("STEP".equals(unit)) {
                BigDecimal stepsPerUnit = positiveOrFallback(item.steps(), new BigDecimal("12"));
                BigDecimal totalSteps = stepsPerUnit.multiply(qty).setScale(2, RoundingMode.HALF_UP);
                BigDecimal rate = positiveOrFallback(product.getSellingPrice(), product.getPricePerSqft());
                BigDecimal lineTotal = totalSteps.multiply(rate).setScale(2, RoundingMode.HALF_UP);

                qi.setPricingMethod("HYBRID");
                qi.setItemName(product.getName() + " (" + totalSteps.stripTrailingZeros().toPlainString() + " Steps)");
                qi.setEstimatedWeightKg(product.getEstimatedWeightKg() != null
                        ? product.getEstimatedWeightKg().multiply(qty).setScale(2, RoundingMode.HALF_UP)
                        : totalSteps.multiply(new BigDecimal("28")).setScale(2, RoundingMode.HALF_UP));
                qi.setUnitRate(rate);
                qi.setMaterialCost(lineTotal);
                qi.setLineTotal(lineTotal);
                qi.setRateSnapshotJson(Map.of(
                        "pricingUnit", "STEP",
                        "stepsPerUnit", stepsPerUnit,
                        "totalSteps", totalSteps,
                        "stepRate", rate,
                        "gstRatePercent", gstPct
                ));
            } else {
                BigDecimal rate = positiveOrFallback(product.getSellingPrice(), product.getPricePerSqft());
                BigDecimal lineTotal = qty.multiply(rate).setScale(2, RoundingMode.HALF_UP);

                qi.setPricingMethod("HYBRID");
                qi.setItemName(product.getName());
                qi.setEstimatedWeightKg(product.getEstimatedWeightKg() != null
                        ? product.getEstimatedWeightKg().multiply(qty).setScale(2, RoundingMode.HALF_UP)
                        : BigDecimal.TEN.multiply(qty));
                qi.setUnitRate(rate);
                qi.setMaterialCost(lineTotal);
                qi.setLineTotal(lineTotal);
                qi.setRateSnapshotJson(Map.of("pricingUnit", "PIECE", "unitPrice", rate, "gstRatePercent", gstPct));
            }
            return qi;
        }

        // Raw Material Checkout
        MaterialEntity mat = resolveMaterial(item);
        BigDecimal rate = positiveOrFallback(mat.getSellingRate(), mat.getLastPurchaseRate());
        BigDecimal gstPct = new BigDecimal("18.00");

        if ("KG".equals(unit)) {
            BigDecimal kg = positiveOrFallback(item.weightKg(), BigDecimal.TEN);
            BigDecimal totalKg = kg.multiply(qty).setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = totalKg.multiply(rate).setScale(2, RoundingMode.HALF_UP);

            qi.setPricingMethod("MATERIAL_BASED");
            qi.setItemName(mat.getName() + " (" + totalKg.stripTrailingZeros().toPlainString() + " Kg)");
            qi.setEstimatedWeightKg(totalKg);
            qi.setMaterialPreference(mat.getMaterialFamily());
            qi.setUnitRate(rate);
            qi.setMaterialCost(lineTotal);
            qi.setLineTotal(lineTotal);
            qi.setRateSnapshotJson(Map.of("pricingUnit", "KG", "materialId", mat.getId().toString(), "ratePerKg", rate, "gstRatePercent", gstPct));
        } else {
            BigDecimal area = item.areaSqft() != null && item.areaSqft().compareTo(BigDecimal.ZERO) > 0
                    ? item.areaSqft()
                    : (item.widthFt() != null && item.heightFt() != null && item.widthFt().compareTo(BigDecimal.ZERO) > 0 && item.heightFt().compareTo(BigDecimal.ZERO) > 0
                        ? item.widthFt().multiply(item.heightFt())
                        : BigDecimal.ONE);
            BigDecimal totalArea = area.multiply(qty).setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = totalArea.multiply(rate).setScale(2, RoundingMode.HALF_UP);

            qi.setPricingMethod("AREA_BASED");
            qi.setItemName(mat.getName() + " (" + totalArea.stripTrailingZeros().toPlainString() + " Sq.ft.)");
            qi.setAreaSqftPerUnit(area.setScale(2, RoundingMode.HALF_UP));
            qi.setTotalAreaSqft(totalArea);
            qi.setEstimatedWeightKg(totalArea.multiply(new BigDecimal("3.5")).setScale(2, RoundingMode.HALF_UP));
            qi.setMaterialPreference(mat.getMaterialFamily());
            qi.setUnitRate(rate);
            qi.setMaterialCost(lineTotal);
            qi.setLineTotal(lineTotal);
            qi.setRateSnapshotJson(Map.of("pricingUnit", "SQFT", "materialId", mat.getId().toString(), "rate", rate, "gstRatePercent", gstPct));
        }
        return qi;
    }

    private BigDecimal extractGstRate(QuotationItemEntity qi) {
        Object val = qi.getRateSnapshotJson().get("gstRatePercent");
        if (val instanceof BigDecimal bd) return bd;
        if (val instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return new BigDecimal("18.00");
    }

    private BigDecimal positiveOrFallback(BigDecimal primary, BigDecimal fallback) {
        if (primary != null && primary.compareTo(BigDecimal.ZERO) > 0) {
            return primary;
        }
        return fallback != null && fallback.compareTo(BigDecimal.ZERO) > 0 ? fallback : BigDecimal.ZERO;
    }

    private BigDecimal resolvePaymentAmount(BigDecimal requested, String payType, BigDecimal balance) {
        if (requested != null && requested.compareTo(BigDecimal.ZERO) > 0) {
            return requested.min(balance).setScale(2, RoundingMode.HALF_UP);
        }
        if ("ADVANCE".equals(payType)) {
            return balance.multiply(new BigDecimal("0.50")).setScale(2, RoundingMode.HALF_UP).max(BigDecimal.ONE);
        }
        return balance;
    }

    private ProductEntity resolveProduct(CartCheckoutItemRequest item) {
        if (item.productId() != null) {
            ProductEntity byId = productRepository.findByIdAndDeletedAtIsNull(item.productId()).orElse(null);
            if (byId != null) {
                return byId;
            }
        }
        if (item.skuOrCode() != null && !item.skuOrCode().isBlank()) {
            ProductEntity bySku = productRepository
                    .findBySkuIgnoreCaseAndDeletedAtIsNull(item.skuOrCode().trim())
                    .orElse(null);
            if (bySku != null) {
                return bySku;
            }
        }
        throw new ResourceNotFoundException(
                "Product not found: " + (item.productId() != null ? item.productId() : item.skuOrCode())
        );
    }

    private MaterialEntity resolveMaterial(CartCheckoutItemRequest item) {
        if (item.materialId() != null) {
            MaterialEntity byId = materialRepository.findByIdAndDeletedAtIsNull(item.materialId()).orElse(null);
            if (byId != null) {
                return byId;
            }
        }
        if (item.skuOrCode() != null && !item.skuOrCode().isBlank()) {
            MaterialEntity byCode = materialRepository
                    .findByMaterialCodeIgnoreCaseAndDeletedAtIsNull(item.skuOrCode().trim())
                    .orElse(null);
            if (byCode != null) {
                return byCode;
            }
        }
        throw new ResourceNotFoundException(
                "Raw material not found: " + (item.materialId() != null ? item.materialId() : item.skuOrCode())
        );
    }
}
