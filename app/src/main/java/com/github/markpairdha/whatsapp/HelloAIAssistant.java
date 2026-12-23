package com.github.markpairdha.whatsapp;

import java.security.SecureRandom;
import java.util.Locale;

public class HelloAIAssistant {

    private static final String[] TIPS = {
        "🛡️ हमेशा 12-Word Recovery Key को ऑफलाइन डायरी में लिखकर रखें।",
        "🎭 बड़े ग्रुप्स में अपनी पहचान गुप्त रखने के लिए Anonymous Group Mask का उपयोग करें।",
        "⏱ संवेदनशील चैट्स के लिए 10-सेकंड का Self-Destruct Timer सेट करें।",
        "🧮 भीड़ में ऐप छिपाने के लिए Decoy Calculator Mode चालू रखें।"
    };

    private static final String[] QUOTES = {
        "👑 \"बड़ा साम्राज्य बनाने के लिए धैर्य और हर एक कदम की मजबूती ज़रूरी है।\"",
        "🔥 \"जो भीड़ से अलग चलता है, वही अपनी नई पहचान बनाता है।\"",
        "🚀 \"प्राइवेसी कोई विकल्प नहीं, हर इंसान का बुनियादी अधिकार है।\""
    };

    public static boolean isSuspiciousLink(String text) {
        if (text == null) return false;
        String low = text.toLowerCase(Locale.ROOT);
        String[] redFlags = {"bit.ly/", "tinyurl.com", "kyc-update", "free-recharge", "lottery-win", "mod.apk", "hack-tool", "bank-verify"};
        for (String flag : redFlags) {
            if (low.contains(flag)) return true;
        }
        return false;
    }

    public static String processAICommand(String rawText) {
        if (rawText == null) return null;
        String t = rawText.trim().toLowerCase(Locale.ROOT);
        if (!t.startsWith("@ai")) return null;

        if (t.contains("password") || t.contains("pass")) {
            String chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789@#&!";
            SecureRandom r = new SecureRandom();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 16; i++) sb.append(chars.charAt(r.nextInt(chars.length())));
            return "🤖 Hello AI • Strong Password:\n🔑 " + sb.toString();
        } else if (t.contains("tip") || t.contains("security")) {
            return "🤖 Hello AI • Security Tip:\n" + TIPS[new SecureRandom().nextInt(TIPS.length)];
        } else if (t.contains("quote") || t.contains("motivation")) {
            return "🤖 Hello AI • Daily Inspiration:\n" + QUOTES[new SecureRandom().nextInt(QUOTES.length)];
        } else {
            return "🤖 Hello AI Assistant (Zero-Knowledge):\n• Type '@ai password' for 16-char strong key\n• Type '@ai tip' for privacy advice\n• Type '@ai quote' for leadership quote";
        }
    }
}
