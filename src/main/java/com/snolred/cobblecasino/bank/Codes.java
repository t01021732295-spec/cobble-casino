package com.snolred.cobblecasino.bank;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/** 카드 번호(룬 검증 숫자) · 계좌번호 · 비밀번호 암호화 */
public final class Codes {
    private Codes() {}

    private static final SecureRandom RANDOM = new SecureRandom();

    /** 앞 15자리로 마지막 검증 숫자를 만든다 (실제 카드와 같은 룬 알고리즘) */
    public static int luhnDigit(String first15) {
        int sum = 0;
        for (int i = 0; i < first15.length(); i++) {
            int d = first15.charAt(first15.length() - 1 - i) - '0';
            if (i % 2 == 0) {
                d *= 2;
                if (d > 9) d -= 9;
            }
            sum += d;
        }
        return (10 - sum % 10) % 10;
    }

    public static boolean luhnValid(String no) {
        if (no == null || no.length() != 16 || !no.chars().allMatch(Character::isDigit)) return false;
        return luhnDigit(no.substring(0, 15)) == no.charAt(15) - '0';
    }

    /** 7300 + 등급 2자리 + 일련번호 9자리 + 검증 1자리 */
    public static String cardNumber(int tier, long serial) {
        String head = "7300" + String.format("%02d", Tiers.clamp(tier)) + String.format("%09d", serial % 1_000_000_000L);
        return head + luhnDigit(head);
    }

    /** 110-XXX-XXXXXX */
    public static String randomAccountNo() {
        return String.format("110-%03d-%06d", RANDOM.nextInt(1000), RANDOM.nextInt(1_000_000));
    }

    public static String salt() {
        byte[] b = new byte[8];
        RANDOM.nextBytes(b);
        return hex(b);
    }

    public static String hashPin(String salt, String pin) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return hex(md.digest((salt + ":" + pin).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static boolean validPin(String pin) {
        return pin != null && pin.length() == 4 && pin.chars().allMatch(Character::isDigit);
    }

    private static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }
}
