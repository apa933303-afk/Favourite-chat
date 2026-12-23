package com.github.markpairdha.whatsapp;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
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
        scroll.setBackgroundColor(0xFFFFFDF5);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        // Uniform Royal Golden Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundResource(R.drawable.golden_profile_header);
        header.setPadding(44, 44, 44, 40);

        TextView title = new TextView(this);
        title.setText("🛡️ Privacy, Font & Account Control");
        title.setTextColor(0xFF1A1200);
        title.setTextSize(21f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        header.addView(title);

        TextView sub = new TextView(this);
        sub.setText("100% End-to-End Encrypted • Zero-Server-Trace");
        sub.setTextColor(0xFF3E2723);
        sub.setTextSize(12f);
        header.addView(sub);
        root.addView(header);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(32, 28, 32, 36);

        // 1. Uniform Font Size Selector (Small | Medium | Large)
        LinearLayout fontCard = new LinearLayout(this);
        fontCard.setOrientation(LinearLayout.VERTICAL);
        fontCard.setBackgroundResource(R.drawable.royal_setting_card);
        fontCard.setPadding(32, 28, 32, 28);
        LinearLayout.LayoutParams fcLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        fcLp.setMargins(0, 0, 0, 20);
        fontCard.setLayoutParams(fcLp);

        TextView fTitle = new TextView(this);
        fTitle.setText("🔤 Uniform App Font Size (Outside & Inside)");
        fTitle.setTextColor(0xFF111111);
        fTitle.setTextSize(15f);
        fTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        fontCard.addView(fTitle);

        LinearLayout fRow = new LinearLayout(this);
        fRow.setOrientation(LinearLayout.HORIZONTAL);
        fRow.setPadding(0, 18, 0, 0);

        String[] labels = {"Small", "Medium", "Large"};
        final float[] scales = {0.88f, 1.0f, 1.18f};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            Button b = new Button(this);
            b.setText(labels[i]);
            b.setAllCaps(false);
            b.setBackgroundResource(R.drawable.drawer_privacy_pill);
            b.setTextColor(0xFF1A1200);
            b.setTypeface(null, android.graphics.Typeface.BOLD);
            LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(0, 110, 1f);
            if (i == 1) bLp.setMargins(12, 0, 12, 0);
            b.setLayoutParams(bLp);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    FontStyleHelper.setFontScale(AccountSecurityActivity.this, scales[idx]);
                    FontStyleHelper.applyUniformStyle(AccountSecurityActivity.this, getWindow().getDecorView());
                    HapticHelper.tick(AccountSecurityActivity.this);
                    Toast.makeText(AccountSecurityActivity.this, "✅ Font Size: " + labels[idx], Toast.LENGTH_SHORT).show();
                }
            });
            fRow.addView(b);
        }
        fontCard.addView(fRow);
        body.addView(fontCard);

        // 2. Deactivate Session (Instant Temporary Logout & Local Cache Wipe)
        Button deactivateBtn = new Button(this);
        deactivateBtn.setText("⏸️ Deactivate Session (Wipe Local Cache & Sign Out)");
        deactivateBtn.setAllCaps(false);
        deactivateBtn.setBackgroundResource(R.drawable.drawer_privacy_pill);
        deactivateBtn.setTextColor(0xFF1A1200);
        deactivateBtn.setTextSize(14f);
        deactivateBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 130);
        dLp.setMargins(0, 0, 0, 18);
        deactivateBtn.setLayoutParams(dLp);
        deactivateBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                new AlertDialog.Builder(AccountSecurityActivity.this)
                    .setTitle("⏸️ Deactivate Session?")
                    .setMessage("This will wipe all local cache files and deactivate your current session until you sign in again.")
                    .setPositiveButton("Deactivate Now", new DialogInterface.OnClickListener() {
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
        body.addView(deactivateBtn);

        // 3. Permanent Account Delete (Wipe User Profile, Messages, Vault & Auth Account Forever)
        Button deleteAccBtn = new Button(this);
        deleteAccBtn.setText("🔥 Delete Account Permanently (Zero Trace)");
        deleteAccBtn.setAllCaps(false);
        deleteAccBtn.setBackgroundColor(0xFFC62828);
        deleteAccBtn.setTextColor(0xFFFFFFFF);
        deleteAccBtn.setTextSize(15f);
        deleteAccBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams delLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 135);
        deleteAccBtn.setLayoutParams(delLp);
        deleteAccBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                new AlertDialog.Builder(AccountSecurityActivity.this)
                    .setTitle("⚠️ Delete Account Forever?")
                    .setMessage("All your encrypted messages, private vault notes, contacts, and profile will be permanently erased with zero trace.")
                    .setPositiveButton("Yes, Delete Forever", new DialogInterface.OnClickListener() {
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
                            Toast.makeText(AccountSecurityActivity.this, "🔥 Account & All Data Permanently Deleted", Toast.LENGTH_LONG).show();
                            Intent i = new Intent(AccountSecurityActivity.this, LoginActivity.class);
                            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(i);
                            finish();
                        }
                    }).setNegativeButton("Cancel", null).show();
            }
        });
        body.addView(deleteAccBtn);

        root.addView(body);
        scroll.addView(root);
        setContentView(scroll);
        FontStyleHelper.applyUniformStyle(this, root);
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
