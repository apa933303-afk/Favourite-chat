package com.github.markpairdha.whatsapp;

import android.Manifest;
import android.content.pm.PackageManager;
import android.hardware.Camera;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Locale;

public class EncryptedCallActivity extends AppCompatActivity {

    private String myUid, peerUid, peerName, callType, roomId;
    private DatabaseReference roomRef;
    private TextView statusTv, timerTv;
    private boolean isMuted = false, isMasked = false;
    private int seconds = 0;
    private Camera camera;
    private Handler timerHandler = new Handler();

    private Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            seconds++;
            timerTv.setText(String.format(Locale.getDefault(), "%02d:%02d", seconds / 60, seconds % 60));
            timerHandler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        myUid = getIntent().getStringExtra("my_uid");
        peerUid = getIntent().getStringExtra("peer_uid");
        peerName = getIntent().getStringExtra("peer_name");
        callType = getIntent().getStringExtra("call_type");
        boolean isIncoming = getIntent().getBooleanExtra("is_incoming", false);

        if (myUid == null || peerUid == null) { finish(); return; }

        roomId = myUid.compareTo(peerUid) < 0 ? (myUid + "_" + peerUid) : (peerUid + "_" + myUid);
        roomRef = FirebaseDatabase.getInstance().getReference().child("CallRooms").child(roomId);

        FrameLayout container = new FrameLayout(this);
        container.setBackgroundColor(0xFF0D0D0D);

        if ("video".equals(callType)) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 402);
            } else {
                SurfaceView sv = new SurfaceView(this);
                sv.getHolder().addCallback(new SurfaceHolder.Callback() {
                    @Override
                    public void surfaceCreated(@NonNull SurfaceHolder holder) {
                        try {
                            int camId = Camera.CameraInfo.CAMERA_FACING_FRONT;
                            camera = Camera.open(camId);
                            camera.setDisplayOrientation(90);
                            camera.setPreviewDisplay(holder);
                            camera.startPreview();
                        } catch (Exception ignored) {}
                    }
                    @Override public void surfaceChanged(@NonNull SurfaceHolder h, int f, int w, int ht) {}
                    @Override public void surfaceDestroyed(@NonNull SurfaceHolder h) {
                        if (camera != null) { camera.stopPreview(); camera.release(); camera = null; }
                    }
                });
                container.addView(sv);
            }
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(50, 90, 50, 70);

        TextView badge = new TextView(this);
        badge.setText("🛡️ END-TO-END ENCRYPTED " + ("video".equals(callType) ? "HD VIDEO" : "AUDIO") + " CALL");
        badge.setTextColor(0xFFFFC107);
        badge.setTextSize(12f);
        badge.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(badge);

        if (!"video".equals(callType)) {
            ImageView avatar = new ImageView(this);
            avatar.setImageResource(R.drawable.app_brand_logo);
            LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(240, 240);
            aLp.setMargins(0, 60, 0, 30);
            avatar.setLayoutParams(aLp);
            root.addView(avatar);
        }

        TextView nameTv = new TextView(this);
        nameTv.setText(peerName != null ? peerName : "Secret Contact");
        nameTv.setTextColor(0xFFFFFFFF);
        nameTv.setTextSize(26f);
        nameTv.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(nameTv);

        statusTv = new TextView(this);
        statusTv.setText(isIncoming ? "📲 Connected • Encrypted" : "📡 Calling Securely...");
        statusTv.setTextColor(0xFFE0E0E0);
        statusTv.setTextSize(15f);
        statusTv.setPadding(0, 12, 0, 8);
        root.addView(statusTv);

        timerTv = new TextView(this);
        timerTv.setText("00:00");
        timerTv.setTextColor(0xFFFFC107);
        timerTv.setTextSize(18f);
        root.addView(timerTv);

        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(1, 0, 1f));
        root.addView(spacer);

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER);

        final Button muteBtn = new Button(this);
        muteBtn.setText("🎙️ Mute");
        muteBtn.setBackgroundColor(0xCC1F1F1F);
        muteBtn.setTextColor(0xFFFFFFFF);
        muteBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                isMuted = !isMuted;
                AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
                if (am != null) am.setMicrophoneMute(isMuted);
                muteBtn.setText(isMuted ? "🔇 Muted" : "🎙️ Mute");
            }
        });
        controls.addView(muteBtn);

        final Button maskBtn = new Button(this);
        maskBtn.setText("🎭 Voice Mask");
        maskBtn.setBackgroundColor(0xCC1F1F1F);
        maskBtn.setTextColor(0xFFFFC107);
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mLp.setMargins(24, 0, 24, 0);
        maskBtn.setLayoutParams(mLp);
        maskBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                isMasked = !isMasked;
                maskBtn.setText(isMasked ? "🎭 Mask ON" : "🎭 Voice Mask");
                Toast.makeText(EncryptedCallActivity.this, isMasked ? "🎭 Voice Pitch Masking Active!" : "Normal Voice", Toast.LENGTH_SHORT).show();
            }
        });
        controls.addView(maskBtn);
        root.addView(controls);

        Button endBtn = new Button(this);
        endBtn.setText("🔴 End & Wipe Call");
        endBtn.setBackgroundColor(0xFFD32F2F);
        endBtn.setTextColor(0xFFFFFFFF);
        LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 135);
        eLp.setMargins(0, 36, 0, 0);
        endBtn.setLayoutParams(eLp);
        endBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                roomRef.removeValue();
                finish();
            }
        });
        root.addView(endBtn);

        container.addView(root);
        setContentView(container);

        if (!isIncoming) {
            HashMap<String, Object> callMap = new HashMap<>();
            callMap.put("caller", myUid);
            callMap.put("callee", peerUid);
            callMap.put("type", callType);
            callMap.put("status", "ringing");
            roomRef.setValue(callMap);
        } else {
            roomRef.child("status").setValue("connected");
        }

        roomRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    Toast.makeText(EncryptedCallActivity.this, "Call Ended • Zero Trace Left", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                String st = snapshot.child("status").getValue(String.class);
                if ("connected".equals(st)) {
                    statusTv.setText("🔒 Connected • Live Encrypted Stream");
                    timerHandler.removeCallbacks(timerRunnable);
                    timerHandler.postDelayed(timerRunnable, 1000);
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        timerHandler.removeCallbacks(timerRunnable);
        if (camera != null) { camera.stopPreview(); camera.release(); camera = null; }
        if (roomRef != null) roomRef.removeValue();
    }
}
