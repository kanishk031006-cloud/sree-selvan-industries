package com.sreeselvanindustries.system;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

class FlywayMigrationsInventoryTest {

    @Test
    void allPhase1FlywayMigrationsExistAndHaveValidNaming() throws IOException {
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        Resource[] resources = resolver.getResources("classpath:db/migration/V*.sql");

        assertThat(resources).hasSize(12);

        List<String> filenames = List.of(resources).stream()
                .map(Resource::getFilename)
                .sorted()
                .toList();

        assertThat(filenames).contains(
                "V1__init_identity_and_access.sql",
                "V2__products_and_fabrication_templates.sql",
                "V3__materials_and_inventory.sql",
                "V4__suppliers_and_purchases.sql",
                "V5__pricing_configuration.sql",
                "V6__ai_enquiries_and_quotations.sql",
                "V7__orders_and_production.sql",
                "V8__invoices_and_payments.sql",
                "V9__deliveries_and_logistics.sql",
                "V10__notifications_audit_and_seed.sql",
                "V11__phase2_customer_notes_and_verification.sql",
                "V12__catalog_pricing_and_units.sql"
        );

        for (Resource resource : resources) {
            String sql = resource.getContentAsString(StandardCharsets.UTF_8);
            assertThat(sql).isNotBlank();
            assertThat(sql.toUpperCase()).doesNotContain("INDUSTRIX");
        }
    }
}
