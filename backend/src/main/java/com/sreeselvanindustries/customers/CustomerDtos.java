package com.sreeselvanindustries.customers;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class CustomerDtos {

    private CustomerDtos() {
    }

    public record GuestEnquiryRequest(
            @NotBlank(message = "Full name is required")
            @Size(max = 150)
            String fullName,

            @NotBlank(message = "Mobile number is required")
            @Pattern(regexp = "^[0-9+\\-\\s()]{10,18}$", message = "Enter a valid mobile number")
            String phone,

            @Email(message = "Enter a valid email address")
            @Size(max = 255)
            String email,

            CustomerType customerType,

            @Size(max = 200)
            String businessName,

            @Size(max = 120)
            String productCategoryName,

            @Size(max = 120)
            String materialPreference,

            @Size(max = 255)
            String deliveryLocationText,

            @NotBlank(message = "Please describe your requirement")
            @Size(max = 2000)
            String requirementMessage
    ) {
    }

    public record GuestEnquiryResponse(
            UUID customerId,
            String customerCode,
            UUID enquiryId,
            String enquiryNumber,
            String status
    ) {
    }

    public record CustomerAddressResponse(
            UUID id,
            UUID customerId,
            String label,
            AddressType addressType,
            String contactName,
            String contactPhone,
            String line1,
            String line2,
            String landmark,
            String city,
            String district,
            String state,
            String postalCode,
            String country,
            boolean isDefault
    ) {
    }

    public record CreateAddressRequest(
            @NotBlank(message = "Address label is required")
            @Size(max = 80)
            String label,

            @NotNull(message = "Address type is required")
            AddressType addressType,

            @Size(max = 150)
            String contactName,

            @Size(max = 20)
            String contactPhone,

            @NotBlank(message = "Address line 1 is required")
            @Size(max = 255)
            String line1,

            @Size(max = 255)
            String line2,

            @Size(max = 150)
            String landmark,

            @NotBlank(message = "City is required")
            @Size(max = 100)
            String city,

            @Size(max = 100)
            String district,

            @Size(max = 100)
            String state,

            @NotBlank(message = "Postal code is required")
            @Size(max = 15)
            String postalCode,

            boolean isDefault
    ) {
    }

    public record CustomerNoteResponse(
            UUID id,
            UUID customerId,
            NoteType noteType,
            String subject,
            String content,
            UUID createdBy,
            Instant createdAt
    ) {
    }

    public record CreateCustomerNoteRequest(
            @NotNull(message = "Note type is required")
            NoteType noteType,

            @Size(max = 180)
            String subject,

            @NotBlank(message = "Note content is required")
            @Size(max = 4000)
            String content
    ) {
    }

    public record CustomerSummaryResponse(
            UUID id,
            UUID userId,
            String customerCode,
            CustomerType customerType,
            boolean isGuest,
            String fullName,
            String businessName,
            String customerCategory,
            String email,
            String phone,
            String alternatePhone,
            String gstNumber,
            String panNumber,
            boolean hasCustomPricing,
            BigDecimal outstandingBalance,
            boolean active,
            Instant createdAt
    ) {
    }

    public record CustomerDetailResponse(
            CustomerSummaryResponse profile,
            List<CustomerAddressResponse> addresses,
            List<CustomerNoteResponse> notes
    ) {
    }

    public record CreateCustomerRequest(
            @NotNull(message = "Customer type is required")
            CustomerType customerType,

            @NotBlank(message = "Full name is required")
            @Size(max = 150)
            String fullName,

            @Size(max = 200)
            String businessName,

            @Size(max = 60)
            String customerCategory,

            @NotBlank(message = "Mobile number is required")
            @Pattern(regexp = "^[0-9+\\-\\s()]{10,18}$", message = "Enter a valid mobile number")
            String phone,

            @Size(max = 20)
            String alternatePhone,

            @Email(message = "Enter a valid email address")
            @Size(max = 255)
            String email,

            @Size(max = 20)
            String gstNumber,

            @Size(max = 20)
            String panNumber,

            String notes
    ) {
    }

    public record UpdateCustomerRequest(
            @NotBlank(message = "Full name is required")
            @Size(max = 150)
            String fullName,

            @Size(max = 200)
            String businessName,

            @Size(max = 60)
            String customerCategory,

            @Size(max = 20)
            String alternatePhone,

            @Email(message = "Enter a valid email address")
            @Size(max = 255)
            String email,

            @Size(max = 20)
            String gstNumber,

            @Size(max = 20)
            String panNumber,

            Boolean hasCustomPricing,
            String notes
    ) {
    }
}
