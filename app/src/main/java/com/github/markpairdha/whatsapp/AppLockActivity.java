package com.github.markpairdha.whatsapp;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.google.firebase.database.FirebaseDatabase;

import java.util.concurrent.Executor;

public class AppLockActivity extends AppCompatActivity {

    private EditText pinInput, panicInput;
    private TextView titleText;
    private Button unlockBtn, bioBtn, disableBtn;
    private SharedPreferences prefs;
    private boolean isUnlockMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_app_lock);

        prefs = getSharedPreferences("FavChatPrefs", MODE_PRIVATE);
        isUnlockMode = getIntent().getBooleanExtra("unlock_mode", false);

        titleText = findViewById(R.id.lock_title_text);
        pinInput = findViewById(R.id.input_vault_pin);
        panicInput = findViewById(R.id.input_panic_pin);
        unlockBtn = findViewById(R.id.btn_unlock_vault);
        bioBtn = findViewById(R.id.btn_biometric_unlock);
        disableBtn = findViewById(R.id.btn_disable_lock);

        final String savedPin = prefs.getString("vault_pin", "");

        if (isUnlockMode && !savedPin.isEmpty()) {
            titleText.setText("🔒 Enter Vault PIN to Unlock");
            panicInput.setVisibility(View.GONE);
            disableBtn.setVisibility(View.GONE);
            unlockBtn.setText("Unlock Hello Messenger");
        } else {
            titleText.setText("🛡️ Set Vault PIN & Panic Wipe Code");
            unlockBtn.setText("Save & Enable Vault Lock");
        }

        unlockBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String entered = pinInput.getText().toString().trim();
                if (entered.length() < 4) {
                    Toast.makeText(AppLockActivity.this, "Enter at least 4 digits", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (isUnlockMode && !savedPin.isEmpty()) {
                    String panicPin = prefs.getString("panic_pin", "");
                    if (!panicPin.isEmpty() && entered.equals(panicPin)) {
                        String uid = SafeSessionHelper.getUid();
                        if (!uid.isEmpty()) {
                            FirebaseDatabase.getInstance().getReference().child("Messages").child(uid).removeValue();
                            FirebaseDatabase.getInstance().getReference().child("SavedVault").child(uid).removeValue();
                        }
                        prefs.edit().clear().apply();
                        Toast.makeText(AppLockActivity.this, "🔥 PANIC WIPE EXECUTED!", Toast.LENGTH_LONG).show();
                        finishAffinity();
                        return;
                    }
                    if (entered.equals(savedPin)) {
                        HapticHelper.success(AppLockActivity.this);
                        finish();
                    } else {
                        Toast.makeText(AppLockActivity.this, "❌ Wrong Vault PIN!", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    String panic = panicInput.getText().toString().trim();
                    prefs.edit().putString("vault_pin", entered).putString("panic_pin", panic).apply();
                    HapticHelper.success(AppLockActivity.this);
                    Toast.makeText(AppLockActivity.this, "✅ Royal Vault Lock Enabled!", Toast.LENGTH_SHORT).show();
                    finish();
                }
            }
        });

        bioBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launchBiometric();
            }
        });

        disableBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.edit().remove("vault_pin").remove("panic_pin").apply();
                Toast.makeText(AppLockActivity.this, "Vault Lock Disabled", Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        if (isUnlockMode && !savedPin.isEmpty()) {
            launchBiometric();
        }
    }

    private void launchBiometric() {
        try {
            Executor executor = ContextCompat.getMainExecutor(this);
            BiometricPrompt prompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
                @Override
                public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                    super.onAuthenticationSucceeded(result);
                    HapticHelper.success(AppLockActivity.this);
                    finish();
                }
            });
            BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Hello Messenger • Biometric Vault")
                .setSubtitle("Verify Fingerprint or Face to Unlock")
                .setNegativeButtonText("Use PIN")
                .build();
            prompt.authenticate(info);
        } catch (Exception ignored) {}
    }

    @Override
    public void onBackPressed() {
        if (!isUnlockMode) super.onBackPressed();
    }
}
