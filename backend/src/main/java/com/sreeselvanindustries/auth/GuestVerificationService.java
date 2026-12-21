package com.sreeselvanindustries.auth;

import com.sreeselvanindustries.audit.AuditService;
import com.sreeselvanindustries.auth.AuthDtos.ConfirmGuestLinkRequest;
import com.sreeselvanindustries.auth.AuthDtos.GuestLinkResultResponse;
import com.sreeselvanindustries.auth.AuthDtos.OtpChallengeResponse;
import com.sreeselvanindustries.common.BusinessRuleException;
import com.sreeselvanindustries.common.PhoneNormalizer;
import com.sreeselvanindustries.common.ResourceNotFoundException;
import com.sreeselvanindustries.customers.CustomerRepository;
import com.sreeselvanindustries.security.SecurityUserPrincipal;
import com.sreeselvanindustries.users.UserEntity;
import com.sreeselvanindustries.users.UserRepository;
import java.time.Instant;
import java.util.Arrays;
import java.util.Map;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GuestVerificationService {

    private final CustomerRepository customers;
    private final OtpChallengeHelper otpHelper;
    private final UserRepository users;
    private final GuestRecordLinker linker;
    private final AuditService audit;
    private final Environment env;

    public GuestVerificationService(
            CustomerRepository customers,
            OtpChallengeHelper otpHelper,
            UserRepository users,
            GuestRecordLinker linker,
            AuditService audit,
            Environment env
    ) {
        this.customers = customers;
        this.otpHelper = otpHelper;
        this.users = users;
        this.linker = linker;
        this.audit = audit;
        this.env = env;
    }

    @Transactional
    public OtpChallengeResponse issueOtp(SecurityUserPrincipal principal) {
        if (principal.getCustomerId() == null) {
            throw new BusinessRuleException("Guest linking is available for customer accounts only.");
        }
        long pending = customers.countByPhoneAndIsGuestTrueAndUserIdIsNullAndDeletedAtIsNull(principal.getPhone());
        if (pending == 0) {
            throw new BusinessRuleException("No unlinked guest enquiries match your mobile number.");
        }
        Instant deadline = OtpChallengeHelper.defaultExpiry();
        String code = otpHelper.createChallenge(principal.getUserId(), principal.getPhone(), VerificationPurpose.GUEST_LINK, deadline);
        boolean prod = Arrays.asList(env.getActiveProfiles()).contains("prod");
        return new OtpChallengeResponse(PhoneNormalizer.mask(principal.getPhone()), deadline, pending, prod ? null : code);
    }

    @Transactional
    public GuestLinkResultResponse verifyAndMerge(SecurityUserPrincipal principal, ConfirmGuestLinkRequest req) {
        if (principal.getCustomerId() == null) {
            throw new BusinessRuleException("Guest linking is available for customer accounts only.");
        }
        otpHelper.verifyChallenge(principal.getPhone(), VerificationPurpose.GUEST_LINK, req.otpCode());

        UserEntity account = users.findById(principal.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Account not found."));
        account.setPhoneVerified(true);
        users.save(account);

        GuestLinkResultResponse merged = linker.mergeByPhone(principal.getPhone(), principal.getCustomerId());
        audit.record(principal.getUserId(), "CUSTOMER", "GUEST_RECORDS_LINKED", "customers", principal.getCustomerId(),
                null, Map.of("mergedGuests", merged.linkedGuestCustomerCount(), "enquiries", merged.transferredEnquiriesCount()),
                "Linked verified guest records to registered customer");
        return merged;
    }
}
