package com.sreeselvanindustries.system;

import com.sreeselvanindustries.config.AppProperties;
import com.sreeselvanindustries.security.SecurityUserPrincipal;
import com.sreeselvanindustries.users.RoleEntity;
import com.sreeselvanindustries.users.RoleRepository;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SystemService {

    private final EntityManager entityManager;
    private final SystemSettingRepository systemSettingRepository;
    private final RoleRepository roleRepository;
    private final AppProperties appProperties;
    private final Environment environment;

    public SystemService(
            EntityManager entityManager,
            SystemSettingRepository systemSettingRepository,
            RoleRepository roleRepository,
            AppProperties appProperties,
            Environment environment
    ) {
        this.entityManager = entityManager;
        this.systemSettingRepository = systemSettingRepository;
        this.roleRepository = roleRepository;
        this.appProperties = appProperties;
        this.environment = environment;
    }

    @Transactional(readOnly = true)
    public SystemHealthResponse getHealthStatus() {
        String dbStatus = "DOWN";
        try {
            Object result = entityManager.createNativeQuery("SELECT 1").getSingleResult();
            if (result != null) {
                dbStatus = "UP";
            }
        } catch (Exception ignored) {
            dbStatus = "DOWN";
        }

        long rolesCount = roleRepository.count();
        long settingsCount = systemSettingRepository.count();
        List<String> profiles = Arrays.asList(environment.getActiveProfiles());
        if (profiles.isEmpty()) {
            profiles = Arrays.asList(environment.getDefaultProfiles());
        }

        return new SystemHealthResponse(
                appProperties.company().name(),
                "UP".equals(dbStatus) ? "OPERATIONAL" : "DEGRADED",
                dbStatus,
                rolesCount,
                settingsCount,
                profiles,
                Instant.now()
        );
    }

    @Transactional(readOnly = true)
    public SystemPublicInfoResponse getPublicInfo() {
        Map<String, String> settingsMap = new LinkedHashMap<>();
        for (SystemSetting setting : systemSettingRepository.findByIsPublicTrueOrderBySettingKeyAsc()) {
            settingsMap.put(setting.getSettingKey(), setting.getSettingValue());
        }

        List<String> roles = roleRepository.findAll().stream()
                .map(RoleEntity::getCode)
                .sorted()
                .toList();

        List<SystemPublicInfoResponse.ModuleStatus> roadmap = List.of(
                new SystemPublicInfoResponse.ModuleStatus("Architecture, PostgreSQL Schema & Design System", "Phase 1", "COMPLETED"),
                new SystemPublicInfoResponse.ModuleStatus("Authentication, RBAC, CRM & Employee Management", "Phase 2", "COMPLETED"),
                new SystemPublicInfoResponse.ModuleStatus("MS & SS Products, Raw Materials, Inventory & Purchasing", "Phase 3", "COMPLETED"),
                new SystemPublicInfoResponse.ModuleStatus("Dual-Unit (KG & Sq.ft.) Pricing & AI Quotations", "Phase 4", "COMPLETED"),
                new SystemPublicInfoResponse.ModuleStatus("Orders & 8-Stage Production Tracking", "Phase 5", "COMPLETED"),
                new SystemPublicInfoResponse.ModuleStatus("GST Invoicing & Razorpay/Cash Payments", "Phase 6", "COMPLETED"),
                new SystemPublicInfoResponse.ModuleStatus("Fleet Dispatch, Route Distance & Delivery POD", "Phase 7", "COMPLETED"),
                new SystemPublicInfoResponse.ModuleStatus("Real-Time Notifications & Business Analytics", "Phase 8", "COMPLETED")
        );

        return new SystemPublicInfoResponse(
                settingsMap.getOrDefault("company.name", appProperties.company().name()),
                settingsMap.getOrDefault("company.tagline", appProperties.company().tagline()),
                settingsMap.getOrDefault("company.address", appProperties.company().address()),
                settingsMap.getOrDefault("company.currency", appProperties.company().currency()),
                "Phases 1–8: Full Steel Fabrication ERP Active",
                settingsMap,
                roles,
                roadmap
        );
    }

    public record SettingItemResponse(
            String key,
            String value,
            String valueType,
            String category,
            String description,
            boolean isPublic
    ) {}

    public record UpdateSettingRequest(String settingKey, String settingValue) {}

    @Transactional(readOnly = true)
    public List<SettingItemResponse> listAllSettings() {
        return systemSettingRepository.findAllByOrderByCategoryAscSettingKeyAsc().stream()
                .map(s -> new SettingItemResponse(s.getSettingKey(), s.getSettingValue(), s.getValueType(), s.getCategory(), s.getDescription(), s.isPublic()))
                .toList();
    }

    @Transactional
    public SettingItemResponse updateSetting(UpdateSettingRequest req, SecurityUserPrincipal actor) {
        SystemSetting s = systemSettingRepository.findBySettingKey(req.settingKey())
                .orElseGet(() -> {
                    SystemSetting created = new SystemSetting();
                    created.setSettingKey(req.settingKey());
                    created.setValueType("STRING");
                    created.setCategory("SYSTEM");
                    created.setDescription("Configured via ERP system settings");
                    created.setPublic(true);
                    return created;
                });
        s.setSettingValue(req.settingValue());
        s.setUpdatedBy(actor != null ? actor.getUserId() : null);
        SystemSetting saved = systemSettingRepository.save(s);
        return new SettingItemResponse(saved.getSettingKey(), saved.getSettingValue(), saved.getValueType(), saved.getCategory(), saved.getDescription(), saved.isPublic());
    }
}
