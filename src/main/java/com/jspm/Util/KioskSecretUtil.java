
package com.jspm.Util;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public class KioskSecretUtil {

    private static final SecureRandom RANDOM = new SecureRandom();

    public static String generateRegistrationCode() {
        int number = RANDOM.nextInt(100_000_000);
        return String.format("%08d", number);
    }

    public static String generateDeviceCredential() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    public static String hash(String value) {
        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hashedBytes =
                    digest.digest(value.getBytes(
                            java.nio.charset.StandardCharsets.UTF_8));

            StringBuilder result = new StringBuilder();

            for (byte b : hashedBytes) {
                result.append(String.format("%02x", b));
            }

            return result.toString();

        } catch (Exception e) {
            throw new RuntimeException("Unable to hash secret", e);
        }
    }
}
