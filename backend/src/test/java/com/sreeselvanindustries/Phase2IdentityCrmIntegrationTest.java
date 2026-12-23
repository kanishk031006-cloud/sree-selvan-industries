package com.sreeselvanindustries;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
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
class Phase2IdentityCrmIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RoleRepository roleRepository;

    @BeforeEach
    void ensureBaseRoles() {
        for (String code : List.of("OWNER", "ADMIN", "MANAGER", "PRODUCTION_SUPERVISOR", "EMPLOYEE", "CUSTOMER")) {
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
    void fullPhase2BootstrapStaffAndGuestLinkingFlow() throws Exception {
        // 1. Bootstrap status & initial Owner creation
        MvcResult statusResult = mockMvc.perform(get("/api/v1/auth/bootstrap-status"))
                .andExpect(status().isOk())
                .andReturn();
        boolean alreadyBootstrapped = objectMapper.readTree(statusResult.getResponse().getContentAsString())
                .path("data").path("ownerBootstrapped").asBoolean();

        String ownerToken;
        if (!alreadyBootstrapped) {
            MvcResult ownerRes = mockMvc.perform(post("/api/v1/auth/bootstrap-owner")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "fullName", "Selvan Owner",
                                    "phone", "9842211001",
                                    "email", "owner@sreeselvan.test",
                                    "password", "OwnerPass#2026"
                            ))))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.accessToken", notNullValue()))
                    .andReturn();
            ownerToken = extractToken(ownerRes);
        } else {
            MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "identifier", "owner@sreeselvan.test",
                                    "password", "OwnerPass#2026"
                            ))))
                    .andExpect(status().isOk())
                    .andReturn();
            ownerToken = extractToken(loginRes);
        }

        // 2. Owner provisions a Production Supervisor + Employee profile
        MvcResult staffRes = mockMvc.perform(post("/api/v1/users/staff")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Karthik Supervisor",
                                "phone", "9842211002",
                                "email", "karthik@sreeselvan.test",
                                "password", "StaffPass#2026",
                                "roleCodes", List.of("PRODUCTION_SUPERVISOR"),
                                "createEmployeeProfile", true,
                                "designation", "Shop Floor Supervisor",
                                "department", "Welding"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.employeeCode", notNullValue()))
                .andReturn();
        String supervisorEmployeeId = objectMapper.readTree(staffRes.getResponse().getContentAsString())
                .path("data").path("employeeId").asText();

        MvcResult supervisorLoginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", "karthik@sreeselvan.test",
                                "password", "StaffPass#2026"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String supervisorToken = extractToken(supervisorLoginRes);

        mockMvc.perform(get("/api/v1/employees")
                        .header("Authorization", "Bearer " + supervisorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", greaterThanOrEqualTo(1)));

        mockMvc.perform(get("/api/v1/employees/" + supervisorEmployeeId)
                        .header("Authorization", "Bearer " + supervisorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id", is(supervisorEmployeeId)));

        mockMvc.perform(get("/api/v1/inventory/materials")
                        .header("Authorization", "Bearer " + supervisorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)));

        mockMvc.perform(get("/api/v1/employees")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", greaterThanOrEqualTo(1)));

        // Non-OWNER staff cannot create staff login accounts
        mockMvc.perform(post("/api/v1/users/staff")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Unauthorized Staff",
                                "phone", "9842211099",
                                "email", "unauth@sreeselvan.test",
                                "password", "StaffPass#2026",
                                "roleCodes", List.of("EMPLOYEE")
                        ))))
                .andExpect(status().isForbidden());

        // 3. Public guest enquiry submitted for phone 9842211009
        mockMvc.perform(post("/api/v1/customers/guest-enquiry")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Ramesh Contractor",
                                "phone", "9842211009",
                                "customerType", "BUSINESS",
                                "businessName", "Ramesh Builders",
                                "productCategoryName", "Heavy Steel Gate",
                                "requirementMessage", "Need 18ft motorized sliding gate in Erode"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.enquiryNumber", notNullValue()));

        // 4. Customer registers with the same phone & sees 1 unlinked guest match
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "customerType", "BUSINESS",
                                "fullName", "Ramesh Contractor",
                                "businessName", "Ramesh Builders",
                                "phone", "9842211009",
                                "email", "ramesh@builders.test",
                                "password", "CustomerPass#2026",
                                "addressLine1", "12 Perundurai Road",
                                "city", "Erode",
                                "state", "Tamil Nadu",
                                "postalCode", "638001"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.user.unlinkedGuestMatchesCount", is(1)))
                .andReturn();
        String customerToken = extractToken(regRes);

        // 5. Issue OTP & confirm guest linking
        MvcResult otpRes = mockMvc.perform(post("/api/v1/auth/guest-link/challenge")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.devPreviewCode", notNullValue()))
                .andReturn();
        String otp = objectMapper.readTree(otpRes.getResponse().getContentAsString())
                .path("data").path("devPreviewCode").asText();

        mockMvc.perform(post("/api/v1/auth/guest-link/confirm")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("otpCode", otp))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.linkedGuestCustomerCount", is(1)))
                .andExpect(jsonPath("$.data.transferredEnquiriesCount", is(1)));

        // 6. Customer creates a project workspace
        mockMvc.perform(post("/api/v1/projects")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectName", "Perundurai Warehouse Phase 1",
                                "projectType", "Industrial Shed",
                                "siteEngineer", "Senthil",
                                "sitePhone", "9842211099"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.projectCode", notNullValue()));

        // 7. Public completed projects showcase endpoint works without auth
        mockMvc.perform(get("/api/v1/projects/showcase"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)));

        // 9. MongoDB form viewer endpoints
        mockMvc.perform(get("/api/v1/forms"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/steal/form"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/forms")
                        .header("Authorization", "Bearer " + supervisorToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/forms")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.connectionUri").doesNotExist())
                .andExpect(jsonPath("$.data.database", is("steal")))
                .andExpect(jsonPath("$.data.collection", is("form")));

        mockMvc.perform(get("/steal/form")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk());

        // 10. Admin login SMS alert endpoint processes alert for 9488158521
        mockMvc.perform(post("/api/v1/auth/admin-login-alert"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maskedPhone", is("******8521")));
    }

    private String extractToken(MvcResult result) throws Exception {
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("accessToken").asText();
    }
}
