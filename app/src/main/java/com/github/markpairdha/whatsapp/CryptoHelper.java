package com.github.markpairdha.whatsapp;

import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

public class CryptoHelper {
    private static SecretKeySpec getChatKey(String uid1, String uid2) throws Exception {
        String[] ids = new String[]{uid1, uid2};
        Arrays.sort(ids);
        String combined = "FavChat_Sec_" + ids[0] + "_" + ids[1];
        MessageDigest sha = MessageDigest.getInstance("SHA-256");
        byte[] key = sha.digest(combined.getBytes(StandardCharsets.UTF_8));
        return new SecretKeySpec(key, "AES");
    }

    public static String encrypt(String plainText, String uid1, String uid2) {
        try {
            if (plainText == null || plainText.isEmpty()) return plainText;
            SecretKeySpec secretKey = getChatKey(uid1, uid2);
            Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            return "ENC:" + Base64.encodeToString(encrypted, Base64.NO_WRAP);
        } catch (Exception e) {
            return plainText;
        }
    }

    public static String decrypt(String cipherText, String uid1, String uid2) {
        try {
            if (cipherText == null || !cipherText.startsWith("ENC:")) return cipherText;
            String raw = cipherText.substring(4);
            SecretKeySpec secretKey = getChatKey(uid1, uid2);
            Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
            cipher.init(Cipher.DECRYPT_MODE, secretKey);
            byte[] decrypted = cipher.doFinal(Base64.decode(raw, Base64.NO_WRAP));
            return new String(decrypted, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return cipherText;
        }
    }
}
