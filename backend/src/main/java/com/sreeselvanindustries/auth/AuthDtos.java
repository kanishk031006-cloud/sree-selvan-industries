package com.sreeselvanindustries.auth;

import com.sreeselvanindustries.customers.CustomerType;
import com.sreeselvanindustries.users.UserStatus;
import com.sreeselvanindustries.users.UserType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record BootstrapStatusResponse(boolean ownerBootstrapped) {
    }

    public record BootstrapOwnerRequest(
            @NotBlank(message = "Full name is required")
            @Size(max = 150)
            String fullName,

            @NotBlank(message = "Phone number is required")
            @Pattern(regexp = "^[0-9+\\-\\s()]{10,18}$", message = "Enter a valid phone number")
            String phone,

            @NotBlank(message = "Email is required for Owner account")
            @Email(message = "Enter a valid email address")
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 100, message = "Password must be 8–100 characters")
            String password
    ) {
    }

    public record RegisterCustomerRequest(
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
            @Pattern(regexp = "^[0-9+\\-\\s()]{10,18}$", message = "Enter a valid 10-digit mobile number")
            String phone,

            @Email(message = "Enter a valid email address")
            String email,

            @Size(max = 20)
            String gstNumber,

            @Size(max = 20)
            String panNumber,

            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 100, message = "Password must be 8–100 characters")
            String password,

            String addressLine1,
            String city,
            String state,
            String postalCode
    ) {
    }

    public record LoginRequest(
            @NotBlank(message = "Email or mobile number is required")
            String identifier,

            @NotBlank(message = "Password is required")
            String password,

            String deviceInfo,

            String portalType
    ) {
        public LoginRequest(String identifier, String password, String deviceInfo) {
            this(identifier, password, deviceInfo, null);
        }
    }

    public record RefreshTokenRequest(
            @NotBlank(message = "Refresh token is required")
            String refreshToken,
            String deviceInfo
    ) {
    }

    public record LogoutRequest(String refreshToken) {
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required")
            String currentPassword,

            @NotBlank(message = "New password is required")
            @Size(min = 8, max = 100, message = "New password must be 8–100 characters")
            String newPassword
    ) {
    }

    public record UserProfileSummary(
            UUID userId,
            String fullName,
            String email,
            String phone,
            UserType userType,
            UserStatus status,
            boolean phoneVerified,
            UUID customerId,
            UUID employeeId,
            Set<String> roles,
            Set<String> permissions,
            long unlinkedGuestMatchesCount
    ) {
    }

    public record AuthResponse(
            String accessToken,
            String refreshToken,
            String tokenType,
            long expiresInSeconds,
            UserProfileSummary user
    ) {
    }

    public record OtpChallengeResponse(
            String maskedPhone,
            Instant expiresAt,
            long pendingGuestRecords,
            String devPreviewCode
    ) {
    }

    public record ConfirmGuestLinkRequest(
            @NotBlank(message = "Verification OTP is required")
            @Pattern(regexp = "^\\d{6}$", message = "Enter the 6-digit verification code")
            String otpCode
    ) {
    }

    public record GuestLinkResultResponse(
            int linkedGuestCustomerCount,
            int transferredEnquiriesCount,
            int transferredAddressesCount
    ) {
    }
}
