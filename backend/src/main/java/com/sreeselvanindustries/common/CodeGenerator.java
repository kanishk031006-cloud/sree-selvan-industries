package com.sreeselvanindustries.common;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public final class CodeGenerator {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final DateTimeFormatter COMPACT_DATE = DateTimeFormatter.BASIC_ISO_DATE;

    private CodeGenerator() {
    }

    public static String nextCode(String prefix) {
        StringBuilder code = new StringBuilder(prefix).append('-').append(LocalDate.now().format(COMPACT_DATE)).append('-');
        for (int idx = 0; idx < 6; idx++) {
            code.append(ALPHABET.charAt(SECURE_RANDOM.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }

    public static String nextNumericOtp(int length) {
        StringBuilder otp = new StringBuilder(length);
        for (int idx = 0; idx < length; idx++) {
            otp.append(SECURE_RANDOM.nextInt(10));
        }
        return otp.toString();
    }
}
