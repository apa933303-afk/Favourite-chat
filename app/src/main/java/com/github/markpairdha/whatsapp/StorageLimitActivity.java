package com.github.markpairdha.whatsapp;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class StorageLimitActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final SharedPreferences sp = getSharedPreferences("FavChatPrefs", MODE_PRIVATE);
        int currentLimit = sp.getInt("rolling_msg_limit", 500);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFFF2F2F7);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(Color.WHITE);
        header.setElevation(2f);
        header.setPadding(44, 48, 44, 36);

        TextView title = new TextView(this);
        title.setText("Rolling Message Limit & Zero Backup");
        title.setTextColor(Color.BLACK);
        title.setTextSize(22f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        header.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Current Limit: Last " + currentLimit + " messages • Older messages auto-shred");
        sub.setTextColor(0xFF8E8E93);
        sub.setTextSize(13f);
        sub.setPadding(0, 6, 0, 0);
        header.addView(sub);
        root.addView(header);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(32, 28, 32, 36);

        int[] limits = {1, 2, 3, 5, 10, 50, 500, 5000};
        String[] descs = {
            "Keep only 1 latest message (Ultra-Ephemeral)",
            "Keep only 2 latest messages",
            "Keep only 3 latest messages",
            "Keep only 5 latest messages",
            "Keep only 10 latest messages",
            "Keep 50 latest messages per chat",
            "Keep 500 latest messages per chat (Default)",
            "Keep up to 5000 latest messages per chat"
        };

        for (int i = 0; i < limits.length; i++) {
            final int lim = limits[i];
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackgroundResource(R.drawable.royal_setting_card);
            card.setElevation(2f);
            card.setPadding(34, 26, 32, 26);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, 14);
            card.setLayoutParams(lp);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);

            TextView t1 = new TextView(this);
            t1.setText("Limit: " + lim + (lim == 1 ? " Message" : " Messages"));
            t1.setTextColor(lim == currentLimit ? 0xFFF59E0B : Color.BLACK);
            t1.setTextSize(16f);
            t1.setTypeface(null, android.graphics.Typeface.BOLD);
            col.addView(t1);

            TextView t2 = new TextView(this);
            t2.setText(descs[i]);
            t2.setTextColor(0xFF8E8E93);
            t2.setTextSize(12f);
            t2.setPadding(0, 4, 0, 0);
            col.addView(t2);

            card.addView(col, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tick = new TextView(this);
            tick.setText(lim == currentLimit ? "✓" : "›");
            tick.setTextColor(lim == currentLimit ? 0xFFF59E0B : 0xFFC7C7CC);
            tick.setTextSize(20f);
            tick.setTypeface(null, android.graphics.Typeface.BOLD);
            card.addView(tick);

            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    sp.edit().putInt("rolling_msg_limit", lim).apply();
                    HapticHelper.success(StorageLimitActivity.this);
                    Toast.makeText(StorageLimitActivity.this, "Rolling Limit set to " + lim + " messages!", Toast.LENGTH_SHORT).show();
                    recreate();
                }
            });
            body.addView(card);
        }

        // Clear Temp Cache Card (Zero Internal Storage Retention)
        LinearLayout wipeCard = new LinearLayout(this);
        wipeCard.setOrientation(LinearLayout.VERTICAL);
        wipeCard.setBackgroundResource(R.drawable.royal_setting_card);
        wipeCard.setElevation(2f);
        wipeCard.setPadding(34, 28, 34, 28);
        TextView wt = new TextView(this);
        wt.setText("Wipe Local Media Cache (Zero-Backup Policy)");
        wt.setTextColor(0xFFFF3B30);
        wt.setTextSize(15f);
        wt.setTypeface(null, android.graphics.Typeface.BOLD);
        wipeCard.addView(wt);
        wipeCard.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                java.io.File c = getCacheDir();
                if (c != null && c.listFiles() != null) {
                    for (java.io.File f : c.listFiles()) f.delete();
                }
                Toast.makeText(StorageLimitActivity.this, "All local media cache wiped!", Toast.LENGTH_SHORT).show();
            }
        });
        body.addView(wipeCard);

        root.addView(body);
        scroll.addView(root);
        setContentView(scroll);
    }
}
