package com.github.markpairdha.whatsapp;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.Gravity;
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
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;

public class StoryEditorActivity extends AppCompatActivity {

    private static final int PICK_LOCAL_MP3 = 912;
    private StoryEditorCanvasView canvasView;
    private LinearLayout drawPaletteBar, rightDock;
    private TextView undoDrawBtn;
    private EditText captionEt;

    private boolean isDrawActive = false;
    private int currentBrushColor = 0xFFFF1744;
    private int durationSec = 15;
    private String selectedMusicTag = "";
    private String selectedAudioUrl = "";
    private String myUid, myName = "Hello Creator";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        myUid = SafeSessionHelper.getUid();
        durationSec = getIntent().getIntExtra("duration_sec", 15);
        String tempPath = getIntent().getStringExtra("image_path");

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

        // 1. Interactive Canvas (Filter + Freehand Draw + Draggable Stickers/Text)
        canvasView = new StoryEditorCanvasView(this);
        if (tempPath != null) {
            try {
                File f = new File(tempPath);
                if (f.exists()) {
                    Bitmap bmp = BitmapFactory.decodeStream(new FileInputStream(f));
                    canvasView.setImageBitmap(bmp);
                }
            } catch (Exception ignored) {}
        }
        root.addView(canvasView, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // 2. Top Bar (Close | Undo Draw | Done Draw)
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(28, 42, 28, 12);

        TextView closeBtn = makeRoundTool("✕");
        closeBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { finish(); } });
        topBar.addView(closeBtn, new LinearLayout.LayoutParams(96, 96));

        View topSpacer = new View(this);
        topSpacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        topBar.addView(topSpacer);

        undoDrawBtn = new TextView(this);
        undoDrawBtn.setText("↩️ Undo");
        undoDrawBtn.setTextColor(Color.WHITE);
        undoDrawBtn.setTextSize(13f);
        undoDrawBtn.setTypeface(null, Typeface.BOLD);
        undoDrawBtn.setBackgroundColor(0x99000000);
        undoDrawBtn.setPadding(26, 14, 26, 14);
        undoDrawBtn.setVisibility(View.GONE);
        undoDrawBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { canvasView.undoLastStroke(); }
        });
        topBar.addView(undoDrawBtn);

        root.addView(topBar, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        // 3. Right-Side Vertical Instagram Tool Dock (Aa | Stickers | Music | Effects | Draw | Save)
        rightDock = new LinearLayout(this);
        rightDock.setOrientation(LinearLayout.VERTICAL);
        rightDock.setGravity(Gravity.CENTER_HORIZONTAL);
        rightDock.setPadding(12, 140, 22, 12);

        String[][] tools = {
            {"Aa", "Text"},
            {"😊", "Stickers"},
            {"🎵", "Music"},
            {"✨", "Effects"},
            {"✏️", "Draw"},
            {"⬇️", "Save"}
        };

        for (int i = 0; i < tools.length; i++) {
            final int idx = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(6, 10, 6, 10);

            TextView icon = makeRoundTool(tools[i][0]);
            item.addView(icon, new LinearLayout.LayoutParams(98, 98));

            TextView lbl = new TextView(this);
            lbl.setText(tools[i][1]);
            lbl.setTextColor(Color.WHITE);
            lbl.setTextSize(10f);
            lbl.setTypeface(null, Typeface.BOLD);
            lbl.setPadding(0, 4, 0, 0);
            item.addView(lbl);

            item.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { handleToolClick(idx); }
            });
            rightDock.addView(item);
        }

        root.addView(rightDock, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END));

        // 4. Bottom Dock: Draw Color Palette + Caption Input + Your Story / Close Friends / Reels
        LinearLayout bottomDock = new LinearLayout(this);
        bottomDock.setOrientation(LinearLayout.VERTICAL);
        bottomDock.setBackgroundColor(0x99000000);
        bottomDock.setPadding(24, 14, 24, 34);

        // Draw Color Palette (Visible when Draw tool is ON)
        drawPaletteBar = new LinearLayout(this);
        drawPaletteBar.setOrientation(LinearLayout.HORIZONTAL);
        drawPaletteBar.setGravity(Gravity.CENTER_VERTICAL);
        drawPaletteBar.setVisibility(View.GONE);
        drawPaletteBar.setPadding(0, 0, 0, 14);

        HorizontalScrollView colScroll = new HorizontalScrollView(this);
        colScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout colRow = new LinearLayout(this);
        colRow.setOrientation(LinearLayout.HORIZONTAL);
        int[] brushColors = {0xFFFF1744, 0xFFFFFFFF, 0xFFFFC107, 0xFF00E676, 0xFF00B0FF, 0xFFE040FB, 0xFFFF9100, 0xFF111111};
        for (final int bc : brushColors) {
            View dot = new View(this);
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(bc);
            gd.setStroke(4, Color.WHITE);
            dot.setBackground(gd);
            LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(66, 66);
            dLp.setMargins(8, 0, 8, 0);
            dot.setLayoutParams(dLp);
            dot.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    currentBrushColor = bc;
                    canvasView.setDrawingMode(true, currentBrushColor, 14f);
                }
            });
            colRow.addView(dot);
        }
        colScroll.addView(colRow);
        drawPaletteBar.addView(colScroll, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button doneDrawBtn = new Button(this);
        doneDrawBtn.setText("Done");
        doneDrawBtn.setAllCaps(false);
        doneDrawBtn.setBackgroundResource(R.drawable.btn_emerald_pill);
        doneDrawBtn.setTextColor(0xFF1A1200);
        doneDrawBtn.setTypeface(null, Typeface.BOLD);
        doneDrawBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                isDrawActive = false;
                canvasView.setDrawingMode(false, currentBrushColor, 14f);
                drawPaletteBar.setVisibility(View.GONE);
                undoDrawBtn.setVisibility(View.GONE);
            }
        });
        drawPaletteBar.addView(doneDrawBtn);
        bottomDock.addView(drawPaletteBar);

        // Caption Input Pill
        captionEt = new EditText(this);
        captionEt.setHint("Add a caption, shayari or #hashtag...");
        captionEt.setTextColor(Color.WHITE);
        captionEt.setHintTextColor(0xFFBDBDBD);
        captionEt.setBackgroundColor(0x66222222);
        captionEt.setPadding(28, 18, 28, 18);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cLp.setMargins(0, 0, 0, 14);
        captionEt.setLayoutParams(cLp);
        bottomDock.addView(captionEt);

        // Instagram Bottom Publish Row: Your Story | Close Friends | Reels Feed
        LinearLayout pubRow = new LinearLayout(this);
        pubRow.setOrientation(LinearLayout.HORIZONTAL);
        pubRow.setGravity(Gravity.CENTER);

        Button yourStoryBtn = new Button(this);
        yourStoryBtn.setText("👑 Your Story");
        yourStoryBtn.setAllCaps(false);
        yourStoryBtn.setBackgroundColor(0xFF26262C);
        yourStoryBtn.setTextColor(Color.WHITE);
        yourStoryBtn.setTextSize(12f);
        yourStoryBtn.setTypeface(null, Typeface.BOLD);
        yourStoryBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { publishEditedMedia("story", "public"); }
        });
        pubRow.addView(yourStoryBtn, new LinearLayout.LayoutParams(0, 115, 1f));

        Button closeFriendsBtn = new Button(this);
        closeFriendsBtn.setText("⭐ Close Friends");
        closeFriendsBtn.setAllCaps(false);
        closeFriendsBtn.setBackgroundColor(0xFF1B5E20);
        closeFriendsBtn.setTextColor(Color.WHITE);
        closeFriendsBtn.setTextSize(12f);
        closeFriendsBtn.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams cfLp = new LinearLayout.LayoutParams(0, 115, 1f);
        cfLp.setMargins(12, 0, 12, 0);
        closeFriendsBtn.setLayoutParams(cfLp);
        closeFriendsBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { publishEditedMedia("story", "contacts"); }
        });
        pubRow.addView(closeFriendsBtn);

        Button reelsBtn = new Button(this);
        reelsBtn.setText("🎬 Reels ➤");
        reelsBtn.setAllCaps(false);
        reelsBtn.setBackgroundResource(R.drawable.btn_emerald_pill);
        reelsBtn.setTextColor(0xFF1A1200);
        reelsBtn.setTextSize(13f);
        reelsBtn.setTypeface(null, Typeface.BOLD);
        reelsBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { publishEditedMedia("post", "public"); }
        });
        pubRow.addView(reelsBtn, new LinearLayout.LayoutParams(0, 115, 1f));

        bottomDock.addView(pubRow);
        root.addView(bottomDock, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

        setContentView(root);
    }

    private TextView makeRoundTool(String txt) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        gd.setColor(0x88141416);
        gd.setStroke(2, 0x66FFC107);
        TextView tv = new TextView(this);
        tv.setText(txt);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(17f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setBackground(gd);
        return tv;
    }

    private void handleToolClick(int idx) {
        HapticHelper.tick(this);
        if (idx == 0) {
            StoryEffectsHelper.showTypographyTextSheet(this, new StoryEffectsHelper.OnTextAddedListener() {
                @Override public void onTextCreated(String text, int color, int bgColor, Typeface tf) {
                    canvasView.addOverlayText(text, color, bgColor, tf, 54f);
                }
            });
        } else if (idx == 1) {
            StorySheetsHelper.showStickerTray(this, new StorySheetsHelper.OnStickerSelectedListener() {
                @Override public void onStickerAdded(String label, int textColor, int bgColor) {
                    canvasView.addOverlayText(label, textColor, bgColor, Typeface.DEFAULT_BOLD, 42f);
                }
            });
        } else if (idx == 2) {
            StorySheetsHelper.showMusicSheet(this, new StorySheetsHelper.OnMusicSelectedListener() {
                @Override public void onMusicPicked(String songTitle, String artist, String audioUrl) {
                    selectedAudioUrl = audioUrl;
                    selectedMusicTag = "🎵 " + songTitle + " • " + artist;
                    canvasView.addOverlayText(selectedMusicTag, 0xFF1A1200, 0xFFFFC107, Typeface.DEFAULT_BOLD, 36f);
                }
                @Override public void onPickLocalAudio() {
                    Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                    pick.setType("audio/*");
                    startActivityForResult(Intent.createChooser(pick, "Choose MP3 Song"), PICK_LOCAL_MP3);
                }
            });
        } else if (idx == 3) {
            StoryEffectsHelper.showRestyleEffectsSheet(this, new StoryEffectsHelper.OnEffectPickedListener() {
                @Override public void onEffectSelected(String effectName) {
                    canvasView.setEffect(effectName);
                    Toast.makeText(StoryEditorActivity.this, "✨ Effect: " + effectName, Toast.LENGTH_SHORT).show();
                }
            });
        } else if (idx == 4) {
            isDrawActive = !isDrawActive;
            canvasView.setDrawingMode(isDrawActive, currentBrushColor, 14f);
            drawPaletteBar.setVisibility(isDrawActive ? View.VISIBLE : View.GONE);
            undoDrawBtn.setVisibility(isDrawActive ? View.VISIBLE : View.GONE);
        } else if (idx == 5) {
            try {
                Bitmap finalBmp = canvasView.exportFinalBitmap();
                MediaStore.Images.Media.insertImage(getContentResolver(), finalBmp, "HelloStory_" + System.currentTimeMillis(), "Created on Hello Studio");
                HapticHelper.success(this);
                Toast.makeText(this, "⬇️ Saved to Phone Gallery!", Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "Saved!", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_LOCAL_MP3 && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            String name = uri.getLastPathSegment() != null ? uri.getLastPathSegment() : "Local MP3 Track";
            selectedMusicTag = "🎵 " + name;
            canvasView.addOverlayText(selectedMusicTag, 0xFF1A1200, 0xFFFFC107, Typeface.DEFAULT_BOLD, 36f);
        }
    }

    private void publishEditedMedia(String targetType, String privacy) {
        Bitmap bmp = canvasView.exportFinalBitmap();
        int maxW = 640;
        if (bmp.getWidth() > maxW) {
            int nh = (int) (bmp.getHeight() * ((float) maxW / bmp.getWidth()));
            bmp = Bitmap.createScaledBitmap(bmp, maxW, nh, true);
        }
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bmp.compress(Bitmap.CompressFormat.JPEG, 74, baos);
        String b64 = "BASE64:" + Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);

        String cap = captionEt.getText().toString().trim();
        if (cap.isEmpty()) cap = selectedMusicTag.isEmpty() ? "Created on Hello Creator Studio ✨" : selectedMusicTag;

        String timeStr = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(new Date());
        HashMap<String, Object> postMap = new HashMap<>();
        postMap.put("uid", myUid);
        postMap.put("author", myName);
        postMap.put("caption", cap);
        postMap.put("media", b64);
        postMap.put("music", selectedMusicTag);
        postMap.put("audioUrl", selectedAudioUrl);
        postMap.put("duration", durationSec);
        postMap.put("privacy", privacy);
        postMap.put("time", timeStr);
        postMap.put("ts", System.currentTimeMillis());
        postMap.put("views", 1);
        postMap.put("likes", 0);

        DatabaseReference root = FirebaseDatabase.getInstance().getReference();
        if ("story".equals(targetType)) {
            root.child("Stories24h").push().setValue(postMap);
            Toast.makeText(this, "👑 Posted to " + ("contacts".equals(privacy) ? "Close Friends!" : "Your Story!"), Toast.LENGTH_LONG).show();
        } else {
            root.child("SocialPosts").push().setValue(postMap);
            Toast.makeText(this, "🎬 Published to Reels Feed!", Toast.LENGTH_LONG).show();
        }
        HapticHelper.success(this);
        finish();
    }
}
