package com.sreeselvanindustries.system;

import java.util.List;
import java.util.Map;

public record SystemPublicInfoResponse(
        String companyName,
        String tagline,
        String address,
        String currency,
        String currentPhase,
        Map<String, String> publicSettings,
        List<String> availableRoles,
        List<ModuleStatus> moduleRoadmap
) {
    public record ModuleStatus(
            String module,
            String phase,
            String status
    ) {
    }
}
