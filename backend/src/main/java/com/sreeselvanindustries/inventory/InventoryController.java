package com.sreeselvanindustries.inventory;

import com.sreeselvanindustries.common.ApiResponse;
import com.sreeselvanindustries.common.PageResponse;
import com.sreeselvanindustries.inventory.InventoryDtos.CreateMaterialCategoryRequest;
import com.sreeselvanindustries.inventory.InventoryDtos.CreateMaterialRequest;
import com.sreeselvanindustries.inventory.InventoryDtos.MaterialCategoryResponse;
import com.sreeselvanindustries.inventory.InventoryDtos.MaterialInventoryResponse;
import com.sreeselvanindustries.inventory.InventoryDtos.StockAdjustmentRequest;
import com.sreeselvanindustries.inventory.InventoryDtos.StockTransactionResponse;
import com.sreeselvanindustries.inventory.InventoryDtos.UpdateMaterialRatesRequest;
import com.sreeselvanindustries.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/inventory")
@Tag(name = "Materials & Inventory", description = "Raw materials catalog, real-time stock balances, adjustments, and stock ledger")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/categories")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','STOREKEEPER','PRODUCTION_SUPERVISOR','SUPERVISOR')")
    @Operation(summary = "List active raw material categories")
    public ResponseEntity<ApiResponse<List<MaterialCategoryResponse>>> listCategories() {
        return ResponseEntity.ok(ApiResponse.ok("Material categories retrieved", inventoryService.listCategories()));
    }

    @PostMapping("/categories")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','STOREKEEPER')")
    @Operation(summary = "Create a raw material category")
    public ResponseEntity<ApiResponse<MaterialCategoryResponse>> createCategory(
            @Valid @RequestBody CreateMaterialCategoryRequest request
    ) {
        MaterialCategoryResponse created = inventoryService.createCategory(request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Material category created", created));
    }

    @GetMapping("/materials")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','STOREKEEPER','PRODUCTION_SUPERVISOR','SUPERVISOR')")
    @Operation(summary = "Search materials with real-time available, reserved, and consumed stock balances")
    public ResponseEntity<ApiResponse<PageResponse<MaterialInventoryResponse>>> listMaterials(
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(defaultValue = "true") Boolean activeOnly,
            @RequestParam(required = false) Boolean lowStockOnly,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Materials retrieved",
                inventoryService.listMaterials(categoryId, activeOnly, lowStockOnly, search, page, size)
        ));
    }

    @GetMapping("/materials/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','STOREKEEPER','PRODUCTION_SUPERVISOR','SUPERVISOR')")
    @Operation(summary = "Get a material and its live stock balance")
    public ResponseEntity<ApiResponse<MaterialInventoryResponse>> getMaterial(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok("Material retrieved", inventoryService.getMaterial(id)));
    }

    @PostMapping("/materials")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','STOREKEEPER')")
    @Operation(summary = "Create a raw material and initialize its inventory record")
    public ResponseEntity<ApiResponse<MaterialInventoryResponse>> createMaterial(
            @Valid @RequestBody CreateMaterialRequest request
    ) {
        MaterialInventoryResponse created = inventoryService.createMaterial(request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Material created", created));
    }

    @PatchMapping("/materials/{id}/rates")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','STOREKEEPER')")
    @Operation(summary = "Update supplier purchase price and owner selling rate on a raw material")
    public ResponseEntity<ApiResponse<MaterialInventoryResponse>> updateRates(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateMaterialRatesRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Material rates updated",
                inventoryService.updateRates(id, request, SecurityUtils.requirePrincipal())
        ));
    }

    @PostMapping("/materials/{id}/transactions")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','STOREKEEPER')")
    @Operation(summary = "Record a stock adjustment, reservation, release, or consumption")
    public ResponseEntity<ApiResponse<StockTransactionResponse>> applyTransaction(
            @PathVariable UUID id,
            @Valid @RequestBody StockAdjustmentRequest request
    ) {
        StockTransactionResponse tx = inventoryService.applyStockTransaction(
                id,
                request,
                SecurityUtils.requirePrincipal()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Stock transaction recorded", tx));
    }

    @GetMapping("/transactions")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','STOREKEEPER','PRODUCTION_SUPERVISOR','SUPERVISOR')")
    @Operation(summary = "List immutable stock ledger transactions")
    public ResponseEntity<ApiResponse<PageResponse<StockTransactionResponse>>> listTransactions(
            @RequestParam(required = false) UUID materialId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Stock transactions retrieved",
                inventoryService.listTransactions(materialId, page, size)
        ));
    }
}
