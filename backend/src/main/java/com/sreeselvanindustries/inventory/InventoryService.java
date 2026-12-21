package com.sreeselvanindustries.inventory;

import com.sreeselvanindustries.audit.AuditService;
import com.sreeselvanindustries.common.BusinessRuleException;
import com.sreeselvanindustries.common.ConflictException;
import com.sreeselvanindustries.common.PageResponse;
import com.sreeselvanindustries.common.ResourceNotFoundException;
import com.sreeselvanindustries.inventory.InventoryDtos.CreateMaterialCategoryRequest;
import com.sreeselvanindustries.inventory.InventoryDtos.CreateMaterialRequest;
import com.sreeselvanindustries.inventory.InventoryDtos.MaterialCategoryResponse;
import com.sreeselvanindustries.inventory.InventoryDtos.MaterialInventoryResponse;
import com.sreeselvanindustries.inventory.InventoryDtos.StockAdjustmentRequest;
import com.sreeselvanindustries.inventory.InventoryDtos.StockTransactionResponse;
import com.sreeselvanindustries.inventory.InventoryDtos.UpdateMaterialRatesRequest;
import com.sreeselvanindustries.security.SecurityUserPrincipal;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    private final MaterialCategoryRepository categoryRepository;
    private final MaterialRepository materialRepository;
    private final InventoryRepository inventoryRepository;
    private final StockTransactionRepository transactionRepository;
    private final AuditService auditService;

    public InventoryService(
            MaterialCategoryRepository categoryRepository,
            MaterialRepository materialRepository,
            InventoryRepository inventoryRepository,
            StockTransactionRepository transactionRepository,
            AuditService auditService
    ) {
        this.categoryRepository = categoryRepository;
        this.materialRepository = materialRepository;
        this.inventoryRepository = inventoryRepository;
        this.transactionRepository = transactionRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<MaterialCategoryResponse> listCategories() {
        return categoryRepository.findByIsActiveTrueOrderByNameAsc().stream()
                .map(c -> new MaterialCategoryResponse(c.getId(), c.getCode(), c.getName(), c.getDescription(), c.isActive()))
                .toList();
    }

    @Transactional
    public MaterialCategoryResponse createCategory(CreateMaterialCategoryRequest req, SecurityUserPrincipal actor) {
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (categoryRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Material category code already exists: " + code);
        }
        MaterialCategoryEntity cat = new MaterialCategoryEntity();
        cat.setCode(code);
        cat.setName(req.name().trim());
        cat.setDescription(req.description());
        cat.setActive(true);
        MaterialCategoryEntity saved = categoryRepository.save(cat);

        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "MATERIAL_CATEGORY_CREATED",
                "MATERIAL_CATEGORY",
                saved.getId(),
                null,
                Map.of("code", saved.getCode()),
                "Created material category " + saved.getName()
        );
        return new MaterialCategoryResponse(saved.getId(), saved.getCode(), saved.getName(), saved.getDescription(), saved.isActive());
    }

    @Transactional(readOnly = true)
    public PageResponse<MaterialInventoryResponse> listMaterials(
            UUID categoryId,
            Boolean activeOnly,
            Boolean lowStockOnly,
            String search,
            int page,
            int size
    ) {
        String normalizedSearch = search != null && !search.isBlank() ? search.trim() : null;
        Page<MaterialEntity> result = materialRepository.searchMaterials(
                categoryId,
                activeOnly,
                normalizedSearch,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        Page<MaterialInventoryResponse> mapped = result.map(this::toMaterialInventoryResponse);
        if (Boolean.TRUE.equals(lowStockOnly)) {
            List<MaterialInventoryResponse> lowStockItems = mapped.getContent().stream()
                    .filter(MaterialInventoryResponse::lowStock)
                    .toList();
            return new PageResponse<>(
                    lowStockItems,
                    mapped.getNumber(),
                    mapped.getSize(),
                    lowStockItems.size(),
                    1,
                    false
            );
        }
        return PageResponse.from(mapped);
    }

    @Transactional(readOnly = true)
    public MaterialInventoryResponse getMaterial(UUID materialId) {
        MaterialEntity material = materialRepository.findByIdAndDeletedAtIsNull(materialId)
                .orElseThrow(() -> new ResourceNotFoundException("Material not found"));
        return toMaterialInventoryResponse(material);
    }

    @Transactional
    public MaterialInventoryResponse createMaterial(CreateMaterialRequest req, SecurityUserPrincipal actor) {
        categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Material category not found"));

        String code = req.materialCode().trim().toUpperCase(Locale.ROOT);
        if (materialRepository.existsByMaterialCodeIgnoreCase(code)) {
            throw new ConflictException("Material code already exists: " + code);
        }

        MaterialEntity material = new MaterialEntity();
        material.setCategoryId(req.categoryId());
        material.setMaterialCode(code);
        material.setName(req.name().trim());
        material.setSpecification(req.specification());
        material.setGrade(req.grade());
        material.setThicknessMm(req.thicknessMm());
        material.setUnitOfMeasure(req.unitOfMeasure());
        material.setWeightPerUnitKg(req.weightPerUnitKg());
        material.setMinimumStock(req.minimumStock() != null ? req.minimumStock() : BigDecimal.ZERO);
        material.setReorderQuantity(req.reorderQuantity() != null ? req.reorderQuantity() : BigDecimal.ZERO);
        material.setLastPurchaseRate(req.lastPurchaseRate() != null ? req.lastPurchaseRate() : BigDecimal.ZERO);
        material.setMaterialFamily(req.materialFamily());
        material.setSellingRate(req.sellingRate() != null ? req.sellingRate() : BigDecimal.ZERO);
        material.setSellingUnit(req.sellingUnit() != null && !req.sellingUnit().isBlank() ? req.sellingUnit().trim() : "KG");
        material.setActive(true);
        MaterialEntity saved = materialRepository.save(material);

        InventoryEntity inv = new InventoryEntity();
        inv.setMaterialId(saved.getId());
        inv.setWarehouseLoc(req.warehouseLoc());
        BigDecimal initial = req.initialStock() != null ? req.initialStock() : BigDecimal.ZERO;
        inv.setAvailableStock(initial);
        inventoryRepository.save(inv);

        if (initial.compareTo(BigDecimal.ZERO) > 0) {
            recordTransaction(
                    saved.getId(),
                    StockTransactionType.ADJUSTMENT_IN,
                    initial,
                    saved.getLastPurchaseRate(),
                    inv,
                    "OPENING_STOCK",
                    saved.getId(),
                    "Initial opening stock",
                    actor.getUserId()
            );
        }

        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "MATERIAL_CREATED",
                "MATERIAL",
                saved.getId(),
                null,
                Map.of("materialCode", saved.getMaterialCode(), "initialStock", initial),
                "Created material " + saved.getName()
        );
        return toMaterialInventoryResponse(saved);
    }

    @Transactional
    public MaterialInventoryResponse updateRates(
            UUID materialId,
            UpdateMaterialRatesRequest req,
            SecurityUserPrincipal actor
    ) {
        MaterialEntity material = materialRepository.findByIdAndDeletedAtIsNull(materialId)
                .orElseThrow(() -> new ResourceNotFoundException("Material not found"));
        if (req.lastPurchaseRate() != null) material.setLastPurchaseRate(req.lastPurchaseRate());
        if (req.sellingRate() != null) material.setSellingRate(req.sellingRate());
        if (req.sellingUnit() != null && !req.sellingUnit().isBlank()) material.setSellingUnit(req.sellingUnit().trim());
        if (req.minimumStock() != null) material.setMinimumStock(req.minimumStock());
        MaterialEntity saved = materialRepository.save(material);
        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "MATERIAL_RATES_UPDATED",
                "MATERIAL",
                saved.getId(),
                null,
                Map.of("materialCode", saved.getMaterialCode(), "lastPurchaseRate", saved.getLastPurchaseRate(), "sellingRate", saved.getSellingRate()),
                "Updated rates for material " + saved.getName()
        );
        return toMaterialInventoryResponse(saved);
    }

    @Transactional
    public StockTransactionResponse applyStockTransaction(
            UUID materialId,
            StockAdjustmentRequest req,
            SecurityUserPrincipal actor
    ) {
        return mutateStock(
                materialId,
                req.transactionType(),
                req.quantity(),
                req.unitCost(),
                req.referenceType() != null && !req.referenceType().isBlank() ? req.referenceType().trim() : "MANUAL_ADJUSTMENT",
                req.referenceId(),
                req.remarks(),
                actor != null ? actor.getUserId() : null
        );
    }

    @Transactional
    public StockTransactionResponse recordReceipt(
            UUID materialId,
            BigDecimal quantity,
            BigDecimal unitCost,
            String referenceType,
            UUID referenceId,
            String remarks,
            UUID actorUserId
    ) {
        return mutateStock(
                materialId,
                StockTransactionType.RECEIPT,
                quantity,
                unitCost,
                referenceType,
                referenceId,
                remarks,
                actorUserId
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<StockTransactionResponse> listTransactions(UUID materialId, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        Page<StockTransactionEntity> txPage = materialId != null
                ? transactionRepository.findByMaterialIdOrderByCreatedAtDesc(materialId, pageable)
                : transactionRepository.findAllByOrderByCreatedAtDesc(pageable);
        return PageResponse.from(txPage.map(this::toTransactionResponse));
    }

    private StockTransactionResponse mutateStock(
            UUID materialId,
            StockTransactionType type,
            BigDecimal qty,
            BigDecimal unitCost,
            String referenceType,
            UUID referenceId,
            String remarks,
            UUID actorUserId
    ) {
        MaterialEntity material = materialRepository.findByIdAndDeletedAtIsNull(materialId)
                .orElseThrow(() -> new ResourceNotFoundException("Material not found"));

        InventoryEntity inv = inventoryRepository.findByMaterialId(materialId)
                .orElseGet(() -> {
                    InventoryEntity created = new InventoryEntity();
                    created.setMaterialId(materialId);
                    return inventoryRepository.save(created);
                });

        switch (type) {
            case RECEIPT, ADJUSTMENT_IN -> {
                inv.setAvailableStock(inv.getAvailableStock().add(qty));
                if (type == StockTransactionType.RECEIPT && unitCost != null && unitCost.compareTo(BigDecimal.ZERO) > 0) {
                    material.setLastPurchaseRate(unitCost);
                    materialRepository.save(material);
                }
            }
            case ADJUSTMENT_OUT -> {
                if (inv.getAvailableStock().compareTo(qty) < 0) {
                    throw new BusinessRuleException("Insufficient available stock for adjustment out");
                }
                inv.setAvailableStock(inv.getAvailableStock().subtract(qty));
            }
            case RESERVE -> {
                if (inv.getAvailableStock().compareTo(qty) < 0) {
                    throw new BusinessRuleException("Insufficient available stock to reserve");
                }
                inv.setAvailableStock(inv.getAvailableStock().subtract(qty));
                inv.setReservedStock(inv.getReservedStock().add(qty));
            }
            case RELEASE -> {
                if (inv.getReservedStock().compareTo(qty) < 0) {
                    throw new BusinessRuleException("Insufficient reserved stock to release");
                }
                inv.setReservedStock(inv.getReservedStock().subtract(qty));
                inv.setAvailableStock(inv.getAvailableStock().add(qty));
            }
            case CONSUME -> {
                if (inv.getReservedStock().compareTo(qty) >= 0) {
                    inv.setReservedStock(inv.getReservedStock().subtract(qty));
                } else if (inv.getAvailableStock().compareTo(qty) >= 0) {
                    inv.setAvailableStock(inv.getAvailableStock().subtract(qty));
                } else {
                    throw new BusinessRuleException("Insufficient stock to consume");
                }
                inv.setConsumedStock(inv.getConsumedStock().add(qty));
            }
        }

        InventoryEntity savedInv = inventoryRepository.save(inv);
        StockTransactionEntity savedTx = recordTransaction(
                materialId,
                type,
                qty,
                unitCost,
                savedInv,
                referenceType,
                referenceId,
                remarks,
                actorUserId
        );
        return toTransactionResponse(savedTx);
    }

    private StockTransactionEntity recordTransaction(
            UUID materialId,
            StockTransactionType type,
            BigDecimal qty,
            BigDecimal unitCost,
            InventoryEntity inv,
            String referenceType,
            UUID referenceId,
            String remarks,
            UUID actorUserId
    ) {
        StockTransactionEntity tx = new StockTransactionEntity();
        tx.setMaterialId(materialId);
        tx.setTransactionType(type);
        tx.setQuantity(qty);
        tx.setUnitCost(unitCost);
        tx.setAvailableAfter(inv.getAvailableStock());
        tx.setReservedAfter(inv.getReservedStock());
        tx.setConsumedAfter(inv.getConsumedStock());
        tx.setReferenceType(referenceType);
        tx.setReferenceId(referenceId);
        tx.setRemarks(remarks);
        tx.setCreatedBy(actorUserId);
        return transactionRepository.save(tx);
    }

    private MaterialInventoryResponse toMaterialInventoryResponse(MaterialEntity m) {
        String categoryName = categoryRepository.findById(m.getCategoryId())
                .map(MaterialCategoryEntity::getName)
                .orElse("Uncategorized");
        InventoryEntity inv = inventoryRepository.findByMaterialId(m.getId()).orElse(null);
        BigDecimal available = inv != null ? inv.getAvailableStock() : BigDecimal.ZERO;
        BigDecimal reserved = inv != null ? inv.getReservedStock() : BigDecimal.ZERO;
        BigDecimal consumed = inv != null ? inv.getConsumedStock() : BigDecimal.ZERO;
        boolean lowStock = available.compareTo(m.getMinimumStock()) <= 0;

        return new MaterialInventoryResponse(
                m.getId(),
                m.getCategoryId(),
                categoryName,
                m.getMaterialCode(),
                m.getName(),
                m.getSpecification(),
                m.getGrade(),
                m.getThicknessMm(),
                m.getUnitOfMeasure(),
                m.getWeightPerUnitKg(),
                m.getMinimumStock(),
                m.getReorderQuantity(),
                m.getLastPurchaseRate(),
                available,
                reserved,
                consumed,
                inv != null ? inv.getWarehouseLoc() : null,
                lowStock,
                m.isActive(),
                m.getCreatedAt(),
                m.getMaterialFamily(),
                m.getSellingRate(),
                m.getSellingUnit()
        );
    }

    private StockTransactionResponse toTransactionResponse(StockTransactionEntity tx) {
        MaterialEntity mat = materialRepository.findById(tx.getMaterialId()).orElse(null);
        return new StockTransactionResponse(
                tx.getId(),
                tx.getMaterialId(),
                mat != null ? mat.getMaterialCode() : null,
                mat != null ? mat.getName() : null,
                tx.getTransactionType(),
                tx.getQuantity(),
                tx.getUnitCost(),
                tx.getAvailableAfter(),
                tx.getReservedAfter(),
                tx.getConsumedAfter(),
                tx.getReferenceType(),
                tx.getReferenceId(),
                tx.getRemarks(),
                tx.getCreatedBy(),
                tx.getCreatedAt()
        );
    }

    private static String actorRole(SecurityUserPrincipal actor) {
        return actor.getRoleCodes().stream().findFirst().orElse("SYSTEM");
    }
}
