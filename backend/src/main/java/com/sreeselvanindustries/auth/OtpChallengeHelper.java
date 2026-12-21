package com.sreeselvanindustries.auth;

import com.sreeselvanindustries.common.BusinessRuleException;
import com.sreeselvanindustries.common.CodeGenerator;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class OtpChallengeHelper {

    private final VerificationChallengeRepository challenges;
    private final PasswordEncoder encoder;

    public OtpChallengeHelper(VerificationChallengeRepository challenges, PasswordEncoder encoder) {
        this.challenges = challenges;
        this.encoder = encoder;
    }

    public String createChallenge(UUID userId, String phone, VerificationPurpose purpose, Instant expiresAt) {
        String code = CodeGenerator.nextNumericOtp(6);
        VerificationChallengeEntity row = new VerificationChallengeEntity();
        row.setUserId(userId);
        row.setTargetPhone(phone);
        row.setPurpose(purpose);
        row.setCodeHash(encoder.encode(code));
        row.setExpiresAt(expiresAt);
        challenges.save(row);
        return code;
    }

    public void verifyChallenge(String phone, VerificationPurpose purpose, String otpCode) {
        VerificationChallengeEntity row = challenges
                .findTopByTargetPhoneAndPurposeAndVerifiedAtIsNullOrderByCreatedAtDesc(phone, purpose)
                .orElseThrow(() -> new BusinessRuleException("No pending verification challenge found."));
        Instant now = Instant.now();
        if (row.isExpired(now) || row.getAttempts() >= 5) {
            throw new BusinessRuleException("Verification code expired or locked.");
        }
        row.markAttempt();
        if (!encoder.matches(otpCode, row.getCodeHash())) {
            challenges.save(row);
            throw new BusinessRuleException("Verification code does not match.");
        }
        row.markVerified(now);
        challenges.save(row);
    }

    public static Instant defaultExpiry() {
        return Instant.now().plus(Duration.ofMinutes(10));
    }
}
