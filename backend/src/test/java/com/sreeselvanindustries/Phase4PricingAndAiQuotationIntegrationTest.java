package com.sreeselvanindustries;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sreeselvanindustries.users.RoleEntity;
import com.sreeselvanindustries.users.RoleRepository;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase4PricingAndAiQuotationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RoleRepository roleRepository;

    @BeforeEach
    void ensureRoles() {
        for (String code : List.of("OWNER", "ADMIN", "MANAGER", "CUSTOMER")) {
            if (roleRepository.findByCode(code).isEmpty()) {
                RoleEntity role = new RoleEntity();
                role.setCode(code);
                role.setName(code);
                role.setSystem(true);
                roleRepository.save(role);
            }
        }
    }

    @Test
    void deterministicCalculatorAndAiEnquiryConversationFlow() throws Exception {
        // 1. Public agent status & deterministic quote calculator
        mockMvc.perform(get("/api/v1/ai-quotations/agent-status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enabled", is(true)))
                .andExpect(jsonPath("$.data.tools.length()", is(3)));

        mockMvc.perform(post("/api/v1/pricing/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "widthFt", 14.0,
                                "heightFt", 6.5,
                                "quantity", 1,
                                "materialPreference", "Mild Steel (MS)",
                                "finishType", "Powder Coating",
                                "installationRequired", true,
                                "distanceKm", 18.0
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalAreaSqft", is(91.0)))
                .andExpect(jsonPath("$.data.totalAmount", greaterThan(40000.0)));

        // 2. Public AI enquiry start extracts specs & calculates estimate
        MvcResult startRes = mockMvc.perform(post("/api/v1/ai-quotations/enquiries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Anand Kumar",
                                "phone", "9842277001",
                                "message", "Need a 12x6 ft MS sliding gate with powder coating and installation in Erode"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.enquiry.enquiryNumber", notNullValue()))
                .andExpect(jsonPath("$.data.enquiry.status", is("READY_FOR_PRICING")))
                .andExpect(jsonPath("$.data.estimatedQuote.totalAmount", greaterThan(20000.0)))
                .andReturn();

        String enquiryId = objectMapper.readTree(startRes.getResponse().getContentAsString())
                .path("data").path("enquiry").path("id").asText();

        // 3. Follow-up message updates specs
        mockMvc.perform(post("/api/v1/ai-quotations/enquiries/" + enquiryId + "/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "message", "Make it 14x7 ft instead"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.estimatedQuote.totalAreaSqft", is(98.0)));

        // 4. Owner validates enquiry, fetches thread, and checks pricing rule validation
        String ownerToken = obtainOwnerToken();
        mockMvc.perform(patch("/api/v1/ai-quotations/enquiries/" + enquiryId + "/validate")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.specValidated", is(true)));

        mockMvc.perform(get("/api/v1/ai-quotations/enquiries/" + enquiryId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enquiry.id", is(enquiryId)));

        mockMvc.perform(post("/api/v1/pricing/rules")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "ruleCode", "INVALID-RULE-P4",
                                "ruleName", "Invalid Method Test",
                                "pricingMethod", "UNSUPPORTED_METHOD",
                                "areaRatePerSqft", 450.0
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)));

        mockMvc.perform(post("/api/v1/pricing/rules")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "ruleCode", "GATE-STD-P4",
                                "ruleName", "Standard Gate Area Rate",
                                "pricingMethod", "AREA_BASED",
                                "areaRatePerSqft", 450.0
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.pricingMethod", is("AREA_BASED")));

        // 5. Category extraction reflects Grill (Kg), Staircase (Step Rate), Compound Gate (Sq.ft. + Kg), Truss Work
        mockMvc.perform(post("/api/v1/ai-quotations/enquiries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Anand Kumar",
                                "phone", "9842277001",
                                "message", "Need a 12x4 ft MS staircase in Erode"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.enquiry.productCategoryName", is("Steel Staircase (Step Rate)")));

        mockMvc.perform(post("/api/v1/ai-quotations/enquiries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Anand Kumar",
                                "phone", "9842277001",
                                "message", "Need a 5x4 ft MS safety grill in Erode"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.enquiry.productCategoryName", is("Safety Grill (Kg)")));
    }

    private String obtainOwnerToken() throws Exception {
        MvcResult statusResult = mockMvc.perform(get("/api/v1/auth/bootstrap-status"))
                .andExpect(status().isOk())
                .andReturn();
        boolean alreadyBootstrapped = objectMapper.readTree(statusResult.getResponse().getContentAsString())
                .path("data").path("ownerBootstrapped").asBoolean();

        MvcResult authRes;
        if (!alreadyBootstrapped) {
            authRes = mockMvc.perform(post("/api/v1/auth/bootstrap-owner")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "fullName", "Selvan Owner",
                                    "phone", "9842211001",
                                    "email", "owner@sreeselvan.test",
                                    "password", "OwnerPass#2026"
                            ))))
                    .andExpect(status().isCreated())
                    .andReturn();
        } else {
            authRes = mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "identifier", "owner@sreeselvan.test",
                                    "password", "OwnerPass#2026"
                            ))))
                    .andExpect(status().isOk())
                    .andReturn();
        }
        return objectMapper.readTree(authRes.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();
    }
}
