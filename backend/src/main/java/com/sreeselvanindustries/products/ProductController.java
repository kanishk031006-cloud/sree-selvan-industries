package com.sreeselvanindustries.products;

import com.sreeselvanindustries.common.ApiResponse;
import com.sreeselvanindustries.common.PageResponse;
import com.sreeselvanindustries.products.ProductDtos.AddProductImageRequest;
import com.sreeselvanindustries.products.ProductDtos.AddProductSpecRequest;
import com.sreeselvanindustries.products.ProductDtos.CreateCategoryRequest;
import com.sreeselvanindustries.products.ProductDtos.CreateProductRequest;
import com.sreeselvanindustries.products.ProductDtos.CreateTemplateRequest;
import com.sreeselvanindustries.products.ProductDtos.FabricationTemplateResponse;
import com.sreeselvanindustries.products.ProductDtos.ProductCategoryResponse;
import com.sreeselvanindustries.products.ProductDtos.ProductDetailResponse;
import com.sreeselvanindustries.products.ProductDtos.ProductImageResponse;
import com.sreeselvanindustries.products.ProductDtos.ProductSpecResponse;
import com.sreeselvanindustries.products.ProductDtos.ProductSummaryResponse;
import com.sreeselvanindustries.products.ProductDtos.PublicRawMaterialResponse;
import com.sreeselvanindustries.products.ProductDtos.UpdateProductRequest;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/products")
@Tag(name = "Products & Templates", description = "Public steel fabrication product catalog, specifications, and fabrication templates")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/categories")
    @Operation(summary = "List active product categories")
    public ResponseEntity<ApiResponse<List<ProductCategoryResponse>>> listCategories() {
        return ResponseEntity.ok(ApiResponse.ok("Product categories retrieved", productService.listCategories()));
    }

    @PostMapping("/categories")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    @Operation(summary = "Create a product category")
    public ResponseEntity<ApiResponse<ProductCategoryResponse>> createCategory(
            @Valid @RequestBody CreateCategoryRequest request
    ) {
        ProductCategoryResponse created = productService.createCategory(request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Product category created", created));
    }

    @GetMapping
    @Operation(summary = "Search and paginate products")
    public ResponseEntity<ApiResponse<PageResponse<ProductSummaryResponse>>> listProducts(
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(defaultValue = "true") Boolean activeOnly,
            @RequestParam(required = false) Boolean featuredOnly,
            @RequestParam(required = false) String catalogGroup,
            @RequestParam(required = false) String materialType,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Products retrieved",
                productService.listProducts(categoryId, activeOnly, featuredOnly, catalogGroup, materialType, search, page, size)
        ));
    }

    @GetMapping("/raw-materials")
    @Operation(summary = "List public MS & SS raw material catalog items with owner selling rates and stock status")
    public ResponseEntity<ApiResponse<List<PublicRawMaterialResponse>>> listRawMaterials(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String materialFamily
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Raw material catalog retrieved",
                productService.listPublicRawMaterials(search, materialFamily)
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get full product details, specifications, images, and templates")
    public ResponseEntity<ApiResponse<ProductDetailResponse>> getProduct(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok("Product retrieved", productService.getProduct(id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    @Operation(summary = "Create a new product")
    public ResponseEntity<ApiResponse<ProductSummaryResponse>> createProduct(
            @Valid @RequestBody CreateProductRequest request
    ) {
        ProductSummaryResponse created = productService.createProduct(request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Product created", created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER')")
    @Operation(summary = "Update product purchase/selling pricing, stock quantity, and specs")
    public ResponseEntity<ApiResponse<ProductSummaryResponse>> updateProduct(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateProductRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Product updated",
                productService.updateProduct(id, request, SecurityUtils.requirePrincipal())
        ));
    }

    @PostMapping("/{id}/images")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    @Operation(summary = "Attach an image to a product")
    public ResponseEntity<ApiResponse<ProductImageResponse>> addImage(
            @PathVariable UUID id,
            @Valid @RequestBody AddProductImageRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Product image added", productService.addImage(id, request)));
    }

    @PostMapping("/{id}/specifications")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    @Operation(summary = "Add a technical specification to a product")
    public ResponseEntity<ApiResponse<ProductSpecResponse>> addSpecification(
            @PathVariable UUID id,
            @Valid @RequestBody AddProductSpecRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Product specification added", productService.addSpecification(id, request)));
    }

    @GetMapping("/templates")
    @Operation(summary = "List active fabrication templates")
    public ResponseEntity<ApiResponse<List<FabricationTemplateResponse>>> listTemplates(
            @RequestParam(required = false) UUID productId
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Fabrication templates retrieved", productService.listTemplates(productId)));
    }

    @PostMapping("/templates")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER')")
    @Operation(summary = "Create a fabrication template")
    public ResponseEntity<ApiResponse<FabricationTemplateResponse>> createTemplate(
            @Valid @RequestBody CreateTemplateRequest request
    ) {
        FabricationTemplateResponse created = productService.createTemplate(request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Fabrication template created", created));
    }
}
