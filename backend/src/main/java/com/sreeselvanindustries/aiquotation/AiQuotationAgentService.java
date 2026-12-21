package com.sreeselvanindustries.aiquotation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sreeselvanindustries.aiquotation.AiQuotationDtos.AgentStatusResponse;
import com.sreeselvanindustries.config.AppProperties;
import com.sreeselvanindustries.inventory.MaterialEntity;
import com.sreeselvanindustries.inventory.MaterialRepository;
import com.sreeselvanindustries.pricing.PricingDtos.FinishingRateResponse;
import com.sreeselvanindustries.pricing.PricingDtos.LabourRateResponse;
import com.sreeselvanindustries.pricing.PricingDtos.PricingOverviewResponse;
import com.sreeselvanindustries.pricing.PricingDtos.PricingRuleResponse;
import com.sreeselvanindustries.pricing.PricingDtos.QuoteCalculationRequest;
import com.sreeselvanindustries.pricing.PricingDtos.QuoteCalculationResponse;
import com.sreeselvanindustries.pricing.PricingService;
import com.sreeselvanindustries.products.ProductEntity;
import com.sreeselvanindustries.products.ProductRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

@Service
public class AiQuotationAgentService {

    private static final Logger log = LoggerFactory.getLogger(AiQuotationAgentService.class);

    public static final String TOOL_LOOKUP_CATALOG = "lookup_catalog_and_rates";
    public static final String TOOL_UPDATE_SPECS = "update_enquiry_specs";
    public static final String TOOL_CALCULATE_COST = "calculate_fabrication_cost";
    public static final List<String> AGENT_TOOLS = List.of(
            TOOL_LOOKUP_CATALOG,
            TOOL_UPDATE_SPECS,
            TOOL_CALCULATE_COST);

    private static final String GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final int MAX_TOOL_ROUNDS = 4;
    private static final int HISTORY_WINDOW = 12;
    private static final BigDecimal DEFAULT_STEP_RATE_MS = new BigDecimal("3450.00");
    private static final BigDecimal DEFAULT_STEP_RATE_SS = new BigDecimal("5200.00");
    private static final BigDecimal DEFAULT_DISTANCE_KM = new BigDecimal("15");
    private static final BigDecimal DEFAULT_GST_PERCENT = new BigDecimal("18.00");
    private static final BigDecimal DEFAULT_WASTAGE_PERCENT = new BigDecimal("5.00");
    private static final int DEFAULT_STAIR_STEPS = 14;

    private static final Pattern DIMENSION_PATTERN = Pattern.compile(
            "(\\d+(?:\\.\\d+)?)\\s*(?:ft|feet|adi|')?\\s*(?:x|\\*|by)\\s*(\\d+(?:\\.\\d+)?)\\s*(?:ft|feet|adi|')?",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern QUANTITY_PATTERN = Pattern.compile(
            "\\b(\\d+)\\s*(?:nos|units|pieces|pcs|gates|windows|grills|sets|flights|staircases)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern STEPS_PATTERN = Pattern.compile(
            "\\b(\\d+)\\s*[- ]?\\s*(?:steps?|padigal|padi)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern STEP_RATE_PATTERN = Pattern.compile(
            "(?:step\\s*rate|per\\s*step|@)\\s*(?:rs\\.?|inr|₹)?\\s*(\\d{3,6}(?:\\.\\d+)?)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern WEIGHT_KG_PATTERN = Pattern.compile(
            "\\b(\\d+(?:\\.\\d+)?)\\s*(?:kgs?|kilos?|kilograms?)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern WEIGHT_TON_PATTERN = Pattern.compile(
            "\\b(\\d+(?:\\.\\d+)?)\\s*(?:tons?|tonnes?)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern DISTANCE_PATTERN = Pattern.compile(
            "\\b(\\d+(?:\\.\\d+)?)\\s*(?:kms?|kilometers?|kilometres?)\\b",
            Pattern.CASE_INSENSITIVE);

    private final AppProperties appProperties;
    private final PricingService pricingService;
    private final ProductRepository productRepository;
    private final MaterialRepository materialRepository;
    private final ObjectMapper objectMapper;
    private final GeminiTransport geminiTransport;

    @FunctionalInterface
    interface GeminiTransport {
        String generateContent(String model, String apiKey, String requestJson) throws Exception;
    }

    public record AgentOutcome(
            String replyText,
            String modelName,
            String agentMode,
            List<String> toolsUsed,
            QuoteCalculationResponse estimatedQuote,
            Map<String, Object> stepQuote) {
    }

    @Autowired
    public AiQuotationAgentService(
            AppProperties appProperties,
            PricingService pricingService,
            ProductRepository productRepository,
            MaterialRepository materialRepository,
            ObjectMapper objectMapper) {
        this(appProperties, pricingService, productRepository, materialRepository, objectMapper,
                defaultHttpTransport());
    }

    AiQuotationAgentService(
            AppProperties appProperties,
            PricingService pricingService,
            ProductRepository productRepository,
            MaterialRepository materialRepository,
            ObjectMapper objectMapper,
            GeminiTransport geminiTransport) {
        this.appProperties = appProperties;
        this.pricingService = pricingService;
        this.productRepository = productRepository;
        this.materialRepository = materialRepository;
        this.objectMapper = objectMapper;
        this.geminiTransport = geminiTransport;
    }

    private static GeminiTransport defaultHttpTransport() {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        return (model, apiKey, requestJson) -> {
            String safeModel = model.replaceAll("[^a-zA-Z0-9._-]", "");
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(GEMINI_BASE_URL + safeModel + ":generateContent"))
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(requestJson, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Gemini API returned HTTP " + response.statusCode());
            }
            return response.body();
        };
    }

    public AgentStatusResponse getStatus() {
        String provider = normalizeProvider(appProperties.ai() != null ? appProperties.ai().provider() : null);
        String model = normalizeModel(appProperties.ai() != null ? appProperties.ai().model() : null);
        boolean llmConfigured = isGeminiEnabled();
        return new AgentStatusResponse(
                true,
                provider,
                model,
                llmConfigured ? "GEMINI_AGENT" : "DETERMINISTIC_AGENT",
                AGENT_TOOLS);
    }

    public AgentOutcome runAgent(
            AiEnquiryEntity enquiry,
            List<AiEnquiryMessageEntity> history,
            String latestUserMessage,
            Map<String, Object> specs) {
        if (isGeminiEnabled()) {
            try {
                return runGeminiAgentLoop(enquiry, history, latestUserMessage, specs);
            } catch (Exception ex) {
                log.warn("Gemini quotation agent unavailable ({}); falling back to deterministic agent.",
                        ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName());
            }
        }
        return runDeterministicAgent(enquiry, latestUserMessage, specs);
    }

