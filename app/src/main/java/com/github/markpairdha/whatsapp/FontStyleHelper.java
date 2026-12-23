package com.github.markpairdha.whatsapp;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

public class FontStyleHelper {

    public static float getFontScale(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("HelloFontPrefs", Context.MODE_PRIVATE);
        return sp.getFloat("font_scale", 1.0f); // 0.85f = Small, 1.0f = Medium, 1.2f = Large
    }

    public static void setFontScale(Context ctx, float scale) {
        ctx.getSharedPreferences("HelloFontPrefs", Context.MODE_PRIVATE).edit().putFloat("font_scale", scale).apply();
    }

    public static Typeface getRoyalTypeface(Context ctx) {
        return Typeface.create("sans-serif-medium", Typeface.NORMAL);
    }

    public static void applyUniformStyle(Context ctx, View root) {
        if (root == null) return;
        float scale = getFontScale(ctx);
        Typeface tf = getRoyalTypeface(ctx);
        applyRecursive(root, tf, scale);
    }

    private static void applyRecursive(View v, Typeface tf, float scale) {
        if (v instanceof TextView) {
            TextView tv = (TextView) v;
            int style = tv.getTypeface() != null ? tv.getTypeface().getStyle() : Typeface.NORMAL;
            tv.setTypeface(tf, style);
            if (tv.getTag(R.id.input_message) == null) {
                float px = tv.getTextSize();
                float sp = px / tv.getResources().getDisplayMetrics().scaledDensity;
                tv.setTag(R.id.input_message, sp);
                tv.setTextSize(sp * scale);
            } else {
                float baseSp = (Float) tv.getTag(R.id.input_message);
                tv.setTextSize(baseSp * scale);
            }
        } else if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                applyRecursive(vg.getChildAt(i), tf, scale);
            }
        }
    }
}
