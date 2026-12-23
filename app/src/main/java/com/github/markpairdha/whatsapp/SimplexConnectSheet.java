package com.github.markpairdha.whatsapp;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.bottomsheet.BottomSheetDialog;

public class SimplexConnectSheet {

    public interface OnNewGroupListener {
        void onCreateGroupRequested();
    }

    public static void show(final Activity act, final OnNewGroupListener groupListener) {
        final BottomSheetDialog sheet = new BottomSheetDialog(act);

        LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFF2F2F7);
        root.setPadding(32, 24, 32, 44);

        View handle = new View(act);
        handle.setBackgroundColor(0xFFC7C7CC);
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(100, 10);
        hLp.gravity = Gravity.CENTER_HORIZONTAL;
        hLp.setMargins(0, 0, 0, 24);
        handle.setLayoutParams(hLp);
        root.addView(handle);

        TextView title = new TextView(act);
        title.setText("New Private Connection");
        title.setTextColor(Color.BLACK);
        title.setTextSize(20f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setPadding(8, 0, 8, 6);
        root.addView(title);

        TextView sub = new TextView(act);
        sub.setText("Zero phone numbers or user IDs • Direct encrypted queue");
        sub.setTextColor(0xFF8E8E93);
        sub.setTextSize(12f);
        sub.setPadding(8, 0, 8, 24);
        root.addView(sub);

        // Option 1: One-Time Secret QR & Link
        LinearLayout opt1 = makeOptionCard(act, R.drawable.ic_ios_qr, "Create One-Time Invite Link / QR", "Generate a single-use encrypted address to share");
        opt1.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                sheet.dismiss();
                act.startActivity(new Intent(act, SecretQRActivity.class));
            }
        });
        root.addView(opt1);

        // Option 2: Scan Friend's QR Code
        LinearLayout opt2 = makeOptionCard(act, R.drawable.ic_ios_shield, "Scan Contact QR or Paste Link", "Connect instantly with a friend's invite pass");
        opt2.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                sheet.dismiss();
                act.startActivity(new Intent(act, SecretQRActivity.class));
            }
        });
        root.addView(opt2);

        // Option 3: Create Secret Encrypted Group
        LinearLayout opt3 = makeOptionCard(act, R.drawable.ic_ios_relay, "New Secret Encrypted Group", "Start a zero-knowledge end-to-end encrypted group");
        opt3.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                sheet.dismiss();
                if (groupListener != null) groupListener.onCreateGroupRequested();
            }
        });
        root.addView(opt3);

        sheet.setContentView(root);
        sheet.show();
    }

    private static LinearLayout makeOptionCard(Activity act, int iconRes, String title, String desc) {
        LinearLayout card = new LinearLayout(act);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.royal_setting_card);
        card.setElevation(2f);
        card.setPadding(28, 26, 28, 26);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 14);
        card.setLayoutParams(lp);

        ImageView iv = new ImageView(act);
        iv.setImageResource(iconRes);
        iv.setColorFilter(0xFFF59E0B);
        card.addView(iv, new LinearLayout.LayoutParams(68, 68));

        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(26, 0, 12, 0);

        TextView t1 = new TextView(act);
        t1.setText(title);
        t1.setTextColor(Color.BLACK);
        t1.setTextSize(15f);
        t1.setTypeface(null, android.graphics.Typeface.BOLD);
        col.addView(t1);

        TextView t2 = new TextView(act);
        t2.setText(desc);
        t2.setTextColor(0xFF8E8E93);
        t2.setTextSize(12f);
        t2.setPadding(0, 4, 0, 0);
        col.addView(t2);

        card.addView(col, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView arrow = new TextView(act);
        arrow.setText("›");
        arrow.setTextColor(0xFFC7C7CC);
        arrow.setTextSize(22f);
        card.addView(arrow);

        return card;
    }
}
