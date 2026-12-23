package com.github.markpairdha.whatsapp;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;

public class SharedMediaActivity extends AppCompatActivity {

    private ArrayList<String> itemTypes = new ArrayList<>();
    private ArrayList<String> itemPayloads = new ArrayList<>();
    private ArrayList<String> itemTimes = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String peerUid = getIntent().getStringExtra("peer_uid");
        String peerName = getIntent().getStringExtra("peer_name");
        String myUid = SafeSessionHelper.getUid();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFFFFDF5);

        // Telegram-Style Profile Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundResource(R.drawable.golden_profile_header);
        header.setGravity(Gravity.CENTER);
        header.setPadding(40, 48, 40, 40);

        ImageView avatar = new ImageView(this);
        avatar.setImageResource(R.drawable.app_brand_logo);
        header.addView(avatar, new LinearLayout.LayoutParams(160, 160));

        TextView nameTv = new TextView(this);
        nameTv.setText("👑 " + (peerName != null ? peerName : "Encrypted Contact"));
        nameTv.setTextColor(0xFF1A1200);
        nameTv.setTextSize(22f);
        nameTv.setTypeface(null, android.graphics.Typeface.BOLD);
        nameTv.setPadding(0, 16, 0, 6);
        header.addView(nameTv);

        TextView sub = new TextView(this);
        sub.setText("Shared Photos, Checklists & Split Bills");
        sub.setTextColor(0xFF3E2723);
        sub.setTextSize(12f);
        header.addView(sub);
        root.addView(header);

        ListView lv = new ListView(this);
        lv.setDivider(null);
        lv.setDividerHeight(16);
        lv.setPadding(32, 24, 32, 32);
        lv.setClipToPadding(false);

        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, itemTypes) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                LinearLayout card = new LinearLayout(SharedMediaActivity.this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackgroundResource(R.drawable.royal_setting_card);
                card.setPadding(28, 24, 28, 24);

                String type = itemTypes.get(position);
                String payload = itemPayloads.get(position);
                String time = itemTimes.get(position);

                if ("image".equals(type) && payload != null && payload.startsWith("BASE64:")) {
                    ImageView iv = new ImageView(SharedMediaActivity.this);
                    iv.setAdjustViewBounds(true);
                    iv.setMaxHeight(450);
                    try {
                        byte[] bytes = Base64.decode(payload.substring(7), Base64.DEFAULT);
                        Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                        if (bmp != null) iv.setImageBitmap(bmp);
                    } catch (Exception ignored) {}
                    card.addView(iv);
                } else {
                    TextView tv = new TextView(SharedMediaActivity.this);
                    tv.setText(payload);
                    tv.setTextColor(0xFF111111);
                    tv.setTextSize(14f);
                    card.addView(tv);
                }

                TextView tm = new TextView(SharedMediaActivity.this);
                tm.setText("🕒 " + time);
                tm.setTextColor(0xFF757575);
                tm.setTextSize(11f);
                tm.setPadding(0, 10, 0, 0);
                card.addView(tm);

                return card;
            }
        };
        lv.setAdapter(adapter);
        root.addView(lv);
        setContentView(root);

        if (myUid.isEmpty() || peerUid == null) return;
        DatabaseReference msgRef = FirebaseDatabase.getInstance().getReference().child("Messages").child(myUid).child(peerUid);
        msgRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                itemTypes.clear(); itemPayloads.clear(); itemTimes.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    String t = ds.child("type").getValue(String.class);
                    String m = ds.child("message").getValue(String.class);
                    String time = ds.child("time").getValue(String.class);
                    String from = ds.child("from").getValue(String.class);
                    String to = ds.child("to").getValue(String.class);
                    if (t != null && m != null) {
                        if ("image".equals(t)) {
                            itemTypes.add("image");
                            itemPayloads.add(m);
                            itemTimes.add(time != null ? time : "");
                        } else if ("text".equals(t)) {
                            String dec = CryptoHelper.decrypt(m, from, to);
                            if (dec.contains("CHECKLIST") || dec.contains("SPLIT EXPENSE") || dec.contains("http")) {
                                itemTypes.add("text");
                                itemPayloads.add(dec);
                                itemTimes.add(time != null ? time : "");
                            }
                        }
                    }
                }
                adapter.notifyDataSetChanged();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
}
