package com.sreeselvanindustries.aiquotation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sreeselvanindustries.aiquotation.AiQuotationAgentService.AgentOutcome;
import com.sreeselvanindustries.config.AppProperties;
import com.sreeselvanindustries.inventory.MaterialRepository;
import com.sreeselvanindustries.pricing.PricingDtos.PricingOverviewResponse;
import com.sreeselvanindustries.pricing.PricingDtos.QuoteCalculationRequest;
import com.sreeselvanindustries.pricing.PricingDtos.QuoteCalculationResponse;
import com.sreeselvanindustries.pricing.PricingService;
import com.sreeselvanindustries.products.ProductRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;

class AiQuotationAgentServiceTest {

    private ObjectMapper objectMapper;
    private PricingService pricingService;
    private ProductRepository productRepository;
    private MaterialRepository materialRepository;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        pricingService = mock(PricingService.class);
        productRepository = mock(ProductRepository.class);
        materialRepository = mock(MaterialRepository.class);

        when(productRepository.searchProducts(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of()));
        when(materialRepository.searchMaterials(any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of()));
        when(pricingService.getOverview())
                .thenReturn(new PricingOverviewResponse(List.of(), List.of(), List.of(), List.of()));
        when(pricingService.calculateDeterministicQuote(any(QuoteCalculationRequest.class)))
                .thenAnswer(inv -> {
                    QuoteCalculationRequest req = inv.getArgument(0);
                    BigDecimal area = req.widthFt().multiply(req.heightFt()).multiply(req.quantity());
                    BigDecimal weight = req.estimatedWeightKg() != null ? req.estimatedWeightKg() : area.multiply(new BigDecimal("3.8"));
                    BigDecimal kgCost = weight.multiply(new BigDecimal("115.00"));
                    BigDecimal areaCost = area.multiply(new BigDecimal("420.00"));
                    boolean useKg = "MATERIAL_BASED".equalsIgnoreCase(req.calculationMode());
                    BigDecimal base = useKg ? kgCost : areaCost;
                    BigDecimal gst = base.multiply(new BigDecimal("0.18"));
                    return new QuoteCalculationResponse(
                            req.widthFt().multiply(req.heightFt()),
                            area,
                            new BigDecimal("420.00"),
                            base,
                            new BigDecimal("1000.00"),
                            BigDecimal.ZERO,
                            BigDecimal.ZERO,
                            new BigDecimal("1020.00"),
                            base,
                            new BigDecimal("18.00"),
                            gst,
                            base.add(gst),
                            weight,
                            new BigDecimal("115.00"),
                            kgCost,
                            areaCost,
                            areaCost.multiply(new BigDecimal("1.18")),
                            kgCost.multiply(new BigDecimal("1.18")),
                            req.calculationMode()
                    );
                });
    }

    private AppProperties propsWithKey(String apiKey) {
        return new AppProperties(
                new AppProperties.Company("Sree Selvan Industries", "Smart Steel Fabrication", "Erode", "INR"),
                new AppProperties.Security(
                        new AppProperties.Jwt("test-secret", 900000, 604800000),
                        new AppProperties.Cors(List.of("http://localhost:5173"))
                ),
                new AppProperties.Ai("gemini", apiKey, "gemini-2.5-flash")
        );
    }

    @Test
    void runsGeminiToolCallingLoopAndReturnsGroundedOutcome() throws Exception {
        AtomicInteger callCount = new AtomicInteger();
        List<String> capturedPayloads = new ArrayList<>();

        AiQuotationAgentService agent = new AiQuotationAgentService(
                propsWithKey("dummy-test-key"),
                pricingService,
                productRepository,
                materialRepository,
                objectMapper,
                (model, apiKey, requestJson) -> {
                    capturedPayloads.add(requestJson);
                    if (callCount.getAndIncrement() == 0) {
                        return """
                                {
                                  "candidates": [{
                                    "content": {
                                      "role": "model",
                                      "parts": [
                                        {
                                          "functionCall": {
                                            "id": "call_spec_1",
                                            "name": "update_enquiry_specs",
                                            "args": {
                                              "categoryKey": "STAIRCASE",
                                              "steps": 14,
                                              "materialPreference": "Mild Steel (MS)",
                                              "finishingPreference": "Powder Coating",
                                              "installationRequired": true,
                                              "deliveryLocationText": "Erode, Tamil Nadu"
                                            }
                                          }
                                        },
                                        {
                                          "functionCall": {
                                            "id": "call_calc_2",
                                            "name": "calculate_fabrication_cost",
                                            "args": {
                                              "categoryKey": "STAIRCASE",
                                              "steps": 14
                                            }
                                          }
                                        }
                                      ]
                                    }
                                  }]
                                }
                                """;
                    }
                    return """
                            {
                              "candidates": [{
                                "content": {
                                  "role": "model",
                                  "parts": [{
                                    "text": "Estimated 14-step MS staircase calculated using workshop Step Rate pricing."
                                  }]
                                }
                              }]
                            }
                            """;
                }
        );

        AiEnquiryEntity enquiry = new AiEnquiryEntity();
        enquiry.setEnquiryNumber("ENQ-TEST-1");
        Map<String, Object> specs = new LinkedHashMap<>();

        AgentOutcome outcome = agent.runAgent(enquiry, List.of(), "Need a 14-step MS staircase in Erode", specs);

        assertEquals("GEMINI_AGENT", outcome.agentMode());
        assertEquals("gemini-2.5-flash (agent)", outcome.modelName());
        assertTrue(outcome.toolsUsed().contains(AiQuotationAgentService.TOOL_UPDATE_SPECS));
        assertTrue(outcome.toolsUsed().contains(AiQuotationAgentService.TOOL_CALCULATE_COST));
        assertNotNull(outcome.stepQuote());
        assertEquals(14, outcome.stepQuote().get("totalSteps"));
        assertTrue(outcome.replyText().contains("14-step MS staircase"));

        // Second Gemini turn must send role="user" functionResponse parts echoing call IDs and computed stepQuote
        JsonNode secondTurn = objectMapper.readTree(capturedPayloads.get(1));
        JsonNode functionTurn = secondTurn.path("contents").get(secondTurn.path("contents").size() - 1);
        assertEquals("user", functionTurn.path("role").asText());
        assertEquals("call_spec_1", functionTurn.path("parts").get(0).path("functionResponse").path("id").asText());
        assertEquals("call_calc_2", functionTurn.path("parts").get(1).path("functionResponse").path("id").asText());
        assertTrue(secondTurn.toString().contains("functionResponse"));
        assertTrue(secondTurn.toString().contains("\"baseStepCost\":48300"));
    }

    @Test
    void fallsBackToDeterministicAgentWhenGeminiErrors() {
        AiQuotationAgentService agent = new AiQuotationAgentService(
                propsWithKey("dummy-test-key"),
                pricingService,
                productRepository,
                materialRepository,
                objectMapper,
                (model, apiKey, requestJson) -> {
                    throw new IllegalStateException("Gemini API returned HTTP 503");
                }
        );

        AiEnquiryEntity enquiry = new AiEnquiryEntity();
        enquiry.setEnquiryNumber("ENQ-TEST-2");
        Map<String, Object> specs = new LinkedHashMap<>();

        AgentOutcome outcome = agent.runAgent(
                enquiry,
                List.of(),
                "Need MS safety grill 120 kg with red oxide primer in Erode",
                specs
        );

        assertEquals("DETERMINISTIC_AGENT", outcome.agentMode());
        assertEquals("ssi-deterministic-agent-v2", outcome.modelName());
        assertEquals("Safety Grill (Kg)", enquiry.getProductCategoryName());
        assertNotNull(outcome.estimatedQuote());
        assertEquals("MATERIAL_BASED", outcome.estimatedQuote().appliedCalculationMode());
        assertEquals(0, outcome.estimatedQuote().estimatedWeightKg().compareTo(new BigDecimal("120")));
    }

    @Test
    void parsesStaircaseStepsAndCustomStepRateAndTrussTonsDeterministically() {
        AiQuotationAgentService agent = new AiQuotationAgentService(
                propsWithKey(""),
                pricingService,
                productRepository,
                materialRepository,
                objectMapper,
                (model, apiKey, requestJson) -> {
                    throw new AssertionError("Should not invoke Gemini when API key is blank");
                }
        );

        AiEnquiryEntity stairEnquiry = new AiEnquiryEntity();
        stairEnquiry.setEnquiryNumber("ENQ-STAIR");
        Map<String, Object> stairSpecs = new LinkedHashMap<>();
        AgentOutcome stairOutcome = agent.runAgent(
                stairEnquiry,
                List.of(),
                "Need 15 steps MS staircase @ 3200 per step with primer in Erode",
                stairSpecs
        );
        assertEquals("Steel Staircase (Step Rate)", stairEnquiry.getProductCategoryName());
        assertNotNull(stairOutcome.stepQuote());
        assertEquals(15, stairOutcome.stepQuote().get("totalSteps"));
        assertEquals(0, ((BigDecimal) stairOutcome.stepQuote().get("baseStepCost")).compareTo(new BigDecimal("48000.00")));

        AiEnquiryEntity trussEnquiry = new AiEnquiryEntity();
        trussEnquiry.setEnquiryNumber("ENQ-TRUSS");
        Map<String, Object> trussSpecs = new LinkedHashMap<>();
        AgentOutcome trussOutcome = agent.runAgent(
                trussEnquiry,
                List.of(),
                "Need 30x20 ft roof truss work 1.2 tons MS primer 25 km Erode",
                trussSpecs
        );
        assertEquals("Truss Work / Steel Shed (Sq.ft. Rate + Kg)", trussEnquiry.getProductCategoryName());
        assertNotNull(trussOutcome.estimatedQuote());
        assertEquals("BOTH", trussOutcome.estimatedQuote().appliedCalculationMode());
        assertEquals(0, trussOutcome.estimatedQuote().estimatedWeightKg().compareTo(new BigDecimal("1200")));
    }
}
