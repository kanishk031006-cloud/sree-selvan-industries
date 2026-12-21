package com.sreeselvanindustries.products;

import com.sreeselvanindustries.audit.AuditService;
import com.sreeselvanindustries.common.ConflictException;
import com.sreeselvanindustries.common.PageResponse;
import com.sreeselvanindustries.common.ResourceNotFoundException;
import com.sreeselvanindustries.inventory.InventoryEntity;
import com.sreeselvanindustries.inventory.InventoryRepository;
import com.sreeselvanindustries.inventory.MaterialCategoryEntity;
import com.sreeselvanindustries.inventory.MaterialCategoryRepository;
import com.sreeselvanindustries.inventory.MaterialEntity;
import com.sreeselvanindustries.inventory.MaterialRepository;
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
public class ProductService {

    private final ProductCategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ProductImageRepository imageRepository;
    private final ProductSpecificationRepository specRepository;
    private final FabricationTemplateRepository templateRepository;
    private final MaterialRepository materialRepository;
    private final MaterialCategoryRepository materialCategoryRepository;
    private final InventoryRepository inventoryRepository;
    private final AuditService auditService;

    public ProductService(
            ProductCategoryRepository categoryRepository,
            ProductRepository productRepository,
            ProductImageRepository imageRepository,
            ProductSpecificationRepository specRepository,
            FabricationTemplateRepository templateRepository,
            MaterialRepository materialRepository,
            MaterialCategoryRepository materialCategoryRepository,
            InventoryRepository inventoryRepository,
            AuditService auditService
    ) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.imageRepository = imageRepository;
        this.specRepository = specRepository;
        this.templateRepository = templateRepository;
        this.materialRepository = materialRepository;
        this.materialCategoryRepository = materialCategoryRepository;
        this.inventoryRepository = inventoryRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<ProductCategoryResponse> listCategories() {
        return categoryRepository.findByIsActiveTrueOrderByDisplayOrderAscNameAsc().stream()
                .map(this::toCategoryResponse)
                .toList();
    }

