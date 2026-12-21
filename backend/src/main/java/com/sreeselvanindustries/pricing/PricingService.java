package com.sreeselvanindustries.pricing;

import com.sreeselvanindustries.audit.AuditService;
import com.sreeselvanindustries.common.BusinessRuleException;
import com.sreeselvanindustries.common.ConflictException;
import com.sreeselvanindustries.pricing.PricingDtos.CreateFinishingRateRequest;
import com.sreeselvanindustries.pricing.PricingDtos.CreateLabourRateRequest;
import com.sreeselvanindustries.pricing.PricingDtos.CreatePricingRuleRequest;
import com.sreeselvanindustries.pricing.PricingDtos.CreateTransportRateRequest;
import com.sreeselvanindustries.pricing.PricingDtos.FinishingRateResponse;
import com.sreeselvanindustries.pricing.PricingDtos.LabourRateResponse;
import com.sreeselvanindustries.pricing.PricingDtos.PricingOverviewResponse;
import com.sreeselvanindustries.pricing.PricingDtos.PricingRuleResponse;
import com.sreeselvanindustries.pricing.PricingDtos.QuoteCalculationRequest;
import com.sreeselvanindustries.pricing.PricingDtos.QuoteCalculationResponse;
import com.sreeselvanindustries.pricing.PricingDtos.TransportRateResponse;
import com.sreeselvanindustries.products.ProductEntity;
import com.sreeselvanindustries.products.ProductRepository;
import com.sreeselvanindustries.security.SecurityUserPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PricingService {

    private static final Set<String> ALLOWED_PRICING_METHODS =
            Set.of("AREA_BASED", "MATERIAL_BASED", "CUSTOM_OVERRIDE");
    private static final BigDecimal DEFAULT_MS_RATE = new BigDecimal("420.00");
    private static final BigDecimal DEFAULT_SS_RATE = new BigDecimal("780.00");
    private static final BigDecimal DEFAULT_MS_KG_RATE = new BigDecimal("115.00");
    private static final BigDecimal DEFAULT_SS_KG_RATE = new BigDecimal("340.00");
    private static final BigDecimal DEFAULT_POWDER_FINISH_RATE = new BigDecimal("45.00");
    private static final BigDecimal DEFAULT_PRIMER_FINISH_RATE = new BigDecimal("22.00");
    private static final BigDecimal DEFAULT_INSTALL_RATE_PER_SQFT = new BigDecimal("55.00");

    private final PricingRuleRepository pricingRuleRepository;
    private final LabourRateRepository labourRateRepository;
    private final FinishingRateRepository finishingRateRepository;
    private final TransportRateRepository transportRateRepository;
    private final ProductRepository productRepository;
    private final AuditService auditService;

    public PricingService(
            PricingRuleRepository pricingRuleRepository,
            LabourRateRepository labourRateRepository,
            FinishingRateRepository finishingRateRepository,
            TransportRateRepository transportRateRepository,
            ProductRepository productRepository,
            AuditService auditService
    ) {
        this.pricingRuleRepository = pricingRuleRepository;
        this.labourRateRepository = labourRateRepository;
        this.finishingRateRepository = finishingRateRepository;
        this.transportRateRepository = transportRateRepository;
        this.productRepository = productRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PricingOverviewResponse getOverview() {
        List<PricingRuleResponse> rules = pricingRuleRepository.findByIsActiveTrueOrderByCreatedAtDesc()
                .stream()
                .map(this::toResponse)
                .toList();
        List<LabourRateResponse> labour = labourRateRepository.findByIsActiveTrueOrderByOperationTypeAscRateCodeAsc()
                .stream()
                .map(this::toLabourResponse)
                .toList();
        List<FinishingRateResponse> finishing = finishingRateRepository.findByIsActiveTrueOrderByFinishTypeAsc()
                .stream()
                .map(this::toFinishingResponse)
                .toList();
        List<TransportRateResponse> transport = transportRateRepository.findByIsActiveTrueOrderByMinWeightKgAsc()
                .stream()
                .map(this::toTransportResponse)
                .toList();
        return new PricingOverviewResponse(rules, labour, finishing, transport);
    }

    @Transactional
    public PricingRuleResponse createRule(CreatePricingRuleRequest req, SecurityUserPrincipal actor) {
        String code = req.ruleCode().trim().toUpperCase(Locale.ROOT);
        if (pricingRuleRepository.existsByRuleCodeIgnoreCase(code)) {
            throw new ConflictException("Pricing rule code already exists: " + code);
        }
        String pricingMethod = req.pricingMethod().trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_PRICING_METHODS.contains(pricingMethod)) {
            throw new BusinessRuleException("Unsupported pricing method: " + pricingMethod
                    + ". Allowed values: AREA_BASED, MATERIAL_BASED, CUSTOM_OVERRIDE");
        }
        PricingRuleEntity entity = new PricingRuleEntity();
        entity.setRuleCode(code);
        entity.setRuleName(req.ruleName().trim());
        entity.setProductCategoryId(req.productCategoryId());
        entity.setPricingMethod(pricingMethod);
        entity.setAreaRatePerSqft(req.areaRatePerSqft());
        entity.setWastagePercent(req.wastagePercent() != null ? req.wastagePercent() : new BigDecimal("5.00"));
        entity.setGstRatePercent(req.gstRatePercent() != null ? req.gstRatePercent() : new BigDecimal("18.00"));
        entity.setDiscountCapPercent(req.discountCapPercent() != null ? req.discountCapPercent() : new BigDecimal("10.00"));
        entity.setCreatedBy(actor.getUserId());
        entity.setActive(true);

        PricingRuleEntity saved = pricingRuleRepository.save(entity);
        auditService.record(
                actor.getUserId(),
                actor.getRoleCodes().stream().findFirst().orElse("SYSTEM"),
                "PRICING_RULE_CREATED",
                "PRICING_RULE",
                saved.getId(),
                null,
                Map.of("ruleCode", saved.getRuleCode(), "areaRatePerSqft", saved.getAreaRatePerSqft()),
                "Created pricing rule " + saved.getRuleName()
        );
        return toResponse(saved);
    }

    @Transactional
    public LabourRateResponse createLabourRate(CreateLabourRateRequest req, SecurityUserPrincipal actor) {
        String code = req.rateCode().trim().toUpperCase(Locale.ROOT);
        if (labourRateRepository.existsByRateCodeIgnoreCase(code)) {
            throw new ConflictException("Labour rate code already exists: " + code);
        }
        LabourRateEntity entity = new LabourRateEntity();
        entity.setRateCode(code);
        entity.setOperationType(req.operationType().trim().toUpperCase(Locale.ROOT));
        entity.setDescription(req.description().trim());
        entity.setRateUnit(req.rateUnit().trim().toUpperCase(Locale.ROOT));
        entity.setRateAmount(req.rateAmount());
        entity.setUpdatedBy(actor.getUserId());
        entity.setActive(true);
        return toLabourResponse(labourRateRepository.save(entity));
    }

    @Transactional
    public FinishingRateResponse createFinishingRate(CreateFinishingRateRequest req, SecurityUserPrincipal actor) {
        String code = req.rateCode().trim().toUpperCase(Locale.ROOT);
        if (finishingRateRepository.existsByRateCodeIgnoreCase(code)) {
            throw new ConflictException("Finishing rate code already exists: " + code);
        }
        FinishingRateEntity entity = new FinishingRateEntity();
        entity.setRateCode(code);
        entity.setFinishType(req.finishType().trim());
        entity.setDescription(req.description());
        entity.setRateUnit(req.rateUnit().trim().toUpperCase(Locale.ROOT));
        entity.setRateAmount(req.rateAmount());
        entity.setUpdatedBy(actor.getUserId());
        entity.setActive(true);
        return toFinishingResponse(finishingRateRepository.save(entity));
    }

    @Transactional
    public TransportRateResponse createTransportRate(CreateTransportRateRequest req, SecurityUserPrincipal actor) {
        String code = req.rateCode().trim().toUpperCase(Locale.ROOT);
        if (transportRateRepository.existsByRateCodeIgnoreCase(code)) {
            throw new ConflictException("Transport rate code already exists: " + code);
        }
        TransportRateEntity entity = new TransportRateEntity();
        entity.setRateCode(code);
        entity.setVehicleType(req.vehicleType().trim());
        entity.setMinWeightKg(req.minWeightKg());
        entity.setMaxWeightKg(req.maxWeightKg());
        entity.setRatePerKgPerKm(req.ratePerKgPerKm());
        entity.setMinimumCharge(req.minimumCharge());
        entity.setLoadingCharge(req.loadingCharge() != null ? req.loadingCharge() : BigDecimal.ZERO);
        entity.setUnloadingCharge(req.unloadingCharge() != null ? req.unloadingCharge() : BigDecimal.ZERO);
        entity.setTripMode(req.tripMode() != null && !req.tripMode().isBlank() ? req.tripMode().trim().toUpperCase(Locale.ROOT) : "ONE_WAY");
        entity.setUpdatedBy(actor.getUserId());
        entity.setActive(true);
        return toTransportResponse(transportRateRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public QuoteCalculationResponse calculateDeterministicQuote(QuoteCalculationRequest req) {
        ProductEntity product = req.productId() != null
                ? productRepository.findByIdAndDeletedAtIsNull(req.productId()).orElse(null)
                : null;
        java.util.UUID effectiveCatId = req.productCategoryId() != null
                ? req.productCategoryId()
                : (product != null ? product.getCategoryId() : null);

        PricingRuleEntity rule = effectiveCatId != null
                ? pricingRuleRepository
                        .findFirstByProductCategoryIdAndIsActiveTrueOrderByEffectiveFromDesc(effectiveCatId)
                        .orElse(null)
                : null;

        String effectiveMaterial = req.materialPreference() != null && !req.materialPreference().isBlank()
                ? req.materialPreference()
                : (product != null && product.getMaterialType() != null ? product.getMaterialType() : "Mild Steel");
        boolean isSs = effectiveMaterial.toLowerCase(Locale.ROOT).contains("ss")
                || effectiveMaterial.toLowerCase(Locale.ROOT).contains("stainless");

        BigDecimal baseAreaRate = (product != null && product.getPricePerSqft() != null && product.getPricePerSqft().compareTo(BigDecimal.ZERO) > 0)
                ? product.getPricePerSqft()
                : (rule != null && rule.getAreaRatePerSqft() != null
                        ? rule.getAreaRatePerSqft()
                        : (isSs ? DEFAULT_SS_RATE : DEFAULT_MS_RATE));

        BigDecimal baseKgRate = (product != null && product.getPricePerKg() != null && product.getPricePerKg().compareTo(BigDecimal.ZERO) > 0)
                ? product.getPricePerKg()
                : (isSs ? DEFAULT_SS_KG_RATE : DEFAULT_MS_KG_RATE);

        BigDecimal wastagePct = rule != null ? rule.getWastagePercent() : new BigDecimal("5.00");
        BigDecimal gstPct = product != null && product.getGstRatePercent() != null
                ? product.getGstRatePercent()
                : (rule != null ? rule.getGstRatePercent() : new BigDecimal("18.00"));

        BigDecimal areaPerUnit = req.widthFt().multiply(req.heightFt()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalArea = areaPerUnit.multiply(req.quantity()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal areaBasedCost = totalArea.multiply(baseAreaRate).setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalWeightKg = resolveEstimatedWeight(req, product, totalArea, isSs);
        BigDecimal weightBasedCost = totalWeightKg.multiply(baseKgRate).setScale(2, RoundingMode.HALF_UP);

        BigDecimal finishRate = resolveFinishingRate(req.finishType());
        BigDecimal finishingCost = totalArea.multiply(finishRate).setScale(2, RoundingMode.HALF_UP);

        BigDecimal installRate = resolveInstallRate();
        BigDecimal installationCost = req.installationRequired()
                ? totalArea.multiply(installRate).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        BigDecimal distanceKm = req.distanceKm() != null ? req.distanceKm() : new BigDecimal("15");
        BigDecimal transportCost = distanceKm.compareTo(BigDecimal.ZERO) > 0
                ? new BigDecimal("600.00").add(distanceKm.multiply(new BigDecimal("28.00"))).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        BigDecimal areaWastage = areaBasedCost.multiply(wastagePct).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal areaSubtotal = areaBasedCost.add(finishingCost).add(installationCost).add(areaWastage).add(transportCost).setScale(2, RoundingMode.HALF_UP);
        BigDecimal areaGst = areaSubtotal.multiply(gstPct).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal areaTotal = areaSubtotal.add(areaGst).setScale(2, RoundingMode.HALF_UP);

        BigDecimal weightWastage = weightBasedCost.multiply(wastagePct).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal weightSubtotal = weightBasedCost.add(finishingCost).add(installationCost).add(weightWastage).add(transportCost).setScale(2, RoundingMode.HALF_UP);
        BigDecimal weightGst = weightSubtotal.multiply(gstPct).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal weightTotal = weightSubtotal.add(weightGst).setScale(2, RoundingMode.HALF_UP);

        String mode = req.calculationMode() != null && !req.calculationMode().isBlank()
                ? req.calculationMode().trim().toUpperCase(Locale.ROOT)
                : "BOTH";
        boolean useWeight = "MATERIAL_BASED".equals(mode) || "KG".equals(mode);

        BigDecimal selectedBaseCost = useWeight ? weightBasedCost : areaBasedCost;
        BigDecimal selectedWastage = useWeight ? weightWastage : areaWastage;
        BigDecimal selectedSubtotal = useWeight ? weightSubtotal : areaSubtotal;
        BigDecimal selectedGst = useWeight ? weightGst : areaGst;
        BigDecimal selectedTotal = useWeight ? weightTotal : areaTotal;

        return new QuoteCalculationResponse(
                areaPerUnit,
                totalArea,
                baseAreaRate,
                selectedBaseCost,
                finishingCost,
                installationCost,
                selectedWastage,
                transportCost,
                selectedSubtotal,
                gstPct,
                selectedGst,
                selectedTotal,
                totalWeightKg,
                baseKgRate,
                weightBasedCost,
                areaBasedCost,
                areaTotal,
                weightTotal,
                useWeight ? "MATERIAL_BASED" : ("BOTH".equals(mode) ? "BOTH" : "AREA_BASED")
        );
    }

    private BigDecimal resolveEstimatedWeight(QuoteCalculationRequest req, ProductEntity product, BigDecimal totalArea, boolean isSs) {
        if (req.estimatedWeightKg() != null && req.estimatedWeightKg().compareTo(BigDecimal.ZERO) > 0) {
            return req.estimatedWeightKg().setScale(2, RoundingMode.HALF_UP);
        }
        if (product != null && product.getEstimatedWeightKg() != null && product.getEstimatedWeightKg().compareTo(BigDecimal.ZERO) > 0) {
            return product.getEstimatedWeightKg().multiply(req.quantity()).setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal factor = isSs ? new BigDecimal("3.20") : new BigDecimal("3.80");
        return totalArea.multiply(factor).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal resolveFinishingRate(String finishType) {
        if (finishType != null && !finishType.isBlank()) {
            String lower = finishType.toLowerCase(Locale.ROOT);
            for (FinishingRateEntity rate : finishingRateRepository.findByIsActiveTrueOrderByFinishTypeAsc()) {
                if (lower.contains(rate.getFinishType().toLowerCase(Locale.ROOT))) {
                    return rate.getRateAmount();
                }
            }
            if (lower.contains("powder")) {
                return DEFAULT_POWDER_FINISH_RATE;
            }
        }
        return DEFAULT_PRIMER_FINISH_RATE;
    }

    private BigDecimal resolveInstallRate() {
        return labourRateRepository.findByIsActiveTrueOrderByOperationTypeAscRateCodeAsc().stream()
                .filter(r -> "INSTALLATION".equalsIgnoreCase(r.getOperationType()) && "PER_SQFT".equalsIgnoreCase(r.getRateUnit()))
                .map(LabourRateEntity::getRateAmount)
                .findFirst()
                .orElse(DEFAULT_INSTALL_RATE_PER_SQFT);
    }

    private PricingRuleResponse toResponse(PricingRuleEntity e) {
        return new PricingRuleResponse(
                e.getId(),
                e.getRuleCode(),
                e.getRuleName(),
                e.getProductCategoryId(),
                e.getPricingMethod(),
                e.getAreaRatePerSqft(),
                e.getWastagePercent(),
                e.getGstRatePercent(),
                e.getDiscountCapPercent(),
                e.isActive()
        );
    }

    private LabourRateResponse toLabourResponse(LabourRateEntity e) {
        return new LabourRateResponse(e.getId(), e.getRateCode(), e.getOperationType(), e.getDescription(), e.getRateUnit(), e.getRateAmount(), e.isActive());
    }

    private FinishingRateResponse toFinishingResponse(FinishingRateEntity e) {
        return new FinishingRateResponse(e.getId(), e.getRateCode(), e.getFinishType(), e.getDescription(), e.getRateUnit(), e.getRateAmount(), e.isActive());
    }

    private TransportRateResponse toTransportResponse(TransportRateEntity e) {
        return new TransportRateResponse(
                e.getId(),
                e.getRateCode(),
                e.getVehicleType(),
                e.getMinWeightKg(),
                e.getMaxWeightKg(),
                e.getRatePerKgPerKm(),
                e.getMinimumCharge(),
                e.getLoadingCharge(),
                e.getUnloadingCharge(),
                e.getTripMode(),
                e.isActive()
        );
    }
}
