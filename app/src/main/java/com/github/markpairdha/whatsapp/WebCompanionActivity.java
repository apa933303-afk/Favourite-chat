package com.github.markpairdha.whatsapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.FirebaseDatabase;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
import com.journeyapps.barcodescanner.CaptureActivity;

import java.util.HashMap;

public class WebCompanionActivity extends AppCompatActivity {

    private TextView sessionStatus;
    private String myUid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0D0D0D);
        root.setGravity(Gravity.CENTER);
        root.setPadding(56, 56, 56, 56);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.app_brand_logo);
        logo.setLayoutParams(new LinearLayout.LayoutParams(220, 220));
        root.addView(logo);

        TextView title = new TextView(this);
        title.setText("💻 Hello Messenger Desktop Link");
        title.setTextColor(0xFFFFC107);
        title.setTextSize(23f);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setPadding(0, 32, 0, 12);
        root.addView(title);

        sessionStatus = new TextView(this);
        sessionStatus.setText("अपने लैपटॉप या डेस्कटॉप स्क्रीन का QR कोड स्कैन करके बिना फोन नंबर के मल्टी-डिवाइस चैटिंग चालू करें।");
        sessionStatus.setTextColor(0xFFE0E0E0);
        sessionStatus.setTextSize(14f);
        sessionStatus.setGravity(Gravity.CENTER);
        sessionStatus.setPadding(0, 0, 0, 44);
        root.addView(sessionStatus);

        Button scanWebBtn = new Button(this);
        scanWebBtn.setText("📷 Scan Desktop QR Code");
        scanWebBtn.setBackgroundColor(0xFFFFC107);
        scanWebBtn.setTextColor(0xFF111111);
        scanWebBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                IntentIntegrator integrator = new IntentIntegrator(WebCompanionActivity.this);
                integrator.setCaptureActivity(CaptureActivity.class);
                integrator.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE);
                integrator.setPrompt("Scan Desktop Browser QR");
                integrator.setOrientationLocked(true);
                integrator.initiateScan();
            }
        });
        root.addView(scanWebBtn);

        setContentView(root);
        myUid = SafeSessionHelper.getUid();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        IntentResult res = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (res != null && res.getContents() != null && !myUid.isEmpty()) {
            String webSessionId = res.getContents().replaceAll("[^a-zA-Z0-9_-]", "");
            if (!webSessionId.isEmpty()) {
                HashMap<String, Object> linkMap = new HashMap<>();
                linkMap.put("uid", myUid);
                linkMap.put("linkedAt", System.currentTimeMillis());
                FirebaseDatabase.getInstance().getReference().child("WebSessions").child(webSessionId).setValue(linkMap);
                HapticHelper.success(this);
                sessionStatus.setText("✅ Desktop Device Linked Securely!\nSession ID: " + webSessionId);
                Toast.makeText(this, "💻 Desktop Companion Linked!", Toast.LENGTH_LONG).show();
            }
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }
}
