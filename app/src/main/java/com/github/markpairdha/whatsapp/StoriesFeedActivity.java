package com.github.markpairdha.whatsapp;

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
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;

public class StoriesFeedActivity extends AppCompatActivity {

    private LinearLayout storyRingsContainer;
    private ViewPager2 reelsPager;
    private ArrayList<HashMap<String, Object>> reelItems = new ArrayList<>();
    private ArrayList<String> reelKeys = new ArrayList<>();
    private ReelsPagerAdapter pagerAdapter;
    private DatabaseReference rootRef;
    private String myUid, myName = "Hello User";
    private final HashSet<String> myContactsSet = new HashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        myUid = SafeSessionHelper.getUid();
        rootRef = FirebaseDatabase.getInstance().getReference();

        if (!myUid.isEmpty()) {
            rootRef.child("Users").child(myUid).child("name").addListenerForSingleValueEvent(new ValueEventListener() {
                @Override public void onDataChange(@NonNull DataSnapshot ds) {
                    if (ds.getValue(String.class) != null) myName = ds.getValue(String.class);
                }
                @Override public void onCancelled(@NonNull DatabaseError e) {}
            });
            rootRef.child("Contacts").child(myUid).addValueEventListener(new ValueEventListener() {
                @Override public void onDataChange(@NonNull DataSnapshot ds) {
                    myContactsSet.clear();
                    for (DataSnapshot c : ds.getChildren()) {
                        if (c.getKey() != null) myContactsSet.add(c.getKey());
                    }
                    load24hStories();
                    loadReelsFeed();
                }
                @Override public void onCancelled(@NonNull DatabaseError e) {}
            });
        }

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        // 1. Fullscreen Vertical TikTok-Style ViewPager2
        reelsPager = new ViewPager2(this);
        reelsPager.setOrientation(ViewPager2.ORIENTATION_VERTICAL);
        pagerAdapter = new ReelsPagerAdapter();
        reelsPager.setAdapter(pagerAdapter);
        root.addView(reelsPager, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // 2. Top Translucent HUD: Header + 24h Story Rings Bar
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

        TextView myGridBtn = new TextView(this);
        myGridBtn.setText("👤 My Grid");
        myGridBtn.setTextColor(Color.WHITE);
        myGridBtn.setTextSize(12f);
        myGridBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        myGridBtn.setBackgroundColor(0x66222222);
        myGridBtn.setPadding(22, 12, 22, 12);
        LinearLayout.LayoutParams mgLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mgLp.setMargins(0, 0, 14, 0);
        myGridBtn.setLayoutParams(mgLp);
        myGridBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(StoriesFeedActivity.this, ProfileReelsActivity.class));
            }
        });
        navRow.addView(myGridBtn);

        TextView camPill = new TextView(this);
        camPill.setText("＋ Create");
        camPill.setTextColor(0xFF111111);
        camPill.setTextSize(13f);
        camPill.setTypeface(null, android.graphics.Typeface.BOLD);
        camPill.setBackgroundResource(R.drawable.btn_emerald_pill);
        camPill.setPadding(28, 12, 28, 12);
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

    private boolean canViewPost(String authorUid, String privacy) {
        if (authorUid == null || authorUid.equals(myUid)) return true;
        if ("contacts".equals(privacy)) {
            return myContactsSet.contains(authorUid);
        }
        return true;
    }

    private void load24hStories() {
        rootRef.child("Stories24h").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                storyRingsContainer.removeAllViews();
                addStoryRing("＋", "Add Story", null, "", null, 0, 15, null);

                long now = System.currentTimeMillis();
                long dayMs = 24L * 60L * 60L * 1000L;

                for (DataSnapshot ds : snapshot.getChildren()) {
                    Long ts = ds.child("ts").getValue(Long.class);
                    if (ts != null && (now - ts) > dayMs) {
                        ds.getRef().removeValue();
                        continue;
                    }
                    String authorUid = ds.child("uid").getValue(String.class);
                    String privacy = ds.child("privacy").getValue(String.class);
                    if (!canViewPost(authorUid, privacy)) continue;

                    String author = ds.child("author").getValue(String.class);
                    String caption = ds.child("caption").getValue(String.class);
                    String media = ds.child("media").getValue(String.class);
                    String audioUrl = ds.child("audioUrl").getValue(String.class);
                    Long views = ds.child("views").getValue(Long.class);
                    Long dur = ds.child("duration").getValue(Long.class);
                    if (author != null) {
                        String init = !author.isEmpty() ? author.substring(0, 1).toUpperCase(Locale.ROOT) : "S";
                        addStoryRing(init, author, media, caption, audioUrl, views != null ? views : 1, dur != null ? dur.intValue() : 15, ds.getKey());
                    }
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void addStoryRing(String initial, final String author, final String media, final String caption, final String audioUrl,
                              final long views, final int durationSec, final String key) {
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
                openFullscreenStoryViewer(author, media, caption, audioUrl, views + 1, durationSec);
            }
        });
        storyRingsContainer.addView(cell);
    }

    private void openFullscreenStoryViewer(String author, String media, String caption, String audioUrl, long views, int durationSec) {
        if (audioUrl != null && !audioUrl.isEmpty()) StorySheetsHelper.playAudioStream(audioUrl);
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
        pb.setProgress(2);
        topHud.addView(pb, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 12));

        LinearLayout userRow = new LinearLayout(this);
        userRow.setOrientation(LinearLayout.HORIZONTAL);
        userRow.setGravity(Gravity.CENTER_VERTICAL);
        userRow.setPadding(0, 16, 0, 0);

        TextView uTv = new TextView(this);
        uTv.setText("👑 " + author + "  •  ⏱ " + durationSec + "s  •  👁️ " + views + " views");
        uTv.setTextColor(Color.WHITE);
        uTv.setTextSize(14f);
        uTv.setTypeface(null, android.graphics.Typeface.BOLD);
        userRow.addView(uTv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView closeX = new TextView(this);
        closeX.setText("✕");
        closeX.setTextColor(Color.WHITE);
        closeX.setTextSize(22f);
        closeX.setPadding(20, 8, 20, 8);
        closeX.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { StorySheetsHelper.stopPreview(); dialog.dismiss(); } });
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

        final long stepDelayMs = (durationSec * 1000L) / 50L;
        final Handler h = new Handler();
        final Runnable tick = new Runnable() {
            int p = 0;
            @Override public void run() {
                p += 2;
                pb.setProgress(p);
                if (p < 100 && dialog.isShowing()) h.postDelayed(this, stepDelayMs);
                else if (dialog.isShowing()) { StorySheetsHelper.stopPreview(); dialog.dismiss(); }
            }
        };
        h.postDelayed(tick, stepDelayMs);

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
                    String authorUid = ds.child("uid").getValue(String.class);
                    String privacy = ds.child("privacy").getValue(String.class);
                    if (!canViewPost(authorUid, privacy)) continue;

                    HashMap<String, Object> m = new HashMap<>();
                    m.put("author", ds.child("author").getValue(String.class));
                    m.put("caption", ds.child("caption").getValue(String.class));
                    m.put("time", ds.child("time").getValue(String.class));
                    m.put("media", ds.child("media").getValue(String.class));
                    m.put("likes", ds.child("likes").getValue(Long.class));
                    m.put("fires", ds.child("fires").getValue(Long.class));
                    m.put("crowns", ds.child("crowns").getValue(Long.class));
                    m.put("views", ds.child("views").getValue(Long.class));
                    m.put("commentCount", ds.child("comments").getChildrenCount());
                    reelItems.add(0, m);
                    reelKeys.add(0, ds.getKey());
                }
                pagerAdapter.notifyDataSetChanged();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    // Live TikTok / Instagram Comments Bottom Sheet where ALL comments are visible!
    private void openLiveCommentsSheet(final String postKey) {
        final BottomSheetDialog sheet = new BottomSheetDialog(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFFFFDF5);
        root.setPadding(28, 24, 28, 28);

        TextView title = new TextView(this);
        title.setText("💬 Live Comments & Reactions");
        title.setTextColor(0xFF1A1200);
        title.setTextSize(17f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setPadding(8, 0, 8, 16);
        root.addView(title);

        final ArrayList<String> commentsList = new ArrayList<>();
        final ArrayAdapter<String> cAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, commentsList);

        ListView lv = new ListView(this);
        lv.setAdapter(cAdapter);
        lv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 620));
        root.addView(lv);

        final DatabaseReference cRef = rootRef.child("SocialPosts").child(postKey).child("comments");
        cRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                commentsList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    String u = ds.child("user").getValue(String.class);
                    String txt = ds.child("text").getValue(String.class);
                    String tm = ds.child("time").getValue(String.class);
                    if (txt != null) {
                        commentsList.add("👑 " + (u != null ? u : "User") + ": " + txt + "\n     🕒 " + (tm != null ? tm : ""));
                    }
                }
                if (commentsList.isEmpty()) commentsList.add("No comments yet — be the first to comment!");
                cAdapter.notifyDataSetChanged();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });

        LinearLayout inputRow = new LinearLayout(this);
        inputRow.setOrientation(LinearLayout.HORIZONTAL);
        inputRow.setPadding(0, 16, 0, 0);

        final EditText et = new EditText(this);
        et.setHint("Write a public comment...");
        et.setBackgroundResource(R.drawable.tg_search_pill);
        et.setPadding(28, 20, 28, 20);
        LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        eLp.setMargins(0, 0, 14, 0);
        et.setLayoutParams(eLp);
        inputRow.addView(et);

        Button sendBtn = new Button(this);
        sendBtn.setText("Post");
        sendBtn.setBackgroundResource(R.drawable.btn_emerald_pill);
        sendBtn.setTextColor(0xFF1A1200);
        sendBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        sendBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String msg = et.getText().toString().trim();
                if (TextUtils.isEmpty(msg)) return;
                String now = new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(new Date());
                HashMap<String, Object> cm = new HashMap<>();
                cm.put("user", myName);
                cm.put("text", msg);
                cm.put("time", now);
                cRef.push().setValue(cm);
                et.setText("");
                HapticHelper.tick(StoriesFeedActivity.this);
            }
        });
        inputRow.addView(sendBtn);
        root.addView(inputRow);

        sheet.setContentView(root);
        sheet.show();
    }

    private class ReelsPagerAdapter extends RecyclerView.Adapter<ReelsPagerAdapter.ReelVH> {

        class ReelVH extends RecyclerView.ViewHolder {
            ImageView fullImg;
            TextView authorTv, captionTv, musicTv, likeTv, fireTv, crownTv, commentTv, viewTv;
            ReelVH(View itemView, ImageView img, TextView a, TextView c, TextView m,
                   TextView l, TextView f, TextView cr, TextView cm, TextView v) {
                super(itemView);
                fullImg = img; authorTv = a; captionTv = c; musicTv = m;
                likeTv = l; fireTv = f; crownTv = cr; commentTv = cm; viewTv = v;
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

            // Right-Side TikTok Multi-Reaction & Comments Dock
            LinearLayout rightDock = new LinearLayout(parent.getContext());
            rightDock.setOrientation(LinearLayout.VERTICAL);
            rightDock.setGravity(Gravity.CENTER_HORIZONTAL);
            rightDock.setPadding(16, 16, 22, 110);

            TextView likeTv = makeSideStat(parent, "❤️\n0");
            TextView fireTv = makeSideStat(parent, "🔥\n0");
            TextView crownTv = makeSideStat(parent, "👑\n0");
            TextView commentTv = makeSideStat(parent, "💬\n0");
            TextView viewTv = makeSideStat(parent, "👁️\n1");
            rightDock.addView(likeTv);
            rightDock.addView(fireTv);
            rightDock.addView(crownTv);
            rightDock.addView(commentTv);
            rightDock.addView(viewTv);

            page.addView(rightDock, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END));

            // Bottom-Left Creator Caption & Audio Overlay
            LinearLayout bottomInfo = new LinearLayout(parent.getContext());
            bottomInfo.setOrientation(LinearLayout.VERTICAL);
            bottomInfo.setPadding(32, 24, 150, 64);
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

            page.addView(bottomInfo, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

            return new ReelVH(page, fullImg, authorTv, captionTv, musicTv, likeTv, fireTv, crownTv, commentTv, viewTv);
        }

        private TextView makeSideStat(ViewGroup p, String txt) {
            TextView tv = new TextView(p.getContext());
            tv.setText(txt);
            tv.setTextColor(Color.WHITE);
            tv.setTextSize(13f);
            tv.setTypeface(null, android.graphics.Typeface.BOLD);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(10, 14, 10, 14);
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
            final long fires = item.get("fires") instanceof Long ? (Long) item.get("fires") : 0L;
            final long crowns = item.get("crowns") instanceof Long ? (Long) item.get("crowns") : 0L;
            long views = item.get("views") instanceof Long ? (Long) item.get("views") : 1L;
            long cCount = item.get("commentCount") instanceof Long ? (Long) item.get("commentCount") : 0L;

            h.authorTv.setText("@" + author.toLowerCase(Locale.ROOT).replace(" ", "_"));
            h.captionTv.setText(caption);
            h.musicTv.setText("🎵 Original Audio • Hello Creator Studio • " + time);
            h.likeTv.setText("❤️\n" + likes);
            h.fireTv.setText("🔥\n" + fires);
            h.crownTv.setText("👑\n" + crowns);
            h.commentTv.setText("💬\n" + cCount);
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
            h.fireTv.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    HapticHelper.tick(StoriesFeedActivity.this);
                    rootRef.child("SocialPosts").child(pKey).child("fires").setValue(fires + 1);
                }
            });
            h.crownTv.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    HapticHelper.tick(StoriesFeedActivity.this);
                    rootRef.child("SocialPosts").child(pKey).child("crowns").setValue(crowns + 1);
                }
            });
            h.commentTv.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    openLiveCommentsSheet(pKey);
                }
            });
        }

        @Override
        public int getItemCount() {
            return reelItems.size();
        }
    }
}
