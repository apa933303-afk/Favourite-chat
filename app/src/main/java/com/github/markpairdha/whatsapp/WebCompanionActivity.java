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
        root.setBackgroundColor(0xFFFFFDF5);
        root.setGravity(Gravity.CENTER_HORIZONTAL);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundResource(R.drawable.golden_profile_header);
        header.setGravity(Gravity.CENTER);
        header.setPadding(40, 48, 40, 44);

        TextView title = new TextView(this);
        title.setText("💻 Desktop Web Companion");
        title.setTextColor(0xFF1A1200);
        title.setTextSize(23f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        header.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Encrypted Multi-Device Sync");
        sub.setTextColor(0xFF3E2723);
        sub.setTextSize(13f);
        header.addView(sub);
        root.addView(header);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setBackgroundResource(R.drawable.royal_setting_card);
        card.setPadding(44, 52, 44, 52);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cLp.setMargins(36, 48, 36, 36);
        card.setLayoutParams(cLp);

        LinearLayout ring = new LinearLayout(this);
        ring.setGravity(Gravity.CENTER);
        ring.setBackgroundResource(R.drawable.drawer_gold_circle);
        ring.setPadding(20, 20, 20, 20);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.app_brand_logo);
        ring.addView(logo, new LinearLayout.LayoutParams(190, 190));
        card.addView(ring, new LinearLayout.LayoutParams(230, 230));

        sessionStatus = new TextView(this);
        sessionStatus.setText("अपने लैपटॉप या डेस्कटॉप स्क्रीन का QR कोड स्कैन करके बिना फोन नंबर के मल्टी-डिवाइस चैटिंग चालू करें।");
        sessionStatus.setTextColor(0xFF111111);
        sessionStatus.setTextSize(14f);
        sessionStatus.setGravity(Gravity.CENTER);
        sessionStatus.setPadding(0, 30, 0, 36);
        card.addView(sessionStatus);

        Button scanWebBtn = new Button(this);
        scanWebBtn.setText("📷 Scan Desktop QR Code");
        scanWebBtn.setAllCaps(false);
        scanWebBtn.setBackgroundResource(R.drawable.btn_emerald_pill);
        scanWebBtn.setTextColor(0xFF1A1200);
        scanWebBtn.setTextSize(16f);
        scanWebBtn.setTypeface(null, android.graphics.Typeface.BOLD);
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
        card.addView(scanWebBtn, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 130));

        root.addView(card);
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
