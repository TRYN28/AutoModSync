package com.automodsync.common.security;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class HashVerifier {

    private HashVerifier() {}

    public static String sha256Hex(Path file) throws IOException {
        MessageDigest md = newSha256();
        byte[] buf = new byte[64 * 1024];
        try (InputStream in = Files.newInputStream(file)) {
            int read;
            while ((read = in.read(buf)) != -1) {
                md.update(buf, 0, read);
            }
        }
        return HexFormat.of().formatHex(md.digest());
    }

    public static String sha256Hex(byte[] data) {
        MessageDigest md = newSha256();
        return HexFormat.of().formatHex(md.digest(data));
    }

    public static boolean verifySha256(Path file, String expectedHex) throws IOException {
        if (expectedHex == null || !expectedHex.matches("^[a-fA-F0-9]{64}$")) {
            return false;
        }
        String actual = sha256Hex(file);
        return MessageDigest.isEqual(
                actual.toLowerCase().getBytes(),
                expectedHex.toLowerCase().getBytes()
        );
    }

    private static MessageDigest newSha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible en este JVM.", e);
        }
    }
}
