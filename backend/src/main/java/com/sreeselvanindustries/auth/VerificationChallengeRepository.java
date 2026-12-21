package com.sreeselvanindustries.auth;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VerificationChallengeRepository extends JpaRepository<VerificationChallengeEntity, UUID> {
    Optional<VerificationChallengeEntity> findTopByTargetPhoneAndPurposeAndVerifiedAtIsNullOrderByCreatedAtDesc(
            String targetPhone,
            VerificationPurpose purpose
    );
}
