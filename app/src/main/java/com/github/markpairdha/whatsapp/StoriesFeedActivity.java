package com.github.markpairdha.whatsapp;

import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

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
    private ListView postsListView;
    private ArrayList<HashMap<String, Object>> postItems = new ArrayList<>();
    private ArrayList<String> postKeys = new ArrayList<>();
    private ArrayAdapter<HashMap<String, Object>> adapter;
    private DatabaseReference rootRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        rootRef = FirebaseDatabase.getInstance().getReference();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFFFFDF5);

        // 1. Royal Gold Header + Create Post/Story Button
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundResource(R.drawable.golden_profile_header);
        header.setPadding(36, 36, 32, 32);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText("🎬 Stories & Reels Hub");
        title.setTextColor(0xFF1A1200);
        title.setTextSize(21f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        titleCol.addView(title);

        TextView sub = new TextView(this);
        sub.setText("24-Hour Disappearing Stories & Creator Reels");
        sub.setTextColor(0xFF3E2723);
        sub.setTextSize(11f);
        titleCol.addView(sub);
        header.addView(titleCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button createBtn = new Button(this);
        createBtn.setText("📸 + Post");
        createBtn.setAllCaps(false);
        createBtn.setBackgroundResource(R.drawable.drawer_privacy_pill);
        createBtn.setTextColor(0xFF1A1200);
        createBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        createBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(StoriesFeedActivity.this, StoryCameraActivity.class));
            }
        });
        header.addView(createBtn);
        root.addView(header);

        // 2. Horizontal 24-Hour Story Rings Bar
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.setBackgroundColor(0xFFFFF8E1);
        hsv.setPadding(24, 20, 24, 20);

        storyRingsContainer = new LinearLayout(this);
        storyRingsContainer.setOrientation(LinearLayout.HORIZONTAL);
        hsv.addView(storyRingsContainer);
        root.addView(hsv);

        // 3. Creator Posts & Reels ListView
        postsListView = new ListView(this);
        postsListView.setDivider(null);
        postsListView.setDividerHeight(20);
        postsListView.setPadding(28, 20, 28, 32);
        postsListView.setClipToPadding(false);
        postsListView.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        adapter = new ArrayAdapter<HashMap<String, Object>>(this, android.R.layout.simple_list_item_1, postItems) {
            @NonNull
            @Override
            public View getView(final int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                final HashMap<String, Object> item = postItems.get(position);
                final String pKey = postKeys.get(position);

                LinearLayout card = new LinearLayout(StoriesFeedActivity.this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackgroundResource(R.drawable.royal_setting_card);
                card.setPadding(28, 24, 28, 24);

                String author = String.valueOf(item.get("author"));
                String caption = String.valueOf(item.get("caption"));
                String time = String.valueOf(item.get("time"));
                String media = String.valueOf(item.get("media"));
                final long likes = item.get("likes") instanceof Long ? (Long) item.get("likes") : 0L;
                long views = item.get("views") instanceof Long ? (Long) item.get("views") : 1L;

                TextView authorTv = new TextView(StoriesFeedActivity.this);
                authorTv.setText("👑 " + author + "  •  🕒 " + time);
                authorTv.setTextColor(0xFF1A1200);
                authorTv.setTextSize(14f);
                authorTv.setTypeface(null, android.graphics.Typeface.BOLD);
                card.addView(authorTv);

                if (media != null && media.startsWith("BASE64:")) {
                    ImageView iv = new ImageView(StoriesFeedActivity.this);
                    iv.setAdjustViewBounds(true);
                    iv.setMaxHeight(680);
                    iv.setPadding(0, 16, 0, 16);
                    try {
                        byte[] bytes = Base64.decode(media.substring(7), Base64.DEFAULT);
                        Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                        if (bmp != null) iv.setImageBitmap(bmp);
                    } catch (Exception ignored) {}
                    card.addView(iv);
                }

                TextView capTv = new TextView(StoriesFeedActivity.this);
                capTv.setText(caption);
                capTv.setTextColor(0xFF111111);
                capTv.setTextSize(15f);
                capTv.setPadding(0, 8, 0, 18);
                card.addView(capTv);

                // Like | Views | Comment Action Row
                LinearLayout statsRow = new LinearLayout(StoriesFeedActivity.this);
                statsRow.setOrientation(LinearLayout.HORIZONTAL);
                statsRow.setGravity(Gravity.CENTER_VERTICAL);

                TextView likeBtn = new TextView(StoriesFeedActivity.this);
                likeBtn.setText("❤️ " + likes + " Likes");
                likeBtn.setTextColor(0xFFC62828);
                likeBtn.setTextSize(13f);
                likeBtn.setTypeface(null, android.graphics.Typeface.BOLD);
                likeBtn.setBackgroundResource(R.drawable.drawer_privacy_pill);
                likeBtn.setPadding(26, 12, 26, 12);
                likeBtn.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        HapticHelper.tick(StoriesFeedActivity.this);
                        rootRef.child("SocialPosts").child(pKey).child("likes").setValue(likes + 1);
                    }
                });
                statsRow.addView(likeBtn);

                TextView viewTv = new TextView(StoriesFeedActivity.this);
                viewTv.setText("   👁️ " + views + " Views");
                viewTv.setTextColor(0xFF5D4037);
                viewTv.setTextSize(13f);
                viewTv.setTypeface(null, android.graphics.Typeface.BOLD);
                statsRow.addView(viewTv);

                View sp = new View(StoriesFeedActivity.this);
                sp.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
                statsRow.addView(sp);

                TextView commentBtn = new TextView(StoriesFeedActivity.this);
                commentBtn.setText("💬 Reply");
                commentBtn.setTextColor(0xFF1A1200);
                commentBtn.setTextSize(13f);
                commentBtn.setTypeface(null, android.graphics.Typeface.BOLD);
                commentBtn.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        final EditText cEt = new EditText(StoriesFeedActivity.this);
                        cEt.setHint("Write comment...");
                        new AlertDialog.Builder(StoriesFeedActivity.this)
                            .setTitle("💬 Comment on Post")
                            .setView(cEt)
                            .setPositiveButton("Post", new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface d, int w) {
                                    if (!TextUtils.isEmpty(cEt.getText())) {
                                        Toast.makeText(StoriesFeedActivity.this, "✅ Comment Sent!", Toast.LENGTH_SHORT).show();
                                    }
                                }
                            }).setNegativeButton("Cancel", null).show();
                    }
                });
                statsRow.addView(commentBtn);

                card.addView(statsRow);
                return card;
            }
        };
        postsListView.setAdapter(adapter);
        root.addView(postsListView);
        setContentView(root);

        load24hStories();
        loadSocialPosts();
    }

    private void load24hStories() {
        rootRef.child("Stories24h").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                storyRingsContainer.removeAllViews();

                // First Ring: Add Your Own Story
                addStoryRing("➕", "Your Story", null, "Tap to add 24h story", 0, null);

                long now = System.currentTimeMillis();
                long dayMs = 24L * 60L * 60L * 1000L;

                for (DataSnapshot ds : snapshot.getChildren()) {
                    Long ts = ds.child("ts").getValue(Long.class);
                    if (ts != null && (now - ts) > dayMs) {
                        ds.getRef().removeValue(); // Auto-expire after 24 hours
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
        cell.setPadding(16, 4, 16, 4);

        TextView ring = new TextView(this);
        ring.setText(initial);
        ring.setTextColor(0xFF1A1200);
        ring.setTextSize(20f);
        ring.setTypeface(null, android.graphics.Typeface.BOLD);
        ring.setGravity(Gravity.CENTER);
        ring.setBackgroundResource(R.drawable.drawer_gold_circle);
        cell.addView(ring, new LinearLayout.LayoutParams(130, 130));

        TextView nameTv = new TextView(this);
        nameTv.setText(author);
        nameTv.setTextColor(0xFF1A1200);
        nameTv.setTextSize(11f);
        nameTv.setTypeface(null, android.graphics.Typeface.BOLD);
        nameTv.setPadding(0, 8, 0, 0);
        cell.addView(nameTv);

        cell.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (key == null) {
                    startActivity(new Intent(StoriesFeedActivity.this, StoryCameraActivity.class));
                    return;
                }
                rootRef.child("Stories24h").child(key).child("views").setValue(views + 1);
                LinearLayout viewBox = new LinearLayout(StoriesFeedActivity.this);
                viewBox.setOrientation(LinearLayout.VERTICAL);
                viewBox.setPadding(24, 24, 24, 12);

                if (media != null && media.startsWith("BASE64:")) {
                    ImageView iv = new ImageView(StoriesFeedActivity.this);
                    iv.setAdjustViewBounds(true);
                    try {
                        byte[] bytes = Base64.decode(media.substring(7), Base64.DEFAULT);
                        Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                        if (bmp != null) iv.setImageBitmap(bmp);
                    } catch (Exception ignored) {}
                    viewBox.addView(iv);
                }
                TextView cap = new TextView(StoriesFeedActivity.this);
                cap.setText((caption != null ? caption : "") + "\n\n👁️ " + (views + 1) + " Views");
                cap.setPadding(12, 16, 12, 8);
                viewBox.addView(cap);

                new AlertDialog.Builder(StoriesFeedActivity.this)
                    .setTitle("👑 " + author + "'s 24h Story")
                    .setView(viewBox)
                    .setPositiveButton("Close", null)
                    .show();
            }
        });

        storyRingsContainer.addView(cell);
    }

    private void loadSocialPosts() {
        rootRef.child("SocialPosts").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                postItems.clear();
                postKeys.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    HashMap<String, Object> m = new HashMap<>();
                    m.put("author", ds.child("author").getValue(String.class));
                    m.put("caption", ds.child("caption").getValue(String.class));
                    m.put("time", ds.child("time").getValue(String.class));
                    m.put("media", ds.child("media").getValue(String.class));
                    m.put("likes", ds.child("likes").getValue(Long.class));
                    m.put("views", ds.child("views").getValue(Long.class));
                    postItems.add(0, m);
                    postKeys.add(0, ds.getKey());
                }
                adapter.notifyDataSetChanged();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
}
