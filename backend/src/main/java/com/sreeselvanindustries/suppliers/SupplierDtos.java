package com.sreeselvanindustries.suppliers;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class SupplierDtos {

    private SupplierDtos() {
    }

    public record SupplierResponse(
            UUID id,
            String supplierCode,
            String companyName,
            String contactPerson,
            String phone,
            String email,
            String gstNumber,
            String address,
            String city,
            String state,
            int paymentTermsDays,
            BigDecimal outstandingBalance,
            boolean active,
            Instant createdAt
    ) {
    }

    public record CreateSupplierRequest(
            @NotBlank @Size(max = 200) String companyName,
            @Size(max = 150) String contactPerson,
            @NotBlank @Pattern(regexp = "^[0-9+\\-\\s()]{10,18}$", message = "Enter a valid phone number") String phone,
            @Email @Size(max = 255) String email,
            @Size(max = 20) String gstNumber,
            String address,
            @Size(max = 100) String city,
            @Size(max = 100) String state,
            @Min(0) Integer paymentTermsDays
    ) {
    }
}
