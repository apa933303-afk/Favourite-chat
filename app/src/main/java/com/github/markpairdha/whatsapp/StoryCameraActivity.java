package com.github.markpairdha.whatsapp;

import android.Manifest;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.hardware.Camera;
import android.os.Bundle;
import android.util.Base64;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;

public class StoryCameraActivity extends AppCompatActivity {

    private static final int PICK_STORY_MEDIA = 909;
    private Camera camera;
    private SurfaceView surfaceView;
    private View gridOverlay;
    private int currentCamId = Camera.CameraInfo.CAMERA_FACING_BACK;
    private boolean isFlashOn = false, isGridOn = false;
    private String currentMode = "Photo"; // Live | Photo | Video
    private String myUid, myName = "Hello Creator";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        myUid = SafeSessionHelper.getUid();
        if (!myUid.isEmpty()) {
            FirebaseDatabase.getInstance().getReference().child("Users").child(myUid).child("name")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override public void onDataChange(@NonNull DataSnapshot ds) {
                        if (ds.getValue(String.class) != null) myName = ds.getValue(String.class);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError e) {}
                });
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 601);
        }

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        // 1. Fullscreen Camera Surface
        surfaceView = new SurfaceView(this);
        surfaceView.getHolder().addCallback(new SurfaceHolder.Callback() {
            @Override public void surfaceCreated(@NonNull SurfaceHolder holder) { openCamera(holder); }
            @Override public void surfaceChanged(@NonNull SurfaceHolder h, int f, int w, int ht) {}
            @Override public void surfaceDestroyed(@NonNull SurfaceHolder h) { releaseCamera(); }
        });
        root.addView(surfaceView, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // 2. Snapchat-Style 2x2 Grid Overlay
        gridOverlay = new View(this);
        gridOverlay.setBackgroundColor(0x33FFC107);
        gridOverlay.setVisibility(View.GONE);
        root.addView(gridOverlay, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // 3. Top Controls (Back | Flash | Grid)
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(36, 48, 36, 20);

        TextView closeBtn = makeCircleIcon("✕");
        closeBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { finish(); } });
        topBar.addView(closeBtn, new LinearLayout.LayoutParams(105, 105));

        View topSpacer = new View(this);
        topSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        topBar.addView(topSpacer);

        final TextView flashBtn = makeCircleIcon("⚡");
        flashBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                isFlashOn = !isFlashOn;
                try {
                    if (camera != null) {
                        Camera.Parameters p = camera.getParameters();
                        p.setFlashMode(isFlashOn ? Camera.Parameters.FLASH_MODE_TORCH : Camera.Parameters.FLASH_MODE_OFF);
                        camera.setParameters(p);
                    }
                } catch (Exception ignored) {}
                Toast.makeText(StoryCameraActivity.this, isFlashOn ? "⚡ Flash ON" : "Flash OFF", Toast.LENGTH_SHORT).show();
            }
        });
        topBar.addView(flashBtn, new LinearLayout.LayoutParams(105, 105));

        TextView gridBtn = makeCircleIcon("⊞");
        LinearLayout.LayoutParams gLp = new LinearLayout.LayoutParams(105, 105);
        gLp.setMargins(20, 0, 0, 0);
        gridBtn.setLayoutParams(gLp);
        gridBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                isGridOn = !isGridOn;
                gridOverlay.setVisibility(isGridOn ? View.VISIBLE : View.GONE);
                Toast.makeText(StoryCameraActivity.this, isGridOn ? "⊞ Collage Grid ON" : "Grid OFF", Toast.LENGTH_SHORT).show();
            }
        });
        topBar.addView(gridBtn);
        root.addView(topBar, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        // 4. Bottom Snapchat-Style Capture Dock (Gallery | Shutter | Flip Camera + Live | Photo | Video)
        LinearLayout bottomDock = new LinearLayout(this);
        bottomDock.setOrientation(LinearLayout.VERTICAL);
        bottomDock.setGravity(Gravity.CENTER_HORIZONTAL);
        bottomDock.setPadding(36, 20, 36, 48);
        bottomDock.setBackgroundColor(0x88000000);

        final Button shutterBtn = new Button(this);
        android.graphics.drawable.GradientDrawable shutterRing = new android.graphics.drawable.GradientDrawable();
        shutterRing.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        shutterRing.setColor(0xFFFFFFFF);
        shutterRing.setStroke(12, 0xFFFFC107);
        shutterBtn.setText("");
        shutterBtn.setBackground(shutterRing);

        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER);

        TextView galleryPickBtn = makeCircleIcon("🖼️");
        galleryPickBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.setType("image/*");
                startActivityForResult(Intent.createChooser(pick, "Choose Photo for Story / Post"), PICK_STORY_MEDIA);
            }
        });
        actionRow.addView(galleryPickBtn, new LinearLayout.LayoutParams(120, 120));

        LinearLayout.LayoutParams shLp = new LinearLayout.LayoutParams(185, 185);
        shLp.setMargins(56, 0, 56, 0);
        shutterBtn.setLayoutParams(shLp);
        shutterBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                HapticHelper.success(StoryCameraActivity.this);
                if ("Live".equals(currentMode)) {
                    publishStoryOrPost(null, "🔴 LIVE STREAM STARTED by " + myName + "! Join now!", "live");
                    return;
                }
                if (camera != null) {
                    try {
                        camera.takePicture(null, null, new Camera.PictureCallback() {
                            @Override public void onPictureTaken(byte[] data, Camera cam) {
                                Bitmap bmp = BitmapFactory.decodeByteArray(data, 0, data.length);
                                showCaptionAndPublishDialog(bmp);
                            }
                        });
                    } catch (Exception e) {
                        Toast.makeText(StoryCameraActivity.this, "Tap Gallery 🖼️ to pick photo", Toast.LENGTH_SHORT).show();
                    }
                }
            }
        });
        actionRow.addView(shutterBtn);

        TextView flipBtn = makeCircleIcon("🔄");
        flipBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                currentCamId = (currentCamId == Camera.CameraInfo.CAMERA_FACING_BACK)
                    ? Camera.CameraInfo.CAMERA_FACING_FRONT : Camera.CameraInfo.CAMERA_FACING_BACK;
                releaseCamera();
                openCamera(surfaceView.getHolder());
            }
        });
        actionRow.addView(flipBtn, new LinearLayout.LayoutParams(120, 120));
        bottomDock.addView(actionRow);

        // Mode Switcher Pills: Live | Photo | Video
        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        modeRow.setGravity(Gravity.CENTER);
        modeRow.setPadding(0, 26, 0, 0);

        final String[] modes = {"Live", "Photo", "Video"};
        final TextView[] modeViews = new TextView[3];
        for (int i = 0; i < modes.length; i++) {
            final int idx = i;
            TextView mv = new TextView(this);
            mv.setText(modes[i]);
            mv.setTextSize(14f);
            mv.setTypeface(null, android.graphics.Typeface.BOLD);
            mv.setPadding(36, 12, 36, 12);
            mv.setTextColor(modes[i].equals("Photo") ? 0xFF1A1200 : Color.WHITE);
            if (modes[i].equals("Photo")) mv.setBackgroundResource(R.drawable.btn_emerald_pill);

            mv.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    currentMode = modes[idx];
                    for (int j = 0; j < 3; j++) {
                        modeViews[j].setTextColor(j == idx ? 0xFF1A1200 : Color.WHITE);
                        modeViews[j].setBackgroundResource(j == idx ? R.drawable.btn_emerald_pill : 0);
                    }
                    shutterRing.setColor(currentMode.equals("Live") ? 0xFFE91E63 : (currentMode.equals("Video") ? 0xFFD32F2F : 0xFFFFFFFF));
                }
            });
            modeViews[i] = mv;
            modeRow.addView(mv);
        }
        bottomDock.addView(modeRow);

        root.addView(bottomDock, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

        setContentView(root);
    }

    private TextView makeCircleIcon(String txt) {
        TextView tv = new TextView(this);
        tv.setText(txt);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(18f);
        tv.setGravity(Gravity.CENTER);
        tv.setBackgroundColor(0x66000000);
        return tv;
    }

    private void openCamera(SurfaceHolder holder) {
        try {
            camera = Camera.open(currentCamId);
            camera.setDisplayOrientation(90);
            camera.setPreviewDisplay(holder);
            camera.startPreview();
        } catch (Exception e) {
            try {
                camera = Camera.open(0);
                camera.setDisplayOrientation(90);
                camera.setPreviewDisplay(holder);
                camera.startPreview();
            } catch (Exception ignored) {}
        }
    }

    private void releaseCamera() {
        if (camera != null) {
            try { camera.stopPreview(); camera.release(); } catch (Exception ignored) {}
            camera = null;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_STORY_MEDIA && resultCode == RESULT_OK && data != null && data.getData() != null) {
            try {
                InputStream is = getContentResolver().openInputStream(data.getData());
                Bitmap bmp = BitmapFactory.decodeStream(is);
                if (bmp != null) showCaptionAndPublishDialog(bmp);
            } catch (Exception ignored) {}
        }
    }

    private void showCaptionAndPublishDialog(final Bitmap bmp) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 24, 48, 10);

        final EditText capEt = new EditText(this);
        capEt.setHint("Write caption, Shayari or #hashtag...");
        box.addView(capEt);

        new AlertDialog.Builder(this)
            .setTitle("✨ Post to 24h Story or Profile Reel")
            .setView(box)
            .setPositiveButton("👑 Post 24h Story", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    publishStoryOrPost(bmp, capEt.getText().toString().trim(), "story");
                }
            })
            .setNeutralButton("🎬 Post to Profile Feed", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    publishStoryOrPost(bmp, capEt.getText().toString().trim(), "post");
                }
            })
            .setNegativeButton("Retake", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    releaseCamera();
                    openCamera(surfaceView.getHolder());
                }
            })
            .show();
    }

    private void publishStoryOrPost(Bitmap bmp, String caption, String targetType) {
        String b64 = "";
        if (bmp != null) {
            int maxW = 640;
            if (bmp.getWidth() > maxW) {
                int nh = (int) (bmp.getHeight() * ((float) maxW / bmp.getWidth()));
                bmp = Bitmap.createScaledBitmap(bmp, maxW, nh, true);
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            bmp.compress(Bitmap.CompressFormat.JPEG, 72, baos);
            b64 = "BASE64:" + Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);
        }

        String timeStr = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(new Date());
        HashMap<String, Object> postMap = new HashMap<>();
        postMap.put("uid", myUid);
        postMap.put("author", myName);
        postMap.put("caption", caption.isEmpty() ? ("Shared via Hello Messenger • " + currentMode) : caption);
        postMap.put("media", b64);
        postMap.put("mode", currentMode);
        postMap.put("time", timeStr);
        postMap.put("ts", System.currentTimeMillis());
        postMap.put("views", 1);
        postMap.put("likes", 0);

        DatabaseReference root = FirebaseDatabase.getInstance().getReference();
        if ("story".equals(targetType) || "live".equals(targetType)) {
            root.child("Stories24h").push().setValue(postMap);
            Toast.makeText(this, "🔥 Published to 24-Hour Stories!", Toast.LENGTH_LONG).show();
        } else {
            root.child("SocialPosts").push().setValue(postMap);
            Toast.makeText(this, "🎬 Published to Profile Reels & Posts!", Toast.LENGTH_LONG).show();
        }
        finish();
    }
}
