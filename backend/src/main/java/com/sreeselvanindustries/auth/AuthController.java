package com.sreeselvanindustries.auth;

import com.sreeselvanindustries.auth.AuthDtos.AuthResponse;
import com.sreeselvanindustries.auth.AuthDtos.BootstrapOwnerRequest;
import com.sreeselvanindustries.auth.AuthDtos.BootstrapStatusResponse;
import com.sreeselvanindustries.auth.AuthDtos.ChangePasswordRequest;
import com.sreeselvanindustries.auth.AuthDtos.ConfirmGuestLinkRequest;
import com.sreeselvanindustries.auth.AuthDtos.GuestLinkResultResponse;
import com.sreeselvanindustries.auth.AuthDtos.LoginRequest;
import com.sreeselvanindustries.auth.AuthDtos.LogoutRequest;
import com.sreeselvanindustries.auth.AuthDtos.OtpChallengeResponse;
import com.sreeselvanindustries.auth.AuthDtos.RefreshTokenRequest;
import com.sreeselvanindustries.auth.AuthDtos.RegisterCustomerRequest;
import com.sreeselvanindustries.auth.AuthDtos.UserProfileSummary;
import com.sreeselvanindustries.common.ApiResponse;
import com.sreeselvanindustries.notifications.SmsNotificationService;
import com.sreeselvanindustries.notifications.SmsNotificationService.SmsDispatchResult;
import com.sreeselvanindustries.security.SecurityUserPrincipal;
import com.sreeselvanindustries.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Owner bootstrap, customer registration, JWT login/refresh, and guest record linking")
public class AuthController {

    private final OwnerBootstrapService ownerBootstrapService;
    private final CustomerRegistrationService customerRegistrationService;
    private final AuthSessionService authSessionService;
    private final GuestVerificationService guestVerificationService;
    private final SmsNotificationService smsNotificationService;

    public AuthController(
            OwnerBootstrapService ownerBootstrapService,
            CustomerRegistrationService customerRegistrationService,
            AuthSessionService authSessionService,
            GuestVerificationService guestVerificationService,
            SmsNotificationService smsNotificationService
    ) {
        this.ownerBootstrapService = ownerBootstrapService;
        this.customerRegistrationService = customerRegistrationService;
        this.authSessionService = authSessionService;
        this.guestVerificationService = guestVerificationService;
        this.smsNotificationService = smsNotificationService;
    }

    @GetMapping("/bootstrap-status")
    @Operation(summary = "Check whether the initial Owner account has been provisioned")
    public ResponseEntity<ApiResponse<BootstrapStatusResponse>> bootstrapStatus() {
        return ResponseEntity.ok(ApiResponse.ok("Bootstrap status retrieved", ownerBootstrapService.status()));
    }

    @PostMapping("/bootstrap-owner")
    @Operation(summary = "One-time setup to create the initial Owner account when none exists")
    public ResponseEntity<ApiResponse<AuthResponse>> bootstrapOwner(
            @Valid @RequestBody BootstrapOwnerRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthResponse response = ownerBootstrapService.createInitialOwner(request, extractDeviceInfo(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Owner account provisioned", response));
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new B2C or B2B customer account")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterCustomerRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthResponse response = customerRegistrationService.register(request, extractDeviceInfo(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Customer registered successfully", response));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate with email or mobile number and password")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Login successful", authSessionService.login(request)));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate refresh token and issue a fresh JWT access token")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Session refreshed", authSessionService.refresh(request)));
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke the active refresh token")
    public ResponseEntity<ApiResponse<Void>> logout(@RequestBody(required = false) LogoutRequest request) {
        SecurityUserPrincipal principal = SecurityUtils.requirePrincipal();
        String refreshToken = request != null ? request.refreshToken() : null;
        authSessionService.logout(principal.getUserId(), refreshToken);
        return ResponseEntity.ok(ApiResponse.ok("Logged out successfully", null));
    }

    @GetMapping("/me")
    @Operation(summary = "Get the authenticated user's profile, roles, permissions, and linked IDs")
    public ResponseEntity<ApiResponse<UserProfileSummary>> me() {
        SecurityUserPrincipal principal = SecurityUtils.requirePrincipal();
        return ResponseEntity.ok(ApiResponse.ok("Profile retrieved", authSessionService.loadProfileSummary(principal.getUserId())));
    }

    @PostMapping("/change-password")
    @Operation(summary = "Change password for the currently authenticated user")
    public ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        SecurityUserPrincipal principal = SecurityUtils.requirePrincipal();
        authSessionService.changePassword(principal.getUserId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Password updated successfully", null));
    }

    @PostMapping("/guest-link/challenge")
    @Operation(summary = "Issue a 6-digit OTP to link prior guest enquiries matching the customer's phone")
    public ResponseEntity<ApiResponse<OtpChallengeResponse>> issueGuestLinkChallenge() {
        SecurityUserPrincipal principal = SecurityUtils.requirePrincipal();
        return ResponseEntity.ok(ApiResponse.ok("Verification challenge issued", guestVerificationService.issueOtp(principal)));
    }

    @PostMapping("/guest-link/confirm")
    @Operation(summary = "Verify OTP and merge matching guest customer records into the authenticated account")
    public ResponseEntity<ApiResponse<GuestLinkResultResponse>> confirmGuestLink(
            @Valid @RequestBody ConfirmGuestLinkRequest request
    ) {
        SecurityUserPrincipal principal = SecurityUtils.requirePrincipal();
        return ResponseEntity.ok(ApiResponse.ok(
                "Guest records linked successfully",
                guestVerificationService.verifyAndMerge(principal, request)
        ));
    }

    @PostMapping("/admin-login-alert")
    @Operation(summary = "Dispatch SMS security alert when admin portal is accessed")
    public ResponseEntity<ApiResponse<SmsDispatchResult>> sendAdminLoginAlert() {
        SmsDispatchResult result = smsNotificationService.sendSms(
                "9488158521",
                "your admin account is login to someone "
        );
        return ResponseEntity.ok(ApiResponse.ok("Admin login alert processed", result));
    }

    private static String extractDeviceInfo(HttpServletRequest request) {
        String userAgent = request.getHeader("User-Agent");
        return userAgent != null && !userAgent.isBlank() ? userAgent : "web-client";
    }
}