    private boolean isGeminiEnabled() {
        if (appProperties.ai() == null) {
            return false;
        }
        String provider = normalizeProvider(appProperties.ai().provider());
        String key = appProperties.ai().apiKey();
        return "gemini".equals(provider) && key != null && !key.isBlank();
    }

    private static String normalizeProvider(String provider) {
        return provider == null || provider.isBlank() ? "gemini" : provider.trim().toLowerCase(Locale.ROOT);
    }

    private static String normalizeModel(String model) {
        return model == null || model.isBlank() ? "gemini-3.5-flash-lite" : model.trim();
    }

    private AgentOutcome runGeminiAgentLoop(
            AiEnquiryEntity enquiry,
            List<AiEnquiryMessageEntity> history,
            String latestUserMessage,
            Map<String, Object> specs) throws Exception {
        String model = normalizeModel(appProperties.ai().model());
        String apiKey = appProperties.ai().apiKey().trim();

        ObjectNode root = objectMapper.createObjectNode();
        ObjectNode systemInstruction = root.putObject("systemInstruction");
        systemInstruction.putArray("parts").addObject().put("text", buildSystemPrompt(enquiry, specs));

        ArrayNode contents = root.putArray("contents");
        appendHistoryContents(contents, history, latestUserMessage);

        ArrayNode tools = root.putArray("tools");
        tools.addObject().set("functionDeclarations", buildToolDeclarations());

        ObjectNode toolConfig = root.putObject("toolConfig");
        toolConfig.putObject("functionCallingConfig").put("mode", "AUTO");

        ObjectNode genConfig = root.putObject("generationConfig");
        genConfig.put("temperature", 0.2);
        genConfig.put("maxOutputTokens", 1024);

        Set<String> toolsUsed = new LinkedHashSet<>();
        QuoteCalculationResponse[] latestQuote = new QuoteCalculationResponse[1];
        @SuppressWarnings("unchecked")
        Map<String, Object>[] latestStepQuote = new Map[1];
        String finalText = null;

        for (int round = 0; round < MAX_TOOL_ROUNDS; round++) {
            String rawResponse = geminiTransport.generateContent(model, apiKey, objectMapper.writeValueAsString(root));
            JsonNode responseJson = objectMapper.readTree(rawResponse);
            JsonNode candidateContent = responseJson.path("candidates").path(0).path("content");
            JsonNode parts = candidateContent.path("parts");

            if (!parts.isArray() || parts.isEmpty()) {
                break;
            }

            List<JsonNode> functionCalls = new ArrayList<>();
            StringBuilder textBuilder = new StringBuilder();
            for (JsonNode part : parts) {
                if (part.hasNonNull("functionCall")) {
                    functionCalls.add(part.get("functionCall"));
                } else if (part.hasNonNull("text")) {
                    if (!textBuilder.isEmpty())
                        textBuilder.append("\n");
                    textBuilder.append(part.get("text").asText());
                }
            }

            if (functionCalls.isEmpty()) {
                finalText = textBuilder.toString().trim();
                break;
            }

            // Preserve the exact model content node (including any thoughtSignature fields
            // on Gemini 2.5+).
            contents.add(candidateContent.deepCopy());

            ObjectNode functionTurn = contents.addObject();
            functionTurn.put("role", "user");
            ArrayNode responseParts = functionTurn.putArray("parts");

            for (JsonNode call : functionCalls) {
                String fnName = call.path("name").asText("");
                String fnId = call.hasNonNull("id") ? call.get("id").asText() : null;
                JsonNode args = call.path("args");
                toolsUsed.add(fnName);
                Map<String, Object> result = executeTool(fnName, args, enquiry, specs, latestQuote, latestStepQuote);

                ObjectNode fnResp = responseParts.addObject().putObject("functionResponse");
                if (fnId != null && !fnId.isBlank()) {
                    fnResp.put("id", fnId);
                }
                fnResp.put("name", fnName);
                fnResp.set("response", objectMapper.valueToTree(result));
            }
        }

        // Guarantee specs and deterministic calculation reflect the latest turn even if
        // LLM skipped a tool.
        if (latestQuote[0] == null && latestStepQuote[0] == null) {
            extractDeterministicSpecs(latestUserMessage, enquiry, specs);
            Map<String, Object> calcOut = executeCalculateTool(Map.of(), enquiry, specs, latestQuote, latestStepQuote);
            if (Boolean.TRUE.equals(calcOut.get("calculated"))) {
                toolsUsed.add(TOOL_CALCULATE_COST);
            }
        } else {
            syncMissingListAndStatus(enquiry, specs);
        }

        List<String> missing = computeMissingFields(enquiry, specs);
        String reply = finalText != null && !finalText.isBlank()
                ? finalText
                : buildDeterministicReply(enquiry, specs, missing, latestQuote[0], latestStepQuote[0], true);

        return new AgentOutcome(
                reply,
                truncateModelName(model + " (agent)"),
                "GEMINI_AGENT",
                new ArrayList<>(toolsUsed),
                latestQuote[0],
                latestStepQuote[0]);
    }

    private AgentOutcome runDeterministicAgent(
            AiEnquiryEntity enquiry,
            String latestUserMessage,
            Map<String, Object> specs) {
        List<String> toolsUsed = new ArrayList<>();
        extractDeterministicSpecs(latestUserMessage, enquiry, specs);
        toolsUsed.add(TOOL_UPDATE_SPECS);

        String searchHint = enquiry.getProductCategoryName() != null ? enquiry.getProductCategoryName()
                : latestUserMessage;
        Map<String, Object> catalogInfo = lookupCatalogAndRates(searchHint, enquiry.getProductCategoryName());
        Object matchedProductsObj = catalogInfo.get("products");
        if (matchedProductsObj instanceof List<?> list && !list.isEmpty()) {
            toolsUsed.add(TOOL_LOOKUP_CATALOG);
            @SuppressWarnings("unchecked")
            Map<String, Object> first = (Map<String, Object>) list.get(0);
            specs.putIfAbsent("matchedProductSku", first.get("sku"));
            specs.putIfAbsent("matchedProductName", first.get("name"));
        }

        QuoteCalculationResponse[] quoteHolder = new QuoteCalculationResponse[1];
        @SuppressWarnings("unchecked")
        Map<String, Object>[] stepHolder = new Map[1];
        Map<String, Object> calcResult = executeCalculateTool(Map.of(), enquiry, specs, quoteHolder, stepHolder);
        if (Boolean.TRUE.equals(calcResult.get("calculated"))) {
            toolsUsed.add(TOOL_CALCULATE_COST);
        }

        List<String> missing = computeMissingFields(enquiry, specs);
        String reply = buildDeterministicReply(enquiry, specs, missing, quoteHolder[0], stepHolder[0], false);

        return new AgentOutcome(
                reply,
                "ssi-deterministic-agent-v2",
                "DETERMINISTIC_AGENT",
                toolsUsed,
                quoteHolder[0],
                stepHolder[0]);
    }

