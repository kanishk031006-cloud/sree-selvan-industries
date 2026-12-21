package com.sreeselvanindustries.deliveries;

import com.sreeselvanindustries.audit.AuditService;
import com.sreeselvanindustries.common.BusinessRuleException;
import com.sreeselvanindustries.common.CodeGenerator;
import com.sreeselvanindustries.common.ConflictException;
import com.sreeselvanindustries.common.ResourceNotFoundException;
import com.sreeselvanindustries.customers.CustomerEntity;
import com.sreeselvanindustries.customers.CustomerRepository;
import com.sreeselvanindustries.deliveries.DeliveryDtos.ConfirmDeliveryRequest;
import com.sreeselvanindustries.deliveries.DeliveryDtos.CreateVehicleRequest;
import com.sreeselvanindustries.deliveries.DeliveryDtos.DeliveryConfirmationResponse;
import com.sreeselvanindustries.deliveries.DeliveryDtos.DeliveryHistoryResponse;
import com.sreeselvanindustries.deliveries.DeliveryDtos.DeliveryResponse;
import com.sreeselvanindustries.deliveries.DeliveryDtos.ScheduleDeliveryRequest;
import com.sreeselvanindustries.deliveries.DeliveryDtos.VehicleResponse;
import com.sreeselvanindustries.notifications.NotificationService;
import com.sreeselvanindustries.orders.OrderEntity;
import com.sreeselvanindustries.orders.OrderItemEntity;
import com.sreeselvanindustries.orders.OrderItemRepository;
import com.sreeselvanindustries.orders.OrderRepository;
import com.sreeselvanindustries.security.SecurityUserPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeliveryService {

    private static final Set<String> VALID_STATUSES = Set.of(
            "PENDING_DISPATCH", "READY_FOR_DISPATCH", "DISPATCHED",
            "OUT_FOR_DELIVERY", "DELIVERED", "DELIVERY_EXCEPTION"
    );

    private final DeliveryRepository deliveryRepository;
    private final VehicleRepository vehicleRepository;
    private final DeliveryStatusHistoryRepository historyRepository;
    private final DeliveryConfirmationRepository confirmationRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final CustomerRepository customerRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public DeliveryService(
            DeliveryRepository deliveryRepository,
            VehicleRepository vehicleRepository,
            DeliveryStatusHistoryRepository historyRepository,
            DeliveryConfirmationRepository confirmationRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            CustomerRepository customerRepository,
            NotificationService notificationService,
            AuditService auditService
    ) {
        this.deliveryRepository = deliveryRepository;
        this.vehicleRepository = vehicleRepository;
        this.historyRepository = historyRepository;
        this.confirmationRepository = confirmationRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.customerRepository = customerRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<VehicleResponse> listVehicles() {
        return vehicleRepository.findByIsActiveTrueOrderByRegistrationNumberAsc().stream()
                .map(this::toVehicleResponse)
                .toList();
    }

    @Transactional
    public VehicleResponse createVehicle(CreateVehicleRequest req) {
        String reg = req.registrationNumber().trim().toUpperCase(Locale.ROOT);
        if (vehicleRepository.existsByRegistrationNumberIgnoreCase(reg)) {
            throw new ConflictException("Vehicle registration already exists: " + reg);
        }
        VehicleEntity v = new VehicleEntity();
        v.setRegistrationNumber(reg);
        v.setVehicleType(req.vehicleType().trim());
        v.setModelName(req.modelName());
        v.setCapacityKg(req.capacityKg());
        v.setDriverName(req.driverName());
        v.setDriverPhone(req.driverPhone());
        v.setActive(true);
        return toVehicleResponse(vehicleRepository.save(v));
    }

    @Transactional(readOnly = true)
    public List<DeliveryResponse> listDeliveries(SecurityUserPrincipal principal) {
        List<DeliveryEntity> list;
        if (principal.hasAnyRole("OWNER", "ADMIN", "MANAGER", "PRODUCTION_SUPERVISOR", "SUPERVISOR", "EMPLOYEE")) {
            list = deliveryRepository.findAllByOrderByCreatedAtDesc();
        } else {
            CustomerEntity customer = customerRepository.findByUserIdAndDeletedAtIsNull(principal.getUserId())
                    .orElseThrow(() -> new AccessDeniedException("Customer profile required"));
            list = deliveryRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId());
        }
        return list.stream().map(this::toResponse).toList();
    }

    @Transactional
    public DeliveryResponse scheduleDelivery(ScheduleDeliveryRequest req, SecurityUserPrincipal actor) {
        OrderEntity order = orderRepository.findById(req.orderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        VehicleEntity vehicle = req.vehicleId() != null
                ? vehicleRepository.findById(req.vehicleId()).orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"))
                : null;

        BigDecimal estimatedWeight = orderItemRepository.findByOrderIdOrderByCreatedAtAsc(order.getId()).stream()
                .map(OrderItemEntity::getEstimatedWeightKg)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal finalWeight = req.dispatchWeightKg() != null ? req.dispatchWeightKg() : estimatedWeight;
        BigDecimal distance = req.distanceKm() != null ? req.distanceKm() : new BigDecimal("15");
        BigDecimal transportAmount = distance.compareTo(BigDecimal.ZERO) > 0
                ? new BigDecimal("600.00").add(distance.multiply(new BigDecimal("28.00"))).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        DeliveryEntity d = new DeliveryEntity();
        d.setDeliveryNumber(CodeGenerator.nextCode("DLV"));
        d.setOrderId(order.getId());
        d.setCustomerId(order.getCustomerId());
        d.setVehicleId(vehicle != null ? vehicle.getId() : null);
        d.setDeliveryPersonName(req.deliveryPersonName() != null && !req.deliveryPersonName().isBlank()
                ? req.deliveryPersonName().trim()
                : (vehicle != null ? vehicle.getDriverName() : "Dispatch Driver"));
        d.setDeliveryPersonPhone(req.deliveryPersonPhone() != null && !req.deliveryPersonPhone().isBlank()
                ? req.deliveryPersonPhone().trim()
                : (vehicle != null ? vehicle.getDriverPhone() : null));
        d.setStatus("READY_FOR_DISPATCH");
        d.setEstimatedWeightKg(estimatedWeight);
        d.setFinalDispatchWeightKg(finalWeight);
        d.setFinalTransportAmount(transportAmount);
        d.setTransportCalcSnapshot(Map.of("distanceKm", distance, "weightKg", finalWeight));
        d.setExpectedDeliveryDate(req.expectedDeliveryDate() != null ? req.expectedDeliveryDate() : LocalDate.now().plusDays(1));
        d.setDeliveryNotes(req.deliveryNotes());

        DeliveryEntity saved = deliveryRepository.save(d);
        recordHistory(saved.getId(), "READY_FOR_DISPATCH", actor.getUserId(), req.deliveryNotes() != null ? req.deliveryNotes() : "Scheduled for dispatch");

        order.setStatus("READY_FOR_DELIVERY");
        orderRepository.save(order);

        customerRepository.findByIdAndDeletedAtIsNull(saved.getCustomerId()).ifPresent(c ->
                notificationService.notifyUser(
                        c.getUserId(),
                        "DELIVERY",
                        "Dispatch Scheduled: " + saved.getDeliveryNumber(),
                        "Vehicle assigned for Order " + order.getOrderNumber(),
                        "DELIVERY",
                        saved.getId(),
                        "/customer/deliveries"
                )
        );
        return toResponse(saved);
    }

    @Transactional
    public DeliveryResponse updateStatus(UUID id, String status, String notes, SecurityUserPrincipal actor) {
        DeliveryEntity d = deliveryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery not found"));
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if (!VALID_STATUSES.contains(normalized)) {
            throw new BusinessRuleException("Invalid delivery status: " + normalized);
        }
        d.setStatus(normalized);
        if ("DISPATCHED".equals(normalized) && d.getDispatchDate() == null) {
            d.setDispatchDate(Instant.now());
            orderRepository.findById(d.getOrderId()).ifPresent(o -> {
                o.setStatus("DISPATCHED");
                orderRepository.save(o);
            });
        }
        if ("DELIVERED".equals(normalized)) {
            d.setActualDeliveryDate(Instant.now());
            orderRepository.findById(d.getOrderId()).ifPresent(o -> {
                o.setStatus("DELIVERED");
                o.setActualCompletionDate(Instant.now());
                orderRepository.save(o);
            });
        }
        DeliveryEntity saved = deliveryRepository.save(d);
        recordHistory(saved.getId(), normalized, actor.getUserId(), notes);

        customerRepository.findByIdAndDeletedAtIsNull(saved.getCustomerId()).ifPresent(c ->
                notificationService.notifyUser(
                        c.getUserId(),
                        "DELIVERY",
                        "Delivery Status: " + saved.getDeliveryNumber() + " -> " + normalized.replace('_', ' '),
                        notes != null ? notes : "Dispatch status updated",
                        "DELIVERY",
                        saved.getId(),
                        "/customer/deliveries"
                )
        );
        return toResponse(saved);
    }

    @Transactional
    public DeliveryResponse confirmPod(UUID id, ConfirmDeliveryRequest req, SecurityUserPrincipal actor) {
        DeliveryEntity d = deliveryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery not found"));
        if (confirmationRepository.findByDeliveryId(id).isPresent()) {
            throw new ConflictException("Delivery confirmation already recorded");
        }
        DeliveryConfirmationEntity pod = new DeliveryConfirmationEntity();
        pod.setDeliveryId(d.getId());
        pod.setReceivedByName(req.receivedByName().trim());
        pod.setReceivedByPhone(req.receivedByPhone());
        pod.setRemarks(req.remarks());
        pod.setConfirmedBy(actor.getUserId());
        pod.setConfirmedAt(Instant.now());
        confirmationRepository.save(pod);

        d.setStatus("DELIVERED");
        d.setActualDeliveryDate(Instant.now());
        DeliveryEntity saved = deliveryRepository.save(d);
        recordHistory(saved.getId(), "DELIVERED", actor.getUserId(), "POD received by " + req.receivedByName());

        orderRepository.findById(d.getOrderId()).ifPresent(o -> {
            o.setStatus("COMPLETED");
            o.setActualCompletionDate(Instant.now());
            orderRepository.save(o);
        });
        auditService.record(
                actor.getUserId(),
                actor.getRoleCodes().stream().findFirst().orElse("SYSTEM"),
                "DELIVERY_POD_CONFIRMED",
                "DELIVERY",
                saved.getId(),
                null,
                Map.of("receivedBy", req.receivedByName()),
                "Confirmed POD for " + saved.getDeliveryNumber()
        );
        return toResponse(saved);
    }

    private void recordHistory(UUID deliveryId, String status, UUID actorId, String notes) {
        DeliveryStatusHistoryEntity h = new DeliveryStatusHistoryEntity();
        h.setDeliveryId(deliveryId);
        h.setStatus(status);
        h.setNotes(notes);
        h.setChangedBy(actorId);
        h.setChangedAt(Instant.now());
        historyRepository.save(h);
    }

    private VehicleResponse toVehicleResponse(VehicleEntity v) {
        return new VehicleResponse(
                v.getId(), v.getRegistrationNumber(), v.getVehicleType(), v.getModelName(),
                v.getCapacityKg(), v.getDriverName(), v.getDriverPhone(), v.isActive()
        );
    }

    private DeliveryResponse toResponse(DeliveryEntity d) {
        String orderNumber = orderRepository.findById(d.getOrderId()).map(OrderEntity::getOrderNumber).orElse("-");
        String customerName = customerRepository.findByIdAndDeletedAtIsNull(d.getCustomerId()).map(CustomerEntity::getFullName).orElse("Customer");
        String vehicleReg = d.getVehicleId() != null
                ? vehicleRepository.findById(d.getVehicleId()).map(VehicleEntity::getRegistrationNumber).orElse(null)
                : null;
        DeliveryConfirmationResponse pod = confirmationRepository.findByDeliveryId(d.getId())
                .map(c -> new DeliveryConfirmationResponse(c.getReceivedByName(), c.getReceivedByPhone(), c.getConfirmedAt(), c.getRemarks()))
                .orElse(null);
        List<DeliveryHistoryResponse> history = historyRepository.findByDeliveryIdOrderByChangedAtDesc(d.getId()).stream()
                .map(h -> new DeliveryHistoryResponse(h.getId(), h.getStatus(), h.getNotes(), h.getChangedAt()))
                .toList();
        return new DeliveryResponse(
                d.getId(), d.getDeliveryNumber(), d.getOrderId(), orderNumber, d.getCustomerId(),
                customerName, d.getVehicleId(), vehicleReg, d.getDeliveryPersonName(), d.getDeliveryPersonPhone(),
                d.getStatus(), d.getEstimatedWeightKg(), d.getFinalDispatchWeightKg(), d.getFinalTransportAmount(),
                d.getDispatchDate(), d.getExpectedDeliveryDate(), d.getActualDeliveryDate(), d.getDeliveryNotes(),
                pod, history, d.getCreatedAt()
        );
    }
}
