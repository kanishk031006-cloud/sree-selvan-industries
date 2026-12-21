package com.sreeselvanindustries.common;

public final class PhoneNormalizer {

    private PhoneNormalizer() {
    }

    public static String normalize(String rawPhone) {
        if (rawPhone == null) {
            return null;
        }
        String digitsAndPlus = rawPhone.trim().replaceAll("[\\s\\-()]", "");
        if (digitsAndPlus.startsWith("+91") && digitsAndPlus.length() == 13) {
            return digitsAndPlus.substring(3);
        }
        if (digitsAndPlus.startsWith("91") && digitsAndPlus.length() == 12) {
            return digitsAndPlus.substring(2);
        }
        if (digitsAndPlus.startsWith("0") && digitsAndPlus.length() == 11) {
            return digitsAndPlus.substring(1);
        }
        return digitsAndPlus;
    }

    public static String mask(String phone) {
        if (phone == null || phone.length() < 4) {
            return "****";
        }
        return "*".repeat(phone.length() - 4) + phone.substring(phone.length() - 4);
    }
}
