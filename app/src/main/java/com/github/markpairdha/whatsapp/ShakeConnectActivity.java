package com.github.markpairdha.whatsapp;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;

public class ShakeConnectActivity extends AppCompatActivity implements SensorEventListener {

    private SensorManager sensorManager;
    private Sensor accelerometer;
    private long lastShakeTime = 0;
    private boolean isSearching = false;
    private TextView statusText;
    private DatabaseReference rootRef;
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
        title.setText("📳 Shake to Connect");
        title.setTextColor(0xFF1A1200);
        title.setTextSize(24f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        header.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Zero-Number Instant Proximity Pairing");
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
        ring.addView(logo, new LinearLayout.LayoutParams(200, 200));
        card.addView(ring, new LinearLayout.LayoutParams(240, 240));

        statusText = new TextView(this);
        statusText.setText("दोनों दोस्त एक साथ अपना फोन Shake (हिलाएं) करें—बिना QR और बिना नंबर के तुरंत जुड़ जाएंगे!");
        statusText.setTextColor(0xFF111111);
        statusText.setTextSize(15f);
        statusText.setGravity(Gravity.CENTER);
        statusText.setPadding(0, 32, 0, 36);
        card.addView(statusText);

        Button manualBtn = new Button(this);
        manualBtn.setText("⚡ Shake & Pair Now");
        manualBtn.setAllCaps(false);
        manualBtn.setBackgroundResource(R.drawable.btn_emerald_pill);
        manualBtn.setTextColor(0xFF1A1200);
        manualBtn.setTextSize(16f);
        manualBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        manualBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { triggerShakeMatch(); }
        });
        card.addView(manualBtn, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 130));

        root.addView(card);
        setContentView(root);

        myUid = SafeSessionHelper.getUid();
        rootRef = FirebaseDatabase.getInstance().getReference();
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sensorManager != null && accelerometer != null) sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null) sensorManager.unregisterListener(this);
        if (!myUid.isEmpty()) rootRef.child("ShakeRoom").child(myUid).removeValue();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            float x = event.values[0], y = event.values[1], z = event.values[2];
            double gForce = Math.sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH;
            if (gForce > 2.2) {
                long now = System.currentTimeMillis();
                if (now - lastShakeTime > 2000) { lastShakeTime = now; triggerShakeMatch(); }
            }
        }
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    private void triggerShakeMatch() {
        if (myUid.isEmpty() || isSearching) return;
        isSearching = true;
        HapticHelper.success(this);
        statusText.setText("🔍 पास में Shake कर रहे दोस्त को खोजा जा रहा है...");

        final long now = System.currentTimeMillis();
        HashMap<String, Object> myEntry = new HashMap<>();
        myEntry.put("uid", myUid);
        myEntry.put("ts", now);
        rootRef.child("ShakeRoom").child(myUid).setValue(myEntry);

        rootRef.child("ShakeRoom").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String matchedUid = null;
                for (DataSnapshot ds : snapshot.getChildren()) {
                    String otherUid = ds.child("uid").getValue(String.class);
                    Long ts = ds.child("ts").getValue(Long.class);
                    if (otherUid != null && !otherUid.equals(myUid) && ts != null && Math.abs(now - ts) <= 15000) {
                        matchedUid = otherUid;
                        break;
                    }
                }
                if (matchedUid != null) {
                    rootRef.child("Contacts").child(myUid).child(matchedUid).child("Contacts").setValue("Saved");
                    rootRef.child("Contacts").child(matchedUid).child(myUid).child("Contacts").setValue("Saved");
                    rootRef.child("ShakeRoom").child(myUid).removeValue();
                    rootRef.child("ShakeRoom").child(matchedUid).removeValue();
                    statusText.setText("✅ Connected! पास खड़े दोस्त से सुरक्षित रूप से जुड़ गए!");
                    Toast.makeText(ShakeConnectActivity.this, "🎉 Shake Match Successful!", Toast.LENGTH_LONG).show();
                } else {
                    statusText.setText("⏳ 10 सेकंड के अंदर अपने दोस्त से भी फोन Shake करने को कहें...");
                }
                isSearching = false;
            }
            @Override public void onCancelled(@NonNull DatabaseError error) { isSearching = false; }
        });
    }
}
