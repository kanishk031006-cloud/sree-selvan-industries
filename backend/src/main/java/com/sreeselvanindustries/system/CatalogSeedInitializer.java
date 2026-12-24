package com.sreeselvanindustries.system;

import com.sreeselvanindustries.deliveries.VehicleEntity;
import com.sreeselvanindustries.deliveries.VehicleRepository;
import com.sreeselvanindustries.inventory.InventoryEntity;
import com.sreeselvanindustries.inventory.InventoryRepository;
import com.sreeselvanindustries.inventory.MaterialCategoryEntity;
import com.sreeselvanindustries.inventory.MaterialCategoryRepository;
import com.sreeselvanindustries.inventory.MaterialEntity;
import com.sreeselvanindustries.inventory.MaterialRepository;
import com.sreeselvanindustries.inventory.StockTransactionEntity;
import com.sreeselvanindustries.inventory.StockTransactionRepository;
import com.sreeselvanindustries.inventory.StockTransactionType;
import com.sreeselvanindustries.inventory.UnitOfMeasure;
import com.sreeselvanindustries.pricing.FinishingRateEntity;
import com.sreeselvanindustries.pricing.FinishingRateRepository;
import com.sreeselvanindustries.pricing.LabourRateEntity;
import com.sreeselvanindustries.pricing.LabourRateRepository;
import com.sreeselvanindustries.pricing.PricingRuleEntity;
import com.sreeselvanindustries.pricing.PricingRuleRepository;
import com.sreeselvanindustries.pricing.TransportRateEntity;
import com.sreeselvanindustries.pricing.TransportRateRepository;
import com.sreeselvanindustries.products.FabricationTemplateEntity;
import com.sreeselvanindustries.products.FabricationTemplateRepository;
import com.sreeselvanindustries.products.PricingMethod;
import com.sreeselvanindustries.products.ProductCategoryEntity;
import com.sreeselvanindustries.products.ProductCategoryRepository;
import com.sreeselvanindustries.products.ProductEntity;
import com.sreeselvanindustries.products.ProductImageEntity;
import com.sreeselvanindustries.products.ProductImageRepository;
import com.sreeselvanindustries.products.ProductRepository;
import com.sreeselvanindustries.products.ProductSpecificationEntity;
import com.sreeselvanindustries.products.ProductSpecificationRepository;
import com.sreeselvanindustries.suppliers.SupplierEntity;
import com.sreeselvanindustries.suppliers.SupplierRepository;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Idempotently seeds the MS & SS catalog (26 raw materials, 35 finished products including
 * 15 signature gate designs, 10 custom fabrication products), dual-unit pricing rates, and steel suppliers.
 */
