package com.github.markpairdha.whatsapp;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class StorageLimitActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFFFFDF5);
        root.setPadding(48, 60, 48, 48);

        TextView title = new TextView(this);
        title.setText("⏱ Storage & Auto-Clean Limit");
        title.setTextColor(0xFF1A1200);
        title.setTextSize(22f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Choose how many recent messages to keep per chat before auto-cleaning:");
        sub.setTextColor(0xFF5D4037);
        sub.setTextSize(14f);
        sub.setPadding(0, 12, 0, 32);
        root.addView(sub);

        final SharedPreferences prefs = getSharedPreferences("FavChatPrefs", MODE_PRIVATE);
        int currentLimit = prefs.getInt("chat_msg_limit", 50);

        final RadioGroup rg = new RadioGroup(this);
        int[] limits = {20, 50, 100, 500};
        String[] labels = {
            "Ultra Private — Keep last 20 messages",
            "Balanced (Recommended) — Keep last 50 messages",
            "Standard — Keep last 100 messages",
            "Archive Mode — Keep last 500 messages"
        };

        for (int i = 0; i < limits.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(limits[i]);
            rb.setText(labels[i]);
            rb.setTextColor(0xFF111111);
            rb.setTextSize(15f);
            rb.setPadding(24, 28, 24, 28);
            rb.setBackgroundResource(R.drawable.royal_setting_card);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, 18);
            rb.setLayoutParams(lp);
            if (limits[i] == currentLimit) rb.setChecked(true);
            rg.addView(rb);
        }
        root.addView(rg);

        Button saveBtn = new Button(this);
        saveBtn.setText("Save Chat Limit");
        saveBtn.setBackgroundResource(R.drawable.btn_emerald_pill);
        saveBtn.setTextColor(0xFF1A1200);
        saveBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 130);
        bLp.setMargins(0, 28, 0, 0);
        saveBtn.setLayoutParams(bLp);
        saveBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                int sel = rg.getCheckedRadioButtonId();
                if (sel > 0) {
                    prefs.edit().putInt("chat_msg_limit", sel).apply();
                    Toast.makeText(StorageLimitActivity.this, "✅ Chat limit set to " + sel + " messages!", Toast.LENGTH_SHORT).show();
                    finish();
                }
            }
        });
        root.addView(saveBtn);
        Button clearCacheBtn = new Button(this);
        clearCacheBtn.setText("🧹 Clear Cache & Temp Media (Telegram Style)");
        clearCacheBtn.setAllCaps(false);
        clearCacheBtn.setBackgroundColor(0xFFFFEBEE);
        clearCacheBtn.setTextColor(0xFFC62828);
        clearCacheBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams ccLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 125);
        ccLp.setMargins(0, 20, 0, 0);
        clearCacheBtn.setLayoutParams(ccLp);
        clearCacheBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                long freedBytes = 0;
                java.io.File cache = getCacheDir();
                if (cache != null && cache.listFiles() != null) {
                    for (java.io.File f : cache.listFiles()) {
                        freedBytes += f.length();
                        f.delete();
                    }
                }
                HapticHelper.success(StorageLimitActivity.this);
                Toast.makeText(StorageLimitActivity.this, "🧹 Cache Cleared! Freed " + (freedBytes / 1024) + " KB", Toast.LENGTH_LONG).show();
            }
        });
        root.addView(clearCacheBtn);
        setContentView(root);
    }
}
