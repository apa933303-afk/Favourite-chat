package com.github.markpairdha.whatsapp;
import android.view.WindowManager;

import android.content.Intent;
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
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.concurrent.Executor;

public class AppLockActivity extends AppCompatActivity {

    private EditText mainPinInput, panicPinInput;
    private Button actionBtn, disableBtn;
    private TextView titleText, subtitleText;
    private SharedPreferences prefs;
    private boolean isSetupMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.activity_app_lock);

        prefs = getSharedPreferences("FavChatPrefs", MODE_PRIVATE);
        isSetupMode = getIntent().getBooleanExtra("setup_mode", false);

        mainPinInput = findViewById(R.id.pin_input_main);
        panicPinInput = findViewById(R.id.pin_input_panic);
        actionBtn = findViewById(R.id.btn_unlock_or_save);
        disableBtn = findViewById(R.id.btn_disable_lock);
        titleText = findViewById(R.id.lock_title_text);
        subtitleText = findViewById(R.id.lock_subtitle_text);

        if (isSetupMode) {
            titleText.setText("Setup Vault, Fingerprint & Panic PIN");
            subtitleText.setText("1st: Real PIN (Fingerprint auto-enabled) | 2nd: Panic Wipe PIN");
            mainPinInput.setHint("Real 4-Digit PIN");
            panicPinInput.setVisibility(View.VISIBLE);
            actionBtn.setText("Save Security Settings");
            if (prefs.getBoolean("app_lock_enabled", false)) {
                disableBtn.setVisibility(View.VISIBLE);
            }
        } else {
            triggerBiometricFingerprint();
        }

        disableBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.edit().putBoolean("app_lock_enabled", false).remove("real_pin").remove("panic_pin").apply();
                Toast.makeText(AppLockActivity.this, "App Lock Disabled", Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        actionBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String entered = mainPinInput.getText().toString().trim();
                if (entered.length() != 4) {
                    Toast.makeText(AppLockActivity.this, "कृपया 4 अंकों का PIN डालें", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (isSetupMode) {
                    String panic = panicPinInput.getText().toString().trim();
                    if (!TextUtils.isEmpty(panic) && (panic.length() != 4 || panic.equals(entered))) {
                        Toast.makeText(AppLockActivity.this, "Panic PIN अलग और 4 अंकों का होना चाहिए", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    prefs.edit()
                        .putBoolean("app_lock_enabled", true)
                        .putString("real_pin", entered)
                        .putString("panic_pin", panic)
                        .apply();
                    Toast.makeText(AppLockActivity.this, "🛡️ Vault, Fingerprint & Panic PIN Activated!", Toast.LENGTH_LONG).show();
                    finish();
                } else {
                    String realPin = prefs.getString("real_pin", "");
                    String panicPin = prefs.getString("panic_pin", "");

                    if (!TextUtils.isEmpty(panicPin) && entered.equals(panicPin)) {
                        executePanicWipe();
                    } else if (entered.equals(realPin)) {
                        startActivity(new Intent(AppLockActivity.this, MainActivity.class));
                        finish();
                    } else {
                        mainPinInput.setText("");
                        Toast.makeText(AppLockActivity.this, "❌ Wrong Security PIN!", Toast.LENGTH_SHORT).show();
                    }
                }
            }
        });
    }

    private void triggerBiometricFingerprint() {
        try {
            BiometricManager bm = BiometricManager.from(this);
            if (bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS) {
                Executor executor = ContextCompat.getMainExecutor(this);
                BiometricPrompt prompt = new BiometricPrompt(AppLockActivity.this, executor, new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        startActivity(new Intent(AppLockActivity.this, MainActivity.class));
                        finish();
                    }
                });
                BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                    .setTitle("Favourite chat Vault")
                    .setSubtitle("Touch fingerprint sensor to unlock")
                    .setNegativeButtonText("Use PIN")
                    .build();
                prompt.authenticate(info);
            }
        } catch (Exception ignored) {}
    }

    private void executePanicWipe() {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
            String uid = auth.getCurrentUser().getUid();
            DatabaseReference root = FirebaseDatabase.getInstance().getReference();
            root.child("Messages").child(uid).removeValue();
            root.child("Contacts").child(uid).removeValue();
            root.child("Chat Requests").child(uid).removeValue();
        }
        prefs.edit().putBoolean("app_lock_enabled", false).apply();
        Toast.makeText(this, "Unlocked", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(AppLockActivity.this, MainActivity.class));
        finish();
    }
}
