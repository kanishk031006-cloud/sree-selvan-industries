package com.sreeselvanindustries.system;

import java.time.Instant;
import java.util.List;

public record SystemHealthResponse(
        String applicationName,
        String status,
        String databaseStatus,
        long configuredRolesCount,
        long configuredSettingsCount,
        List<String> activeProfiles,
        Instant serverTimeUtc
) {
}
