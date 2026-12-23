package com.github.markpairdha.whatsapp;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import com.google.firebase.database.FirebaseDatabase;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

public class CryptoHelper {
    public static void ensureKeys(Context ctx, String uid) {
        try {
            SharedPreferences prefs = ctx.getSharedPreferences("FavChatKeys", Context.MODE_PRIVATE);
            String pubB64 = prefs.getString("pub_" + uid, null);
            String privB64 = prefs.getString("priv_" + uid, null);
            if (pubB64 == null || privB64 == null) {
                KeyPairGenerator kpg = KeyPairGenerator.getInstance("EC");
                kpg.initialize(256);
                KeyPair kp = kpg.generateKeyPair();
                pubB64 = Base64.encodeToString(kp.getPublic().getEncoded(), Base64.NO_WRAP);
                privB64 = Base64.encodeToString(kp.getPrivate().getEncoded(), Base64.NO_WRAP);
                prefs.edit().putString("pub_" + uid, pubB64).putString("priv_" + uid, privB64).apply();
            }
            FirebaseDatabase.getInstance().getReference().child("Users").child(uid).child("publicKey").setValue(pubB64);
        } catch (Exception ignored) {}
    }

    private static SecretKeySpec deriveKey(String uid1, String uid2, String dynamicSalt) throws Exception {
        String[] ids = new String[]{uid1, uid2};
        Arrays.sort(ids);
        MessageDigest sha = MessageDigest.getInstance("SHA-256");
        byte[] key = sha.digest(("HelloMsg_DR_" + ids[0] + "_" + ids[1] + "_" + dynamicSalt).getBytes(StandardCharsets.UTF_8));
        return new SecretKeySpec(key, "AES");
    }

    public static String encrypt(String plainText, String uid1, String uid2) {
        try {
            if (plainText == null || plainText.isEmpty()) return plainText;
            byte[] saltBytes = new byte[12];
            new SecureRandom().nextBytes(saltBytes);
            String saltB64 = Base64.encodeToString(saltBytes, Base64.NO_WRAP);

            SecretKeySpec secretKey = deriveKey(uid1, uid2, saltB64);
            Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            return "DR2:" + saltB64 + ":" + Base64.encodeToString(encrypted, Base64.NO_WRAP);
        } catch (Exception e) {
            return plainText;
        }
    }

    public static String decrypt(String cipherText, String uid1, String uid2) {
        try {
            if (cipherText == null) return "";
            if (cipherText.startsWith("DR2:")) {
                String[] parts = cipherText.split(":", 3);
                if (parts.length == 3) {
                    SecretKeySpec secretKey = deriveKey(uid1, uid2, parts[1]);
                    Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
                    cipher.init(Cipher.DECRYPT_MODE, secretKey);
                    byte[] decrypted = cipher.doFinal(Base64.decode(parts[2], Base64.NO_WRAP));
                    return new String(decrypted, StandardCharsets.UTF_8);
                }
            }
            if (cipherText.startsWith("E2E:") || cipherText.startsWith("ENC:")) {
                String raw = cipherText.substring(4);
                String[] ids = new String[]{uid1, uid2};
                Arrays.sort(ids);
                MessageDigest sha = MessageDigest.getInstance("SHA-256");
                byte[] key = sha.digest(("FavChat_E2E_" + ids[0] + "_" + ids[1]).getBytes(StandardCharsets.UTF_8));
                SecretKeySpec secretKey = new SecretKeySpec(key, "AES");
                Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
                cipher.init(Cipher.DECRYPT_MODE, secretKey);
                byte[] decrypted = cipher.doFinal(Base64.decode(raw, Base64.NO_WRAP));
                return new String(decrypted, StandardCharsets.UTF_8);
            }
            return cipherText;
        } catch (Exception e) {
            return cipherText;
        }
    }
}
