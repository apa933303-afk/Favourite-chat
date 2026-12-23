package com.github.markpairdha.whatsapp;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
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

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;

public class ChannelsActivity extends AppCompatActivity {

    private DatabaseReference chRef;
    private ArrayList<String> posts = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFFFFDF5);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundResource(R.drawable.golden_profile_header);
        header.setPadding(44, 44, 44, 40);

        TextView title = new TextView(this);
        title.setText("📢 Hello Messenger Channels");
        title.setTextColor(0xFF1A1200);
        title.setTextSize(22f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        header.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Official Broadcasts & Encrypted Community Updates");
        sub.setTextColor(0xFF3E2723);
        sub.setTextSize(12f);
        header.addView(sub);
        root.addView(header);

        ListView lv = new ListView(this);
        lv.setDivider(null);
        lv.setDividerHeight(16);
        lv.setPadding(32, 24, 32, 16);
        lv.setClipToPadding(false);
        lv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, posts) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                LinearLayout card = new LinearLayout(ChannelsActivity.this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackgroundResource(R.drawable.royal_setting_card);
                card.setPadding(32, 26, 32, 26);

                TextView tv = new TextView(ChannelsActivity.this);
                tv.setText(posts.get(position));
                tv.setTextColor(0xFF111111);
                tv.setTextSize(15f);
                tv.setLineSpacing(4f, 1f);
                card.addView(tv);
                return card;
            }
        };
        lv.setAdapter(adapter);
        root.addView(lv);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(28, 16, 28, 28);

        final EditText input = new EditText(this);
        input.setHint("Broadcast message to followers...");
        input.setTextColor(0xFF111111);
        input.setHintTextColor(0xFF8D6E63);
        input.setBackgroundResource(R.drawable.tg_search_pill);
        input.setPadding(32, 24, 32, 24);
        LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        iLp.setMargins(0, 0, 16, 0);
        input.setLayoutParams(iLp);
        bar.addView(input);

        Button postBtn = new Button(this);
        postBtn.setText("Post");
        postBtn.setBackgroundResource(R.drawable.btn_emerald_pill);
        postBtn.setTextColor(0xFF1A1200);
        postBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        bar.addView(postBtn);

        root.addView(bar);
        setContentView(root);

        chRef = FirebaseDatabase.getInstance().getReference().child("BroadcastChannels").child("GlobalOfficial");

        postBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String txt = input.getText().toString().trim();
                if (TextUtils.isEmpty(txt)) return;
                String time = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(new Date());
                HashMap<String, Object> m = new HashMap<>();
                m.put("msg", txt);
                m.put("time", time);
                chRef.push().setValue(m);
                input.setText("");
                HapticHelper.success(ChannelsActivity.this);
                Toast.makeText(ChannelsActivity.this, "📢 Broadcast Posted!", Toast.LENGTH_SHORT).show();
            }
        });

        chRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                posts.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    String m = ds.child("msg").getValue(String.class);
                    String t = ds.child("time").getValue(String.class);
                    if (m != null) posts.add("👑  " + m + "\n🕒 " + (t != null ? t : ""));
                }
                adapter.notifyDataSetChanged();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
}
