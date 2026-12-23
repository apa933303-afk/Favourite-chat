package com.github.markpairdha.whatsapp;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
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

public class ProfileReelsActivity extends AppCompatActivity {

    private TextView nameHeaderTv, usernameTv, bioTv, statsTv;
    private GridView gridView;
    private ArrayList<HashMap<String, Object>> myPosts = new ArrayList<>();
    private GridAdapter adapter;
    private String myUid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        myUid = SafeSessionHelper.getUid();
        DatabaseReference rootRef = FirebaseDatabase.getInstance().getReference();

        FrameLayout container = new FrameLayout(this);
        container.setBackgroundColor(0xFFFFFDF5);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        // 1. Royal Golden Creator Profile Card
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundResource(R.drawable.golden_profile_header);
        header.setGravity(Gravity.CENTER_HORIZONTAL);
        header.setPadding(40, 44, 40, 36);

        ImageView avatar = new ImageView(this);
        avatar.setImageResource(R.drawable.app_brand_logo);
        header.addView(avatar, new LinearLayout.LayoutParams(160, 160));

        nameHeaderTv = new TextView(this);
        nameHeaderTv.setText("👑 Creator Profile  ✓");
        nameHeaderTv.setTextColor(0xFF1A1200);
        nameHeaderTv.setTextSize(21f);
        nameHeaderTv.setTypeface(null, android.graphics.Typeface.BOLD);
        nameHeaderTv.setPadding(0, 14, 0, 4);
        header.addView(nameHeaderTv);

        usernameTv = new TextView(this);
        usernameTv.setText("@hello_creator • online");
        usernameTv.setTextColor(0xFF3E2723);
        usernameTv.setTextSize(13f);
        usernameTv.setTypeface(null, android.graphics.Typeface.BOLD);
        header.addView(usernameTv);

        bioTv = new TextView(this);
        bioTv.setText("Encrypted Creator Studio • Sharing Reels & Moments");
        bioTv.setTextColor(0xFF1A1200);
        bioTv.setTextSize(13f);
        bioTv.setGravity(Gravity.CENTER);
        bioTv.setPadding(24, 12, 24, 10);
        header.addView(bioTv);

        statsTv = new TextView(this);
        statsTv.setText("0 Posts  •  0 Total Views");
        statsTv.setTextColor(0xFF1A1200);
        statsTv.setTextSize(12f);
        statsTv.setTypeface(null, android.graphics.Typeface.BOLD);
        statsTv.setBackgroundResource(R.drawable.drawer_privacy_pill);
        statsTv.setPadding(28, 10, 28, 10);
        header.addView(statsTv);

        root.addView(header);

        // 2. 3-Column Instagram/Telegram Posts & Reels Grid
        gridView = new GridView(this);
        gridView.setNumColumns(3);
        gridView.setHorizontalSpacing(6);
        gridView.setVerticalSpacing(6);
        gridView.setPadding(6, 6, 6, 150);
        gridView.setClipToPadding(false);
        adapter = new GridAdapter();
        gridView.setAdapter(adapter);
        root.addView(gridView, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        container.addView(root);

        // 3. Floating Bottom 'Add a post' Pill Button
        Button addPostBtn = new Button(this);
        addPostBtn.setText("📸  Add a post");
        addPostBtn.setAllCaps(false);
        addPostBtn.setBackgroundResource(R.drawable.btn_emerald_pill);
        addPostBtn.setTextColor(0xFF1A1200);
        addPostBtn.setTextSize(15f);
        addPostBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        FrameLayout.LayoutParams fLp = new FrameLayout.LayoutParams(460, 125);
        fLp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        fLp.setMargins(0, 0, 0, 36);
        addPostBtn.setLayoutParams(fLp);
        addPostBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(ProfileReelsActivity.this, StoryCameraActivity.class));
            }
        });
        container.addView(addPostBtn);

        setContentView(container);

        if (!myUid.isEmpty()) {
            rootRef.child("Users").child(myUid).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override public void onDataChange(@NonNull DataSnapshot ds) {
                    String n = ds.child("name").getValue(String.class);
                    String st = ds.child("status").getValue(String.class);
                    if (n != null) {
                        nameHeaderTv.setText("👑 " + n + "  ✓");
                        usernameTv.setText("@" + n.toLowerCase(Locale.ROOT).replace(" ", "_") + " • online");
                    }
                    if (st != null && !st.isEmpty()) bioTv.setText(st);
                }
                @Override public void onCancelled(@NonNull DatabaseError e) {}
            });

            rootRef.child("SocialPosts").addValueEventListener(new ValueEventListener() {
                @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                    myPosts.clear();
                    long totalViews = 0;
                    for (DataSnapshot ds : snapshot.getChildren()) {
                        String u = ds.child("uid").getValue(String.class);
                        if (myUid.equals(u)) {
                            HashMap<String, Object> m = new HashMap<>();
                            m.put("caption", ds.child("caption").getValue(String.class));
                            m.put("media", ds.child("media").getValue(String.class));
                            Long v = ds.child("views").getValue(Long.class);
                            Long l = ds.child("likes").getValue(Long.class);
                            long vc = v != null ? v : 1L;
                            totalViews += vc;
                            m.put("views", vc);
                            m.put("likes", l != null ? l : 0L);
                            myPosts.add(0, m);
                        }
                    }
                    statsTv.setText(myPosts.size() + " Posts  •  👁️ " + totalViews + " Total Views");
                    adapter.notifyDataSetChanged();
                }
                @Override public void onCancelled(@NonNull DatabaseError e) {}
            });
        }
    }

    private class GridAdapter extends BaseAdapter {
        @Override public int getCount() { return myPosts.size(); }
        @Override public Object getItem(int i) { return myPosts.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            final HashMap<String, Object> item = myPosts.get(position);
            FrameLayout cell = new FrameLayout(ProfileReelsActivity.this);
            cell.setLayoutParams(new GridView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 360));
            cell.setBackgroundColor(0xFF1A1200);

            ImageView iv = new ImageView(ProfileReelsActivity.this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            String media = String.valueOf(item.get("media"));
            if (media != null && media.startsWith("BASE64:")) {
                try {
                    byte[] bytes = Base64.decode(media.substring(7), Base64.DEFAULT);
                    Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                    if (bmp != null) iv.setImageBitmap(bmp);
                } catch (Exception ignored) {}
            } else {
                iv.setImageResource(R.drawable.app_brand_logo);
            }
            cell.addView(iv, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

            TextView overlay = new TextView(ProfileReelsActivity.this);
            overlay.setText("👁️ " + item.get("views") + "   ❤️ " + item.get("likes"));
            overlay.setTextColor(Color.WHITE);
            overlay.setTextSize(11f);
            overlay.setTypeface(null, android.graphics.Typeface.BOLD);
            overlay.setBackgroundColor(0x88000000);
            overlay.setPadding(12, 6, 12, 6);
            cell.addView(overlay, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

            cell.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    new AlertDialog.Builder(ProfileReelsActivity.this)
                        .setTitle("🎬 Post Details")
                        .setMessage(String.valueOf(item.get("caption")) + "\n\n👁️ " + item.get("views") + " Views  •  ❤️ " + item.get("likes") + " Likes")
                        .setPositiveButton("Close", null)
                        .show();
                }
            });

            return cell;
        }
    }
}