    private String buildSystemPrompt(AiEnquiryEntity enquiry, Map<String, Object> specs) {
        return """
                You are the AI Quotation Agent for Sree Selvan Industries (Erode, Tamil Nadu, India), a steel fabrication workshop.
                Your job is to collect customer fabrication requirements, look up live catalog products/rates, and calculate accurate INR cost estimates using ONLY backend tools.

                OFFICIAL CATEGORY BILLING RULES (ALWAYS APPLY):
                - Grill (window/balcony safety grill) -> Kg (weight-based pricing, calculationMode = MATERIAL_BASED).
                - Staircase (MS/SS structural or spiral staircase) -> Step Rate (per-step rate, default 14 steps and INR 3,450/step MS or INR 5,200/step SS if not specified).
                - Compound Gate / Steel Gate -> Sq.ft. + Kg (dual area + weight comparison, calculationMode = BOTH).
                - Truss Work / Steel Shed -> Sq.ft. Rate + Kg (dual span area rate + weight comparison, calculationMode = BOTH).

                STRICT RULES:
                1. Whenever the user gives or changes specifications (dimensions, quantity, steps, step rate, weight in kg/tons, material MS/SS, finish, installation, city, distance), ALWAYS call update_enquiry_specs first.
                2. Call lookup_catalog_and_rates if you want to reference matching products, raw materials, or active workshop rates.
                3. Whenever enough data exists (dimensions OR weight in kg OR staircase steps), ALWAYS call calculate_fabrication_cost to obtain exact backend INR totals.
                4. NEVER invent, guess, or do mental arithmetic for prices or GST. Only report exact INR amounts returned by the tools.
                5. Understand casual English and Tamil/Tanglish terms (e.g., "adi" = ft, "padigal"/"padi" = steps, "kilo" = kg).
                6. Keep replies concise, mobile-friendly, and clear: use short bullet lines for the INR breakdown, mention the billing basis (Kg / Step Rate / Sq.ft. + Kg / Sq.ft. Rate + Kg), and end by asking briefly for any missing specification (or note it is ready for manager review).

                CURRENT ENQUIRY STATE:
                - Enquiry Number: %s
                - Category: %s
                - Material: %s
                - Finish: %s
                - Installation: %s
                - Location: %s
                - Extracted Specs JSON: %s
                """
                .formatted(
                        enquiry.getEnquiryNumber(),
                        enquiry.getProductCategoryName(),
                        enquiry.getMaterialPreference(),
                        enquiry.getFinishingPreference(),
                        enquiry.getInstallationRequired(),
                        enquiry.getDeliveryLocationText(),
                        specs.toString());
    }

    private void appendHistoryContents(
            ArrayNode contents,
            List<AiEnquiryMessageEntity> history,
            String latestUserMessage) {
        int start = Math.max(0, history.size() - HISTORY_WINDOW);
        while (start < history.size() && history.get(start).getSenderRole() != EnquirySenderRole.CUSTOMER) {
            start++;
        }
        for (int i = start; i < history.size(); i++) {
            AiEnquiryMessageEntity msg = history.get(i);
            ObjectNode turn = contents.addObject();
            turn.put("role", msg.getSenderRole() == EnquirySenderRole.CUSTOMER ? "user" : "model");
            turn.putArray("parts").addObject().put("text", msg.getMessageText());
        }
        // Ensure the latest user message is present at the end.
        boolean alreadyLast = !history.isEmpty()
                && history.get(history.size() - 1).getSenderRole() == EnquirySenderRole.CUSTOMER
                && history.get(history.size() - 1).getMessageText().equals(latestUserMessage.trim());
        if (!alreadyLast) {
            ObjectNode turn = contents.addObject();
            turn.put("role", "user");
            turn.putArray("parts").addObject().put("text", latestUserMessage.trim());
        }
    }

    private ArrayNode buildToolDeclarations() {
        ArrayNode declarations = objectMapper.createArrayNode();

        ObjectNode lookup = declarations.addObject();
        lookup.put("name", TOOL_LOOKUP_CATALOG);
        lookup.put("description",
                "Search active MS/SS products, raw materials, pricing rules, labour, and finishing rates from the workshop database.");
        ObjectNode lookupParams = lookup.putObject("parameters");
        lookupParams.put("type", "OBJECT");
        ObjectNode lookupProps = lookupParams.putObject("properties");
        lookupProps.putObject("query").put("type", "STRING").put("description",
                "Keyword such as gate, grill, staircase, truss, ss 304, pipe.");
        lookupProps.putObject("category").put("type", "STRING").put("description", "Optional work category hint.");

        ObjectNode update = declarations.addObject();
        update.put("name", TOOL_UPDATE_SPECS);
        update.put("description", "Update extracted fabrication specifications for this enquiry.");
        ObjectNode updateParams = update.putObject("parameters");
        updateParams.put("type", "OBJECT");
        ObjectNode updateProps = updateParams.putObject("properties");
        updateProps.putObject("categoryKey").put("type", "STRING").put("description",
                "One of GRILL, STAIRCASE, COMPOUND_GATE, TRUSS_WORK, WINDOW, RAILING, GENERAL.");
        updateProps.putObject("productCategoryName").put("type", "STRING");
        updateProps.putObject("widthFt").put("type", "NUMBER");
        updateProps.putObject("heightFt").put("type", "NUMBER");
        updateProps.putObject("quantity").put("type", "INTEGER");
        updateProps.putObject("steps").put("type", "INTEGER").put("description",
                "Number of staircase steps (for STAIRCASE).");
        updateProps.putObject("stepRate").put("type", "NUMBER").put("description",
                "Custom INR rate per step if requested.");
        updateProps.putObject("estimatedWeightKg").put("type", "NUMBER").put("description", "Total weight in kg.");
        updateProps.putObject("materialPreference").put("type", "STRING");
        updateProps.putObject("finishingPreference").put("type", "STRING");
        updateProps.putObject("installationRequired").put("type", "BOOLEAN");
        updateProps.putObject("deliveryLocationText").put("type", "STRING");
        updateProps.putObject("distanceKm").put("type", "NUMBER");

        ObjectNode calc = declarations.addObject();
        calc.put("name", TOOL_CALCULATE_COST);
        calc.put("description",
                "Deterministically calculate fabrication cost, GST, and category-specific breakdown (Kg, Step Rate, or Sq.ft. + Kg) from the workshop pricing engine.");
        ObjectNode calcParams = calc.putObject("parameters");
        calcParams.put("type", "OBJECT");
        ObjectNode calcProps = calcParams.putObject("properties");
        calcProps.putObject("categoryKey").put("type", "STRING").put("description",
                "GRILL, STAIRCASE, COMPOUND_GATE, TRUSS_WORK, or GENERAL.");
        calcProps.putObject("widthFt").put("type", "NUMBER");
        calcProps.putObject("heightFt").put("type", "NUMBER");
        calcProps.putObject("quantity").put("type", "INTEGER");
        calcProps.putObject("steps").put("type", "INTEGER");
        calcProps.putObject("stepRate").put("type", "NUMBER");
        calcProps.putObject("estimatedWeightKg").put("type", "NUMBER");
        calcProps.putObject("materialPreference").put("type", "STRING");
        calcProps.putObject("finishType").put("type", "STRING");
        calcProps.putObject("installationRequired").put("type", "BOOLEAN");
        calcProps.putObject("distanceKm").put("type", "NUMBER");
        calcProps.putObject("calculationMode").put("type", "STRING").put("description",
                "MATERIAL_BASED, AREA_BASED, or BOTH.");

        return declarations;
    }