@Component
@Profile("!test")
@Order(20)
public class CatalogSeedInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogSeedInitializer.class);

    private final ProductCategoryRepository productCategoryRepository;
    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final ProductSpecificationRepository productSpecRepository;
    private final FabricationTemplateRepository templateRepository;
    private final MaterialCategoryRepository materialCategoryRepository;
    private final MaterialRepository materialRepository;
    private final InventoryRepository inventoryRepository;
    private final StockTransactionRepository stockTransactionRepository;
    private final PricingRuleRepository pricingRuleRepository;
    private final LabourRateRepository labourRateRepository;
    private final FinishingRateRepository finishingRateRepository;
    private final TransportRateRepository transportRateRepository;
    private final SupplierRepository supplierRepository;
    private final VehicleRepository vehicleRepository;

    public CatalogSeedInitializer(
            ProductCategoryRepository productCategoryRepository,
            ProductRepository productRepository,
            ProductImageRepository productImageRepository,
            ProductSpecificationRepository productSpecRepository,
            FabricationTemplateRepository templateRepository,
            MaterialCategoryRepository materialCategoryRepository,
            MaterialRepository materialRepository,
            InventoryRepository inventoryRepository,
            StockTransactionRepository stockTransactionRepository,
            PricingRuleRepository pricingRuleRepository,
            LabourRateRepository labourRateRepository,
            FinishingRateRepository finishingRateRepository,
            TransportRateRepository transportRateRepository,
            SupplierRepository supplierRepository,
            VehicleRepository vehicleRepository
    ) {
        this.productCategoryRepository = productCategoryRepository;
        this.productRepository = productRepository;
        this.productImageRepository = productImageRepository;
        this.productSpecRepository = productSpecRepository;
        this.templateRepository = templateRepository;
        this.materialCategoryRepository = materialCategoryRepository;
        this.materialRepository = materialRepository;
        this.inventoryRepository = inventoryRepository;
        this.stockTransactionRepository = stockTransactionRepository;
        this.pricingRuleRepository = pricingRuleRepository;
        this.labourRateRepository = labourRateRepository;
        this.finishingRateRepository = finishingRateRepository;
        this.transportRateRepository = transportRateRepository;
        this.supplierRepository = supplierRepository;
        this.vehicleRepository = vehicleRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Map<String, UUID> matCatIds = seedMaterialCategories();
        seedRawMaterials(matCatIds);
        Map<String, UUID> prodCatIds = seedProductCategories();
        seedProducts(prodCatIds);
        seedPricingConfiguration(prodCatIds);
        seedSuppliers();
        seedVehicles();
        log.info("Catalog seed verified: {} products, {} raw materials",
                productRepository.count(), materialRepository.count());
    }

    private Map<String, UUID> seedMaterialCategories() {
        List<String[]> defs = List.of(
                new String[]{"MS-PLATES", "MS Plates & Sheets", "Mild steel structural plates (2-25 mm)"},
                new String[]{"SS-SHEETS", "SS Sheets & Plates", "Stainless steel Grade 304/316 sheets (0.5-6 mm)"},
                new String[]{"MS-PIPES", "MS Hollow & Square Pipes", "Mild steel square and rectangular tubes"},
                new String[]{"SS-PIPES", "SS Round & Square Pipes", "Stainless steel 304 round and square tubes"},
                new String[]{"MS-SECTIONS", "MS Angles, Flats, Rods & Channels", "Structural L-angles, flats, round rods, C-channels"},
                new String[]{"WELD-CONS", "Welding Consumables", "Arc electrodes, MIG wires, and SS TIG filler rods"},
                new String[]{"PAINT-FIN", "Paints, Primers & Coatings", "Red oxide primers, enamel topcoats, and powder coatings"},
                new String[]{"FAST-HW", "Fasteners, Hinges & Hardware", "Heavy gate hinges, anchor bolts, and cutting discs"},
                new String[]{"ROOF-SHEET", "Roofing Sheets & Purlins", "Colour-coated GI roofing sheets and polycarbonate panels"}
        );
        Map<String, UUID> ids = new LinkedHashMap<>();
        for (String[] def : defs) {
            MaterialCategoryEntity cat = materialCategoryRepository.findByCodeIgnoreCase(def[0]).orElseGet(() -> {
                MaterialCategoryEntity entity = new MaterialCategoryEntity();
                entity.setCode(def[0]);
                entity.setName(def[1]);
                entity.setDescription(def[2]);
                entity.setActive(true);
                return materialCategoryRepository.save(entity);
            });
            ids.put(def[0], cat.getId());
        }
        return ids;
    }

    private void seedRawMaterials(Map<String, UUID> catIds) {
        record MatSeed(
                String code, String catCode, String name, String family, String spec, String grade,
                String thicknessMm, UnitOfMeasure uom, String weightPerUnit, String minStock, String reorderQty,
                String purchaseRate, String sellingRate, String sellingUnit, String initialStock, String rack
        ) {}

        List<MatSeed> materials = List.of(
                new MatSeed("MS001", "MS-PIPES", "MS Square Pipe 2x2 inch", "Mild Steel", "2 x 2 inch Hollow Section", "IS 4923 YSt 240", "2.0", UnitOfMeasure.KG, "1.0", "100", "400", "69.00", "84.00", "Kg / Feet", "250", "Rack A-1"),
                new MatSeed("MS002", "MS-PLATES", "MS Plate 6 mm", "Mild Steel", "4 x 8 ft Structural Plate (2-25 mm)", "IS 2062 E250", "6.0", UnitOfMeasure.KG, "1.0", "150", "600", "64.00", "76.00", "Kg / Sheet", "850", "Bay P-1"),
                new MatSeed("MS003", "MS-PLATES", "MS Heavy Plate 12 mm", "Mild Steel", "4 x 8 ft Heavy Industrial Plate", "IS 2062 E250", "12.0", UnitOfMeasure.KG, "1.0", "150", "500", "66.00", "79.00", "Kg / Sheet", "620", "Bay P-2"),
                new MatSeed("MS004", "MS-PLATES", "MS Sheet Plate 2 mm", "Mild Steel", "4 x 8 ft Hot-Rolled Sheet", "IS 1079 HR", "2.0", UnitOfMeasure.PIECE, "46.5", "25", "60", "2150.00", "2580.00", "Sheet", "120", "Bay P-3"),
                new MatSeed("MS005", "MS-PIPES", "MS Square Pipe 1x1 inch", "Mild Steel", "1 x 1 inch Frame Tube", "IS 4923", "1.6", UnitOfMeasure.KG, "1.0", "80", "300", "70.00", "85.00", "Kg / Feet", "340", "Rack A-2"),
                new MatSeed("MS006", "MS-PIPES", "MS Rectangular Pipe 2x1 inch", "Mild Steel", "2 x 1 inch Gate Section", "IS 4923", "2.0", UnitOfMeasure.KG, "1.0", "80", "300", "69.00", "84.00", "Kg / Feet", "310", "Rack A-3"),
                new MatSeed("MS007", "MS-SECTIONS", "MS Angle 50x50x5 mm", "Mild Steel", "50 x 50 x 5 mm L-Section", "SAIL E250", "5.0", UnitOfMeasure.KG, "1.0", "120", "400", "62.00", "75.00", "Kg / Feet", "520", "Rack B-1"),
                new MatSeed("MS008", "MS-SECTIONS", "MS Angle 75x75x8 mm", "Mild Steel", "75 x 75 x 8 mm Equal L-Angle", "SAIL E250", "8.0", UnitOfMeasure.KG, "1.0", "120", "400", "63.00", "76.00", "Kg / Feet", "480", "Rack B-2"),
                new MatSeed("MS009", "MS-SECTIONS", "MS Flat Bar 40x5 mm", "Mild Steel", "40 x 5 mm Grill & Gate Flat", "IS 2062", "5.0", UnitOfMeasure.KG, "1.0", "90", "300", "64.00", "77.00", "Kg / Feet", "390", "Rack B-3"),
                new MatSeed("MS010", "MS-SECTIONS", "MS Round Rod 12 mm", "Mild Steel", "12 mm High-Tensile Round Bar", "IS 2062", "12.0", UnitOfMeasure.KG, "1.0", "100", "350", "63.00", "76.00", "Kg / Feet", "410", "Rack B-4"),
                new MatSeed("MS011", "MS-SECTIONS", "MS C-Channel 100x50 mm", "Mild Steel", "4 x 2 inch C-Channel Section", "ISMC 100", "6.0", UnitOfMeasure.KG, "1.0", "100", "300", "65.00", "78.00", "Kg / Feet", "360", "Rack C-1"),
                new MatSeed("SS001", "SS-SHEETS", "SS Sheet 1.5 mm (Grade 304)", "Stainless Steel", "4 x 8 ft Hairline / Matte Sheet (0.5-6 mm)", "SS 304", "1.5", UnitOfMeasure.KG, "1.0", "75", "200", "235.00", "285.00", "Kg / Sheet", "310", "Bay S-1"),
                new MatSeed("SS002", "SS-SHEETS", "SS Heavy Sheet 3 mm (Grade 304)", "Stainless Steel", "4 x 8 ft 2B Finish Plate", "SS 304", "3.0", UnitOfMeasure.KG, "1.0", "60", "180", "245.00", "296.00", "Kg / Sheet", "220", "Bay S-2"),
                new MatSeed("SS003", "SS-PIPES", "SS Round Pipe 1.5 inch", "Stainless Steel", "1.5 inch OD Grade 304 Tube", "SS 304", "1.5", UnitOfMeasure.KG, "1.0", "60", "180", "240.00", "295.00", "Kg / Feet", "210", "Rack S-1"),
                new MatSeed("SS004", "SS-PIPES", "SS Round Pipe 2 inch", "Stainless Steel", "2 inch OD Handrail Grade 304 Tube", "SS 304", "2.0", UnitOfMeasure.KG, "1.0", "50", "150", "246.00", "302.00", "Kg / Feet", "175", "Rack S-2"),
                new MatSeed("WC001", "WELD-CONS", "E6013 Welding Electrode 3.15 mm", "Consumables", "Mild steel general-purpose arc welding rods (5 kg box)", "AWS E6013", "3.15", UnitOfMeasure.BOX, "5.0", "15", "40", "460.00", "560.00", "Box", "45", "Store W-1"),
                new MatSeed("WC002", "WELD-CONS", "MIG Welding Wire ER70S-6 0.8 mm", "Consumables", "Copper-coated solid MIG wire spool (15 kg)", "ER70S-6", "0.8", UnitOfMeasure.KG, "1.0", "30", "90", "145.00", "180.00", "Kg", "120", "Store W-2"),
                new MatSeed("WC003", "WELD-CONS", "SS TIG Filler Rod 308L 1.6 mm", "Consumables", "Stainless steel 304/308L TIG welding rod (5 kg pack)", "ER308L", "1.6", UnitOfMeasure.KG, "1.0", "10", "30", "410.00", "495.00", "Kg", "35", "Store W-3"),
                new MatSeed("PF001", "PAINT-FIN", "Red Oxide Metal Primer", "Coatings", "Anti-corrosion zinc chromate red oxide primer", "IS 2074", "0.0", UnitOfMeasure.LITRE, "1.2", "20", "60", "210.00", "265.00", "Litre", "60", "Store P-1"),
                new MatSeed("PF002", "PAINT-FIN", "Epoxy Enamel Topcoat", "Coatings", "Weather-resistant industrial enamel finish paint", "Industrial Grade", "0.0", UnitOfMeasure.LITRE, "1.1", "15", "45", "340.00", "425.00", "Litre", "40", "Store P-2"),
                new MatSeed("PF003", "PAINT-FIN", "Powder Coating Powder - Matte Black", "Coatings", "Exterior-grade polyester thermoset powder coat", "Polyester Matte", "0.0", UnitOfMeasure.KG, "1.0", "25", "75", "285.00", "360.00", "Kg", "75", "Store P-3"),
                new MatSeed("FH001", "FAST-HW", "MS Heavy Gate Hinges 4 inch", "Hardware", "Heavy-duty weld-on barrel hinges for compound gates", "MS Machined", "4.0", UnitOfMeasure.PIECE, "0.65", "40", "120", "75.00", "110.00", "Piece", "140", "Bin H-1"),
                new MatSeed("FH002", "FAST-HW", "Anchor Fasteners M10x100 mm", "Hardware", "Expansion wedge anchor bolts for structural base plates", "SS/Zinc", "10.0", UnitOfMeasure.PIECE, "0.12", "100", "300", "22.00", "35.00", "Piece", "400", "Bin H-2"),
                new MatSeed("FH003", "FAST-HW", "Cutting Wheel 4 inch", "Hardware", "Reinforced abrasive metal cut-off disc (107 x 1 mm)", "WA60", "1.0", UnitOfMeasure.PIECE, "0.03", "100", "300", "18.00", "28.00", "Piece", "350", "Bin H-3"),
                new MatSeed("RS001", "ROOF-SHEET", "Colour-Coated GI Roofing Sheet 0.5 mm", "Roofing", "Trapezoidal profile pre-painted galvanized steel sheet", "PPGI 0.5 mm", "0.5", UnitOfMeasure.SQFT, "0.48", "300", "1000", "48.00", "64.00", "Sq.ft.", "1200", "Yard R-1"),
                new MatSeed("RS002", "ROOF-SHEET", "Polycarbonate Translucent Sheet 2 mm", "Roofing", "UV-protected skylight roofing sheet for industrial sheds", "PC Solid 2 mm", "2.0", UnitOfMeasure.SQFT, "0.24", "100", "300", "85.00", "115.00", "Sq.ft.", "360", "Yard R-2")
        );

        for (MatSeed seed : materials) {
            if (materialRepository.existsByMaterialCodeIgnoreCase(seed.code())) {
                continue;
            }
            MaterialEntity m = new MaterialEntity();
            m.setCategoryId(catIds.get(seed.catCode()));
            m.setMaterialCode(seed.code());
            m.setName(seed.name());
            m.setMaterialFamily(seed.family());
            m.setSpecification(seed.spec());
            m.setGrade(seed.grade());
            m.setThicknessMm(new BigDecimal(seed.thicknessMm()));
            m.setUnitOfMeasure(seed.uom());
            m.setWeightPerUnitKg(new BigDecimal(seed.weightPerUnit()));
            m.setMinimumStock(new BigDecimal(seed.minStock()));
            m.setReorderQuantity(new BigDecimal(seed.reorderQty()));
            m.setLastPurchaseRate(new BigDecimal(seed.purchaseRate()));
            m.setSellingRate(new BigDecimal(seed.sellingRate()));
            m.setSellingUnit(seed.sellingUnit());
            m.setSampleData(true);
            m.setActive(true);
            MaterialEntity saved = materialRepository.save(m);

            InventoryEntity inv = new InventoryEntity();
            inv.setMaterialId(saved.getId());
            inv.setAvailableStock(new BigDecimal(seed.initialStock()));
            inv.setWarehouseLoc(seed.rack());
            InventoryEntity savedInv = inventoryRepository.save(inv);

            StockTransactionEntity tx = new StockTransactionEntity();
            tx.setMaterialId(saved.getId());
            tx.setTransactionType(StockTransactionType.ADJUSTMENT_IN);
            tx.setQuantity(new BigDecimal(seed.initialStock()));
            tx.setUnitCost(new BigDecimal(seed.purchaseRate()));
            tx.setAvailableAfter(savedInv.getAvailableStock());
            tx.setReservedAfter(BigDecimal.ZERO);
            tx.setConsumedAfter(BigDecimal.ZERO);
            tx.setReferenceType("SEED_CATALOG");
            tx.setReferenceId(saved.getId());
            tx.setRemarks("Initial MS & SS raw material catalog seed");
            stockTransactionRepository.save(tx);
        }
    }

    private Map<String, UUID> seedProductCategories() {
        record CatDef(String slug, String name, String desc, String image, int order) {}
        List<CatDef> defs = List.of(
                new CatDef("ms-gates", "MS Gates", "Custom mild steel swing, sliding, and compound gates (Sq.ft. + Kg)", "/images/catalog/ms-gate.jpg", 1),
                new CatDef("ss-gates", "SS Gates", "Stainless steel 304 mirror & compound entrance gates (Sq.ft. + Kg)", "/images/catalog/ss-gate.jpg", 2),
                new CatDef("ms-ss-windows", "MS & SS Windows", "Mild steel and stainless steel residential & commercial windows", "/images/catalog/ms-window.jpg", 3),
                new CatDef("railings-balustrades", "MS & SS Railings", "Staircase, balcony, and terrace railings in MS & SS 304", "/images/catalog/ss-railing.jpg", 4),
                new CatDef("steel-staircases", "Steel Staircases", "Heavy structural and spiral fabricated steel staircases (Step Rate)", "/images/catalog/steel-staircase.jpg", 5),
                new CatDef("steel-sheds-trusses", "Steel Sheds & Trusses", "Industrial roofing sheds, parking canopies, and truss work (Sq.ft. Rate + Kg)", "/images/catalog/steel-shed.jpg", 6),
                new CatDef("steel-racks-tables", "Steel Racks & Tables", "Heavy-duty storage racks, welding tables, and SS worktables", "/images/catalog/steel-rack.jpg", 7),
                new CatDef("safety-grills-doors", "Safety Grills & Steel Doors", "Window safety grills, balcony grills (Kg), and steel security doors", "/images/catalog/safety-grills.jpg", 8),
                new CatDef("custom-gates-shutters", "Sliding Gates & Rolling Shutters", "Custom sliding gates, compound gates (Sq.ft. + Kg), and rolling shutters", "/images/catalog/custom-fabrication.jpg", 9)
        );
        Map<String, UUID> ids = new LinkedHashMap<>();
        for (CatDef def : defs) {
            ProductCategoryEntity cat = productCategoryRepository.findBySlug(def.slug()).map(existing -> {
                if (existing.isSampleData() && !def.desc().equals(existing.getDescription())) {
                    existing.setDescription(def.desc());
                    return productCategoryRepository.save(existing);
                }
                return existing;
            }).orElseGet(() -> {
                ProductCategoryEntity c = new ProductCategoryEntity();
                c.setName(def.name());
                c.setSlug(def.slug());
                c.setDescription(def.desc());
                c.setImageUrl(def.image());
                c.setDisplayOrder(def.order());
                c.setSampleData(true);
                c.setActive(true);
                return productCategoryRepository.save(c);
            });
            ids.put(def.slug(), cat.getId());
        }
        return ids;
    }

    private void seedProducts(Map<String, UUID> catIds) {
        record ProdSeed(
                String sku, String catSlug, String group, String name, String desc, PricingMethod method,
                String matType, String sizeSpec, String thicknessMm, String widthFt, String heightFt, String estWeightKg,
                String priceUnit, String purchasePrice, String sellingPrice, String pricePerKg, String pricePerSqft,
                String stockQty, String image, boolean featured
        ) {}

        List<ProdSeed> products = List.of(
                // 20 Finished Fabrication Products (FP001 - FP020)
                new ProdSeed("FP001", "ms-gates", "FINISHED", "MS Swing Entrance Gate", "Heavy square-pipe welded mild steel entrance gate with primer finish.", PricingMethod.HYBRID, "Mild Steel", "10 x 6 ft", "2.0", "10", "6", "185", "Sq.ft. + Kg", "340.00", "435.00", "118.00", "435.00", "4", "/images/catalog/ms-gate.jpg", true),
                new ProdSeed("FP002", "ms-gates", "FINISHED", "MS Folding Autogate System", "Motorized bi-fold mild steel entrance gate with heavy-duty hinges.", PricingMethod.HYBRID, "Mild Steel", "14 x 6 ft", "2.5", "14", "6", "285", "Sq.ft. + Kg", "420.00", "540.00", "132.00", "540.00", "2", "/images/catalog/steel-gates.jpg", true),
                new ProdSeed("FP003", "ss-gates", "FINISHED", "SS 304 Mirror Main Gate", "Corrosion-resistant Grade 304 stainless steel entrance gate with mirror polish.", PricingMethod.HYBRID, "Stainless Steel (SS 304)", "10 x 6 ft", "1.5", "10", "6", "165", "Sq.ft. + Kg", "640.00", "820.00", "345.00", "820.00", "3", "/images/catalog/ss-gate.jpg", true),
                new ProdSeed("FP004", "ss-gates", "FINISHED", "SS CNC Laser-Cut Designer Gate", "Brushed SS 304 frame with precision CNC sheet inlay panel.", PricingMethod.HYBRID, "Stainless Steel (SS 304)", "12 x 6.5 ft", "2.0", "12", "6.5", "240", "Sq.ft. + Kg", "710.00", "890.00", "365.00", "890.00", "2", "/images/catalog/ss-gate.jpg", true),
                new ProdSeed("FP005", "ms-ss-windows", "FINISHED", "MS Casement Security Window", "Mild steel openable window frame integrated with 12 mm safety bars.", PricingMethod.AREA_BASED, "Mild Steel", "4 x 4 ft", "1.6", "4", "4", "42", "Sq.ft.", "270.00", "355.00", "112.00", "355.00", "12", "/images/catalog/ms-window.jpg", false),
                new ProdSeed("FP006", "ms-ss-windows", "FINISHED", "Powder-Coated MS Grid Window", "Contemporary black powder-coated steel frame residential window.", PricingMethod.AREA_BASED, "Mild Steel", "6 x 4 ft", "2.0", "6", "4", "68", "Sq.ft.", "305.00", "395.00", "120.00", "395.00", "8", "/images/catalog/steel-windows.jpg", true),
                new ProdSeed("FP007", "ms-ss-windows", "FINISHED", "SS 304 Tubular Safety Window", "Rust-proof stainless steel rectangular pipe & rod safety window.", PricingMethod.AREA_BASED, "Stainless Steel (SS 304)", "4 x 4 ft", "1.5", "4", "4", "38", "Sq.ft.", "540.00", "690.00", "330.00", "690.00", "6", "/images/catalog/ss-window.jpg", false),
                new ProdSeed("FP008", "ms-ss-windows", "FINISHED", "SS Architectural Louver Window", "Sleek SS 304 ventilator & louver window unit for modern facades.", PricingMethod.AREA_BASED, "Stainless Steel (SS 304)", "3 x 2 ft", "1.2", "3", "2", "18", "Sq.ft.", "520.00", "660.00", "325.00", "660.00", "10", "/images/catalog/ss-window.jpg", false),
                new ProdSeed("FP009", "railings-balustrades", "FINISHED", "Powder-Coated MS Balcony Railing", "Matte weather-resistant MS balcony railing in 2x1 inch top rail.", PricingMethod.AREA_BASED, "Mild Steel", "10 x 3 ft", "2.0", "10", "3", "78", "Running Feet", "380.00", "490.00", "116.00", "410.00", "120", "/images/catalog/ms-railing.jpg", false),
                new ProdSeed("FP010", "railings-balustrades", "FINISHED", "MS Architectural Vertical Balustrade", "Minimalist vertical flat-bar mild steel staircase balustrade.", PricingMethod.AREA_BASED, "Mild Steel", "12 x 3 ft", "2.5", "12", "3", "96", "Running Feet", "410.00", "525.00", "120.00", "430.00", "90", "/images/catalog/railings-balustrades.jpg", false),
                new ProdSeed("FP011", "railings-balustrades", "FINISHED", "SS 304 Brushed Staircase Railing", "2-inch SS round handrail with horizontal multi-pipe safety rails.", PricingMethod.HYBRID, "Stainless Steel (SS 304)", "12 x 3 ft", "1.5", "12", "3", "65", "Running Feet", "780.00", "980.00", "350.00", "760.00", "85", "/images/catalog/ss-railing.jpg", true),
                new ProdSeed("FP012", "railings-balustrades", "FINISHED", "SS 304 Glass-Clamp Terrace Railing", "Heavy SS 304 spigots and 50 mm handrail with clamp assembly.", PricingMethod.HYBRID, "Stainless Steel (SS 304)", "15 x 3.2 ft", "2.0", "15", "3.2", "92", "Running Feet", "940.00", "1180.00", "370.00", "860.00", "55", "/images/catalog/railings-balustrades.jpg", false),
                new ProdSeed("FP013", "steel-staircases", "FINISHED", "MS C-Channel Stringer Staircase", "Heavy ISMC channel structural staircase with checkered plate treads billed by step rate.", PricingMethod.HYBRID, "Mild Steel", "14 x 3.5 ft", "6.0", "14", "3.5", "410", "Step Rate", "2650.00", "3450.00", "125.00", "620.00", "2", "/images/catalog/steel-staircase.jpg", true),
                new ProdSeed("FP014", "steel-staircases", "FINISHED", "Spiral Compact MS Access Staircase", "Space-saving welded spiral staircase for mezzanine & rooftop access billed by step rate.", PricingMethod.HYBRID, "Mild Steel", "5 x 10 ft", "4.0", "5", "10", "315", "Step Rate", "2250.00", "2950.00", "130.00", "560.00", "2", "/images/catalog/steel-staircase.jpg", false),
                new ProdSeed("FP015", "steel-sheds-trusses", "FINISHED", "Prefabricated Industrial Steel Shed", "Full MS column, purlin, and truss workshop shed fabrication (Sq.ft. Rate + Kg).", PricingMethod.HYBRID, "Mild Steel", "40 x 25 ft", "5.0", "40", "25", "4200", "Sq.ft. Rate + Kg", "195.00", "260.00", "108.00", "260.00", "4", "/images/catalog/steel-shed.jpg", true),
                new ProdSeed("FP016", "steel-sheds-trusses", "FINISHED", "Commercial Steel Frame Truss Shed", "Tubular steel span truss structure with heat-reflective GI sheeting (Sq.ft. Rate + Kg).", PricingMethod.HYBRID, "Mild Steel", "30 x 20 ft", "4.0", "30", "20", "2450", "Sq.ft. Rate + Kg", "185.00", "245.00", "105.00", "245.00", "3", "/images/catalog/steel-frames-trusses.jpg", false),
                new ProdSeed("FP017", "steel-racks-tables", "FINISHED", "Heavy Warehouse Pallet Steel Rack", "3-tier bolted MS channel industrial pallet rack (2-ton/bay).", PricingMethod.MATERIAL_BASED, "Mild Steel", "8 x 7 ft", "2.5", "8", "7", "165", "Piece", "14500.00", "18900.00", "115.00", "390.00", "14", "/images/catalog/steel-rack.jpg", false),
                new ProdSeed("FP018", "steel-racks-tables", "FINISHED", "Slotted Angle Heavy Storage Rack", "5-shelf 18-gauge steel storage rack for workshops & godowns.", PricingMethod.MATERIAL_BASED, "Mild Steel", "6 x 3 ft", "2.0", "6", "3", "62", "Piece", "5400.00", "7200.00", "112.00", "340.00", "22", "/images/catalog/steel-rack.jpg", false),
                new ProdSeed("FP019", "steel-racks-tables", "FINISHED", "Heavy-Duty Steel Welding Worktable", "6 mm MS top plate industrial welding bench with lockable casters.", PricingMethod.MATERIAL_BASED, "Mild Steel", "6 x 3 ft", "6.0", "6", "3", "148", "Piece", "13500.00", "17800.00", "122.00", "510.00", "6", "/images/catalog/steel-table.jpg", false),
                new ProdSeed("FP020", "steel-racks-tables", "FINISHED", "SS 304 Commercial Prep Table", "Hygienic Grade 304 stainless steel undershelf kitchen & pharma table.", PricingMethod.MATERIAL_BASED, "Stainless Steel (SS 304)", "5 x 2.5 ft", "1.5", "5", "2.5", "58", "Piece", "14800.00", "19500.00", "340.00", "680.00", "5", "/images/catalog/steel-table.jpg", false),

                // 15 Signature Gate Designs (FP021 - FP035)
                new ProdSeed("FP021", "ms-gates", "FINISHED", "MS Wood-Finish Diagonal Groove Sliding Gate", "Wide diagonal wood-grain finish steel sliding compound gate with horizontal recessed groove accents.", PricingMethod.HYBRID, "Mild Steel", "16 x 6 ft", "2.5", "16", "6", "310", "Sq.ft. + Kg", "430.00", "550.00", "130.00", "550.00", "2", "/images/catalog/gate-wood-diagonal-sliding.jpg", true),
                new ProdSeed("FP022", "ms-gates", "FINISHED", "MS Dark Brown Vertical Slat Gate with Studs", "Dark brown double-leaf vertical slatted MS gate accented with silver stud rivets and matching side wicket gate.", PricingMethod.HYBRID, "Mild Steel", "12 x 6 ft", "2.0", "12", "6", "220", "Sq.ft. + Kg", "350.00", "450.00", "120.00", "450.00", "3", "/images/catalog/gate-brown-vertical-studs.jpg", false),
                new ProdSeed("FP023", "ms-gates", "FINISHED", "MS Grey & Wood-Slat Floral Laser-Cut Gate", "Slate-grey framed double-leaf gate with dual-tone horizontal wood slats and central CNC floral cut-out panels.", PricingMethod.HYBRID, "Mild Steel", "12 x 5.5 ft", "2.0", "12", "5.5", "210", "Sq.ft. + Kg", "410.00", "525.00", "128.00", "525.00", "2", "/images/catalog/gate-grey-wood-floral-cnc.jpg", true),
                new ProdSeed("FP024", "ms-gates", "FINISHED", "MS Light Grey Botanical CNC & Wood Panel Gate", "Light-grey double-leaf gate with top rail bars, light wood-grain accent panels, horizontal slats, and botanical CNC inlays.", PricingMethod.HYBRID, "Mild Steel", "14 x 5.5 ft", "2.0", "14", "5.5", "245", "Sq.ft. + Kg", "420.00", "540.00", "130.00", "540.00", "2", "/images/catalog/gate-light-grey-botanical-cnc.jpg", false),
                new ProdSeed("FP025", "custom-gates-shutters", "FINISHED", "Modern Black & Grey Geometric CNC Folding Gate", "Wide black-framed folding entrance gate with matte grey horizontal louvers and geometric CNC divider panels.", PricingMethod.HYBRID, "Mild Steel", "16 x 6.5 ft", "2.5", "16", "6.5", "340", "Sq.ft. + Kg", "460.00", "590.00", "135.00", "590.00", "2", "/images/catalog/gate-black-grey-geometric-cnc.jpg", true),
                new ProdSeed("FP026", "ms-gates", "FINISHED", "MS Dual-Tone Orange & Grey Floral CNC Gate", "Warm wood-orange horizontal slat double-leaf gate with solid kick plate, gold medallions, and slate-grey floral CNC panels.", PricingMethod.HYBRID, "Mild Steel", "10 x 5.5 ft", "2.0", "10", "5.5", "180", "Sq.ft. + Kg", "395.00", "510.00", "126.00", "510.00", "3", "/images/catalog/gate-orange-grey-floral-cnc.jpg", false),
                new ProdSeed("FP027", "ms-gates", "FINISHED", "MS Espresso Vertical Slat Gate with Brass Studs", "Wide espresso-brown vertical slat double-leaf MS gate finished with dual rows of brass spherical stud rivets.", PricingMethod.HYBRID, "Mild Steel", "14 x 6 ft", "2.0", "14", "6", "255", "Sq.ft. + Kg", "365.00", "470.00", "122.00", "470.00", "3", "/images/catalog/gate-espresso-brass-studs.jpg", false),
                new ProdSeed("FP028", "custom-gates-shutters", "FINISHED", "MS Maroon & Ivory Lotus CNC 4-Panel Folding Gate", "Four-panel dark maroon folding gate featuring tall ivory lotus-motif CNC laser-cut vertical accent panels.", PricingMethod.HYBRID, "Mild Steel", "16 x 6 ft", "2.0", "16", "6", "295", "Sq.ft. + Kg", "430.00", "555.00", "130.00", "555.00", "2", "/images/catalog/gate-maroon-ivory-lotus-cnc.jpg", false),
                new ProdSeed("FP029", "custom-gates-shutters", "FINISHED", "Modern Solid Wood-Finish Steel Sliding Gate", "Flush walnut wood-finish steel sliding compound gate with matte charcoal recessed handles and matching side wicket door.", PricingMethod.HYBRID, "Mild Steel", "16 x 6.5 ft", "2.5", "16", "6.5", "355", "Sq.ft. + Kg", "475.00", "610.00", "138.00", "610.00", "2", "/images/catalog/gate-solid-walnut-sliding.jpg", true),
                new ProdSeed("FP030", "ss-gates", "FINISHED", "SS & Wood-Plank Horizontal Compound Gate", "Grade 304 stainless steel framed double-leaf gate with wide polished wood-tone horizontal planks and riveted SS trims.", PricingMethod.HYBRID, "Stainless Steel (SS 304)", "10 x 6 ft", "1.5", "10", "6", "175", "Sq.ft. + Kg", "670.00", "855.00", "355.00", "855.00", "2", "/images/catalog/gate-ss-wood-plank.jpg", false),
                new ProdSeed("FP031", "custom-gates-shutters", "FINISHED", "MS Grey & Yellow Floral CNC Folding Gate", "Wide slate-grey slatted folding gate with matching side wicket gate and vibrant yellow CNC floral vine accent strips.", PricingMethod.HYBRID, "Mild Steel", "16 x 6 ft", "2.0", "16", "6", "290", "Sq.ft. + Kg", "425.00", "545.00", "129.00", "545.00", "2", "/images/catalog/gate-grey-yellow-floral-cnc.jpg", false),
                new ProdSeed("FP032", "ms-gates", "FINISHED", "MS Designer Wave-Louver & Wood Inlay Gate", "Designer black steel sliding gate pairing curved horizontal louvers, sculpted wood-grain inlays, and riveted wood-finish slats.", PricingMethod.HYBRID, "Mild Steel", "12 x 6 ft", "2.5", "12", "6", "240", "Sq.ft. + Kg", "445.00", "570.00", "134.00", "570.00", "2", "/images/catalog/gate-wave-louver-wood-inlay.jpg", true),
                new ProdSeed("FP033", "custom-gates-shutters", "FINISHED", "MS Teak & Amber Floral CNC 4-Panel Gate", "Four-panel teak wood-finish and dark brown framed folding gate highlighted by four amber floral CNC laser-cut panels.", PricingMethod.HYBRID, "Mild Steel", "16 x 6 ft", "2.0", "16", "6", "300", "Sq.ft. + Kg", "435.00", "560.00", "132.00", "560.00", "2", "/images/catalog/gate-teak-amber-floral-cnc.jpg", false),
                new ProdSeed("FP034", "ms-gates", "FINISHED", "MS White Frame & Charcoal Slat Modern Gate", "Minimalist white powder-coated framed double-leaf gate with dark charcoal horizontal slats and stainless stud accents.", PricingMethod.HYBRID, "Mild Steel", "10 x 5.5 ft", "2.0", "10", "5.5", "175", "Sq.ft. + Kg", "370.00", "475.00", "124.00", "475.00", "3", "/images/catalog/gate-white-charcoal-slat.jpg", false),
                new ProdSeed("FP035", "ss-gates", "FINISHED", "SS 304 & Wood-Slat Tree-of-Life CNC Gate", "Mirror-polished SS 304 double-leaf gate with warm wood-tone slats, side floral laser panels, and central circular tree-of-life CNC motif.", PricingMethod.HYBRID, "Stainless Steel (SS 304)", "12 x 6 ft", "2.0", "12", "6", "235", "Sq.ft. + Kg", "735.00", "925.00", "375.00", "925.00", "2", "/images/catalog/gate-ss-tree-of-life-cnc.jpg", true),

                // 10 Additional Customized Fabrication Products (CF001 - CF010)
                new ProdSeed("CF001", "safety-grills-doors", "CUSTOM", "Custom Window Safety Grill", "Tailor-made MS/SS window safety grill with custom bar spacing billed by Kg.", PricingMethod.MATERIAL_BASED, "MS / SS", "5 x 4 ft", "10.0", "5", "4", "48", "Kg", "88.00", "114.00", "114.00", "295.00", "15", "/images/catalog/safety-grills.jpg", false),
                new ProdSeed("CF002", "custom-gates-shutters", "CUSTOM", "Custom Heavy Sliding Gate", "Heavy-track sliding gate fabricated for residential & factory drives (Sq.ft. + Kg).", PricingMethod.HYBRID, "MS / SS", "18 x 6.5 ft", "2.5", "18", "6.5", "390", "Sq.ft. + Kg", "440.00", "565.00", "130.00", "565.00", "3", "/images/catalog/ms-gate.jpg", true),
                new ProdSeed("CF003", "custom-gates-shutters", "CUSTOM", "Motorized Industrial Rolling Shutter", "Galvanized interlocking MS slat shutter with manual/motor drive.", PricingMethod.AREA_BASED, "Mild Steel", "10 x 9 ft", "1.2", "10", "9", "240", "Sq.ft.", "265.00", "345.00", "118.00", "345.00", "5", "/images/catalog/steel-frames-trusses.jpg", false),
                new ProdSeed("CF004", "custom-gates-shutters", "CUSTOM", "Architectural Compound Gate", "Dual-leaf custom compound entrance gate in MS & SS laser trim (Sq.ft. + Kg).", PricingMethod.HYBRID, "MS / SS", "12 x 6 ft", "2.0", "12", "6", "225", "Sq.ft. + Kg", "330.00", "425.00", "116.00", "425.00", "4", "/images/catalog/steel-gates.jpg", false),
                new ProdSeed("CF005", "safety-grills-doors", "CUSTOM", "Custom SS Balcony Safety Grill", "Full-height corrosion-proof SS 304 balcony enclosure safety grill billed by Kg.", PricingMethod.MATERIAL_BASED, "MS / SS", "8 x 3.5 ft", "1.5", "8", "3.5", "62", "Kg", "265.00", "335.00", "335.00", "720.00", "6", "/images/catalog/safety-grills.jpg", false),
                new ProdSeed("CF006", "railings-balustrades", "CUSTOM", "Custom Staircase Handrail Set", "Ergonomic bent & TIG-welded MS or SS staircase handrail assembly.", PricingMethod.HYBRID, "MS / SS", "14 x 3 ft", "1.5", "14", "3", "74", "Running Feet", "680.00", "860.00", "345.00", "740.00", "40", "/images/catalog/ss-railing.jpg", false),
                new ProdSeed("CF007", "safety-grills-doors", "CUSTOM", "Flush MS / SS Steel Security Door", "Heavy double-sheet insulated & grilled steel security main door.", PricingMethod.MATERIAL_BASED, "MS / SS", "7 x 3.5 ft", "2.0", "7", "3.5", "95", "Piece", "12500.00", "16500.00", "125.00", "540.00", "4", "/images/catalog/custom-fabrication.jpg", false),
                new ProdSeed("CF008", "steel-racks-tables", "CUSTOM", "Industrial Material Handling Trolley", "Custom welded MS flatbed shop-floor trolley with 6-inch PU wheels.", PricingMethod.MATERIAL_BASED, "Mild Steel", "4 x 2.5 ft", "3.0", "4", "2.5", "72", "Piece", "6800.00", "9200.00", "120.00", "460.00", "8", "/images/catalog/steel-table.jpg", false),
                new ProdSeed("CF009", "steel-racks-tables", "CUSTOM", "Heavy Steel Storage Cabinet", "Lockable 5-compartment MS/SS industrial tool & records cabinet.", PricingMethod.MATERIAL_BASED, "MS / SS", "6 x 3 ft", "1.6", "6", "3", "88", "Piece", "11200.00", "14900.00", "124.00", "520.00", "6", "/images/catalog/steel-rack.jpg", false),
                new ProdSeed("CF010", "steel-sheds-trusses", "CUSTOM", "Parking Shed & Structural Roof Truss", "Custom site-measured steel roof truss & curved vehicle parking canopy (Sq.ft. Rate + Kg).", PricingMethod.HYBRID, "Mild Steel", "20 x 12 ft", "3.0", "20", "12", "780", "Sq.ft. Rate + Kg", "215.00", "285.00", "112.00", "285.00", "3", "/images/catalog/steel-shed.jpg", true)
        );

        for (ProdSeed seed : products) {
            ProductEntity existing = productRepository.findBySkuIgnoreCaseAndDeletedAtIsNull(seed.sku()).orElse(null);
            if (existing != null) {
                if (existing.isSampleData() && isLegacyGenericSampleUnit(seed.sku(), existing.getPriceUnit())) {
                    existing.setPricingMethod(seed.method());
                    existing.setPriceUnit(seed.priceUnit());
                    existing.setShortDescription(seed.desc());
                    if ("Step Rate".equals(seed.priceUnit()) || "Kg".equals(seed.priceUnit())) {
                        existing.setPurchasePrice(new BigDecimal(seed.purchasePrice()));
                        existing.setSellingPrice(new BigDecimal(seed.sellingPrice()));
                    }
                    productRepository.save(existing);
                }
                continue;
            }
            ProductEntity p = new ProductEntity();
            p.setCategoryId(catIds.get(seed.catSlug()));
            p.setSku(seed.sku());
            p.setName(seed.name());
            p.setSlug(seed.sku().toLowerCase() + "-" + seed.name().toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", ""));
            p.setShortDescription(seed.desc());
            p.setDescription(seed.desc() + " Supports both weight-based (KG) and dimension-based (Sq.ft. / Running Feet / Piece) quotation billing.");
            p.setPricingMethod(seed.method());
            p.setCustomizable(true);
            p.setMaterialType(seed.matType());
            p.setSizeSpec(seed.sizeSpec());
            p.setThicknessMm(new BigDecimal(seed.thicknessMm()));
            p.setDefaultWidthFt(new BigDecimal(seed.widthFt()));
            p.setDefaultHeightFt(new BigDecimal(seed.heightFt()));
            p.setEstimatedWeightKg(new BigDecimal(seed.estWeightKg()));
            p.setHsnSacCode("73089090");
            p.setGstRatePercent(new BigDecimal("18.00"));
            p.setPriceUnit(seed.priceUnit());
            p.setPurchasePrice(new BigDecimal(seed.purchasePrice()));
            p.setSellingPrice(new BigDecimal(seed.sellingPrice()));
            p.setPricePerKg(new BigDecimal(seed.pricePerKg()));
            p.setPricePerSqft(new BigDecimal(seed.pricePerSqft()));
            p.setCatalogGroup(seed.group());
            p.setStockQuantity(new BigDecimal(seed.stockQty()));
            p.setFeatured(seed.featured());
            p.setSampleData(true);
            p.setActive(true);
            ProductEntity saved = productRepository.save(p);

            ProductImageEntity img = new ProductImageEntity();
            img.setProductId(saved.getId());
            img.setImageUrl(seed.image());
            img.setAltText(seed.name());
            img.setPrimary(true);
            img.setDisplayOrder(1);
            productImageRepository.save(img);

            saveSpec(saved.getId(), "Material", seed.matType(), null, 1);
            saveSpec(saved.getId(), "Standard Size", seed.sizeSpec(), "ft", 2);
            saveSpec(saved.getId(), "Wall Thickness", seed.thicknessMm(), "mm", 3);
            saveSpec(saved.getId(), "Selling Rate (Sq.ft.)", "INR " + seed.pricePerSqft(), "/ Sq.ft.", 4);
            saveSpec(saved.getId(), "Selling Rate (KG)", "INR " + seed.pricePerKg(), "/ Kg", 5);

            FabricationTemplateEntity tpl = new FabricationTemplateEntity();
            tpl.setProductId(saved.getId());
            tpl.setTemplateCode("TPL-" + seed.sku());
            tpl.setTemplateName(seed.name() + " Standard BOM");
            tpl.setDesignStyle("Custom Architectural");
            tpl.setDefaultMaterialType(seed.matType());
            tpl.setDefaultFinishType(seed.matType().contains("Stainless") ? "SS Mirror / Brush Polish" : "Zinc Primer + PU Paint");
            tpl.setDefaultLabourHours(new BigDecimal("14.00"));
            tpl.setWastagePercent(new BigDecimal("5.00"));
            tpl.setActive(true);
            templateRepository.save(tpl);
        }
    }

    private void saveSpec(UUID productId, String key, String value, String unit, int order) {
        ProductSpecificationEntity spec = new ProductSpecificationEntity();
        spec.setProductId(productId);
        spec.setSpecKey(key);
        spec.setSpecValue(value);
        spec.setUnit(unit);
        spec.setDisplayOrder(order);
        productSpecRepository.save(spec);
    }

    private static boolean isLegacyGenericSampleUnit(String sku, String currentUnit) {
        if (currentUnit == null) {
            return true;
        }
        return switch (sku) {
            case "CF001", "CF005", "FP001", "FP002", "FP003", "FP004", "CF002", "CF004", "FP015", "FP016", "CF010" ->
                    "Sq.ft.".equalsIgnoreCase(currentUnit) || "SQFT".equalsIgnoreCase(currentUnit);
            case "FP013", "FP014" -> "Piece".equalsIgnoreCase(currentUnit);
            default -> false;
        };
    }

    private void seedPricingConfiguration(Map<String, UUID> catIds) {
        seedRule("RULE-MS-GATE", "Mild Steel Gate Rate (Sq.ft. + Kg)", catIds.get("ms-gates"), "AREA_BASED", "435.00");
        seedRule("RULE-SS-GATE", "SS 304 Gate Rate (Sq.ft. + Kg)", catIds.get("ss-gates"), "AREA_BASED", "820.00");
        seedRule("RULE-COMPOUND-GATE", "Compound Gate Rate (Sq.ft. + Kg)", catIds.get("custom-gates-shutters"), "AREA_BASED", "425.00");
        seedRule("RULE-GRILL", "Safety Grill Rate (Kg Weight-Based)", catIds.get("safety-grills-doors"), "MATERIAL_BASED", "295.00");
        seedRule("RULE-STAIRCASE", "Steel Staircase Rate (Step Rate)", catIds.get("steel-staircases"), "CUSTOM_OVERRIDE", "620.00");
        seedRule("RULE-WINDOW", "Steel Window Frame Rate", catIds.get("ms-ss-windows"), "AREA_BASED", "380.00");
        seedRule("RULE-RAILING", "MS & SS Railing Rate", catIds.get("railings-balustrades"), "AREA_BASED", "620.00");
        seedRule("RULE-SHED", "Truss Work & Industrial Shed Rate (Sq.ft. Rate + Kg)", catIds.get("steel-sheds-trusses"), "MATERIAL_BASED", "260.00");

        seedLabour("LAB-FAB-KG", "FABRICATION", "General MS/SS structural cutting & fitting", "PER_KG", "22.00");
        seedLabour("LAB-WELD-KG", "WELDING", "Certified MIG/TIG/Arc welding & weld grinding", "PER_KG", "18.00");
        seedLabour("LAB-INST-SQFT", "INSTALLATION", "On-site Erode & Tamil Nadu erection crew", "PER_SQFT", "55.00");
        seedLabour("LAB-STAIR-STEP", "FABRICATION", "Steel staircase tread & stringer step-rate assembly", "PER_UNIT", "950.00");

        seedFinish("FIN-PRIMER", "Red-Oxide Primer", "Two-coat industrial anti-rust red-oxide primer", "PER_SQFT", "22.00");
        seedFinish("FIN-POWDER", "Powder Coating", "Oven-baked architectural powder coating finish", "PER_SQFT", "45.00");
        seedFinish("FIN-MIRROR", "SS Mirror Polish", "Buffed mirror / satin finish for Grade 304 stainless steel", "PER_SQFT", "60.00");

        seedTransport("TRN-PICKUP", "Mahindra Bolero Pickup (1.2T)", "0.00", "1200.00", "0.0350", "600.00", "250.00", "250.00");
        seedTransport("TRN-EICHER", "Eicher 14ft Fabrication Truck (3.5T)", "1200.01", "3500.00", "0.0280", "1500.00", "500.00", "500.00");
    }

    private void seedRule(String code, String name, UUID catId, String method, String areaRate) {
        if (pricingRuleRepository.existsByRuleCodeIgnoreCase(code)) return;
        PricingRuleEntity r = new PricingRuleEntity();
        r.setRuleCode(code);
        r.setRuleName(name);
        r.setProductCategoryId(catId);
        r.setPricingMethod(method);
        r.setAreaRatePerSqft(new BigDecimal(areaRate));
        r.setWastagePercent(new BigDecimal("5.00"));
        r.setGstRatePercent(new BigDecimal("18.00"));
        r.setDiscountCapPercent(new BigDecimal("10.00"));
        r.setActive(true);
        pricingRuleRepository.save(r);
    }

    private void seedLabour(String code, String op, String desc, String unit, String amt) {
        if (labourRateRepository.existsByRateCodeIgnoreCase(code)) return;
        LabourRateEntity l = new LabourRateEntity();
        l.setRateCode(code);
        l.setOperationType(op);
        l.setDescription(desc);
        l.setRateUnit(unit);
        l.setRateAmount(new BigDecimal(amt));
        l.setActive(true);
        labourRateRepository.save(l);
    }

    private void seedFinish(String code, String type, String desc, String unit, String amt) {
        if (finishingRateRepository.existsByRateCodeIgnoreCase(code)) return;
        FinishingRateEntity f = new FinishingRateEntity();
        f.setRateCode(code);
        f.setFinishType(type);
        f.setDescription(desc);
        f.setRateUnit(unit);
        f.setRateAmount(new BigDecimal(amt));
        f.setActive(true);
        finishingRateRepository.save(f);
    }

    private void seedTransport(String code, String vehicle, String minKg, String maxKg, String perKgKm, String minCharge, String load, String unload) {
        if (transportRateRepository.existsByRateCodeIgnoreCase(code)) return;
        TransportRateEntity t = new TransportRateEntity();
        t.setRateCode(code);
        t.setVehicleType(vehicle);
        t.setMinWeightKg(new BigDecimal(minKg));
        t.setMaxWeightKg(new BigDecimal(maxKg));
        t.setRatePerKgPerKm(new BigDecimal(perKgKm));
        t.setMinimumCharge(new BigDecimal(minCharge));
        t.setLoadingCharge(new BigDecimal(load));
        t.setUnloadingCharge(new BigDecimal(unload));
        t.setTripMode("ONE_WAY");
        t.setActive(true);
        transportRateRepository.save(t);
    }

    private void seedSuppliers() {
        createSupplierIfAbsent("SUP-MS-001", "Erode Steel & Pipe Traders", "Senthilnathan", "9842233001", "Coimbatore Main Rd, Erode", "Erode", "Tamil Nadu", "33AABCE1234F1Z5");
        createSupplierIfAbsent("SUP-SS-002", "Salem Stainless Alloys Pvt Ltd", "Karthikeyan", "9842233002", "Five Roads Steel Market, Salem", "Salem", "Tamil Nadu", "33AABCS5678G1Z9");
    }

    private void createSupplierIfAbsent(String code, String company, String contact, String phone, String addr, String city, String state, String gst) {
        boolean exists = supplierRepository.findAll().stream()
                .anyMatch(s -> code.equalsIgnoreCase(s.getSupplierCode()));
        if (exists) return;
        SupplierEntity s = new SupplierEntity();
        s.setSupplierCode(code);
        s.setCompanyName(company);
        s.setContactPerson(contact);
        s.setPhone(phone);
        s.setAddress(addr);
        s.setCity(city);
        s.setState(state);
        s.setGstNumber(gst);
        s.setPaymentTermsDays(30);
        s.setActive(true);
        supplierRepository.save(s);
    }

    private void seedVehicles() {
        createVehicleIfAbsent("TN-33-AB-4412", "Bolero Pickup 1.2T", "Mahindra Bolero Maxi Truck", "1200.00", "Muruganandham", "9842244001");
        createVehicleIfAbsent("TN-33-XY-8890", "Eicher 14ft Open Carrier", "Eicher Pro 2049", "3500.00", "Palanisamy", "9842244002");
    }

    private void createVehicleIfAbsent(String reg, String type, String model, String cap, String driver, String phone) {
        if (vehicleRepository.existsByRegistrationNumberIgnoreCase(reg)) return;
        VehicleEntity v = new VehicleEntity();
        v.setRegistrationNumber(reg);
        v.setVehicleType(type);
        v.setModelName(model);
        v.setCapacityKg(new BigDecimal(cap));
        v.setDriverName(driver);
        v.setDriverPhone(phone);
        v.setActive(true);
        vehicleRepository.save(v);
    }
}
