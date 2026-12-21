
package com.sreeselvanindustries.auth;

import com.sreeselvanindustries.auth.AuthDtos.AuthResponse;
import com.sreeselvanindustries.auth.AuthDtos.ChangePasswordRequest;
import com.sreeselvanindustries.auth.AuthDtos.LoginRequest;
import com.sreeselvanindustries.auth.AuthDtos.RefreshTokenRequest;
import com.sreeselvanindustries.auth.AuthDtos.UserProfileSummary;
import com.sreeselvanindustries.common.BusinessRuleException;
import com.sreeselvanindustries.common.PhoneNormalizer;
import com.sreeselvanindustries.common.ResourceNotFoundException;
import com.sreeselvanindustries.customers.CustomerRepository;
import com.sreeselvanindustries.employees.EmployeeRepository;
import com.sreeselvanindustries.forms.FormSubmissionDocument;
import com.sreeselvanindustries.forms.FormSubmissionMongoService;
import com.sreeselvanindustries.security.CustomUserDetailsService;
import com.sreeselvanindustries.security.JwtTokenService;
import com.sreeselvanindustries.security.SecurityUserPrincipal;
import com.sreeselvanindustries.users.RoleEntity;
import com.sreeselvanindustries.users.UserEntity;
import com.sreeselvanindustries.users.UserRepository;
import com.sreeselvanindustries.users.UserStatus;
import com.sreeselvanindustries.users.UserType;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthSessionService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final EmployeeRepository employeeRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final CustomUserDetailsService userDetailsService;
    private final FormSubmissionMongoService formMongoService;

    public AuthSessionService(
            UserRepository userRepository,
            CustomerRepository customerRepository,
            EmployeeRepository employeeRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            CustomUserDetailsService userDetailsService,
            FormSubmissionMongoService formMongoService
    ) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.employeeRepository = employeeRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.userDetailsService = userDetailsService;
        this.formMongoService = formMongoService;
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String raw = request.identifier().trim();
        String lookup = raw.contains("@") ? raw.toLowerCase(Locale.ROOT) : PhoneNormalizer.normalize(raw);

        Optional<UserEntity> found = userRepository.findByEmailOrPhoneWithRoles(lookup)
                .filter(u -> u.getDeletedAt() == null);
        if (found.isEmpty() && !raw.contains("@")) {
            found = employeeRepository.findByEmployeeCodeIgnoreCaseAndDeletedAtIsNull(raw)
                    .flatMap(emp -> userRepository.findWithRolesById(emp.getUserId()))
                    .filter(u -> u.getDeletedAt() == null);
        }

        if (found.isEmpty()) {
            recordLoginSubmission(request, raw, null, "FAILED", "Account not found");
            throw new BadCredentialsException("Invalid email/mobile or password.");
        }

        UserEntity user = found.get();
        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            recordLoginSubmission(request, raw, user, "FAILED", "Invalid password");
            throw new BadCredentialsException("Invalid email/mobile or password.");
        }
        if (!user.isActive() || user.getStatus() != UserStatus.ACTIVE) {
            recordLoginSubmission(request, raw, user, "FAILED", "Account is disabled or locked");
            throw new BadCredentialsException("Account is disabled or locked.");
        }

        user.setLastLoginAt(Instant.now());
        userRepository.save(user);
        AuthResponse response = issueSessionTokens(user.getId(), request.deviceInfo());
        recordLoginSubmission(request, raw, user, "SUCCESS", null);
        return response;
    }

    private void recordLoginSubmission(
            LoginRequest request,
            String rawIdentifier,
            UserEntity user,
            String status,
            String failureNote
    ) {
        String category;
        if (user != null) {
            category = user.getUserType() == UserType.CUSTOMER ? "CUSTOMER" : "EMPLOYEE";
        } else if (request.portalType() != null && !request.portalType().isBlank()) {
            category = "EMPLOYEE".equalsIgnoreCase(request.portalType().trim()) ? "EMPLOYEE" : "CUSTOMER";
        } else {
            category = "CUSTOMER";
        }

        Map<String, Object> formData = new LinkedHashMap<>();
        formData.put("identifier", rawIdentifier);
        if (request.portalType() != null && !request.portalType().isBlank()) {
            formData.put("portalType", request.portalType().trim().toUpperCase(Locale.ROOT));
        }
        formData.put("passwordProvided", true);
        if (user != null) {
            formData.put("fullName", user.getFullName());
            formData.put("phone", user.getPhone());
            if (user.getEmail() != null) {
                formData.put("email", user.getEmail());
            }
        }

        FormSubmissionDocument doc = new FormSubmissionDocument();
        doc.setCategory(category);
        doc.setFormType("EMPLOYEE".equals(category) ? "EMPLOYEE_LOGIN" : "CUSTOMER_LOGIN");
        doc.setAction("LOGIN");
        doc.setSourceForm("EMPLOYEE".equals(category) ? "Portal Employee Login Form" : "Portal Customer Login Form");
        doc.setStatus(status);
        doc.setIdentifier(rawIdentifier);
        doc.setNotes(failureNote);

        if (user != null) {
            doc.setUserId(user.getId());
            doc.setFullName(user.getFullName());
            doc.setPhone(user.getPhone());
            doc.setEmail(user.getEmail());
            Set<String> roles = user.getRoles().stream().map(RoleEntity::getCode).collect(Collectors.toSet());
            doc.setRoles(roles);

            if ("EMPLOYEE".equals(category)) {
                employeeRepository.findByUserIdAndDeletedAtIsNull(user.getId()).ifPresent(emp -> {
                    doc.setEmployeeId(emp.getId());
                    doc.setEmployeeCode(emp.getEmployeeCode());
                    doc.setDesignation(emp.getDesignation());
                    doc.setDepartment(emp.getDepartment());
                    formData.put("employeeCode", emp.getEmployeeCode());
                });
            } else {
                customerRepository.findByUserIdAndDeletedAtIsNull(user.getId()).ifPresent(cust -> {
                    doc.setCustomerId(cust.getId());
                    doc.setCustomerCode(cust.getCustomerCode());
                    doc.setCustomerType(cust.getCustomerType().name());
                    doc.setBusinessName(cust.getBusinessName());
                    formData.put("customerCode", cust.getCustomerCode());
                });
            }
        }
        doc.setFormData(formData);
        formMongoService.record(doc);
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        String hash = jwtTokenService.hashToken(request.refreshToken());
        RefreshTokenEntity stored = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token."));

        if (stored.getRevokedAt() != null || stored.getExpiresAt().isBefore(Instant.now())) {
            throw new BadCredentialsException("Refresh token expired or revoked.");
        }

        UserEntity user = stored.getUser();
        if (user.getDeletedAt() != null || !user.isActive() || user.getStatus() != UserStatus.ACTIVE) {
            throw new BadCredentialsException("User account is disabled.");
        }

        stored.setRevokedAt(Instant.now());
        refreshTokenRepository.save(stored);
        return issueSessionTokens(user.getId(), request.deviceInfo());
    }

    @Transactional
    public void logout(UUID userId, String rawRefreshToken) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            refreshTokenRepository.findByTokenHash(jwtTokenService.hashToken(rawRefreshToken))
                    .ifPresent(token -> {
                        if (token.getRevokedAt() == null) {
                            token.setRevokedAt(Instant.now());
                            refreshTokenRepository.save(token);
                        }
                    });
        } else if (userId != null) {
            refreshTokenRepository.revokeAllActiveByUserId(userId, Instant.now());
        }
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessRuleException("Current password is incorrect.");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        refreshTokenRepository.revokeAllActiveByUserId(userId, Instant.now());
    }

    @Transactional(readOnly = true)
    public UserProfileSummary loadProfileSummary(UUID userId) {
        return toSummary(userDetailsService.loadPrincipalByUserId(userId));
    }

    @Transactional
    public AuthResponse issueSessionTokens(UUID userId, String deviceInfo) {
        SecurityUserPrincipal principal = userDetailsService.loadPrincipalByUserId(userId);
        String accessJwt = jwtTokenService.generateAccessToken(principal);
        String rawRefresh = jwtTokenService.generateOpaqueRefreshToken();

        RefreshTokenEntity refreshEntity = new RefreshTokenEntity();
        refreshEntity.setUser(userRepository.getReferenceById(userId));
        refreshEntity.setTokenHash(jwtTokenService.hashToken(rawRefresh));
        refreshEntity.setDeviceInfo(deviceInfo);
        refreshEntity.setExpiresAt(jwtTokenService.calculateRefreshExpiry());
        refreshTokenRepository.save(refreshEntity);

        return new AuthResponse(
                accessJwt,
                rawRefresh,
                "Bearer",
                jwtTokenService.getAccessExpirationSeconds(),
                toSummary(principal)
        );
    }

    private UserProfileSummary toSummary(SecurityUserPrincipal principal) {
        long unlinkedGuests = principal.getCustomerId() != null
                ? customerRepository.countByPhoneAndIsGuestTrueAndUserIdIsNullAndDeletedAtIsNull(principal.getPhone())
                : 0L;
        boolean phoneVerified = userRepository.findById(principal.getUserId())
                .map(UserEntity::isPhoneVerified)
                .orElse(false);

        return new UserProfileSummary(
                principal.getUserId(),
                principal.getFullName(),
                principal.getEmail(),
                principal.getPhone(),
                principal.getUserType(),
                principal.getStatus(),
                phoneVerified,
                principal.getCustomerId(),
                principal.getEmployeeId(),
                principal.getRoleCodes(),
                principal.getPermissionCodes(),
                unlinkedGuests
        );
    }
}