    private Map<String, Object> executeTool(
            String fnName,
            JsonNode argsNode,
            AiEnquiryEntity enquiry,
            Map<String, Object> specs,
            QuoteCalculationResponse[] quoteHolder,
            Map<String, Object>[] stepHolder) {
        @SuppressWarnings("unchecked")
        Map<String, Object> args = argsNode != null && argsNode.isObject()
                ? objectMapper.convertValue(argsNode, Map.class)
                : Map.of();

        return switch (fnName) {
            case TOOL_LOOKUP_CATALOG -> lookupCatalogAndRates(
                    stringArg(args, "query"),
                    stringArg(args, "category"));
            case TOOL_UPDATE_SPECS -> applySpecUpdates(args, enquiry, specs);
            case TOOL_CALCULATE_COST -> executeCalculateTool(args, enquiry, specs, quoteHolder, stepHolder);
            default -> Map.of("error", "Unknown tool: " + fnName);
        };
    }

    private Map<String, Object> lookupCatalogAndRates(String query, String category) {
        String search = (query != null && !query.isBlank()) ? query.trim() : category;
        if (search != null && search.length() > 60) {
            search = search.substring(0, 60);
        }
        String normalizedSearch = normalizeSearchKeyword(search);

        List<Map<String, Object>> products = new ArrayList<>();
        for (ProductEntity p : productRepository
                .searchProducts(null, true, null, null, null, normalizedSearch, PageRequest.of(0, 5))
                .getContent()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", p.getId().toString());
            item.put("sku", p.getSku());
            item.put("name", p.getName());
            item.put("pricingMethod", p.getPricingMethod().name());
            item.put("priceUnit", p.getPriceUnit());
            item.put("sellingPrice", p.getSellingPrice());
            item.put("pricePerKg", p.getPricePerKg());
            item.put("pricePerSqft", p.getPricePerSqft());
            item.put("estimatedWeightKg", p.getEstimatedWeightKg());
            item.put("gstRatePercent", p.getGstRatePercent());
            products.add(item);
        }

        List<Map<String, Object>> materials = new ArrayList<>();
        for (MaterialEntity m : materialRepository
                .searchMaterials(null, true, normalizedSearch, PageRequest.of(0, 5))
                .getContent()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("code", m.getMaterialCode());
            item.put("name", m.getName());
            item.put("grade", m.getGrade());
            item.put("sellingRate", m.getSellingRate());
            item.put("sellingUnit", m.getSellingUnit());
            materials.add(item);
        }

        PricingOverviewResponse overview = pricingService.getOverview();
        List<Map<String, Object>> rules = overview.rules().stream().limit(8).map(AiQuotationAgentService::ruleSummary)
                .toList();
        List<Map<String, Object>> finishing = overview.finishingRates().stream().limit(6)
                .map(AiQuotationAgentService::finishSummary).toList();
        List<Map<String, Object>> labour = overview.labourRates().stream().limit(6)
                .map(AiQuotationAgentService::labourSummary).toList();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("products", products);
        out.put("materials", materials);
        out.put("pricingRules", rules);
        out.put("finishingRates", finishing);
        out.put("labourRates", labour);
        out.put("categoryBillingStandards", Map.of(
                "GRILL", "Kg",
                "STAIRCASE", "Step Rate",
                "COMPOUND_GATE", "Sq.ft. + Kg",
                "TRUSS_WORK", "Sq.ft. Rate + Kg"));
        return out;
    }

    private Map<String, Object> applySpecUpdates(
            Map<String, Object> args,
            AiEnquiryEntity enquiry,
            Map<String, Object> specs) {
        String categoryKey = stringArg(args, "categoryKey");
        String categoryName = stringArg(args, "productCategoryName");
        if (categoryKey != null) {
            applyCategoryKey(categoryKey.trim().toUpperCase(Locale.ROOT), enquiry, specs);
        } else if (categoryName != null) {
            inferCategoryFromText(categoryName, enquiry, specs);
        }

        BigDecimal widthFt = boundedDecimal(args.get("widthFt"), "0.5", "500");
        BigDecimal heightFt = boundedDecimal(args.get("heightFt"), "0.5", "500");
        if (widthFt != null)
            specs.put("widthFt", widthFt);
        if (heightFt != null)
            specs.put("heightFt", heightFt);

        Integer qty = boundedInt(args.get("quantity"), 1, 1000);
        if (qty != null)
            specs.put("quantity", qty);

        Integer steps = boundedInt(args.get("steps"), 1, 200);
        if (steps != null)
            specs.put("steps", steps);

        BigDecimal stepRate = boundedDecimal(args.get("stepRate"), "100", "100000");
        if (stepRate != null)
            specs.put("stepRate", stepRate);

        BigDecimal weightKg = boundedDecimal(args.get("estimatedWeightKg"), "0.5", "200000");
        if (weightKg != null)
            specs.put("estimatedWeightKg", weightKg);

        BigDecimal distanceKm = boundedDecimal(args.get("distanceKm"), "0", "2000");
        if (distanceKm != null)
            specs.put("distanceKm", distanceKm);

        String material = stringArg(args, "materialPreference");
        if (material != null)
            enquiry.setMaterialPreference(truncate(material, 120));

        String finish = stringArg(args, "finishingPreference");
        if (finish != null)
            enquiry.setFinishingPreference(truncate(finish, 150));

        Object install = args.get("installationRequired");
        if (install instanceof Boolean b)
            enquiry.setInstallationRequired(b);

        String location = stringArg(args, "deliveryLocationText");
        if (location != null)
            enquiry.setDeliveryLocationText(truncate(location, 255));

        syncMissingListAndStatus(enquiry, specs);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("updated", true);
        result.put("categoryName", enquiry.getProductCategoryName());
        result.put("extractedSpecs", new LinkedHashMap<>(specs));
        result.put("missingFields", computeMissingFields(enquiry, specs));
        return result;
    }

