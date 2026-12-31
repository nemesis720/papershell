package io.github.nemesis720.latch;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Salted, slow hash of the PIN. The PIN itself is never stored. No Android code. */
final class Pin {
    private static final int ROUNDS = 60000;

    static String hash(String pin) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return hex(salt) + ":" + hex(derive(pin, salt));
    }

    static boolean matches(String pin, String stored) {
        int c = stored.indexOf(':');
        return c > 0 && MessageDigest.isEqual(derive(pin, unhex(stored.substring(0, c))), unhex(stored.substring(c + 1)));
    }

    /** Wait after this many wrong tries in a row: none for 4, then 30 s, doubling up to 16 min. */
    static long waitAfter(int fails) {
        return fails < 5 ? 0 : 30000L << Math.min(fails - 5, 5);
    }

    static long waitLeft(long until, long now, int fails) {
        return Math.max(0, Math.min(until - now, waitAfter(fails)));
    }

    private static byte[] derive(String pin, byte[] salt) {
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(new PBEKeySpec(pin.toCharArray(), salt, ROUNDS, 256)).getEncoded();
        } catch (GeneralSecurityException e) { throw new IllegalStateException(e); }
    }

    private static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(Character.forDigit(x >> 4 & 15, 16)).append(Character.forDigit(x & 15, 16));
        return s.toString();
    }

    private static byte[] unhex(String s) {
        byte[] b = new byte[s.length() / 2];
        for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        return b;
    }
}
