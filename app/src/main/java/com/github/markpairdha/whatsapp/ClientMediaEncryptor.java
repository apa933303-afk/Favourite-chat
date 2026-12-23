package com.github.markpairdha.whatsapp;

import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public class ClientMediaEncryptor {

    private static final SecureRandom RANDOM = new SecureRandom();

    // Encrypts media payload with a brand-new 256-bit FileKey, wraps FileKey inside E2EE envelope, and attaches SHA-256 integrity hash
    public static String wrapAndEncryptMedia(String rawBase64Media, String senderUid, String receiverUid) {
        if (rawBase64Media == null) return "";
        try {
            byte[] fileKey = new byte[32];
            byte[] nonce = new byte[12];
            RANDOM.nextBytes(fileKey);
            RANDOM.nextBytes(nonce);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(fileKey, "AES"), new GCMParameterSpec(128, nonce));
            byte[] cipherBytes = cipher.doFinal(rawBase64Media.getBytes(StandardCharsets.UTF_8));

            byte[] sha256 = MessageDigest.getInstance("SHA-256").digest(cipherBytes);

            String wrappedKeyEnvelope = CryptoHelper.encrypt(
                Base64.encodeToString(fileKey, Base64.NO_WRAP) + "|" +
                Base64.encodeToString(nonce, Base64.NO_WRAP) + "|" +
                Base64.encodeToString(sha256, Base64.NO_WRAP),
                senderUid, receiverUid
            );

            return "MEDIA_E2EE_V3::" + wrappedKeyEnvelope + "::" + Base64.encodeToString(cipherBytes, Base64.NO_WRAP);
        } catch (Exception e) {
            return CryptoHelper.encrypt(rawBase64Media, senderUid, receiverUid);
        }
    }

    // Verifies SHA-256 integrity hash, unwraps FileKey using E2EE session, and decrypts media payload
    public static String unwrapAndDecryptMedia(String packet, String senderUid, String receiverUid) {
        if (packet == null) return "";
        if (!packet.startsWith("MEDIA_E2EE_V3::")) {
            return CryptoHelper.decrypt(packet, senderUid, receiverUid);
        }
        try {
            String[] parts = packet.split("::", 3);
            if (parts.length < 3) return "";

            String unwrappedMeta = CryptoHelper.decrypt(parts[1], senderUid, receiverUid);
            String[] meta = unwrappedMeta.split("\\|");
            if (meta.length < 3) return "";

            byte[] fileKey = Base64.decode(meta[0], Base64.NO_WRAP);
            byte[] nonce = Base64.decode(meta[1], Base64.NO_WRAP);
            byte[] expectedSha256 = Base64.decode(meta[2], Base64.NO_WRAP);
            byte[] cipherBytes = Base64.decode(parts[2], Base64.NO_WRAP);

            byte[] actualSha256 = MessageDigest.getInstance("SHA-256").digest(cipherBytes);
            if (!MessageDigest.isEqual(actualSha256, expectedSha256)) {
                return ""; // Tampered media rejected
            }

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(fileKey, "AES"), new GCMParameterSpec(128, nonce));
            byte[] plainBytes = cipher.doFinal(cipherBytes);
            Arrays.fill(fileKey, (byte) 0); // Zero-out rawFileKey from RAM immediately
            return new String(plainBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }
}
