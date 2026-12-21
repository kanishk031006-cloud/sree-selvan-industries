package com.sreeselvanindustries.suppliers;

import com.sreeselvanindustries.audit.AuditService;
import com.sreeselvanindustries.common.CodeGenerator;
import com.sreeselvanindustries.common.PageResponse;
import com.sreeselvanindustries.common.PhoneNormalizer;
import com.sreeselvanindustries.common.ResourceNotFoundException;
import com.sreeselvanindustries.security.SecurityUserPrincipal;
import com.sreeselvanindustries.suppliers.SupplierDtos.CreateSupplierRequest;
import com.sreeselvanindustries.suppliers.SupplierDtos.SupplierResponse;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final AuditService auditService;

    public SupplierService(SupplierRepository supplierRepository, AuditService auditService) {
        this.supplierRepository = supplierRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PageResponse<SupplierResponse> listSuppliers(Boolean activeOnly, String search, int page, int size) {
        String normalizedSearch = search != null && !search.isBlank() ? search.trim() : null;
        Page<SupplierEntity> result = supplierRepository.searchSuppliers(
                activeOnly,
                normalizedSearch,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        return PageResponse.from(result.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public SupplierResponse getSupplier(UUID id) {
        SupplierEntity supplier = supplierRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found"));
        return toResponse(supplier);
    }

    @Transactional
    public SupplierResponse createSupplier(CreateSupplierRequest req, SecurityUserPrincipal actor) {
        SupplierEntity supplier = new SupplierEntity();
        supplier.setSupplierCode(CodeGenerator.nextCode("SUP"));
        supplier.setCompanyName(req.companyName().trim());
        supplier.setContactPerson(req.contactPerson());
        supplier.setPhone(PhoneNormalizer.normalize(req.phone()));
        supplier.setEmail(req.email() != null && !req.email().isBlank() ? req.email().trim().toLowerCase() : null);
        supplier.setGstNumber(req.gstNumber() != null && !req.gstNumber().isBlank() ? req.gstNumber().trim().toUpperCase() : null);
        supplier.setAddress(req.address());
        supplier.setCity(req.city());
        supplier.setState(req.state());
        supplier.setPaymentTermsDays(req.paymentTermsDays() != null ? req.paymentTermsDays() : 30);
        supplier.setActive(true);

        SupplierEntity saved = supplierRepository.save(supplier);
        auditService.record(
                actor.getUserId(),
                actor.getRoleCodes().stream().findFirst().orElse("SYSTEM"),
                "SUPPLIER_CREATED",
                "SUPPLIER",
                saved.getId(),
                null,
                Map.of("supplierCode", saved.getSupplierCode(), "companyName", saved.getCompanyName()),
                "Created supplier " + saved.getCompanyName()
        );
        return toResponse(saved);
    }

    private SupplierResponse toResponse(SupplierEntity s) {
        return new SupplierResponse(
                s.getId(),
                s.getSupplierCode(),
                s.getCompanyName(),
                s.getContactPerson(),
                s.getPhone(),
                s.getEmail(),
                s.getGstNumber(),
                s.getAddress(),
                s.getCity(),
                s.getState(),
                s.getPaymentTermsDays(),
                s.getOutstandingBalance(),
                s.isActive(),
                s.getCreatedAt()
        );
    }
}
