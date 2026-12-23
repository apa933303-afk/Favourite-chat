package com.github.markpairdha.whatsapp;

import android.Manifest;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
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
import android.widget.HorizontalScrollView;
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
    private SurfaceHolder activeHolder;
    private View filterTintOverlay, gridOverlay;
    private TextView stickerOverlayTv, durationBadgeTv;

    private int currentCamId = Camera.CameraInfo.CAMERA_FACING_BACK;
    private boolean isFlashOn = false, isGridOn = false;
    private String currentMode = "Photo";
    private String selectedFilter = "Normal";
    private String selectedSticker = "";
    private int storyDurationSec = 15;
    private boolean isContactsOnly = false;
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

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        // 1. Live Camera SurfaceView
        surfaceView = new SurfaceView(this);
        surfaceView.getHolder().addCallback(new SurfaceHolder.Callback() {
            @Override public void surfaceCreated(@NonNull SurfaceHolder holder) {
                activeHolder = holder;
                ensurePermissionAndOpen();
            }
            @Override public void surfaceChanged(@NonNull SurfaceHolder h, int f, int w, int ht) {
                activeHolder = h;
            }
            @Override public void surfaceDestroyed(@NonNull SurfaceHolder h) {
                activeHolder = null;
                releaseCamera();
            }
        });
        root.addView(surfaceView, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // 2. Live Filter Tint Overlay
        filterTintOverlay = new View(this);
        filterTintOverlay.setBackgroundColor(Color.TRANSPARENT);
        root.addView(filterTintOverlay, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // 3. Collage Grid Overlay
        gridOverlay = new View(this);
        gridOverlay.setBackgroundColor(0x33FFC107);
        gridOverlay.setVisibility(View.GONE);
        root.addView(gridOverlay, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // 4. Center Floating Sticker Preview
        stickerOverlayTv = new TextView(this);
        stickerOverlayTv.setTextSize(64f);
        stickerOverlayTv.setGravity(Gravity.CENTER);
        root.addView(stickerOverlayTv, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        // 5. Top Bar (Close | Duration 15s/30s/60s | Privacy | Flash | Grid)
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(28, 44, 28, 16);

        TextView closeBtn = makeCircleIcon("✕");
        closeBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { finish(); } });
        topBar.addView(closeBtn, new LinearLayout.LayoutParams(96, 96));

        durationBadgeTv = new TextView(this);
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
                Toast.makeText(StoryCameraActivity.this, "Story Timer: " + storyDurationSec + " Seconds", Toast.LENGTH_SHORT).show();
            }
        });
        topBar.addView(durationBadgeTv);

        final TextView privacyPill = new TextView(this);
        privacyPill.setText("🌍 Public");
        privacyPill.setTextColor(Color.WHITE);
        privacyPill.setTextSize(12f);
        privacyPill.setTypeface(null, android.graphics.Typeface.BOLD);
        privacyPill.setBackgroundColor(0x88000000);
        privacyPill.setPadding(22, 12, 22, 12);
        privacyPill.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                isContactsOnly = !isContactsOnly;
                privacyPill.setText(isContactsOnly ? "👥 Contacts" : "🌍 Public");
                Toast.makeText(StoryCameraActivity.this, isContactsOnly ? "Visible to Contacts Only" : "Visible to Everyone", Toast.LENGTH_SHORT).show();
            }
        });
        topBar.addView(privacyPill);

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
                Toast.makeText(StoryCameraActivity.this, isFlashOn ? "⚡ Flash ON" : "Flash OFF", Toast.LENGTH_SHORT).show();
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

        // 6. Bottom Dock: TikTok Stickers + Live Filters + Shutter + Modes
        LinearLayout bottomDock = new LinearLayout(this);
        bottomDock.setOrientation(LinearLayout.VERTICAL);
        bottomDock.setGravity(Gravity.CENTER_HORIZONTAL);
        bottomDock.setPadding(24, 16, 24, 40);
        bottomDock.setBackgroundColor(0x99000000);

        // TikTok Stickers Strip
        HorizontalScrollView stickerScroll = new HorizontalScrollView(this);
        stickerScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout stickerRow = new LinearLayout(this);
        stickerRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] stickers = {"🚫", "👑", "🔥", "❤️", "🇮🇳", "✨", "😎", "🎉", "💯"};
        for (final String st : stickers) {
            TextView stv = new TextView(this);
            stv.setText(st);
            stv.setTextSize(22f);
            stv.setPadding(22, 8, 22, 8);
            stv.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    selectedSticker = st.equals("🚫") ? "" : st;
                    stickerOverlayTv.setText(selectedSticker);
                }
            });
            stickerRow.addView(stv);
        }
        stickerScroll.addView(stickerRow);
        bottomDock.addView(stickerScroll);

        // Live Filters Strip
        HorizontalScrollView filterScroll = new HorizontalScrollView(this);
        filterScroll.setHorizontalScrollBarEnabled(false);
        filterScroll.setPadding(0, 8, 0, 18);
        LinearLayout filterRow = new LinearLayout(this);
        filterRow.setOrientation(LinearLayout.HORIZONTAL);
        Object[][] filters = {
            {"Normal", Color.TRANSPARENT},
            {"👑 24K Gold", 0x33FFC107},
            {"🖤 Noir B&W", 0x55000000},
            {"💜 Cyber Neon", 0x339C27B0},
            {"🌅 Sunset", 0x33FF5722},
            {"❄️ Arctic", 0x3300BCD4}
        };
        for (final Object[] fl : filters) {
            TextView ftv = new TextView(this);
            ftv.setText((String) fl[0]);
            ftv.setTextColor(Color.WHITE);
            ftv.setTextSize(11f);
            ftv.setTypeface(null, android.graphics.Typeface.BOLD);
            ftv.setBackgroundColor(0x66222222);
            ftv.setPadding(22, 10, 22, 10);
            LinearLayout.LayoutParams fLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            fLp.setMargins(8, 0, 8, 0);
            ftv.setLayoutParams(fLp);
            ftv.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    selectedFilter = (String) fl[0];
                    filterTintOverlay.setBackgroundColor((Integer) fl[1]);
                    Toast.makeText(StoryCameraActivity.this, "Filter: " + selectedFilter, Toast.LENGTH_SHORT).show();
                }
            });
            filterRow.addView(ftv);
        }
        filterScroll.addView(filterRow);
        bottomDock.addView(filterScroll);

        // Shutter Row (Gallery | Double-Ring Shutter | Flip Camera)
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER);

        TextView galleryPickBtn = makeCircleIcon("🖼️");
        galleryPickBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.setType("image/*");
                startActivityForResult(Intent.createChooser(pick, "Choose Photo"), PICK_STORY_MEDIA);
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
                if ("Live".equals(currentMode)) {
                    publishStoryOrPost(null, "🔴 LIVE STREAM STARTED by " + myName + "!", "live");
                    return;
                }
                if (camera != null) {
                    try {
                        camera.takePicture(null, null, new Camera.PictureCallback() {
                            @Override public void onPictureTaken(byte[] data, Camera cam) {
                                Bitmap bmp = BitmapFactory.decodeByteArray(data, 0, data.length);
                                showCaptionAndPublishDialog(applyFilterAndSticker(bmp));
                            }
                        });
                    } catch (Exception e) {
                        Toast.makeText(StoryCameraActivity.this, "Pick from Gallery 🖼️ or Grant Camera Permission", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    ensurePermissionAndOpen();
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
                ensurePermissionAndOpen();
            }
        });
        actionRow.addView(flipBtn, new LinearLayout.LayoutParams(115, 115));
        bottomDock.addView(actionRow);

        // Mode Switcher Pills: Live | Photo | Video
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

    private void ensurePermissionAndOpen() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 601);
        } else if (activeHolder != null) {
            openCamera(activeHolder);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 601 && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            if (activeHolder != null) openCamera(activeHolder);
        }
    }

    private Bitmap applyFilterAndSticker(Bitmap src) {
        if (src == null) return null;
        Bitmap out = src.copy(Bitmap.Config.ARGB_8888, true);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint();

        if (selectedFilter.contains("Noir")) {
            ColorMatrix cm = new ColorMatrix();
            cm.setSaturation(0);
            paint.setColorFilter(new ColorMatrixColorFilter(cm));
            canvas.drawBitmap(src, 0, 0, paint);
        } else if (selectedFilter.contains("Gold")) {
            canvas.drawColor(0x33FFC107);
        } else if (selectedFilter.contains("Neon")) {
            canvas.drawColor(0x339C27B0);
        } else if (selectedFilter.contains("Sunset")) {
            canvas.drawColor(0x33FF5722);
        }

        if (!selectedSticker.isEmpty()) {
            Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            textPaint.setTextSize(out.getWidth() * 0.18f);
            textPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(selectedSticker, out.getWidth() / 2f, out.getHeight() * 0.25f, textPaint);
        }
        return out;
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

    private void openCamera(SurfaceHolder holder) {
        releaseCamera();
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
                if (bmp != null) showCaptionAndPublishDialog(applyFilterAndSticker(bmp));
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
            .setTitle("✨ Publish (" + storyDurationSec + "s • " + (isContactsOnly ? "Contacts Only" : "Public") + ")")
            .setView(box)
            .setPositiveButton("👑 Post 24h Story", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    publishStoryOrPost(bmp, capEt.getText().toString().trim(), "story");
                }
            })
            .setNeutralButton("🎬 Post to Reels Feed", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    publishStoryOrPost(bmp, capEt.getText().toString().trim(), "post");
                }
            })
            .setNegativeButton("Retake", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    ensurePermissionAndOpen();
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
        postMap.put("caption", caption.isEmpty() ? (selectedSticker + " Shared via Hello Studio • " + selectedFilter) : caption);
        postMap.put("media", b64);
        postMap.put("duration", storyDurationSec);
        postMap.put("privacy", isContactsOnly ? "contacts" : "public");
        postMap.put("time", timeStr);
        postMap.put("ts", System.currentTimeMillis());
        postMap.put("views", 1);
        postMap.put("likes", 0);

        DatabaseReference root = FirebaseDatabase.getInstance().getReference();
        if ("story".equals(targetType) || "live".equals(targetType)) {
            root.child("Stories24h").push().setValue(postMap);
            Toast.makeText(this, "🔥 Published (" + storyDurationSec + "s Story)!", Toast.LENGTH_LONG).show();
        } else {
            root.child("SocialPosts").push().setValue(postMap);
            Toast.makeText(this, "🎬 Published to Reels Feed!", Toast.LENGTH_LONG).show();
        }
        finish();
    }
}
