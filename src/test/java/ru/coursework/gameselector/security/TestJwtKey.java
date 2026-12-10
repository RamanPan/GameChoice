package ru.coursework.gameselector.security;

import java.util.Base64;

/** Public fixture only. Never used by runtime configuration. */
public final class TestJwtKey {
    private TestJwtKey() {}

    public static String encoded() {
        byte[] bytes = new byte[64];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) i;
        }
        return Base64.getEncoder().encodeToString(bytes);
    }
}
