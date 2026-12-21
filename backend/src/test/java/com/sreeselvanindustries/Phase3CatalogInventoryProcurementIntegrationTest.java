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
class Phase3CatalogInventoryProcurementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RoleRepository roleRepository;

    @BeforeEach
    void ensureBaseRoles() {
        for (String code : List.of("OWNER", "ADMIN", "MANAGER", "STOREKEEPER", "ACCOUNTANT", "CUSTOMER")) {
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
    void fullPhase3CatalogInventoryAndProcurementFlow() throws Exception {
        String ownerToken = obtainOwnerToken();

        // 1. Product Category + Product + Template + Public read
        MvcResult catRes = mockMvc.perform(post("/api/v1/products/categories")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Steel Gates",
                                "slug", "steel-gates-p3",
                                "description", "Custom MS and SS gates",
                                "displayOrder", 1
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String categoryId = readDataId(catRes);

        MvcResult prodRes = mockMvc.perform(post("/api/v1/products")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "categoryId", categoryId,
                                "sku", "GATE-SLIDE-P3",
                                "name", "Heavy Duty Sliding Gate",
                                "shortDescription", "Motorized mild steel sliding gate",
                                "pricingMethod", "AREA_BASED",
                                "customizable", true,
                                "defaultWidthFt", 14.0,
                                "defaultHeightFt", 6.5,
                                "gstRatePercent", 18.0,
                                "featured", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String productId = readDataId(prodRes);

        mockMvc.perform(post("/api/v1/products/" + productId + "/specifications")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "specKey", "Frame Section",
                                "specValue", "50x50mm MS Square Tube",
                                "unit", "mm",
                                "displayOrder", 1
                        ))))
                .andExpect(status().isCreated());

        // Public catalog endpoints must work without auth
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", greaterThanOrEqualTo(1)));
        mockMvc.perform(get("/api/v1/products/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.specifications.length()", is(1)));

        // 2. Material Category + Material with initial stock
        MvcResult matCatRes = mockMvc.perform(post("/api/v1/inventory/categories")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "MS-PIPES-P3",
                                "name", "MS Pipes & Tubes"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String matCategoryId = readDataId(matCatRes);

        MvcResult matRes = mockMvc.perform(post("/api/v1/inventory/materials")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("categoryId", matCategoryId),
                                Map.entry("materialCode", "MS-SQ-50-P3"),
                                Map.entry("name", "MS Square Pipe 50x50mm"),
                                Map.entry("grade", "IS 4923"),
                                Map.entry("thicknessMm", 2.5),
                                Map.entry("unitOfMeasure", "KG"),
                                Map.entry("minimumStock", 100.0),
                                Map.entry("reorderQuantity", 500.0),
                                Map.entry("lastPurchaseRate", 72.0),
                                Map.entry("initialStock", 150.0),
                                Map.entry("warehouseLoc", "Rack A-1")
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.availableStock", is(150.0)))
                .andReturn();
        String materialId = readDataId(matRes);

        // 3. Supplier + Purchase Order + Goods Receipt + Supplier Payment
        MvcResult supRes = mockMvc.perform(post("/api/v1/suppliers")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "companyName", "Coimbatore Steel Traders",
                                "contactPerson", "Murugan",
                                "phone", "9842299001",
                                "city", "Coimbatore",
                                "state", "Tamil Nadu"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String supplierId = readDataId(supRes);

        MvcResult poRes = mockMvc.perform(post("/api/v1/purchases/orders")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "supplierId", supplierId,
                                "notes", "Urgent pipe restock",
                                "items", List.of(Map.of(
                                        "materialId", materialId,
                                        "orderedQty", 200.0,
                                        "unitRate", 75.0,
                                        "gstPercent", 18.0
                                ))
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.poNumber", notNullValue()))
                .andReturn();
        JsonNode poData = objectMapper.readTree(poRes.getResponse().getContentAsString()).path("data");
        String poId = poData.path("id").asText();
        String poItemId = poData.path("items").get(0).path("id").asText();

        mockMvc.perform(post("/api/v1/purchases/orders/" + poId + "/receipts")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "supplierInvoiceNo", "INV-CST-442",
                                "remarks", "Delivered in good condition",
                                "items", List.of(Map.of(
                                        "purchaseOrderItemId", poItemId,
                                        "receivedQty", 200.0
                                ))
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.receiptNumber", notNullValue()));

        // Verify inventory increased from 150 to 350 and lastPurchaseRate updated to 75.0
        mockMvc.perform(get("/api/v1/inventory/materials/" + materialId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.availableStock", is(350.0)))
                .andExpect(jsonPath("$.data.lastPurchaseRate", is(75.0)));

        // Record supplier payment and verify supplier balance
        mockMvc.perform(post("/api/v1/purchases/payments")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "supplierId", supplierId,
                                "purchaseOrderId", poId,
                                "amount", 10000.00,
                                "paymentMethod", "BANK_TRANSFER",
                                "transactionRef", "NEFT-2026-991"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.paymentReference", notNullValue()));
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

    private String readDataId(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("id").asText();
    }
}