    private Map<String, Object> executeCalculateTool(
            Map<String, Object> args,
            AiEnquiryEntity enquiry,
            Map<String, Object> specs,
            QuoteCalculationResponse[] quoteHolder,
            Map<String, Object>[] stepHolder) {
        if (!args.isEmpty()) {
            applySpecUpdates(args, enquiry, specs);
        }

        String categoryKey = resolveCategoryKey(enquiry, specs);
        boolean isStaircase = "STAIRCASE".equals(categoryKey);
        boolean isGrill = "GRILL".equals(categoryKey);

        BigDecimal widthFt = decimalFromSpec(specs.get("widthFt"));
        BigDecimal heightFt = decimalFromSpec(specs.get("heightFt"));
        BigDecimal weightKg = decimalFromSpec(specs.get("estimatedWeightKg"));
        Integer stepsVal = intFromSpec(specs.get("steps"));
        BigDecimal qty = BigDecimal.valueOf(
                Math.max(1, intFromSpec(specs.get("quantity")) != null ? intFromSpec(specs.get("quantity")) : 1));
        BigDecimal distanceKm = decimalFromSpec(specs.get("distanceKm"));
        if (distanceKm == null) {
            distanceKm = DEFAULT_DISTANCE_KM;
        }
        String material = enquiry.getMaterialPreference() != null ? enquiry.getMaterialPreference() : "Mild Steel (MS)";
        boolean isSs = material.toLowerCase(Locale.ROOT).contains("ss")
                || material.toLowerCase(Locale.ROOT).contains("stainless");
        String finish = stringArg(args, "finishType") != null
                ? stringArg(args, "finishType")
                : (enquiry.getFinishingPreference() != null ? enquiry.getFinishingPreference() : "Red Oxide Primer");
        boolean install = Boolean.TRUE.equals(enquiry.getInstallationRequired());

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("categoryKey", categoryKey);
        out.put("billingMode", billingModeFor(categoryKey));

        // 1. Staircase Step Rate Calculation
        if (isStaircase && (stepsVal != null || (widthFt != null && heightFt != null))) {
            int effectiveSteps = stepsVal != null ? stepsVal : DEFAULT_STAIR_STEPS;
            BigDecimal stepRate = decimalFromSpec(specs.get("stepRate"));
            if (stepRate == null) {
                stepRate = isSs ? DEFAULT_STEP_RATE_SS : DEFAULT_STEP_RATE_MS;
            }
            Map<String, Object> stepQuote = calculateStepQuote(effectiveSteps, stepRate, qty, finish, install,
                    distanceKm, isSs);
            specs.put("stepQuote", stepQuote);
            stepHolder[0] = stepQuote;
            out.put("stepQuote", stepQuote);
            out.put("calculated", true);
        }

        // 2. Deterministic PricingService Calculation (Sq.ft. / Kg / Dual Comparison)
        BigDecimal calcWidth = widthFt;
        BigDecimal calcHeight = heightFt;
        if ((calcWidth == null || calcHeight == null) && weightKg != null && weightKg.compareTo(BigDecimal.ZERO) > 0) {
            // Estimate surface area internally solely for finishing/installation basis
            // without mutating extracted specs.
            BigDecimal factor = isSs ? new BigDecimal("3.20") : new BigDecimal("3.80");
            BigDecimal estArea = weightKg.divide(factor.multiply(qty), 2, RoundingMode.HALF_UP).max(BigDecimal.ONE);
            BigDecimal side = BigDecimal.valueOf(Math.sqrt(estArea.doubleValue())).setScale(2, RoundingMode.HALF_UP);
            calcWidth = side.max(new BigDecimal("1.0"));
            calcHeight = estArea.divide(calcWidth, 2, RoundingMode.HALF_UP).max(new BigDecimal("1.0"));
        }

        if (calcWidth != null && calcHeight != null) {
            String requestedMode = stringArg(args, "calculationMode");
            String mode;
            if (isGrill) {
                mode = "MATERIAL_BASED";
            } else if ("COMPOUND_GATE".equals(categoryKey) || "TRUSS_WORK".equals(categoryKey)) {
                mode = "BOTH";
            } else if (requestedMode != null && Set.of("AREA_BASED", "MATERIAL_BASED", "BOTH")
                    .contains(requestedMode.toUpperCase(Locale.ROOT))) {
                mode = requestedMode.toUpperCase(Locale.ROOT);
            } else {
                mode = "BOTH";
            }

            UUID matchedProductId = resolveProductId(enquiry, specs);
            QuoteCalculationResponse quote = pricingService.calculateDeterministicQuote(new QuoteCalculationRequest(
                    null,
                    calcWidth,
                    calcHeight,
                    qty,
                    material,
                    finish,
                    install,
                    distanceKm,
                    matchedProductId,
                    mode,
                    weightKg));
            quoteHolder[0] = quote;
            out.put("calculated", true);
            out.put("quote", quote);
        } else if (!Boolean.TRUE.equals(out.get("calculated"))) {
            out.put("calculated", false);
            out.put("reason", "Need dimensions (width x height in ft), weight in kg, or step count to calculate cost.");
        }

        syncMissingListAndStatus(enquiry, specs);
        out.put("missingFields", computeMissingFields(enquiry, specs));
        return out;
    }

