package com.sreeselvanindustries;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
class Phase5To8FullWorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RoleRepository roleRepository;

    @BeforeEach
    void ensureRoles() {
        for (String code : List.of("OWNER", "ADMIN", "MANAGER", "ACCOUNTANT", "STOREKEEPER", "PRODUCTION_SUPERVISOR", "EMPLOYEE", "CUSTOMER")) {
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
    void endToEndQuotationOrderProductionInvoicePaymentDeliveryFlow() throws Exception {
        String ownerToken = obtainOwnerToken();

        // 1. Register Customer & Employee
        MvcResult custReg = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Prakash Steel Customer",
                                "phone", "9842288001",
                                "email", "prakash.flow@test.local",
                                "password", "CustPass#2026",
                                "customerType", "BUSINESS",
                                "businessName", "Prakash Mills",
                                "addressLine1", "45 Nasiyanur Road",
                                "city", "Erode",
                                "state", "Tamil Nadu",
                                "postalCode", "638011"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode custJson = objectMapper.readTree(custReg.getResponse().getContentAsString()).path("data");
        String customerToken = custJson.path("accessToken").asText();
        String customerId = custJson.path("user").path("customerId").asText();

        MvcResult empReg = mockMvc.perform(post("/api/v1/users/staff")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Velmurugan Welder",
                                "phone", "9842288002",
                                "email", "vel.flow@test.local",
                                "password", "EmpPass#2026",
                                "roleCodes", List.of("EMPLOYEE"),
                                "createEmployeeProfile", true,
                                "designation", "Senior Fabricator",
                                "department", "Welding",
                                "skillSet", "MIG/TIG MS & SS"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String employeeId = objectMapper.readTree(empReg.getResponse().getContentAsString())
                .path("data").path("employeeId").asText();

        MvcResult empLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", "vel.flow@test.local",
                                "password", "EmpPass#2026"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String employeeToken = objectMapper.readTree(empLogin.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();

        // 2. Dual calculation (BOTH KG and Sq.ft.)
        mockMvc.perform(post("/api/v1/pricing/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "widthFt", 10.0,
                                "heightFt", 6.0,
                                "quantity", 1,
                                "materialPreference", "Stainless Steel (SS 304)",
                                "finishType", "SS Mirror Polish",
                                "installationRequired", true,
                                "distanceKm", 10.0,
                                "calculationMode", "BOTH"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dualComparisonTotalArea", greaterThan(1000.0)))
                .andExpect(jsonPath("$.data.dualComparisonTotalWeight", greaterThan(1000.0)));

        // 3. Quotation Creation (both Area & KG items), Approval, Customer Acceptance
        MvcResult qRes = mockMvc.perform(post("/api/v1/quotations")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "customerId", customerId,
                                "submitForApproval", true,
                                "distanceKm", 10.0,
                                "items", List.of(
                                        Map.of("itemName", "SS 304 Main Gate", "pricingMethod", "AREA_BASED", "widthFt", 10, "heightFt", 6, "quantity", 1, "materialPreference", "SS 304", "installationRequired", true),
                                        Map.of("itemName", "MS Roof Frame Work", "pricingMethod", "MATERIAL_BASED", "widthFt", 8, "heightFt", 4, "quantity", 1, "estimatedWeightKg", 140, "materialPreference", "Mild Steel", "installationRequired", false)
                                )
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status", is("PENDING_MANAGER_APPROVAL")))
                .andReturn();
        String quotationId = readId(qRes);

        mockMvc.perform(post("/api/v1/quotations/" + quotationId + "/approve")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("comments", "Approved for customer"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("APPROVED")));

        mockMvc.perform(post("/api/v1/quotations/" + quotationId + "/customer-response")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("decision", "ACCEPTED", "feedback", "Looks great"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("ACCEPTED")));

        // 4. Convert to Order & Inspect Auto-Created Work Order + Assign Employee + Advance Stage + QC
        MvcResult ordRes = mockMvc.perform(post("/api/v1/orders/from-quotation/" + quotationId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.workOrderId", notNullValue()))
                .andReturn();
        JsonNode ordData = objectMapper.readTree(ordRes.getResponse().getContentAsString()).path("data");
        String orderId = ordData.path("id").asText();
        String workOrderId = ordData.path("workOrderId").asText();

        MvcResult woList = mockMvc.perform(get("/api/v1/production/work-orders")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andReturn();
        String firstTaskId = objectMapper.readTree(woList.getResponse().getContentAsString())
                .path("data").get(0).path("tasks").get(0).path("id").asText();

        mockMvc.perform(post("/api/v1/production/tasks/" + firstTaskId + "/assign")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("employeeId", employeeId, "notes", "Start MS & SS prep"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.assignedEmployeeId", is(employeeId)));

        mockMvc.perform(get("/api/v1/production/my-tasks")
                        .header("Authorization", "Bearer " + employeeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()", is(1)));

        mockMvc.perform(patch("/api/v1/production/tasks/" + firstTaskId + "/status")
                        .header("Authorization", "Bearer " + employeeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "COMPLETED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("COMPLETED")));

        mockMvc.perform(post("/api/v1/production/work-orders/" + workOrderId + "/updates")
                        .header("Authorization", "Bearer " + employeeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("stageName", "WELDING", "progressPct", 60, "notes", "SS TIG welding complete"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.currentStage", is("WELDING")));

        mockMvc.perform(post("/api/v1/production/work-orders/" + workOrderId + "/qc")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("result", "PASSED", "remarks", "Weld seam & dimensions verified"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.result", is("PASSED")));

        // 5. GST Invoice + Full Payment + Delivery POD
        MvcResult invRes = mockMvc.perform(post("/api/v1/invoices/from-order/" + orderId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("interStateIgst", false))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.cgstAmount", greaterThan(0.0)))
                .andReturn();
        JsonNode invData = objectMapper.readTree(invRes.getResponse().getContentAsString()).path("data");
        String invoiceId = invData.path("id").asText();
        double totalAmount = invData.path("totalAmount").asDouble();

        mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "invoiceId", invoiceId,
                                "paymentType", "FULL",
                                "paymentMethod", "RAZORPAY_UPI",
                                "amount", totalAmount,
                                "notes", "Paid via UPI",
                                "confirmImmediately", true
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status", is("CONFIRMED")));

        mockMvc.perform(get("/api/v1/invoices/" + invoiceId)
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("PAID")));

        MvcResult dlvRes = mockMvc.perform(post("/api/v1/deliveries")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("orderId", orderId, "distanceKm", 10.0, "deliveryNotes", "Morning dispatch"))))
                .andExpect(status().isCreated())
                .andReturn();
        String deliveryId = readId(dlvRes);

        mockMvc.perform(post("/api/v1/deliveries/" + deliveryId + "/confirm")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("receivedByName", "Prakash Manager", "receivedByPhone", "9842288001", "remarks", "Installed at site"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("DELIVERED")));

        // 6. Reports, Notifications, System Settings, Public Raw Materials
        mockMvc.perform(get("/api/v1/reports/overview")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalBilledRevenue", greaterThan(0.0)));

        mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount", greaterThan(0)));

        mockMvc.perform(put("/api/v1/system/settings")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("settingKey", "company.name", "settingValue", "Sree Selvan Industries"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/products/raw-materials"))
                .andExpect(status().isOk());

        // 7. Customer Direct Cart Checkout & Payment (KG + Sq.ft. + Step Rate units)
        MvcResult catRes = mockMvc.perform(post("/api/v1/products/categories")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "Cart Gates"))))
                .andExpect(status().isCreated())
                .andReturn();
        String cartCatId = readId(catRes);

        MvcResult prodRes = mockMvc.perform(post("/api/v1/products")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "categoryId", cartCatId,
                                "sku", "CART-GATE-01",
                                "name", "Cart Test Steel Gate",
                                "pricingMethod", "HYBRID",
                                "customizable", true,
                                "pricePerKg", 125.00,
                                "pricePerSqft", 420.00,
                                "sellingPrice", 420.00,
                                "stockQuantity", 20
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String cartProdId = readId(prodRes);

        MvcResult stairProdRes = mockMvc.perform(post("/api/v1/products")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "categoryId", cartCatId,
                                "sku", "CART-STAIR-01",
                                "name", "Cart Test Steel Staircase",
                                "pricingMethod", "HYBRID",
                                "customizable", true,
                                "priceUnit", "Step Rate",
                                "pricePerKg", 125.00,
                                "pricePerSqft", 620.00,
                                "sellingPrice", 3000.00,
                                "stockQuantity", 5
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String stairProdId = readId(stairProdRes);

        mockMvc.perform(post("/api/v1/orders/cart-checkout")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "paymentMethod", "RAZORPAY_UPI",
                                "paymentType", "FULL",
                                "customerNotes", "Test cart order by Kg, Sq.ft., and Step Rate",
                                "items", List.of(
                                        Map.of("productId", cartProdId, "pricingUnit", "KG", "weightKg", 40, "quantity", 1),
                                        Map.of("productId", cartProdId, "pricingUnit", "SQFT", "widthFt", 10, "heightFt", 6, "quantity", 1),
                                        Map.of("productId", stairProdId, "pricingUnit", "STEP", "steps", 10, "quantity", 1)
                                )
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.orderNumber", notNullValue()))
                .andExpect(jsonPath("$.data.invoiceNumber", notNullValue()))
                .andExpect(jsonPath("$.data.paymentReference", notNullValue()))
                .andExpect(jsonPath("$.data.paymentStatus", is("CONFIRMED")))
                .andExpect(jsonPath("$.data.subtotalAmount", is(60200.0)))
                .andExpect(jsonPath("$.data.outstandingBalance", is(0.0)));

        // 8. Cash on Delivery (COD) Checkout Flow
        mockMvc.perform(post("/api/v1/orders/cart-checkout")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "paymentMethod", "CASH_ON_DELIVERY",
                                "paymentType", "FULL",
                                "customerNotes", "COD order on delivery",
                                "items", List.of(
                                        Map.of("productId", cartProdId, "pricingUnit", "KG", "weightKg", 20, "quantity", 1)
                                )
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.orderNumber", notNullValue()))
                .andExpect(jsonPath("$.data.deliveryNumber", notNullValue()))
                .andExpect(jsonPath("$.data.paymentStatus", is("PENDING")))
                .andExpect(jsonPath("$.data.paidAmount", is(0)))
                .andExpect(jsonPath("$.data.outstandingBalance", greaterThan(2000.0)));

        mockMvc.perform(get("/api/v1/deliveries")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].deliveryNumber", notNullValue()));
    }

    private String readId(MvcResult res) throws Exception {
        return objectMapper.readTree(res.getResponse().getContentAsString()).path("data").path("id").asText();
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
        return objectMapper.readTree(authRes.getResponse().getContentAsString()).path("data").path("accessToken").asText();
    }
}
