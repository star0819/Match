package com.match.auth;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** 不依赖平台默认字符集；格式标记包含算法与工作因子，便于后续迁移。 */
final class PasswordHash {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int ITERATIONS = 600_000;
    private static final String PREFIX = "pbkdf2-sha256$" + ITERATIONS + "$";
    private static final int SALT_BYTES = 16;
    private static final int HASH_BYTES = 32;

    private PasswordHash() {}

    static String encode(String password) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        Base64.Encoder encoder = Base64.getEncoder();
        return PREFIX + encoder.encodeToString(salt) + "$" + encoder.encodeToString(derive(password, salt));
    }

    static boolean matches(String password, String encoded) {
        // 用户不存在时也做同等开销的计算，且绝不允许空记录通过。
        if (encoded == null || !encoded.startsWith(PREFIX)) {
            derive(password, new byte[SALT_BYTES]);
            return false;
        }
        String[] parts = encoded.substring(PREFIX.length()).split("\\$", -1);
        if (parts.length != 2) {
            return false;
        }
        try {
            byte[] salt = Base64.getDecoder().decode(parts[0]);
            byte[] expected = Base64.getDecoder().decode(parts[1]);
            return salt.length == SALT_BYTES && expected.length == HASH_BYTES
                    && MessageDigest.isEqual(expected, derive(password, salt));
        } catch (IllegalArgumentException malformedHash) {
            return false;
        }
    }

    private static byte[] derive(String password, byte[] salt) {
        PBEKeySpec key = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, HASH_BYTES * 8);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(key).getEncoded();
        } catch (GeneralSecurityException unavailable) {
            throw new IllegalStateException("密码散列算法不可用", unavailable);
        } finally {
            key.clearPassword();
        }
    }
}
