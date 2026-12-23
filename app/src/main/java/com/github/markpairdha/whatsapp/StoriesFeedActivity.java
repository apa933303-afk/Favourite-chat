package com.github.markpairdha.whatsapp;

import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;

public class StoriesFeedActivity extends AppCompatActivity {

    private LinearLayout storyRingsContainer;
    private ViewPager2 reelsPager;
    private ArrayList<HashMap<String, Object>> reelItems = new ArrayList<>();
    private ArrayList<String> reelKeys = new ArrayList<>();
    private ReelsPagerAdapter pagerAdapter;
    private DatabaseReference rootRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        rootRef = FirebaseDatabase.getInstance().getReference();

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        // 1. Fullscreen Vertical TikTok-Style ViewPager2
        reelsPager = new ViewPager2(this);
        reelsPager.setOrientation(ViewPager2.ORIENTATION_VERTICAL);
        pagerAdapter = new ReelsPagerAdapter();
        reelsPager.setAdapter(pagerAdapter);
        root.addView(reelsPager, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // 2. Top Translucent Overlay: Header + 24h Story Rings Bar
        LinearLayout topOverlay = new LinearLayout(this);
        topOverlay.setOrientation(LinearLayout.VERTICAL);
        topOverlay.setBackgroundColor(0x99000000);
        topOverlay.setPadding(24, 36, 24, 16);

        LinearLayout navRow = new LinearLayout(this);
        navRow.setOrientation(LinearLayout.HORIZONTAL);
        navRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView backBtn = new TextView(this);
        backBtn.setText("←");
        backBtn.setTextColor(Color.WHITE);
        backBtn.setTextSize(22f);
        backBtn.setPadding(16, 8, 24, 8);
        backBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { finish(); } });
        navRow.addView(backBtn);

        TextView heading = new TextView(this);
        heading.setText("Reels & Stories");
        heading.setTextColor(0xFFFFC107);
        heading.setTextSize(19f);
        heading.setTypeface(null, android.graphics.Typeface.BOLD);
        navRow.addView(heading, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView camPill = new TextView(this);
        camPill.setText("＋ Create");
        camPill.setTextColor(0xFF111111);
        camPill.setTextSize(13f);
        camPill.setTypeface(null, android.graphics.Typeface.BOLD);
        camPill.setBackgroundResource(R.drawable.btn_emerald_pill);
        camPill.setPadding(32, 14, 32, 14);
        camPill.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(StoriesFeedActivity.this, StoryCameraActivity.class));
            }
        });
        navRow.addView(camPill);
        topOverlay.addView(navRow);

        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.setPadding(0, 14, 0, 4);
        storyRingsContainer = new LinearLayout(this);
        storyRingsContainer.setOrientation(LinearLayout.HORIZONTAL);
        hsv.addView(storyRingsContainer);
        topOverlay.addView(hsv);

        root.addView(topOverlay, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        setContentView(root);

        load24hStories();
        loadReelsFeed();
    }

    private void load24hStories() {
        rootRef.child("Stories24h").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                storyRingsContainer.removeAllViews();
                addStoryRing("＋", "Add Story", null, "", 0, null);

                long now = System.currentTimeMillis();
                long dayMs = 24L * 60L * 60L * 1000L;

                for (DataSnapshot ds : snapshot.getChildren()) {
                    Long ts = ds.child("ts").getValue(Long.class);
                    if (ts != null && (now - ts) > dayMs) {
                        ds.getRef().removeValue();
                        continue;
                    }
                    String author = ds.child("author").getValue(String.class);
                    String caption = ds.child("caption").getValue(String.class);
                    String media = ds.child("media").getValue(String.class);
                    Long views = ds.child("views").getValue(Long.class);
                    if (author != null) {
                        String init = !author.isEmpty() ? author.substring(0, 1).toUpperCase(Locale.ROOT) : "S";
                        addStoryRing(init, author, media, caption, views != null ? views : 1, ds.getKey());
                    }
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void addStoryRing(String initial, final String author, final String media, final String caption, final long views, final String key) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);
        cell.setPadding(14, 4, 14, 4);

        GradientDrawable ringBg = new GradientDrawable();
        ringBg.setShape(GradientDrawable.OVAL);
        ringBg.setColor(key == null ? 0xFF222222 : 0xFFFFC107);
        ringBg.setStroke(5, 0xFFFFD54F);

        TextView ring = new TextView(this);
        ring.setText(initial);
        ring.setTextColor(key == null ? Color.WHITE : 0xFF111111);
        ring.setTextSize(18f);
        ring.setTypeface(null, android.graphics.Typeface.BOLD);
        ring.setGravity(Gravity.CENTER);
        ring.setBackground(ringBg);
        cell.addView(ring, new LinearLayout.LayoutParams(116, 116));

        TextView nameTv = new TextView(this);
        nameTv.setText(author);
        nameTv.setTextColor(Color.WHITE);
        nameTv.setTextSize(11f);
        nameTv.setPadding(0, 6, 0, 0);
        cell.addView(nameTv);

        cell.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (key == null) {
                    startActivity(new Intent(StoriesFeedActivity.this, StoryCameraActivity.class));
                    return;
                }
                rootRef.child("Stories24h").child(key).child("views").setValue(views + 1);
                openFullscreenStoryViewer(author, media, caption, views + 1);
            }
        });
        storyRingsContainer.addView(cell);
    }

    // Fullscreen Instagram/WhatsApp Style Story Player with Progress Bar
    private void openFullscreenStoryViewer(String author, String media, String caption, long views) {
        final android.app.Dialog dialog = new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        FrameLayout box = new FrameLayout(this);
        box.setBackgroundColor(Color.BLACK);

        if (media != null && media.startsWith("BASE64:")) {
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            try {
                byte[] bytes = Base64.decode(media.substring(7), Base64.DEFAULT);
                Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                if (bmp != null) iv.setImageBitmap(bmp);
            } catch (Exception ignored) {}
            box.addView(iv, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        }

        LinearLayout topHud = new LinearLayout(this);
        topHud.setOrientation(LinearLayout.VERTICAL);
        topHud.setPadding(24, 36, 24, 16);
        topHud.setBackgroundColor(0x66000000);

        final ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        pb.setProgress(10);
        topHud.addView(pb, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 12));

        LinearLayout userRow = new LinearLayout(this);
        userRow.setOrientation(LinearLayout.HORIZONTAL);
        userRow.setGravity(Gravity.CENTER_VERTICAL);
        userRow.setPadding(0, 16, 0, 0);

        TextView uTv = new TextView(this);
        uTv.setText("👑 " + author + "   •   👁️ " + views + " views");
        uTv.setTextColor(Color.WHITE);
        uTv.setTextSize(15f);
        uTv.setTypeface(null, android.graphics.Typeface.BOLD);
        userRow.addView(uTv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView closeX = new TextView(this);
        closeX.setText("✕");
        closeX.setTextColor(Color.WHITE);
        closeX.setTextSize(22f);
        closeX.setPadding(20, 8, 20, 8);
        closeX.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dialog.dismiss(); } });
        userRow.addView(closeX);
        topHud.addView(userRow);
        box.addView(topHud, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        TextView capOverlay = new TextView(this);
        capOverlay.setText(caption != null ? caption : "");
        capOverlay.setTextColor(Color.WHITE);
        capOverlay.setTextSize(16f);
        capOverlay.setGravity(Gravity.CENTER);
        capOverlay.setBackgroundColor(0x88000000);
        capOverlay.setPadding(32, 24, 32, 48);
        box.addView(capOverlay, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

        final Handler h = new Handler();
        final Runnable tick = new Runnable() {
            int p = 0;
            @Override public void run() {
                p += 2;
                pb.setProgress(p);
                if (p < 100 && dialog.isShowing()) h.postDelayed(this, 100);
                else if (dialog.isShowing()) dialog.dismiss();
            }
        };
        h.postDelayed(tick, 100);

        dialog.setContentView(box);
        dialog.show();
    }

    private void loadReelsFeed() {
        rootRef.child("SocialPosts").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                reelItems.clear();
                reelKeys.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    HashMap<String, Object> m = new HashMap<>();
                    m.put("author", ds.child("author").getValue(String.class));
                    m.put("caption", ds.child("caption").getValue(String.class));
                    m.put("time", ds.child("time").getValue(String.class));
                    m.put("media", ds.child("media").getValue(String.class));
                    m.put("likes", ds.child("likes").getValue(Long.class));
                    m.put("views", ds.child("views").getValue(Long.class));
                    reelItems.add(0, m);
                    reelKeys.add(0, ds.getKey());
                }
                pagerAdapter.notifyDataSetChanged();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private class ReelsPagerAdapter extends RecyclerView.Adapter<ReelsPagerAdapter.ReelVH> {

        class ReelVH extends RecyclerView.ViewHolder {
            ImageView fullImg;
            TextView authorTv, captionTv, musicTv, likeTv, viewTv, commentTv;
            ReelVH(View itemView, ImageView img, TextView a, TextView c, TextView m, TextView l, TextView v, TextView cm) {
                super(itemView);
                fullImg = img; authorTv = a; captionTv = c; musicTv = m; likeTv = l; viewTv = v; commentTv = cm;
            }
        }

        @NonNull
        @Override
        public ReelVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            FrameLayout page = new FrameLayout(parent.getContext());
            page.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            page.setBackgroundColor(0xFF0A0A0D);

            ImageView fullImg = new ImageView(parent.getContext());
            fullImg.setScaleType(ImageView.ScaleType.FIT_CENTER);
            page.addView(fullImg, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

            // Right-Side TikTok Floating Action Dock (Like | Comment | Views)
            LinearLayout rightDock = new LinearLayout(parent.getContext());
            rightDock.setOrientation(LinearLayout.VERTICAL);
            rightDock.setGravity(Gravity.CENTER_HORIZONTAL);
            rightDock.setPadding(16, 16, 24, 140);

            TextView likeTv = makeSideStat(parent, "❤️\n0");
            TextView commentTv = makeSideStat(parent, "💬\nReply");
            TextView viewTv = makeSideStat(parent, "👁️\n1");
            rightDock.addView(likeTv);
            rightDock.addView(commentTv);
            rightDock.addView(viewTv);

            FrameLayout.LayoutParams rLp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END);
            page.addView(rightDock, rLp);

            // Bottom-Left Creator Caption & Audio Track Overlay
            LinearLayout bottomInfo = new LinearLayout(parent.getContext());
            bottomInfo.setOrientation(LinearLayout.VERTICAL);
            bottomInfo.setPadding(32, 24, 150, 72);
            bottomInfo.setBackgroundColor(0x66000000);

            TextView authorTv = new TextView(parent.getContext());
            authorTv.setTextColor(0xFFFFC107);
            authorTv.setTextSize(17f);
            authorTv.setTypeface(null, android.graphics.Typeface.BOLD);
            bottomInfo.addView(authorTv);

            TextView captionTv = new TextView(parent.getContext());
            captionTv.setTextColor(Color.WHITE);
            captionTv.setTextSize(15f);
            captionTv.setPadding(0, 8, 0, 10);
            bottomInfo.addView(captionTv);

            TextView musicTv = new TextView(parent.getContext());
            musicTv.setTextColor(0xFFE0E0E0);
            musicTv.setTextSize(12f);
            bottomInfo.addView(musicTv);

            page.addView(bottomInfo, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

            return new ReelVH(page, fullImg, authorTv, captionTv, musicTv, likeTv, viewTv, commentTv);
        }

        private TextView makeSideStat(ViewGroup p, String txt) {
            TextView tv = new TextView(p.getContext());
            tv.setText(txt);
            tv.setTextColor(Color.WHITE);
            tv.setTextSize(14f);
            tv.setTypeface(null, android.graphics.Typeface.BOLD);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(12, 22, 12, 22);
            return tv;
        }

        @Override
        public void onBindViewHolder(@NonNull ReelVH h, int position) {
            final HashMap<String, Object> item = reelItems.get(position);
            final String pKey = reelKeys.get(position);

            String author = String.valueOf(item.get("author"));
            String caption = String.valueOf(item.get("caption"));
            String time = String.valueOf(item.get("time"));
            String media = String.valueOf(item.get("media"));
            final long likes = item.get("likes") instanceof Long ? (Long) item.get("likes") : 0L;
            long views = item.get("views") instanceof Long ? (Long) item.get("views") : 1L;

            h.authorTv.setText("@" + author.toLowerCase(Locale.ROOT).replace(" ", "_"));
            h.captionTv.setText(caption);
            h.musicTv.setText("🎵 Original Audio • Hello Creator Studio • " + time);
            h.likeTv.setText("❤️\n" + likes);
            h.viewTv.setText("👁️\n" + views);

            if (media != null && media.startsWith("BASE64:")) {
                try {
                    byte[] bytes = Base64.decode(media.substring(7), Base64.DEFAULT);
                    Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                    if (bmp != null) h.fullImg.setImageBitmap(bmp);
                } catch (Exception ignored) {}
            } else {
                h.fullImg.setImageResource(R.drawable.app_brand_logo);
            }

            h.likeTv.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    HapticHelper.tick(StoriesFeedActivity.this);
                    rootRef.child("SocialPosts").child(pKey).child("likes").setValue(likes + 1);
                }
            });

            h.commentTv.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    final EditText cEt = new EditText(StoriesFeedActivity.this);
                    cEt.setHint("Add a comment...");
                    new AlertDialog.Builder(StoriesFeedActivity.this)
                        .setTitle("💬 Comments")
                        .setView(cEt)
                        .setPositiveButton("Send", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                if (!TextUtils.isEmpty(cEt.getText())) {
                                    Toast.makeText(StoriesFeedActivity.this, "✅ Comment Posted!", Toast.LENGTH_SHORT).show();
                                }
                            }
                        }).setNegativeButton("Close", null).show();
                }
            });
        }

        @Override
        public int getItemCount() {
            return reelItems.size();
        }
    }
}
