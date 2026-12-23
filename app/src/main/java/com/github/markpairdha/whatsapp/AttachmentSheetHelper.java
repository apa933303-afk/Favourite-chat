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
        void onOpenCamera();
        void onPickImage();
        void onPickVideo();
        void onPickPdf();
        void onRecordVoice();
        void onSendEncryptedLink();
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
        hLp.setMargins(0, 0, 0, 20);
        handle.setLayoutParams(hLp);
        root.addView(handle);

        TextView heading = new TextView(act);
        heading.setText("🔐 Send 100% End-to-End Encrypted Media");
        heading.setTextColor(0xFF1A1200);
        heading.setTextSize(16f);
        heading.setTypeface(null, android.graphics.Typeface.BOLD);
        heading.setPadding(12, 0, 12, 20);
        root.addView(heading);

        HorizontalScrollView hsv = new HorizontalScrollView(act);
        hsv.setHorizontalScrollBarEnabled(false);

        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.HORIZONTAL);

        String[][] items = {
            {"📷", "Camera"},
            {"🖼️", "Gallery"},
            {"🎥", "Video"},
            {"🎙️", "Voice"},
            {"📄", "File / PDF"},
            {"🔗", "Link"}
        };

        for (int i = 0; i < items.length; i++) {
            final int idx = i;
            LinearLayout cell = new LinearLayout(act);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(24, 14, 24, 14);

            TextView circle = new TextView(act);
            circle.setText(items[i][0]);
            circle.setTextSize(22f);
            circle.setGravity(Gravity.CENTER);
            circle.setBackgroundResource(R.drawable.drawer_gold_circle);
            cell.addView(circle, new LinearLayout.LayoutParams(118, 118));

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
                    if (idx == 0) cb.onOpenCamera();
                    else if (idx == 1) cb.onPickImage();
                    else if (idx == 2) cb.onPickVideo();
                    else if (idx == 3) cb.onRecordVoice();
                    else if (idx == 4) cb.onPickPdf();
                    else if (idx == 5) cb.onSendEncryptedLink();
                }
            });
            row.addView(cell);
        }

        hsv.addView(row);
        root.addView(hsv);
        FontStyleHelper.applyUniformStyle(act, root);
        sheet.setContentView(root);
        sheet.show();
    }
}