    private Map<String, Object> calculateStepQuote(
            int stepsPerUnit,
            BigDecimal stepRate,
            BigDecimal qty,
            String finishType,
            boolean installationRequired,
            BigDecimal distanceKm,
            boolean isSs) {
        BigDecimal totalSteps = BigDecimal.valueOf(stepsPerUnit).multiply(qty).setScale(0, RoundingMode.HALF_UP);
        BigDecimal baseStepCost = totalSteps.multiply(stepRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal wastageCost = baseStepCost.multiply(DEFAULT_WASTAGE_PERCENT)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);

        BigDecimal approxAreaSqft = totalSteps.multiply(new BigDecimal("3.5")).setScale(2, RoundingMode.HALF_UP);
        BigDecimal finishRate = finishType.toLowerCase(Locale.ROOT).contains("powder")
                ? new BigDecimal("45.00")
                : (finishType.toLowerCase(Locale.ROOT).contains("mirror") ? new BigDecimal("60.00")
                        : new BigDecimal("22.00"));
        BigDecimal finishingCost = approxAreaSqft.multiply(finishRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal installationCost = installationRequired
                ? approxAreaSqft.multiply(new BigDecimal("55.00")).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal transportCost = distanceKm.compareTo(BigDecimal.ZERO) > 0
                ? new BigDecimal("600.00").add(distanceKm.multiply(new BigDecimal("28.00"))).setScale(2,
                        RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        BigDecimal subtotal = baseStepCost.add(wastageCost).add(finishingCost).add(installationCost).add(transportCost)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal gstAmount = subtotal.multiply(DEFAULT_GST_PERCENT)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = subtotal.add(gstAmount).setScale(2, RoundingMode.HALF_UP);

        Map<String, Object> sq = new LinkedHashMap<>();
        sq.put("stepsPerUnit", stepsPerUnit);
        sq.put("quantity", qty.intValue());
        sq.put("totalSteps", totalSteps.intValue());
        sq.put("stepRate", stepRate.setScale(2, RoundingMode.HALF_UP));
        sq.put("materialLabel", isSs ? "SS 304 Stainless Steel" : "Mild Steel (MS)");
        sq.put("baseStepCost", baseStepCost);
        sq.put("wastageCost", wastageCost);
        sq.put("finishingCost", finishingCost);
        sq.put("installationCost", installationCost);
        sq.put("transportCost", transportCost);
        sq.put("subtotalAmount", subtotal);
        sq.put("gstRatePercent", DEFAULT_GST_PERCENT);
        sq.put("gstAmount", gstAmount);
        sq.put("totalAmount", totalAmount);
        return sq;
    }

    public QuoteCalculationResponse recomputeQuoteFromSpecs(AiEnquiryEntity enquiry, Map<String, Object> specs) {
        QuoteCalculationResponse[] quoteHolder = new QuoteCalculationResponse[1];
        @SuppressWarnings("unchecked")
        Map<String, Object>[] stepHolder = new Map[1];
        executeCalculateTool(Map.of(), enquiry, specs, quoteHolder, stepHolder);
        return quoteHolder[0];
    }

    void extractDeterministicSpecs(String text, AiEnquiryEntity enquiry, Map<String, Object> specs) {
        String lower = text.toLowerCase(Locale.ROOT);

        Matcher dimMatcher = DIMENSION_PATTERN.matcher(text);
        if (dimMatcher.find()) {
            specs.put("widthFt", new BigDecimal(dimMatcher.group(1)));
            specs.put("heightFt", new BigDecimal(dimMatcher.group(2)));
        }

        Matcher qtyMatcher = QUANTITY_PATTERN.matcher(text);
        if (qtyMatcher.find()) {
            specs.put("quantity", Math.max(1, Math.min(1000, Integer.parseInt(qtyMatcher.group(1)))));
        } else if (!specs.containsKey("quantity")) {
            specs.put("quantity", 1);
        }

        Matcher stepsMatcher = STEPS_PATTERN.matcher(text);
        if (stepsMatcher.find()) {
            specs.put("steps", Math.max(1, Math.min(200, Integer.parseInt(stepsMatcher.group(1)))));
        }

        Matcher stepRateMatcher = STEP_RATE_PATTERN.matcher(text);
        if (stepRateMatcher.find()) {
            BigDecimal rate = boundedDecimal(stepRateMatcher.group(1), "100", "100000");
            if (rate != null) {
                specs.put("stepRate", rate);
            }
        }

        Matcher kgMatcher = WEIGHT_KG_PATTERN.matcher(text);
        if (kgMatcher.find()) {
            BigDecimal kg = boundedDecimal(kgMatcher.group(1), "0.5", "200000");
            if (kg != null) {
                specs.put("estimatedWeightKg", kg);
            }
        } else {
            Matcher tonMatcher = WEIGHT_TON_PATTERN.matcher(text);
            if (tonMatcher.find()) {
                BigDecimal tons = boundedDecimal(tonMatcher.group(1), "0.01", "200");
                if (tons != null) {
                    specs.put("estimatedWeightKg",
                            tons.multiply(new BigDecimal("1000")).setScale(2, RoundingMode.HALF_UP));
                }
            }
        }

        Matcher distMatcher = DISTANCE_PATTERN.matcher(text);
        if (distMatcher.find()) {
            BigDecimal dist = boundedDecimal(distMatcher.group(1), "0", "2000");
            if (dist != null) {
                specs.put("distanceKm", dist);
            }
        }

        inferCategoryFromText(lower, enquiry, specs);

        if (lower.contains("ss 304") || lower.contains("ss304") || lower.contains("stainless")
                || Pattern.compile("\\bss\\b").matcher(lower).find()) {
            enquiry.setMaterialPreference("SS 304 Stainless Steel");
        } else if (lower.contains("mild steel") || lower.contains("iron")
                || Pattern.compile("\\bms\\b").matcher(lower).find()) {
            enquiry.setMaterialPreference("Mild Steel (MS)");
        }

        if (lower.contains("powder"))
            enquiry.setFinishingPreference("Powder Coating");
        else if (lower.contains("mirror") || lower.contains("polish"))
            enquiry.setFinishingPreference("Mirror Polish");
        else if (lower.contains("pu") || lower.contains("epoxy"))
            enquiry.setFinishingPreference("Epoxy / PU Paint");
        else if (lower.contains("primer") || lower.contains("red oxide"))
            enquiry.setFinishingPreference("Red Oxide Primer");

        if (lower.contains("supply only") || lower.contains("no install") || lower.contains("without install")) {
            enquiry.setInstallationRequired(false);
        } else if (lower.contains("install") || lower.contains("fitting") || lower.contains("erection")) {
            enquiry.setInstallationRequired(true);
        }

        if (lower.contains("erode"))
            enquiry.setDeliveryLocationText("Erode, Tamil Nadu");
        else if (lower.contains("perundurai"))
            enquiry.setDeliveryLocationText("Perundurai, Tamil Nadu");
        else if (lower.contains("coimbatore"))
            enquiry.setDeliveryLocationText("Coimbatore, Tamil Nadu");
        else if (lower.contains("salem"))
            enquiry.setDeliveryLocationText("Salem, Tamil Nadu");
        else if (lower.contains("tiruppur"))
            enquiry.setDeliveryLocationText("Tiruppur, Tamil Nadu");
        else if (lower.contains("bhavani"))
            enquiry.setDeliveryLocationText("Bhavani, Tamil Nadu");
        else if (lower.contains("gobichettipalayam") || lower.contains("gobi"))
            enquiry.setDeliveryLocationText("Gobichettipalayam, Tamil Nadu");
        else if (lower.contains("namakkal"))
            enquiry.setDeliveryLocationText("Namakkal, Tamil Nadu");

        syncMissingListAndStatus(enquiry, specs);
    }

    private void inferCategoryFromText(String text, AiEnquiryEntity enquiry, Map<String, Object> specs) {
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("compound") || lower.contains("gate")) {
            applyCategoryKey("COMPOUND_GATE", enquiry, specs);
        } else if (lower.contains("grill")) {
            applyCategoryKey("GRILL", enquiry, specs);
        } else if (lower.contains("railing")) {
            applyCategoryKey("RAILING", enquiry, specs);
        } else if (lower.contains("stair") || lower.contains("padigal") || lower.contains("padi")) {
            applyCategoryKey("STAIRCASE", enquiry, specs);
        } else if (lower.contains("truss") || lower.contains("shed") || lower.contains("roof")) {
            applyCategoryKey("TRUSS_WORK", enquiry, specs);
        } else if (lower.contains("window")) {
            applyCategoryKey("WINDOW", enquiry, specs);
        }
    }

    private void applyCategoryKey(String key, AiEnquiryEntity enquiry, Map<String, Object> specs) {
        switch (key) {
            case "GRILL" -> {
                enquiry.setProductCategoryName("Safety Grill (Kg)");
                specs.put("categoryKey", "GRILL");
                specs.put("billingMode", "Kg");
            }
            case "STAIRCASE" -> {
                enquiry.setProductCategoryName("Steel Staircase (Step Rate)");
                specs.put("categoryKey", "STAIRCASE");
                specs.put("billingMode", "Step Rate");
            }
            case "COMPOUND_GATE" -> {
                enquiry.setProductCategoryName("Compound Gate (Sq.ft. + Kg)");
                specs.put("categoryKey", "COMPOUND_GATE");
                specs.put("billingMode", "Sq.ft. + Kg");
            }
            case "TRUSS_WORK" -> {
                enquiry.setProductCategoryName("Truss Work / Steel Shed (Sq.ft. Rate + Kg)");
                specs.put("categoryKey", "TRUSS_WORK");
                specs.put("billingMode", "Sq.ft. Rate + Kg");
            }
            case "WINDOW" -> {
                enquiry.setProductCategoryName("Steel Window");
                specs.put("categoryKey", "WINDOW");
                specs.put("billingMode", "Sq.ft. / Kg");
            }
            case "RAILING" -> {
                enquiry.setProductCategoryName("Staircase Railing");
                specs.put("categoryKey", "RAILING");
                specs.put("billingMode", "Running Ft / Sq.ft. + Kg");
            }
            default -> {
                if (enquiry.getProductCategoryName() == null) {
                    enquiry.setProductCategoryName("Custom Steel Fabrication");
                }
                specs.putIfAbsent("categoryKey", "GENERAL");
                specs.putIfAbsent("billingMode", "Sq.ft. + Kg");
            }
        }
    }

    public List<String> computeMissingFields(AiEnquiryEntity enquiry, Map<String, Object> specs) {
        List<String> missing = new ArrayList<>();
        String catKey = resolveCategoryKey(enquiry, specs);
        if (enquiry.getProductCategoryName() == null) {
            missing.add("Product Category");
        }
        if ("STAIRCASE".equals(catKey)) {
            if (!specs.containsKey("steps") && (!specs.containsKey("widthFt") || !specs.containsKey("heightFt"))) {
                missing.add("Number of Steps");
            }
        } else if ("GRILL".equals(catKey)) {
            if (!specs.containsKey("estimatedWeightKg")
                    && (!specs.containsKey("widthFt") || !specs.containsKey("heightFt"))) {
                missing.add("Weight (Kg) or Dimensions (W x H ft)");
            }
        } else if ((!specs.containsKey("widthFt") || !specs.containsKey("heightFt"))
                && !specs.containsKey("estimatedWeightKg")) {
            missing.add("Dimensions (Width x Height in ft)");
        }
        if (enquiry.getMaterialPreference() == null)
            missing.add("Material (MS or SS 304)");
        if (enquiry.getFinishingPreference() == null)
            missing.add("Finish (Powder Coating / Primer)");
        if (enquiry.getDeliveryLocationText() == null)
            missing.add("Delivery Location");
        return missing;
    }

    private void syncMissingListAndStatus(AiEnquiryEntity enquiry, Map<String, Object> specs) {
        if (computeMissingFields(enquiry, specs).isEmpty()) {
            enquiry.setStatus(EnquiryStatus.READY_FOR_PRICING);
        }
    }

    private String buildDeterministicReply(
            AiEnquiryEntity enquiry,
            Map<String, Object> specs,
            List<String> missing,
            QuoteCalculationResponse quote,
            Map<String, Object> stepQuote,
            boolean fromGeminiFallbackText) {
        StringBuilder sb = new StringBuilder();
        sb.append("Captured specs for ").append(enquiry.getEnquiryNumber()).append(":\n");
        if (enquiry.getProductCategoryName() != null) {
            sb.append("• Category: ").append(enquiry.getProductCategoryName()).append("\n");
        }
        if (specs.containsKey("widthFt") && specs.containsKey("heightFt")) {
            sb.append("• Size: ").append(specs.get("widthFt")).append("ft x ").append(specs.get("heightFt"))
                    .append("ft (Qty ").append(specs.getOrDefault("quantity", 1)).append(")\n");
        }
        if (specs.containsKey("steps")) {
            sb.append("• Steps: ").append(specs.get("steps")).append(" steps\n");
        }
        if (specs.containsKey("estimatedWeightKg")) {
            sb.append("• Weight: ").append(specs.get("estimatedWeightKg")).append(" kg\n");
        }
        if (enquiry.getMaterialPreference() != null) {
            sb.append("• Material: ").append(enquiry.getMaterialPreference()).append("\n");
        }
        if (enquiry.getFinishingPreference() != null) {
            sb.append("• Finish: ").append(enquiry.getFinishingPreference()).append("\n");
        }

        if (stepQuote != null) {
            sb.append("\nStaircase Step-Rate Estimate (incl. 18% GST):\n");
            sb.append("• ").append(stepQuote.get("totalSteps")).append(" steps @ ₹").append(stepQuote.get("stepRate"))
                    .append("/step = ₹").append(stepQuote.get("baseStepCost")).append("\n");
            sb.append("• Finishing + Wastage + Transport + Install = ₹")
                    .append(sumDecimals(
                            stepQuote.get("finishingCost"),
                            stepQuote.get("wastageCost"),
                            stepQuote.get("transportCost"),
                            stepQuote.get("installationCost")))
                    .append("\n");
            sb.append("• GST (18%): ₹").append(stepQuote.get("gstAmount")).append("\n");
            sb.append("• Total Step-Rate Estimate: ₹").append(stepQuote.get("totalAmount")).append("\n");
        } else if (quote != null) {
            String catKey = resolveCategoryKey(enquiry, specs);
            sb.append("\nDeterministic Cost Estimate (").append(billingModeFor(catKey)).append(", incl. ")
                    .append(quote.gstRatePercent()).append("% GST):\n");
            if ("GRILL".equals(catKey)) {
                sb.append("• Weight-Based Cost: ").append(quote.estimatedWeightKg()).append(" kg @ ₹")
                        .append(quote.ratePerKg()).append("/kg = ₹").append(quote.weightBasedCost()).append("\n");
            } else {
                sb.append("• Sq.ft. Mode Total: ₹").append(quote.dualComparisonTotalArea())
                        .append(" (").append(quote.totalAreaSqft()).append(" sq.ft. @ ₹")
                        .append(quote.areaRatePerSqft()).append(")\n");
                sb.append("• Kg Weight Mode Total: ₹").append(quote.dualComparisonTotalWeight())
                        .append(" (").append(quote.estimatedWeightKg()).append(" kg @ ₹").append(quote.ratePerKg())
                        .append("/kg)\n");
            }
            sb.append("• Finishing: ₹").append(quote.finishingCost())
                    .append(" | Installation: ₹").append(quote.installationCost())
                    .append(" | Transport: ₹").append(quote.transportCost()).append("\n");
            sb.append("• GST (").append(quote.gstRatePercent()).append("%): ₹").append(quote.gstAmount()).append("\n");
            sb.append("• Estimated Total: ₹").append(quote.totalAmount()).append("\n");
        }

        if (!missing.isEmpty()) {
            sb.append("\nTo refine your quotation, please share: ").append(String.join(", ", missing)).append(".");
        } else {
            sb.append("\nAll core specifications are complete and ready for Manager review.");
        }
        if (fromGeminiFallbackText) {
            sb.append(" (Calculated using deterministic workshop rates.)");
        }
        return sb.toString().trim();
    }

    private UUID resolveProductId(AiEnquiryEntity enquiry, Map<String, Object> specs) {
        Object idObj = specs.get("matchedProductId");
        if (idObj instanceof String s && !s.isBlank()) {
            try {
                return UUID.fromString(s);
            } catch (IllegalArgumentException ignored) {
                // Ignore invalid UUID
            }
        }
        return null;
    }

    private static String resolveCategoryKey(AiEnquiryEntity enquiry, Map<String, Object> specs) {
        Object keyObj = specs.get("categoryKey");
        if (keyObj instanceof String s && !s.isBlank()) {
            return s.toUpperCase(Locale.ROOT);
        }
        String name = enquiry.getProductCategoryName() != null
                ? enquiry.getProductCategoryName().toLowerCase(Locale.ROOT)
                : "";
        if (name.contains("grill"))
            return "GRILL";
        if (name.contains("stair") && !name.contains("railing"))
            return "STAIRCASE";
        if (name.contains("compound") || name.contains("gate"))
            return "COMPOUND_GATE";
        if (name.contains("truss") || name.contains("shed"))
            return "TRUSS_WORK";
        if (name.contains("window"))
            return "WINDOW";
        if (name.contains("railing"))
            return "RAILING";
        return "GENERAL";
    }

    private static String billingModeFor(String categoryKey) {
        return switch (categoryKey) {
            case "GRILL" -> "Kg";
            case "STAIRCASE" -> "Step Rate";
            case "COMPOUND_GATE" -> "Sq.ft. + Kg";
            case "TRUSS_WORK" -> "Sq.ft. Rate + Kg";
            default -> "Sq.ft. + Kg";
        };
    }

    private static String normalizeSearchKeyword(String raw) {
        if (raw == null || raw.isBlank())
            return null;
        String lower = raw.toLowerCase(Locale.ROOT);
        if (lower.contains("grill"))
            return "grill";
        if (lower.contains("stair"))
            return "stair";
        if (lower.contains("truss") || lower.contains("shed"))
            return "truss";
        if (lower.contains("gate"))
            return "gate";
        if (lower.contains("window"))
            return "window";
        if (lower.contains("railing"))
            return "railing";
        return raw.length() > 24 ? null : raw;
    }

    private static Map<String, Object> ruleSummary(PricingRuleResponse r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", r.ruleCode());
        m.put("name", r.ruleName());
        m.put("pricingMethod", r.pricingMethod());
        m.put("areaRatePerSqft", r.areaRatePerSqft());
        m.put("gstRatePercent", r.gstRatePercent());
        return m;
    }

    private static Map<String, Object> finishSummary(FinishingRateResponse f) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("finishType", f.finishType());
        m.put("rateUnit", f.rateUnit());
        m.put("rateAmount", f.rateAmount());
        return m;
    }

