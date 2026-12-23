package com.github.markpairdha.whatsapp;

import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import com.journeyapps.barcodescanner.CaptureActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.UUID;

public class SecretQRActivity extends AppCompatActivity {

    private static final int PICK_QR_GALLERY = 777;
    private ImageView qrImageView;
    private TextView timerText, codeDisplay;
    private EditText friendInviteInput;
    private DatabaseReference rootRef;
    private String currentUserId, activeToken;
    private Bitmap currentQrBitmap;
    private CountDownTimer countDownTimer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_secret_qr);

        qrImageView = findViewById(R.id.secret_qr_image);
        timerText = findViewById(R.id.qr_timer_text);
        codeDisplay = findViewById(R.id.invite_code_display);
        friendInviteInput = findViewById(R.id.input_friend_invite);

        currentUserId = SafeSessionHelper.getUid();
        rootRef = FirebaseDatabase.getInstance().getReference();

        generateOneTimeInvite();
        android.net.Uri incomingUri = getIntent().getData();
        if (incomingUri != null) {
            extractAndConnect(incomingUri.toString());
        }

        findViewById(R.id.btn_refresh_qr).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                HapticHelper.tick(SecretQRActivity.this);
                destroyCurrentToken();
                generateOneTimeInvite();
        android.net.Uri incomingUri = getIntent().getData();
        if (incomingUri != null) {
            extractAndConnect(incomingUri.toString());
        }
            }
        });

        findViewById(R.id.btn_share_invite).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (activeToken == null) return;
                HapticHelper.tick(SecretQRActivity.this);
                String cleanLink = "hellomessenger://join/HELLO-" + activeToken;
                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("text/plain");
                share.putExtra(Intent.EXTRA_TEXT, cleanLink);
                startActivity(Intent.createChooser(share, "Share Clean Link"));
            }
        });

        qrImageView.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { shareQrImage(); }
        });

        findViewById(R.id.btn_scan_qr).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                CharSequence[] scanChoices = {"📷 Straight Camera Scan", "🖼️ Scan QR from Gallery", "📤 Share QR Image"};
                new AlertDialog.Builder(SecretQRActivity.this)
                    .setTitle("QR Code Options")
                    .setItems(scanChoices, new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            if (w == 0) {
                                IntentIntegrator integrator = new IntentIntegrator(SecretQRActivity.this);
                                integrator.setCaptureActivity(CaptureActivity.class);
                                integrator.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE);
                                integrator.setPrompt("Hold straight over Friend's QR");
                                integrator.setBeepEnabled(true);
                                integrator.setOrientationLocked(true);
                                integrator.initiateScan();
                            } else if (w == 1) {
                                Intent pick = new Intent(Intent.ACTION_PICK);
                                pick.setType("image/*");
                                startActivityForResult(pick, PICK_QR_GALLERY);
                            } else {
                                shareQrImage();
                            }
                        }
                    }).show();
            }
        });

        findViewById(R.id.btn_join_invite).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String raw = friendInviteInput.getText().toString().trim();
                if (TextUtils.isEmpty(raw)) {
                    Toast.makeText(SecretQRActivity.this, "Paste invite link or code first", Toast.LENGTH_SHORT).show();
                    return;
                }
                extractAndConnect(raw);
            }
        });
    }

    private void shareQrImage() {
        if (currentQrBitmap == null) return;
        try {
            File f = new File(getCacheDir(), "hello_secret_qr.png");
            FileOutputStream fos = new FileOutputStream(f);
            currentQrBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".provider", f);
            Intent shareImg = new Intent(Intent.ACTION_SEND);
            shareImg.setType("image/png");
            shareImg.putExtra(Intent.EXTRA_STREAM, uri);
            shareImg.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(shareImg, "Share QR Image"));
        } catch (Exception e) {
            Toast.makeText(this, "Share Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void extractAndConnect(String raw) {
        if (raw.contains("HELLO-")) {
            String token = raw.substring(raw.indexOf("HELLO-") + 6).trim();
            if (token.contains("/")) token = token.substring(0, token.indexOf("/"));
            verifyAndConnectToken(token);
        } else {
            verifyAndConnectToken(raw);
        }
    }

    private void generateOneTimeInvite() {
        activeToken = UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);
        long expiresAt = System.currentTimeMillis() + (5 * 60 * 1000);

        HashMap<String, Object> tokenMap = new HashMap<>();
        tokenMap.put("uid", currentUserId);
        tokenMap.put("expiresAt", expiresAt);
        rootRef.child("OneTimeQR").child(activeToken).setValue(tokenMap);

        codeDisplay.setText("hellomessenger://join/HELLO-" + activeToken);

        try {
            BarcodeEncoder encoder = new BarcodeEncoder();
            currentQrBitmap = encoder.encodeBitmap("HELLO-" + activeToken, BarcodeFormat.QR_CODE, 600, 600);
            qrImageView.setImageBitmap(currentQrBitmap);
        } catch (Exception ignored) {}

        if (countDownTimer != null) countDownTimer.cancel();
        countDownTimer = new CountDownTimer(5 * 60 * 1000, 1000) {
            @Override
            public void onTick(long ms) {
                long sec = ms / 1000;
                timerText.setText(String.format(Locale.getDefault(), "Expires in: %02d:%02d  (Tap QR to Share Image)", sec / 60, sec % 60));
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
        if (requestCode == PICK_QR_GALLERY && resultCode == RESULT_OK && data != null && data.getData() != null) {
            try {
                InputStream is = getContentResolver().openInputStream(data.getData());
                Bitmap bmp = BitmapFactory.decodeStream(is);
                int[] intArray = new int[bmp.getWidth() * bmp.getHeight()];
                bmp.getPixels(intArray, 0, bmp.getWidth(), 0, 0, bmp.getWidth(), bmp.getHeight());
                RGBLuminanceSource source = new RGBLuminanceSource(bmp.getWidth(), bmp.getHeight(), intArray);
                BinaryBitmap binaryBitmap = new BinaryBitmap(new HybridBinarizer(source));
                Result result = new MultiFormatReader().decode(binaryBitmap);
                if (result != null && result.getText() != null) {
                    extractAndConnect(result.getText());
                }
            } catch (Exception e) {
                Toast.makeText(this, "No valid QR found in gallery image", Toast.LENGTH_SHORT).show();
            }
            return;
        }
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null && result.getContents() != null) {
            extractAndConnect(result.getContents().trim());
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
                HapticHelper.success(SecretQRActivity.this);
                Toast.makeText(SecretQRActivity.this, "✅ Connected Securely!", Toast.LENGTH_LONG).show();
                finish();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) countDownTimer.cancel();
        destroyCurrentToken();
    }
}
