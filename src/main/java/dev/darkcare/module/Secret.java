package dev.darkcare.module;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Скрытое меню. Пароль проверяется на стороне клиента (сравнение хеша SHA-256), это защита от случайного
 * открытия, а не настоящая защита: код мода открыт.
 */
public final class Secret {
    private static final String HASH = "d0171da0c6ac194928cb4ae9a86a8075125f850e67c458a337237c50b6a652a7";
    public static boolean unlocked;

    private Secret() {
    }

    public static boolean tryUnlock(String password) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) {
                sb.append(String.format("%02x", b));
            }
            if (sb.toString().equals(HASH)) {
                unlocked = true;
            }
        } catch (Exception ignored) {
        }
        return unlocked;
    }
}
