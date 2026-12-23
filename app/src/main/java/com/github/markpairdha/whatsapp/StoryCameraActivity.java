package com.github.markpairdha.whatsapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.SurfaceTexture;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Camera;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.view.Gravity;
import android.view.TextureView;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class StoryCameraActivity extends AppCompatActivity {

    private static final int PICK_STORY_MEDIA = 909;
    private Camera camera;
    private TextureView textureView;
    private SurfaceTexture activeTexture;
    private MediaRecorder mediaRecorder;
    private boolean isRecordingVideo = false;
    private File recordedVideoFile;

    private int currentCamId = Camera.CameraInfo.CAMERA_FACING_BACK;
    private boolean isFlashOn = false, isGridOn = false;
    private View gridOverlay;
    private String currentMode = "Photo";
    private int storyDurationSec = 15;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        // 1. Hardware-Accelerated TextureView (Never goes black behind overlays!)
        textureView = new TextureView(this);
        textureView.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            @Override
            public void onSurfaceTextureAvailable(@NonNull SurfaceTexture surface, int width, int height) {
                activeTexture = surface;
                ensurePermissionAndOpen();
            }
            @Override public void onSurfaceTextureSizeChanged(@NonNull SurfaceTexture s, int w, int h) {}
            @Override public boolean onSurfaceTextureDestroyed(@NonNull SurfaceTexture s) {
                activeTexture = null;
                releaseCamera();
                return true;
            }
            @Override public void onSurfaceTextureUpdated(@NonNull SurfaceTexture s) {}
        });
        root.addView(textureView, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // 2. Grid Overlay
        gridOverlay = new View(this);
        gridOverlay.setBackgroundColor(0x33FFC107);
        gridOverlay.setVisibility(View.GONE);
        root.addView(gridOverlay, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // 3. Top Bar (Close | Duration 15s/30s/60s | Direct Studio Button | Flash | Grid)
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(28, 44, 28, 16);

        TextView closeBtn = makeCircleIcon("✕");
        closeBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { finish(); } });
        topBar.addView(closeBtn, new LinearLayout.LayoutParams(96, 96));

        final TextView durationBadgeTv = new TextView(this);
        durationBadgeTv.setText("⏱ 15s");
        durationBadgeTv.setTextColor(0xFF1A1200);
        durationBadgeTv.setTextSize(12f);
        durationBadgeTv.setTypeface(null, android.graphics.Typeface.BOLD);
        durationBadgeTv.setBackgroundResource(R.drawable.btn_emerald_pill);
        durationBadgeTv.setPadding(24, 12, 24, 12);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        dLp.setMargins(16, 0, 12, 0);
        durationBadgeTv.setLayoutParams(dLp);
        durationBadgeTv.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (storyDurationSec == 15) storyDurationSec = 30;
                else if (storyDurationSec == 30) storyDurationSec = 60;
                else storyDurationSec = 15;
                durationBadgeTv.setText("⏱ " + storyDurationSec + "s");
            }
        });
        topBar.addView(durationBadgeTv);

        // Direct Studio Button (Opens Instagram Text/Music/Draw Studio anytime)
        TextView studioDirectBtn = new TextView(this);
        studioDirectBtn.setText("✨ Studio");
        studioDirectBtn.setTextColor(Color.WHITE);
        studioDirectBtn.setTextSize(12f);
        studioDirectBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        studioDirectBtn.setBackgroundColor(0x99141416);
        studioDirectBtn.setPadding(24, 12, 24, 12);
        studioDirectBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Bitmap snap = textureView.getBitmap();
                launchEditorWithBitmap(snap);
            }
        });
        topBar.addView(studioDirectBtn);

        View topSpacer = new View(this);
        topSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        topBar.addView(topSpacer);

        TextView flashBtn = makeCircleIcon("⚡");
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
            }
        });
        topBar.addView(flashBtn, new LinearLayout.LayoutParams(96, 96));

        TextView gridBtn = makeCircleIcon("⊞");
        LinearLayout.LayoutParams gLp = new LinearLayout.LayoutParams(96, 96);
        gLp.setMargins(14, 0, 0, 0);
        gridBtn.setLayoutParams(gLp);
        gridBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                isGridOn = !isGridOn;
                gridOverlay.setVisibility(isGridOn ? View.VISIBLE : View.GONE);
            }
        });
        topBar.addView(gridBtn);
        root.addView(topBar, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        // 4. Bottom Capture Dock
        LinearLayout bottomDock = new LinearLayout(this);
        bottomDock.setOrientation(LinearLayout.VERTICAL);
        bottomDock.setGravity(Gravity.CENTER_HORIZONTAL);
        bottomDock.setPadding(24, 18, 24, 44);
        bottomDock.setBackgroundColor(0x88000000);

        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER);

        TextView galleryPickBtn = makeCircleIcon("🖼️");
        galleryPickBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.setType("image/*");
                startActivityForResult(Intent.createChooser(pick, "Choose Photo for Studio"), PICK_STORY_MEDIA);
            }
        });
        actionRow.addView(galleryPickBtn, new LinearLayout.LayoutParams(115, 115));

        final Button shutterBtn = new Button(this);
        final GradientDrawable shutterRing = new GradientDrawable();
        shutterRing.setShape(GradientDrawable.OVAL);
        shutterRing.setColor(0xFFFFFFFF);
        shutterRing.setStroke(12, 0xFFFFC107);
        shutterBtn.setBackground(shutterRing);
        LinearLayout.LayoutParams shLp = new LinearLayout.LayoutParams(180, 180);
        shLp.setMargins(52, 0, 52, 0);
        shutterBtn.setLayoutParams(shLp);
        shutterBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                HapticHelper.success(StoryCameraActivity.this);
                if ("Video".equals(currentMode)) {
                    toggleVideoRecording(shutterRing);
                    return;
                }
                Bitmap snap = textureView.getBitmap();
                launchEditorWithBitmap(snap);
            }
        });
        actionRow.addView(shutterBtn);

        TextView flipBtn = makeCircleIcon("🔄");
        flipBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                currentCamId = (currentCamId == Camera.CameraInfo.CAMERA_FACING_BACK)
                    ? Camera.CameraInfo.CAMERA_FACING_FRONT : Camera.CameraInfo.CAMERA_FACING_BACK;
                releaseCamera();
                ensurePermissionAndOpen();
            }
        });
        actionRow.addView(flipBtn, new LinearLayout.LayoutParams(115, 115));
        bottomDock.addView(actionRow);

        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        modeRow.setGravity(Gravity.CENTER);
        modeRow.setPadding(0, 22, 0, 0);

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
        ensurePermissionAndOpen();
    }

    private void toggleVideoRecording(GradientDrawable ring) {
        if (!isRecordingVideo) {
            try {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, 602);
                    return;
                }
                recordedVideoFile = new File(getCacheDir(), "reel_vid_" + System.currentTimeMillis() + ".mp4");
                if (camera != null) camera.unlock();
                mediaRecorder = new MediaRecorder();
                mediaRecorder.setCamera(camera);
                mediaRecorder.setAudioSource(MediaRecorder.AudioSource.CAMCORDER);
                mediaRecorder.setVideoSource(MediaRecorder.VideoSource.CAMERA);
                mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
                mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
                mediaRecorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
                mediaRecorder.setOutputFile(recordedVideoFile.getAbsolutePath());
                mediaRecorder.prepare();
                mediaRecorder.start();
                isRecordingVideo = true;
                ring.setColor(0xFFFF1744);
                Toast.makeText(this, "🎥 Recording Reel Video... Tap again to Stop & Edit!", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                isRecordingVideo = false;
                Bitmap snap = textureView.getBitmap();
                launchEditorWithBitmap(snap);
            }
        } else {
            try {
                mediaRecorder.stop();
                mediaRecorder.release();
                mediaRecorder = null;
                isRecordingVideo = false;
                if (camera != null) camera.lock();
            } catch (Exception ignored) {}
            Bitmap snap = textureView.getBitmap();
            launchEditorWithBitmap(snap);
        }
    }

    private void launchEditorWithBitmap(Bitmap bmp) {
        try {
            if (bmp == null) {
                bmp = Bitmap.createBitmap(720, 1280, Bitmap.Config.ARGB_8888);
                bmp.eraseColor(0xFF1A1200);
            }
            File outFile = new File(getCacheDir(), "studio_draft_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream fos = new FileOutputStream(outFile);
            bmp.compress(Bitmap.CompressFormat.JPEG, 92, fos);
            fos.close();

            Intent ed = new Intent(StoryCameraActivity.this, StoryEditorActivity.class);
            ed.putExtra("image_path", outFile.getAbsolutePath());
            ed.putExtra("duration_sec", storyDurationSec);
            startActivity(ed);
            finish();
        } catch (Exception e) {
            Toast.makeText(this, "Studio Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void ensurePermissionAndOpen() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 601);
        } else if (activeTexture != null) {
            openCamera(activeTexture);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 601 && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            if (activeTexture != null) openCamera(activeTexture);
        }
    }

    private TextView makeCircleIcon(String txt) {
        TextView tv = new TextView(this);
        tv.setText(txt);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(17f);
        tv.setGravity(Gravity.CENTER);
        tv.setBackgroundColor(0x77000000);
        return tv;
    }

    private void openCamera(SurfaceTexture st) {
        releaseCamera();
        try {
            camera = Camera.open(currentCamId);
            camera.setDisplayOrientation(90);
            camera.setPreviewTexture(st);
            camera.startPreview();
        } catch (Exception e) {
            try {
                camera = Camera.open(0);
                camera.setDisplayOrientation(90);
                camera.setPreviewTexture(st);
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
                Bitmap bmp = android.graphics.BitmapFactory.decodeStream(is);
                launchEditorWithBitmap(bmp);
            } catch (Exception ignored) {}
        }
    }
}
