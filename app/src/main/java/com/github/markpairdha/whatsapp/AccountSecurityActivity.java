package com.github.markpairdha.whatsapp;

import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class AccountSecurityActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFFF2F2F7);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        // Clean Apple White Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(Color.WHITE);
        header.setElevation(2f);
        header.setPadding(44, 48, 44, 36);

        TextView title = new TextView(this);
        title.setText("Privacy & Account");
        title.setTextColor(Color.BLACK);
        title.setTextSize(26f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        header.addView(title);

        TextView sub = new TextView(this);
        sub.setText("End-to-End Encrypted • Zero Server Trace");
        sub.setTextColor(0xFF8E8E93);
        sub.setTextSize(13f);
        sub.setPadding(0, 6, 0, 0);
        header.addView(sub);
        root.addView(header);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(32, 32, 32, 36);

        // iOS Grouped Card 1: Deactivate Session
        LinearLayout deactCard = makeIosRowCard("Deactivate Session", "Wipe local cache and sign out safely", 0xFF000000);
        deactCard.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                new AlertDialog.Builder(AccountSecurityActivity.this)
                    .setTitle("Deactivate Session?")
                    .setMessage("Wipe all local cache files and deactivate your current session?")
                    .setPositiveButton("Deactivate", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            wipeLocalCache();
                            FirebaseAuth.getInstance().signOut();
                            Intent i = new Intent(AccountSecurityActivity.this, LoginActivity.class);
                            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(i);
                            finish();
                        }
                    }).setNegativeButton("Cancel", null).show();
            }
        });
        body.addView(deactCard);

        // iOS Grouped Card 2: Delete Account Permanently (Apple Destructive Red)
        LinearLayout delCard = makeIosRowCard("Delete Account Permanently", "Erase profile, encrypted messages and vault forever", 0xFFFF3B30);
        delCard.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                new AlertDialog.Builder(AccountSecurityActivity.this)
                    .setTitle("Delete Account Forever?")
                    .setMessage("All your encrypted messages, vault notes and profile will be permanently deleted.")
                    .setPositiveButton("Delete Forever", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            String uid = SafeSessionHelper.getUid();
                            DatabaseReference db = FirebaseDatabase.getInstance().getReference();
                            if (!uid.isEmpty()) {
                                db.child("Users").child(uid).removeValue();
                                db.child("Messages").child(uid).removeValue();
                                db.child("Contacts").child(uid).removeValue();
                                db.child("SavedVault").child(uid).removeValue();
                            }
                            wipeLocalCache();
                            getSharedPreferences("FavChatPrefs", MODE_PRIVATE).edit().clear().apply();
                            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                            if (user != null) user.delete();
                            FirebaseAuth.getInstance().signOut();
                            Toast.makeText(AccountSecurityActivity.this, "Account Deleted Permanently", Toast.LENGTH_LONG).show();
                            Intent i = new Intent(AccountSecurityActivity.this, LoginActivity.class);
                            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(i);
                            finish();
                        }
                    }).setNegativeButton("Cancel", null).show();
            }
        });
        body.addView(delCard);

        root.addView(body);
        scroll.addView(root);
        setContentView(scroll);
    }

    private LinearLayout makeIosRowCard(String title, String subtitle, int titleColor) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.royal_setting_card);
        card.setElevation(2f);
        card.setPadding(36, 30, 32, 30);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 20);
        card.setLayoutParams(lp);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);

        TextView t1 = new TextView(this);
        t1.setText(title);
        t1.setTextColor(titleColor);
        t1.setTextSize(16f);
        t1.setTypeface(null, android.graphics.Typeface.BOLD);
        col.addView(t1);

        TextView t2 = new TextView(this);
        t2.setText(subtitle);
        t2.setTextColor(0xFF8E8E93);
        t2.setTextSize(12f);
        t2.setPadding(0, 6, 0, 0);
        col.addView(t2);

        card.addView(col, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView chevron = new TextView(this);
        chevron.setText("›");
        chevron.setTextColor(0xFFC7C7CC);
        chevron.setTextSize(24f);
        card.addView(chevron);

        return card;
    }

    private void wipeLocalCache() {
        try {
            java.io.File cache = getCacheDir();
            if (cache != null && cache.listFiles() != null) {
                for (java.io.File f : cache.listFiles()) f.delete();
            }
        } catch (Exception ignored) {}
    }
}
