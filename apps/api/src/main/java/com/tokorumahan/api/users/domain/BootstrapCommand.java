package com.tokorumahan.api.users.domain;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Perintah domain untuk bootstrap akun Pemilik pertama.
 * PIN tidak pernah ditampilkan pada {@link #toString()} (CON-11).
 */
public final class BootstrapCommand {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9._-]+$");
    private static final Pattern PIN_PATTERN = Pattern.compile("^[0-9]{4,8}$");

    private final String username;
    private final String fullName;
    private final String initialPin;

    private BootstrapCommand(String username, String fullName, String initialPin) {
        this.username = username;
        this.fullName = fullName;
        this.initialPin = initialPin;
    }

    public static BootstrapCommand of(String rawUsername, String rawFullName, String rawInitialPin) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();

        String normalizedUsername = rawUsername == null ? "" : rawUsername.trim();
        if (normalizedUsername.length() < 3 || normalizedUsername.length() > 50) {
            fieldErrors.put("username", "Username harus terdiri dari 3 sampai 50 karakter.");
        } else if (!USERNAME_PATTERN.matcher(normalizedUsername).matches()) {
            fieldErrors.put(
                    "username",
                    "Username hanya boleh berisi huruf, angka, titik, garis bawah, atau tanda hubung.");
        }

        String normalizedFullName = rawFullName == null ? "" : rawFullName.trim();
        if (normalizedFullName.isEmpty() || normalizedFullName.length() > 100) {
            fieldErrors.put("full_name", "Nama lengkap wajib diisi (maksimal 100 karakter).");
        }

        if (rawInitialPin == null || !PIN_PATTERN.matcher(rawInitialPin).matches()) {
            fieldErrors.put("initial_pin", "PIN awal harus terdiri dari 4 sampai 8 digit angka.");
        }

        if (!fieldErrors.isEmpty()) {
            throw new InvalidBootstrapInputException(
                    "Data setup awal tidak valid. Periksa kembali masukan Anda.",
                    fieldErrors);
        }

        return new BootstrapCommand(normalizedUsername, normalizedFullName, rawInitialPin);
    }

    public String username() {
        return username;
    }

    public String fullName() {
        return fullName;
    }

    public String initialPin() {
        return initialPin;
    }

    @Override
    public String toString() {
        return "BootstrapCommand{username='" + username
                + "', fullName='" + fullName
                + "', initialPin='[REDACTED]'}";
    }
}
