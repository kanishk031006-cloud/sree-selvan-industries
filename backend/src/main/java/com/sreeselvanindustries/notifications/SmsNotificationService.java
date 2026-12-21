package com.sreeselvanindustries.notifications;

import com.sreeselvanindustries.audit.AuditService;
import com.sreeselvanindustries.common.PhoneNormalizer;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class SmsNotificationService {

    private static final Logger log = LoggerFactory.getLogger(SmsNotificationService.class);

    private final AuditService auditService;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    @Value("${SMS_PROVIDER:NONE}")
    private String smsProvider;

    @Value("${TWILIO_ACCOUNT_SID:}")
    private String twilioAccountSid;

    @Value("${TWILIO_AUTH_TOKEN:}")
    private String twilioAuthToken;

    @Value("${TWILIO_FROM_NUMBER:}")
    private String twilioFromNumber;

    @Value("${FAST2SMS_API_KEY:}")
    private String fast2SmsApiKey;

    public SmsNotificationService(AuditService auditService) {
        this.auditService = auditService;
    }

    public SmsDispatchResult sendSms(String rawPhone, String message) {
        String normalizedPhone = PhoneNormalizer.normalize(rawPhone);
        String provider = smsProvider != null ? smsProvider.trim().toUpperCase() : "NONE";

        boolean delivered = false;
        String statusDetail;

        if ("TWILIO".equals(provider) && !twilioAccountSid.isBlank() && !twilioAuthToken.isBlank() && !twilioFromNumber.isBlank()) {
            delivered = sendViaTwilio(normalizedPhone, message);
            statusDetail = delivered ? "DELIVERED_TWILIO" : "TWILIO_FAILED";
        } else if ("FAST2SMS".equals(provider) && !fast2SmsApiKey.isBlank()) {
            delivered = sendViaFast2Sms(normalizedPhone, message);
            statusDetail = delivered ? "DELIVERED_FAST2SMS" : "FAST2SMS_FAILED";
        } else {
            log.info("[SMS_ALERT_LOG_ONLY] To=+91{} | Message=\"{}\"", normalizedPhone, message);
            statusDetail = "LOGGED_NO_PROVIDER_CONFIGURED";
        }

        auditService.record(
                null,
                "ADMIN_GATE",
                "ADMIN_LOGIN_SMS_ALERT",
                "NOTIFICATION",
                null,
                null,
                Map.of(
                        "targetPhone", PhoneNormalizer.mask(normalizedPhone),
                        "provider", provider,
                        "status", statusDetail
                ),
                "Admin login SMS alert (" + statusDetail + ") to " + PhoneNormalizer.mask(normalizedPhone)
        );

        return new SmsDispatchResult(PhoneNormalizer.mask(normalizedPhone), statusDetail, delivered);
    }

    private boolean sendViaTwilio(String tenDigitPhone, String message) {
        try {
            String toNumber = tenDigitPhone.startsWith("+") ? tenDigitPhone : "+91" + tenDigitPhone;
            String form = "To=" + URLEncoder.encode(toNumber, StandardCharsets.UTF_8)
                    + "&From=" + URLEncoder.encode(twilioFromNumber, StandardCharsets.UTF_8)
                    + "&Body=" + URLEncoder.encode(message, StandardCharsets.UTF_8);

            String basicAuth = Base64.getEncoder().encodeToString(
                    (twilioAccountSid + ":" + twilioAuthToken).getBytes(StandardCharsets.UTF_8)
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.twilio.com/2010-04-01/Accounts/" + twilioAccountSid + "/Messages.json"))
                    .header("Authorization", "Basic " + basicAuth)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .timeout(Duration.ofSeconds(10))
                    .POST(HttpRequest.BodyPublishers.ofString(form))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return true;
            }
            log.warn("Twilio SMS failed with status {}: {}", response.statusCode(), response.body());
            return false;
        } catch (Exception ex) {
            log.warn("Twilio SMS exception: {}", ex.getMessage());
            return false;
        }
    }

    private boolean sendViaFast2Sms(String tenDigitPhone, String message) {
        try {
            String payload = "{\"route\":\"q\",\"message\":" + jsonEscape(message)
                    + ",\"numbers\":" + jsonEscape(tenDigitPhone) + "}";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://www.fast2sms.com/dev/bulkV2"))
                    .header("authorization", fast2SmsApiKey)
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(10))
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return true;
            }
            log.warn("Fast2SMS failed with status {}: {}", response.statusCode(), response.body());
            return false;
        } catch (Exception ex) {
            log.warn("Fast2SMS exception: {}", ex.getMessage());
            return false;
        }
    }

    private static String jsonEscape(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    public record SmsDispatchResult(String maskedPhone, String status, boolean delivered) {
    }
}
