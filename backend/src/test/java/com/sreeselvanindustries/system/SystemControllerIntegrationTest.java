package com.sreeselvanindustries.system;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sreeselvanindustries.users.RoleEntity;
import com.sreeselvanindustries.users.RoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SystemControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SystemSettingRepository systemSettingRepository;

    @Autowired
    private RoleRepository roleRepository;

    @BeforeEach
    void seedTestFixtures() {
        if (systemSettingRepository.findBySettingKey("company.name").isEmpty()) {
            SystemSetting setting = new SystemSetting();
            setting.setSettingKey("company.name");
            setting.setSettingValue("Sree Selvan Industries");
            setting.setValueType("STRING");
            setting.setCategory("BRANDING");
            setting.setPublic(true);
            systemSettingRepository.save(setting);
        }
        if (roleRepository.findByCode("OWNER").isEmpty()) {
            RoleEntity owner = new RoleEntity();
            owner.setCode("OWNER");
            owner.setName("Owner");
            owner.setSystem(true);
            roleRepository.save(owner);
        }
    }

    @Test
    void healthEndpointShouldReturnOperationalDatabaseStatus() throws Exception {
        mockMvc.perform(get("/api/v1/system/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.applicationName", is("Sree Selvan Industries")))
                .andExpect(jsonPath("$.data.databaseStatus", is("UP")))
                .andExpect(jsonPath("$.data.status", is("OPERATIONAL")));
    }

    @Test
    void publicInfoEndpointShouldReturnOfficialCompanyDetailsFromDatabase() throws Exception {
        mockMvc.perform(get("/api/v1/system/public-info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.companyName", is("Sree Selvan Industries")))
                .andExpect(jsonPath("$.data.tagline", is("Smart Steel Fabrication & Business Management")))
                .andExpect(jsonPath("$.data.address", is("324, Nasiyanur Road, Narayanavalasu, Erode, Tamil Nadu 638011, India.")))
                .andExpect(jsonPath("$.data.availableRoles", hasItem("OWNER")));
    }

    @Test
    void protectedEndpointWithoutAuthShouldReturn401Json() throws Exception {
        mockMvc.perform(get("/api/v1/customers"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)));
    }
}
