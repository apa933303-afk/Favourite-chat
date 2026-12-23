package com.github.markpairdha.whatsapp;

import android.app.Activity;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.bottomsheet.BottomSheetDialog;

public class AttachmentSheetHelper {

    public interface AttachmentCallback {
        void onPickImage();
        void onPickViewOnce();
        void onPickPdf();
        void onPickAudio();
        void onSendLocation();
        void onSendContact();
        void onOpenChecklist();
    }

    public static void showTelegramSheet(final Activity act, final AttachmentCallback cb) {
        final BottomSheetDialog sheet = new BottomSheetDialog(act);

        LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFFFFDF5);
        root.setPadding(24, 24, 24, 36);

        View handle = new View(act);
        handle.setBackgroundColor(0xFFFFB300);
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(110, 10);
        hLp.gravity = Gravity.CENTER_HORIZONTAL;
        hLp.setMargins(0, 0, 0, 24);
        handle.setLayoutParams(hLp);
        root.addView(handle);

        TextView heading = new TextView(act);
        heading.setText("👑 Send Encrypted Media & Tools");
        heading.setTextColor(0xFF1A1200);
        heading.setTextSize(17f);
        heading.setTypeface(null, android.graphics.Typeface.BOLD);
        heading.setPadding(12, 0, 12, 24);
        root.addView(heading);

        HorizontalScrollView hsv = new HorizontalScrollView(act);
        hsv.setHorizontalScrollBarEnabled(false);

        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.HORIZONTAL);

        String[][] items = {
            {"🖼️", "Gallery"},
            {"👁️", "View Once"},
            {"📄", "File / PDF"},
            {"📍", "Location"},
            {"👤", "Contact"},
            {"🎵", "Music"},
            {"☑️", "Checklist"}
        };

        for (int i = 0; i < items.length; i++) {
            final int idx = i;
            LinearLayout cell = new LinearLayout(act);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(28, 16, 28, 16);

            TextView circle = new TextView(act);
            circle.setText(items[i][0]);
            circle.setTextSize(22f);
            circle.setGravity(Gravity.CENTER);
            circle.setBackgroundResource(R.drawable.drawer_gold_circle);
            cell.addView(circle, new LinearLayout.LayoutParams(115, 115));

            TextView lbl = new TextView(act);
            lbl.setText(items[i][1]);
            lbl.setTextColor(Color.parseColor("#1A1200"));
            lbl.setTextSize(12f);
            lbl.setTypeface(null, android.graphics.Typeface.BOLD);
            lbl.setPadding(0, 10, 0, 0);
            cell.addView(lbl);

            cell.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    HapticHelper.tick(act);
                    sheet.dismiss();
                    if (cb == null) return;
                    if (idx == 0) cb.onPickImage();
                    else if (idx == 1) cb.onPickViewOnce();
                    else if (idx == 2) cb.onPickPdf();
                    else if (idx == 3) cb.onSendLocation();
                    else if (idx == 4) cb.onSendContact();
                    else if (idx == 5) cb.onPickAudio();
                    else if (idx == 6) cb.onOpenChecklist();
                }
            });
            row.addView(cell);
        }

        hsv.addView(row);
        root.addView(hsv);
        sheet.setContentView(root);
        sheet.show();
    }
}
