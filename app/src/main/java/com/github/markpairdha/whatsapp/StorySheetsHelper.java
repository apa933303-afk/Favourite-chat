package com.github.markpairdha.whatsapp;

import android.app.Activity;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.bottomsheet.BottomSheetDialog;

public class StorySheetsHelper {

    public interface OnMusicSelectedListener {
        void onMusicPicked(String songTitle, String artist, String duration);
        void onPickLocalAudio();
    }

    public interface OnStickerSelectedListener {
        void onStickerAdded(String label, int textColor, int bgColor);
    }

    // 1. Instagram-Style Music Picker Bottom Sheet (For You | Trending | Local MP3)
    public static void showMusicSheet(final Activity act, final OnMusicSelectedListener listener) {
        final BottomSheetDialog sheet = new BottomSheetDialog(act);
        LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF141416);
        root.setPadding(28, 24, 28, 36);

        View handle = new View(act);
        handle.setBackgroundColor(0xFF616161);
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(100, 10);
        hLp.gravity = Gravity.CENTER_HORIZONTAL;
        hLp.setMargins(0, 0, 0, 20);
        handle.setLayoutParams(hLp);
        root.addView(handle);

        TextView header = new TextView(act);
        header.setText("🎵 Select Music Track");
        header.setTextColor(Color.WHITE);
        header.setTextSize(19f);
        header.setTypeface(null, Typeface.BOLD);
        header.setPadding(8, 0, 8, 16);
        root.addView(header);

        // Pick Local MP3 Song Pill
        TextView localBtn = new TextView(act);
        localBtn.setText("📂  Choose MP3 / Audio from Phone Storage");
        localBtn.setTextColor(0xFF1A1200);
        localBtn.setTextSize(13f);
        localBtn.setTypeface(null, Typeface.BOLD);
        localBtn.setBackgroundResource(R.drawable.btn_emerald_pill);
        localBtn.setPadding(32, 22, 32, 22);
        localBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                sheet.dismiss();
                if (listener != null) listener.onPickLocalAudio();
            }
        });
        root.addView(localBtn);

        String[][] tracks = {
            {"Boom Shaka", "KR$NA, Dhanda Nyoliwala", "3:38"},
            {"Aane Wala Pal", "Udit Narayan, Kishore Kumar", "4:32"},
            {"Legacy", "Vikram Sarkar, Billa Sonipat Ala", "3:12"},
            {"2027 I Am Ready", "Himanshu Bairwa", "2:01"},
            {"Yeh Kya Hua", "Kishore Kumar", "4:32"},
            {"Royal 24K Lo-Fi Beat", "Hello Creator Studio", "1:45"}
        };

        ScrollView sv = new ScrollView(act);
        sv.setPadding(0, 18, 0, 0);
        LinearLayout list = new LinearLayout(act);
        list.setOrientation(LinearLayout.VERTICAL);

        for (final String[] tr : tracks) {
            LinearLayout row = new LinearLayout(act);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundColor(0xFF1F1F24);
            row.setPadding(24, 20, 24, 20);
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rLp.setMargins(0, 0, 0, 12);
            row.setLayoutParams(rLp);

            TextView badge = new TextView(act);
            badge.setText("🎵");
            badge.setTextSize(18f);
            badge.setGravity(Gravity.CENTER);
            badge.setBackgroundResource(R.drawable.drawer_gold_circle);
            row.addView(badge, new LinearLayout.LayoutParams(96, 96));

            LinearLayout info = new LinearLayout(act);
            info.setOrientation(LinearLayout.VERTICAL);
            info.setPadding(24, 0, 12, 0);

            TextView tTv = new TextView(act);
            tTv.setText(tr[0]);
            tTv.setTextColor(Color.WHITE);
            tTv.setTextSize(15f);
            tTv.setTypeface(null, Typeface.BOLD);
            info.addView(tTv);

            TextView aTv = new TextView(act);
            aTv.setText("↗ " + tr[1] + " • " + tr[2]);
            aTv.setTextColor(0xFFBDBDBD);
            aTv.setTextSize(12f);
            info.addView(aTv);

            row.addView(info, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView useTag = new TextView(act);
            useTag.setText("Use");
            useTag.setTextColor(0xFFFFC107);
            useTag.setTypeface(null, Typeface.BOLD);
            row.addView(useTag);

            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    HapticHelper.tick(act);
                    sheet.dismiss();
                    if (listener != null) listener.onMusicPicked(tr[0], tr[1], tr[2]);
                }
            });
            list.addView(row);
        }
        sv.addView(list);
        root.addView(sv);

        sheet.setContentView(root);
        sheet.show();
    }

    // 2. Instagram-Style Interactive Stickers Tray (Location, @Mention, Poll, Questions, Countdown, #Hashtag)
    public static void showStickerTray(final Activity act, final OnStickerSelectedListener listener) {
        final BottomSheetDialog sheet = new BottomSheetDialog(act);
        LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF141416);
        root.setPadding(28, 24, 28, 36);

        TextView header = new TextView(act);
        header.setText("✨ Interactive Stickers & Pills");
        header.setTextColor(Color.WHITE);
        header.setTextSize(18f);
        header.setTypeface(null, Typeface.BOLD);
        header.setPadding(8, 0, 8, 20);
        root.addView(header);

        GridLayout grid = new GridLayout(act);
        grid.setColumnCount(2);

        String[][] pills = {
            {"📍 Location", "Enter City / Place (Eg. Lucknow, India)"},
            {"@ Mention", "Tag Friend Username (Eg. @akhil)"},
            {"📊 Live Poll", "Ask Poll Question (Eg. Best Look? Yes/No)"},
            {"❓ Questions", "Ask Me Anything Prompt"},
            {"⏳ Countdown", "Event Countdown Title"},
            {"# Hashtag", "Trending Tag (Eg. #MadeInIndia)"},
            {"🔗 Link Pill", "Attach URL or Invite Code"},
            {"👑 VIP Stamp", "Direct Stamp: 👑 ROYAL CREATOR"}
        };

        for (int i = 0; i < pills.length; i++) {
            final int idx = i;
            final String label = pills[i][0];
            final String hint = pills[i][1];

            TextView pill = new TextView(act);
            pill.setText(label);
            pill.setTextColor(0xFF111111);
            pill.setTextSize(14f);
            pill.setTypeface(null, Typeface.BOLD);
            pill.setGravity(Gravity.CENTER);
            pill.setBackgroundResource(R.drawable.drawer_privacy_pill);
            pill.setPadding(20, 24, 20, 24);

            GridLayout.LayoutParams gLp = new GridLayout.LayoutParams();
            gLp.width = 0;
            gLp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            gLp.setMargins(10, 10, 10, 10);
            pill.setLayoutParams(gLp);

            pill.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    sheet.dismiss();
                    if (idx == 7) {
                        if (listener != null) listener.onStickerAdded("👑 ROYAL CREATOR 🇮🇳", 0xFF1A1200, 0xFFFFC107);
                        return;
                    }
                    final EditText et = new EditText(act);
                    et.setHint(hint);
                    new AlertDialog.Builder(act)
                        .setTitle(label)
                        .setView(et)
                        .setPositiveButton("Add to Photo", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                String val = et.getText().toString().trim();
                                if (val.isEmpty()) val = label;
                                else val = label.substring(0, 2) + " " + val;
                                if (listener != null) listener.onStickerAdded(val, Color.BLACK, Color.WHITE);
                            }
                        }).setNegativeButton("Cancel", null).show();
                }
            });
            grid.addView(pill);
        }

        root.addView(grid);
        sheet.setContentView(root);
        sheet.show();
    }
}