    private static Map<String, Object> labourSummary(LabourRateResponse l) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("operationType", l.operationType());
        m.put("description", l.description());
        m.put("rateUnit", l.rateUnit());
        m.put("rateAmount", l.rateAmount());
        return m;
    }

    private static BigDecimal sumDecimals(Object... values) {
        BigDecimal total = BigDecimal.ZERO;
        for (Object v : values) {
            BigDecimal d = decimalFromSpec(v);
            if (d != null)
                total = total.add(d);
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    private static String stringArg(Map<String, Object> args, String key) {
        Object val = args.get(key);
        if (val == null)
            return null;
        String s = val.toString().trim();
        return s.isEmpty() ? null : s;
    }

    private static BigDecimal decimalFromSpec(Object val) {
        if (val == null)
            return null;
        if (val instanceof BigDecimal bd)
            return bd;
        if (val instanceof Number n)
            return BigDecimal.valueOf(n.doubleValue());
        try {
            return new BigDecimal(val.toString().trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static Integer intFromSpec(Object val) {
        BigDecimal d = decimalFromSpec(val);
        return d == null ? null : d.intValue();
    }

    private static BigDecimal boundedDecimal(Object val, String min, String max) {
        BigDecimal d = decimalFromSpec(val);
        if (d == null)
            return null;
        BigDecimal minBd = new BigDecimal(min);
        BigDecimal maxBd = new BigDecimal(max);
        if (d.compareTo(minBd) < 0 || d.compareTo(maxBd) > 0)
            return null;
        return d.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros();
    }

    private static Integer boundedInt(Object val, int min, int max) {
        Integer i = intFromSpec(val);
        if (i == null || i < min || i > max)
            return null;
        return i;
    }

    private static String truncate(String val, int maxLen) {
        return val.length() <= maxLen ? val : val.substring(0, maxLen);
    }

    private static String truncateModelName(String name) {
        return truncate(name, 80);
    }
}