    @Transactional
    public ProductCategoryResponse createCategory(CreateCategoryRequest req, SecurityUserPrincipal actor) {
        String slug = slugify(req.slug() != null && !req.slug().isBlank() ? req.slug() : req.name());
        if (categoryRepository.existsBySlug(slug)) {
            throw new ConflictException("Category slug already exists: " + slug);
        }
        ProductCategoryEntity category = new ProductCategoryEntity();
        category.setParentId(req.parentId());
        category.setName(req.name().trim());
        category.setSlug(slug);
        category.setDescription(req.description());
        category.setImageUrl(req.imageUrl());
        category.setDisplayOrder(req.displayOrder());
        category.setActive(true);
        ProductCategoryEntity saved = categoryRepository.save(category);

        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "PRODUCT_CATEGORY_CREATED",
                "PRODUCT_CATEGORY",
                saved.getId(),
                null,
                Map.of("slug", saved.getSlug(), "name", saved.getName()),
                "Created product category " + saved.getName()
        );
        return toCategoryResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummaryResponse> listProducts(
            UUID categoryId,
            Boolean activeOnly,
            Boolean featuredOnly,
            String catalogGroup,
            String materialType,
            String search,
            int page,
            int size
    ) {
        String normalizedSearch = search != null && !search.isBlank() ? search.trim() : null;
        String normalizedGroup = catalogGroup != null && !catalogGroup.isBlank() ? catalogGroup.trim() : null;
        String normalizedMaterial = materialType != null && !materialType.isBlank() ? materialType.trim() : null;
        Page<ProductEntity> result = productRepository.searchProducts(
                categoryId,
                activeOnly,
                featuredOnly,
                normalizedGroup,
                normalizedMaterial,
                normalizedSearch,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.ASC, "sku"))
        );
        return PageResponse.from(result.map(this::toProductSummary));
    }

    @Transactional(readOnly = true)
    public List<PublicRawMaterialResponse> listPublicRawMaterials(String search, String materialFamily) {
        String s = search != null && !search.isBlank() ? search.trim().toLowerCase(Locale.ROOT) : null;
        String fam = materialFamily != null && !materialFamily.isBlank() ? materialFamily.trim().toLowerCase(Locale.ROOT) : null;
        return materialRepository.findAll(Sort.by(Sort.Direction.ASC, "materialCode")).stream()
                .filter(m -> m.getDeletedAt() == null && m.isActive())
                .filter(m -> fam == null || (m.getMaterialFamily() != null && m.getMaterialFamily().toLowerCase(Locale.ROOT).contains(fam))
                        || m.getName().toLowerCase(Locale.ROOT).contains(fam))
                .filter(m -> s == null || m.getName().toLowerCase(Locale.ROOT).contains(s)
                        || m.getMaterialCode().toLowerCase(Locale.ROOT).contains(s)
                        || (m.getGrade() != null && m.getGrade().toLowerCase(Locale.ROOT).contains(s)))
                .map(m -> {
                    String catName = materialCategoryRepository.findById(m.getCategoryId())
                            .map(MaterialCategoryEntity::getName)
                            .orElse("Raw Material");
                    BigDecimal available = inventoryRepository.findByMaterialId(m.getId())
                            .map(InventoryEntity::getAvailableStock)
                            .orElse(BigDecimal.ZERO);
                    BigDecimal sellingRate = m.getSellingRate() != null && m.getSellingRate().compareTo(BigDecimal.ZERO) > 0
                            ? m.getSellingRate()
                            : m.getLastPurchaseRate();
                    return new PublicRawMaterialResponse(
                            m.getId(),
                            catName,
                            m.getMaterialCode(),
                            m.getName(),
                            m.getMaterialFamily(),
                            m.getSpecification(),
                            m.getGrade(),
                            m.getThicknessMm(),
                            m.getUnitOfMeasure().name(),
                            m.getWeightPerUnitKg(),
                            sellingRate,
                            m.getSellingUnit(),
                            available,
                            available.compareTo(BigDecimal.ZERO) > 0,
                            resolveMaterialImage(m)
                    );
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductDetailResponse getProduct(UUID id) {
        ProductEntity product = productRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        return buildDetail(product);
    }

    @Transactional
    public ProductSummaryResponse createProduct(CreateProductRequest req, SecurityUserPrincipal actor) {
        categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Product category not found"));

        String sku = req.sku().trim().toUpperCase(Locale.ROOT);
        if (productRepository.existsBySkuIgnoreCase(sku)) {
            throw new ConflictException("Product SKU already exists: " + sku);
        }
        String slug = slugify(req.slug() != null && !req.slug().isBlank() ? req.slug() : req.name());
        if (productRepository.existsBySlugIgnoreCase(slug)) {
            throw new ConflictException("Product slug already exists: " + slug);
        }

        ProductEntity product = new ProductEntity();
        product.setCategoryId(req.categoryId());
        product.setSku(sku);
        product.setName(req.name().trim());
        product.setSlug(slug);
        product.setShortDescription(req.shortDescription());
        product.setDescription(req.description());
        product.setPricingMethod(req.pricingMethod());
        product.setCustomizable(req.customizable());
        product.setDefaultWidthFt(req.defaultWidthFt());
        product.setDefaultHeightFt(req.defaultHeightFt());
        product.setEstimatedWeightKg(req.estimatedWeightKg());
        product.setHsnSacCode(req.hsnSacCode());
        product.setGstRatePercent(req.gstRatePercent() != null ? req.gstRatePercent() : new BigDecimal("18.00"));
        product.setMaterialType(req.materialType());
        product.setSizeSpec(req.sizeSpec());
        product.setThicknessMm(req.thicknessMm());
        product.setPriceUnit(req.priceUnit() != null && !req.priceUnit().isBlank() ? req.priceUnit().trim() : "SQFT");
        product.setPurchasePrice(req.purchasePrice() != null ? req.purchasePrice() : BigDecimal.ZERO);
        product.setSellingPrice(req.sellingPrice() != null ? req.sellingPrice() : BigDecimal.ZERO);
        product.setPricePerKg(req.pricePerKg() != null ? req.pricePerKg() : BigDecimal.ZERO);
        product.setPricePerSqft(req.pricePerSqft() != null ? req.pricePerSqft() : BigDecimal.ZERO);
        product.setCatalogGroup(req.catalogGroup() != null && !req.catalogGroup().isBlank() ? req.catalogGroup().trim().toUpperCase(Locale.ROOT) : "FINISHED");
        product.setStockQuantity(req.stockQuantity() != null ? req.stockQuantity() : BigDecimal.ZERO);
        product.setFeatured(req.featured());
        product.setActive(true);

        ProductEntity saved = productRepository.save(product);
        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "PRODUCT_CREATED",
                "PRODUCT",
                saved.getId(),
                null,
                Map.of("sku", saved.getSku(), "name", saved.getName(), "sellingPrice", saved.getSellingPrice()),
                "Created product " + saved.getName()
        );
        return toProductSummary(saved);
    }

    @Transactional
    public ProductSummaryResponse updateProduct(UUID productId, UpdateProductRequest req, SecurityUserPrincipal actor) {
        ProductEntity product = productRepository.findByIdAndDeletedAtIsNull(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (req.name() != null && !req.name().isBlank()) product.setName(req.name().trim());
        if (req.shortDescription() != null) product.setShortDescription(req.shortDescription());
        if (req.pricingMethod() != null) product.setPricingMethod(req.pricingMethod());
        if (req.materialType() != null) product.setMaterialType(req.materialType().trim());
        if (req.sizeSpec() != null) product.setSizeSpec(req.sizeSpec().trim());
        if (req.thicknessMm() != null) product.setThicknessMm(req.thicknessMm());
        if (req.priceUnit() != null && !req.priceUnit().isBlank()) product.setPriceUnit(req.priceUnit().trim());
        if (req.purchasePrice() != null) product.setPurchasePrice(req.purchasePrice());
        if (req.sellingPrice() != null) product.setSellingPrice(req.sellingPrice());
        if (req.pricePerKg() != null) product.setPricePerKg(req.pricePerKg());
        if (req.pricePerSqft() != null) product.setPricePerSqft(req.pricePerSqft());
        if (req.stockQuantity() != null) product.setStockQuantity(req.stockQuantity());
        if (req.gstRatePercent() != null) product.setGstRatePercent(req.gstRatePercent());
        if (req.active() != null) product.setActive(req.active());

        ProductEntity saved = productRepository.save(product);
        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "PRODUCT_UPDATED",
                "PRODUCT",
                saved.getId(),
                null,
                Map.of("sku", saved.getSku(), "purchasePrice", saved.getPurchasePrice(), "sellingPrice", saved.getSellingPrice()),
                "Updated pricing/details for product " + saved.getName()
        );
        return toProductSummary(saved);
    }

    @Transactional
    public ProductImageResponse addImage(UUID productId, AddProductImageRequest req) {
        productRepository.findByIdAndDeletedAtIsNull(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (req.isPrimary()) {
            imageRepository.findByProductIdOrderByIsPrimaryDescDisplayOrderAsc(productId)
                    .forEach(img -> {
                        if (img.isPrimary()) {
                            img.setPrimary(false);
                            imageRepository.save(img);
                        }
                    });
        }
        ProductImageEntity img = new ProductImageEntity();
        img.setProductId(productId);
        img.setImageUrl(req.imageUrl().trim());
        img.setAltText(req.altText());
        img.setPrimary(req.isPrimary());
        img.setDisplayOrder(req.displayOrder());
        ProductImageEntity saved = imageRepository.save(img);
        return new ProductImageResponse(saved.getId(), saved.getImageUrl(), saved.getAltText(), saved.isPrimary(), saved.getDisplayOrder());
    }

    @Transactional
    public ProductSpecResponse addSpecification(UUID productId, AddProductSpecRequest req) {
        productRepository.findByIdAndDeletedAtIsNull(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        ProductSpecificationEntity spec = new ProductSpecificationEntity();
        spec.setProductId(productId);
        spec.setSpecKey(req.specKey().trim());
        spec.setSpecValue(req.specValue().trim());
        spec.setUnit(req.unit());
        spec.setDisplayOrder(req.displayOrder());
        ProductSpecificationEntity saved = specRepository.save(spec);
        return new ProductSpecResponse(saved.getId(), saved.getSpecKey(), saved.getSpecValue(), saved.getUnit(), saved.getDisplayOrder());
    }

    @Transactional(readOnly = true)
    public List<FabricationTemplateResponse> listTemplates(UUID productId) {
        List<FabricationTemplateEntity> list = productId != null
                ? templateRepository.findByProductIdAndIsActiveTrueOrderByTemplateNameAsc(productId)
                : templateRepository.findByIsActiveTrueOrderByTemplateNameAsc();
        return list.stream().map(this::toTemplateResponse).toList();
    }

    @Transactional
    public FabricationTemplateResponse createTemplate(CreateTemplateRequest req, SecurityUserPrincipal actor) {
        String code = req.templateCode().trim().toUpperCase(Locale.ROOT);
        if (templateRepository.existsByTemplateCodeIgnoreCase(code)) {
            throw new ConflictException("Fabrication template code already exists: " + code);
        }
        if (req.productId() != null) {
            productRepository.findByIdAndDeletedAtIsNull(req.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        }

        FabricationTemplateEntity tpl = new FabricationTemplateEntity();
        tpl.setProductId(req.productId());
        tpl.setTemplateCode(code);
        tpl.setTemplateName(req.templateName().trim());
        tpl.setDesignStyle(req.designStyle());
        tpl.setDefaultMaterialType(req.defaultMaterialType());
        tpl.setDefaultFinishType(req.defaultFinishType());
        tpl.setDefaultLabourHours(req.defaultLabourHours() != null ? req.defaultLabourHours() : BigDecimal.ZERO);
        tpl.setWastagePercent(req.wastagePercent() != null ? req.wastagePercent() : new BigDecimal("5.00"));
        tpl.setFormulaMetadata(req.formulaMetadata());
        tpl.setActive(true);

        FabricationTemplateEntity saved = templateRepository.save(tpl);
        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "FABRICATION_TEMPLATE_CREATED",
                "FABRICATION_TEMPLATE",
                saved.getId(),
                null,
                Map.of("templateCode", saved.getTemplateCode()),
                "Created fabrication template " + saved.getTemplateName()
        );
        return toTemplateResponse(saved);
    }

    private ProductDetailResponse buildDetail(ProductEntity p) {
        List<ProductImageResponse> images = imageRepository
                .findByProductIdOrderByIsPrimaryDescDisplayOrderAsc(p.getId()).stream()
                .map(i -> new ProductImageResponse(i.getId(), i.getImageUrl(), i.getAltText(), i.isPrimary(), i.getDisplayOrder()))
                .toList();
        List<ProductSpecResponse> specs = specRepository
                .findByProductIdOrderByDisplayOrderAscSpecKeyAsc(p.getId()).stream()
                .map(s -> new ProductSpecResponse(s.getId(), s.getSpecKey(), s.getSpecValue(), s.getUnit(), s.getDisplayOrder()))
                .toList();
        List<FabricationTemplateResponse> templates = templateRepository
                .findByProductIdAndIsActiveTrueOrderByTemplateNameAsc(p.getId()).stream()
                .map(this::toTemplateResponse)
                .toList();
        return new ProductDetailResponse(toProductSummary(p), p.getDescription(), images, specs, templates);
    }

    private ProductSummaryResponse toProductSummary(ProductEntity p) {
        String categoryName = categoryRepository.findById(p.getCategoryId())
                .map(ProductCategoryEntity::getName)
                .orElse("Uncategorized");
        String primaryImageUrl = imageRepository
                .findByProductIdOrderByIsPrimaryDescDisplayOrderAsc(p.getId()).stream()
                .findFirst()
                .map(ProductImageEntity::getImageUrl)
                .orElse(null);

        return new ProductSummaryResponse(
                p.getId(),
                p.getCategoryId(),
                categoryName,
                p.getSku(),
                p.getName(),
                p.getSlug(),
                p.getShortDescription(),
                p.getPricingMethod(),
                p.isCustomizable(),
                p.getDefaultWidthFt(),
                p.getDefaultHeightFt(),
                p.getEstimatedWeightKg(),
                p.getHsnSacCode(),
                p.getGstRatePercent(),
                p.isFeatured(),
                p.isActive(),
                primaryImageUrl,
                p.getCreatedAt(),
                p.getMaterialType(),
                p.getSizeSpec(),
                p.getThicknessMm(),
                p.getPriceUnit(),
                p.getPurchasePrice(),
                p.getSellingPrice(),
                p.getPricePerKg(),
                p.getPricePerSqft(),
                p.getCatalogGroup(),
                p.getStockQuantity()
        );
    }

    private static String resolveMaterialImage(MaterialEntity m) {
        String n = (m.getName() + " " + (m.getSpecification() != null ? m.getSpecification() : "")).toLowerCase(Locale.ROOT);
        if (n.contains("ss sheet") || n.contains("ss 304 sheet")) return "/images/catalog/ss-sheet.jpg";
        if (n.contains("plate")) return "/images/catalog/ms-plate.jpg";
        if (n.contains("square")) return "/images/catalog/ms-square-pipe.jpg";
        if (n.contains("round pipe") || n.contains("round tube")) return "/images/catalog/ss-round-pipe.jpg";
        if (n.contains("angle")) return "/images/catalog/ms-angle.jpg";
        if (n.contains("flat")) return "/images/catalog/ms-flat.jpg";
        if (n.contains("rod")) return "/images/catalog/ms-round-rod.jpg";
        if (n.contains("channel")) return "/images/catalog/ms-channel.jpg";
        return "/images/catalog/ms-plate.jpg";
    }

    private ProductCategoryResponse toCategoryResponse(ProductCategoryEntity c) {
        return new ProductCategoryResponse(
                c.getId(),
                c.getParentId(),
                c.getName(),
                c.getSlug(),
                c.getDescription(),
                c.getImageUrl(),
                c.getDisplayOrder(),
                c.isActive()
        );
    }

    private FabricationTemplateResponse toTemplateResponse(FabricationTemplateEntity t) {
        return new FabricationTemplateResponse(
                t.getId(),
                t.getProductId(),
                t.getTemplateCode(),
                t.getTemplateName(),
                t.getDesignStyle(),
                t.getDefaultMaterialType(),
                t.getDefaultFinishType(),
                t.getDefaultLabourHours(),
                t.getWastagePercent(),
                t.getFormulaMetadata(),
                t.isActive()
        );
    }

    private static String slugify(String raw) {
        return raw.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
    }

    private static String actorRole(SecurityUserPrincipal actor) {
        return actor.getRoleCodes().stream().findFirst().orElse("SYSTEM");
    }
}
