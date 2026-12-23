package com.github.markpairdha.whatsapp;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;

public class ThemeManagerHelper {

    public static int getChatBgColor(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("HelloThemePrefs", Context.MODE_PRIVATE);
        return sp.getInt("chat_bg", Color.parseColor("#FFFDF5"));
    }

    public static int getSenderBubbleColor(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("HelloThemePrefs", Context.MODE_PRIVATE);
        return sp.getInt("sender_bubble", Color.parseColor("#FFE082"));
    }

    public static int getReceiverBubbleColor(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("HelloThemePrefs", Context.MODE_PRIVATE);
        return sp.getInt("receiver_bubble", Color.parseColor("#FFFFFF"));
    }

    public static int getBubbleTextColor(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("HelloThemePrefs", Context.MODE_PRIVATE);
        return sp.getInt("bubble_text", Color.parseColor("#111111"));
    }

    public static boolean isSendWithEnter(Context ctx) {
        return ctx.getSharedPreferences("HelloThemePrefs", Context.MODE_PRIVATE).getBoolean("send_with_enter", false);
    }

    public static void saveTheme(Context ctx, int chatBg, int senderCol, int receiverCol, int textCol) {
        ctx.getSharedPreferences("HelloThemePrefs", Context.MODE_PRIVATE).edit()
            .putInt("chat_bg", chatBg)
            .putInt("sender_bubble", senderCol)
            .putInt("receiver_bubble", receiverCol)
            .putInt("bubble_text", textCol)
            .apply();
    }

    public static void resetToDefault(Context ctx) {
        saveTheme(ctx,
            Color.parseColor("#FFFDF5"),
            Color.parseColor("#FFE082"),
            Color.parseColor("#FFFFFF"),
            Color.parseColor("#111111")
        );
    }

    public static String exportThemeCode(Context ctx) {
        return String.format("HELLOTHEME#%06X#%06X#%06X#%06X",
            (0xFFFFFF & getChatBgColor(ctx)),
            (0xFFFFFF & getSenderBubbleColor(ctx)),
            (0xFFFFFF & getReceiverBubbleColor(ctx)),
            (0xFFFFFF & getBubbleTextColor(ctx))
        );
    }

    public static boolean importThemeCode(Context ctx, String code) {
        try {
            if (code == null || !code.startsWith("HELLOTHEME#")) return false;
            String[] p = code.trim().split("#");
            if (p.length < 5) return false;
            int bg = Color.parseColor("#" + p[1]);
            int sCol = Color.parseColor("#" + p[2]);
            int rCol = Color.parseColor("#" + p[3]);
            int tCol = Color.parseColor("#" + p[4]);
            saveTheme(ctx, bg, sCol, rCol, tCol);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static GradientDrawable makeBubbleDrawable(int fillColor, boolean isSender) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        if (isSender) {
            gd.setCornerRadii(new float[]{45, 45, 45, 45, 10, 10, 45, 45});
        } else {
            gd.setCornerRadii(new float[]{45, 45, 45, 45, 45, 45, 10, 10});
        }
        gd.setStroke(3, Color.parseColor("#FFB300"));
        return gd;
    }
}
