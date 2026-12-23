package com.github.markpairdha.whatsapp;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.security.MessageDigest;
import java.util.Random;

public class RecoveryActivity extends AppCompatActivity {

    private static final String[] WORDS = {
        "india", "lotus", "tiger", "river", "mountain", "shield", "echo", "spark",
        "breeze", "ocean", "flame", "crown", "cipher", "shadow", "galaxy", "zenith",
        "falcon", "amber", "crystal", "thunder", "velvet", "phoenix", "monsoon", "temple",
        "silver", "horizon", "emerald", "compass", "liberty", "harmony", "quantum", "oasis"
    };

    private boolean isRestoreMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        isRestoreMode = getIntent().getBooleanExtra("restore_mode", false);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0D0D0D);
        root.setPadding(60, 80, 60, 60);

        TextView title = new TextView(this);
        title.setText(isRestoreMode ? "Restore Secret Account" : "12-Word Secret Recovery Key");
        title.setTextColor(0xFFFFC107);
        title.setTextSize(22f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(title);

        TextView desc = new TextView(this);
        desc.setText(isRestoreMode
            ? "अपने पुराने अकाउंट के 12 गुप्त शब्द नीचे लिखें:"
            : "इन 12 शब्दों को सुरक्षित लिखकर रख लें—नया फोन लेने पर यही शब्द आपका अकाउंट वापस लाएंगे:");
        desc.setTextColor(0xFFBDBDBD);
        desc.setTextSize(14f);
        desc.setPadding(0, 20, 0, 40);
        root.addView(desc);

        if (!isRestoreMode) {
            final String phrase = getOrCreatePhrase();
            TextView box = new TextView(this);
            box.setText(phrase);
            box.setTextColor(0xFFFFFFFF);
            box.setTextSize(17f);
            box.setBackgroundColor(0xFF1C1C1C);
            box.setPadding(40, 40, 40, 40);
            root.addView(box);

            Button copyBtn = new Button(this);
            copyBtn.setText("Copy 12-Word Phrase");
            copyBtn.setBackgroundColor(0xFFFFC107);
            copyBtn.setTextColor(0xFF111111);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 36, 0, 0);
            copyBtn.setLayoutParams(lp);
            copyBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(ClipData.newPlainText("SeedPhrase", phrase));
                    Toast.makeText(RecoveryActivity.this, "12-Word Key Copied!", Toast.LENGTH_SHORT).show();
                }
            });
            root.addView(copyBtn);
        } else {
            final EditText input = new EditText(this);
            input.setHint("Enter all 12 words separated by space...");
            input.setTextColor(0xFFFFFFFF);
            input.setHintTextColor(0xFF757575);
            input.setBackgroundColor(0xFF1C1C1C);
            input.setPadding(36, 36, 36, 36);
            root.addView(input);

            Button restoreBtn = new Button(this);
            restoreBtn.setText("Recover My Account");
            restoreBtn.setBackgroundColor(0xFFFFC107);
            restoreBtn.setTextColor(0xFF111111);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 36, 0, 0);
            restoreBtn.setLayoutParams(lp);
            restoreBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    String entered = input.getText().toString().trim().toLowerCase();
                    if (entered.split("\\s+").length < 6) {
                        Toast.makeText(RecoveryActivity.this, "कृपया सही 12-Word Recovery Key डालें", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    restoreFromPhrase(entered);
                }
            });
            root.addView(restoreBtn);
        }

        setContentView(root);
    }

    private String getOrCreatePhrase() {
        SharedPreferences sp = getSharedPreferences("FavChatPrefs", MODE_PRIVATE);
        String saved = sp.getString("seed_phrase_12", "");
        if (!TextUtils.isEmpty(saved)) return saved;

        Random r = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 12; i++) {
            if (i > 0) sb.append(" ");
            sb.append(WORDS[r.nextInt(WORDS.length)]);
        }
        String phrase = sb.toString();
        sp.edit().putString("seed_phrase_12", phrase).apply();

        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            String uid = (FirebaseAuth.getInstance().getCurrentUser() != null ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "");
            String hash = sha256(phrase);
            FirebaseDatabase.getInstance().getReference().child("RecoveryMap").child(hash).setValue(uid);
        }
        return phrase;
    }

    private void restoreFromPhrase(final String phrase) {
        final String hash = sha256(phrase);
        final DatabaseReference rootRef = FirebaseDatabase.getInstance().getReference();
        rootRef.child("RecoveryMap").child(hash).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    Toast.makeText(RecoveryActivity.this, "Invalid Recovery Phrase!", Toast.LENGTH_LONG).show();
                    return;
                }
                final String oldUid = snapshot.getValue(String.class);
                FirebaseAuth.getInstance().signInAnonymously().addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful() && FirebaseAuth.getInstance().getCurrentUser() != null && oldUid != null) {
                            final String newUid = (FirebaseAuth.getInstance().getCurrentUser() != null ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "");
                            rootRef.child("Users").child(oldUid).addListenerForSingleValueEvent(new ValueEventListener() {
                                @Override
                                public void onDataChange(@NonNull DataSnapshot userSnap) {
                                    if (userSnap.exists()) {
                                        rootRef.child("Users").child(newUid).setValue(userSnap.getValue());
                                    }
                                    rootRef.child("RecoveryMap").child(hash).setValue(newUid);
                                    getSharedPreferences("FavChatPrefs", MODE_PRIVATE).edit().putString("seed_phrase_12", phrase).apply();
                                    Toast.makeText(RecoveryActivity.this, "✅ Account Restored Successfully!", Toast.LENGTH_LONG).show();
                                    Intent i = new Intent(RecoveryActivity.this, MainActivity.class);
                                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(i);
                                    finish();
                                }
                                @Override public void onCancelled(@NonNull DatabaseError error) {}
                            });
                        }
                    }
                });
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private String sha256(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] b = md.digest(s.getBytes("UTF-8"));
            StringBuilder hex = new StringBuilder();
            for (byte x : b) hex.append(String.format("%02x", x));
            return hex.toString();
        } catch (Exception e) { return String.valueOf(s.hashCode()); }
    }
}
