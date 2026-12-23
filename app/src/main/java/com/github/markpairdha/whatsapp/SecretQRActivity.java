package com.github.markpairdha.whatsapp;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.TextUtils;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
import com.journeyapps.barcodescanner.BarcodeEncoder;

import java.util.HashMap;
import java.util.Locale;
import java.util.UUID;

public class SecretQRActivity extends AppCompatActivity {

    private ImageView qrImageView;
    private TextView timerText, codeDisplay;
    private EditText friendInviteInput;
    private DatabaseReference rootRef;
    private String currentUserId;
    private String activeToken;
    private CountDownTimer countDownTimer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.activity_secret_qr);

        qrImageView = findViewById(R.id.secret_qr_image);
        timerText = findViewById(R.id.qr_timer_text);
        codeDisplay = findViewById(R.id.invite_code_display);
        friendInviteInput = findViewById(R.id.input_friend_invite);

        currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        rootRef = FirebaseDatabase.getInstance().getReference();

        generateOneTimeInvite();

        findViewById(R.id.btn_refresh_qr).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                destroyCurrentToken();
                generateOneTimeInvite();
            }
        });

        findViewById(R.id.btn_share_invite).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (activeToken == null) return;
                String inviteMsg = "Join me privately on Hello Messenger (One-Time Expiring Invite — valid 5 mins):\nHELLO-" + activeToken;
                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("text/plain");
                share.putExtra(Intent.EXTRA_TEXT, inviteMsg);
                startActivity(Intent.createChooser(share, "Share One-Time Invite"));
            }
        });

        findViewById(R.id.btn_scan_qr).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                IntentIntegrator integrator = new IntentIntegrator(SecretQRActivity.this);
                integrator.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE);
                integrator.setPrompt("Scan Friend's One-Time QR");
                integrator.setBeepEnabled(true);
                integrator.setOrientationLocked(true);
                integrator.initiateScan();
            }
        });

        findViewById(R.id.btn_join_invite).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String raw = friendInviteInput.getText().toString().trim();
                if (TextUtils.isEmpty(raw)) {
                    Toast.makeText(SecretQRActivity.this, "Paste invite code first", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (raw.contains("HELLO-")) {
                    raw = raw.substring(raw.indexOf("HELLO-") + 6).trim();
                }
                verifyAndConnectToken(raw);
            }
        });
    }

    private void generateOneTimeInvite() {
        activeToken = UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);
        long expiresAt = System.currentTimeMillis() + (5 * 60 * 1000);

        HashMap<String, Object> tokenMap = new HashMap<>();
        tokenMap.put("uid", currentUserId);
        tokenMap.put("expiresAt", expiresAt);
        rootRef.child("OneTimeQR").child(activeToken).setValue(tokenMap);

        codeDisplay.setText("HELLO-" + activeToken);

        try {
            BarcodeEncoder encoder = new BarcodeEncoder();
            Bitmap bitmap = encoder.encodeBitmap("HELLO-" + activeToken, BarcodeFormat.QR_CODE, 600, 600);
            qrImageView.setImageBitmap(bitmap);
        } catch (Exception ignored) {}

        if (countDownTimer != null) countDownTimer.cancel();
        countDownTimer = new CountDownTimer(5 * 60 * 1000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long sec = millisUntilFinished / 1000;
                timerText.setText(String.format(Locale.getDefault(), "Expires in: %02d:%02d", sec / 60, sec % 60));
            }
            @Override
            public void onFinish() {
                destroyCurrentToken();
                timerText.setText("Invite Expired! Tap Generate New");
                codeDisplay.setText("EXPIRED");
                qrImageView.setImageBitmap(null);
            }
        }.start();
    }

    private void destroyCurrentToken() {
        if (activeToken != null) {
            rootRef.child("OneTimeQR").child(activeToken).removeValue();
            activeToken = null;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null && result.getContents() != null) {
            String content = result.getContents().trim();
            if (content.startsWith("HELLO-")) {
                verifyAndConnectToken(content.substring(6));
            } else {
                Toast.makeText(this, "Invalid Invite QR", Toast.LENGTH_SHORT).show();
            }
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    private void verifyAndConnectToken(final String token) {
        rootRef.child("OneTimeQR").child(token).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    Toast.makeText(SecretQRActivity.this, "Invite Expired or Already Used!", Toast.LENGTH_LONG).show();
                    return;
                }
                String friendUid = snapshot.child("uid").getValue(String.class);
                Long expiresAt = snapshot.child("expiresAt").getValue(Long.class);

                rootRef.child("OneTimeQR").child(token).removeValue();

                if (friendUid == null || friendUid.equals(currentUserId)) {
                    Toast.makeText(SecretQRActivity.this, "Cannot use your own invite!", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (expiresAt != null && System.currentTimeMillis() > expiresAt) {
                    Toast.makeText(SecretQRActivity.this, "Invite Time Expired!", Toast.LENGTH_LONG).show();
                    return;
                }

                rootRef.child("Contacts").child(currentUserId).child(friendUid).child("Contacts").setValue("Saved");
                rootRef.child("Contacts").child(friendUid).child(currentUserId).child("Contacts").setValue("Saved");

                Toast.makeText(SecretQRActivity.this, "Connected Securely! One-Time Invite Burned.", Toast.LENGTH_LONG).show();
                finish();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) countDownTimer.cancel();
        destroyCurrentToken();
    }
}
