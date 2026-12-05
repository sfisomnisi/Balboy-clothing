package com.balboy.util;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class PasswordUtil {
    private static final int ITER = 65000;
    private PasswordUtil() {}

    public static boolean isHashed(String stored) { return stored != null && stored.startsWith("pbkdf2$"); }

    public static String hash(String password) {
        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            return "pbkdf2$" + Base64.getEncoder().encodeToString(salt) + "$" + derive(password, salt);
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    /** Accepts hashed passwords and legacy plain-text ones (upgraded on next login). */
    public static boolean verify(String password, String stored) {
        if (password == null || stored == null) return false;
        if (!isHashed(stored)) return MessageDigest.isEqual(password.getBytes(), stored.getBytes());
        try {
            String[] p = stored.split("\\$");
            byte[] salt = Base64.getDecoder().decode(p[1]);
            return MessageDigest.isEqual(derive(password, salt).getBytes(), p[2].getBytes());
        } catch (Exception e) { return false; }
    }

    private static String derive(String password, byte[] salt) throws Exception {
        SecretKeyFactory f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        byte[] h = f.generateSecret(new PBEKeySpec(password.toCharArray(), salt, ITER, 256)).getEncoded();
        return Base64.getEncoder().encodeToString(h);
    }
}
