package com.github.markpairdha.whatsapp;
import android.view.WindowManager;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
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

    private DatabaseReference channelRef;
    private String uid;
    private ArrayList<String> postsList = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFFFFDF5);
        root.setPadding(40, 50, 40, 40);

        TextView title = new TextView(this);
        title.setText("📢 Hello Messenger Channels");
        title.setTextColor(0xFF1A1200);
        title.setTextSize(22f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Official Broadcasts & Encrypted Community Updates");
        sub.setTextColor(0xFF6D4C41);
        sub.setTextSize(12f);
        sub.setPadding(0, 6, 0, 20);
        root.addView(sub);

        ListView listView = new ListView(this);
        LinearLayout.LayoutParams listLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        listView.setLayoutParams(listLp);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, postsList);
        listView.setAdapter(adapter);
        root.addView(listView);

        LinearLayout inputBar = new LinearLayout(this);
        inputBar.setOrientation(LinearLayout.HORIZONTAL);
        inputBar.setPadding(0, 16, 0, 0);

        final EditText postInput = new EditText(this);
        postInput.setHint("Broadcast message to followers...");
        postInput.setTextColor(0xFF111111);
        postInput.setHintTextColor(0xFF757575);
        postInput.setBackgroundColor(0xFFFFF8E1);
        postInput.setPadding(28, 22, 28, 22);
        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        postInput.setLayoutParams(etLp);
        inputBar.addView(postInput);

        Button sendBtn = new Button(this);
        sendBtn.setText("Post");
        sendBtn.setBackgroundColor(0xFFFFC107);
        sendBtn.setTextColor(0xFF1A1200);
        inputBar.addView(sendBtn);

        root.addView(inputBar);
        setContentView(root);

        uid = FirebaseAuth.getInstance().getCurrentUser() != null ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "anon";
        channelRef = FirebaseDatabase.getInstance().getReference().child("BroadcastChannels").child("GlobalIndia");

        sendBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String msg = postInput.getText().toString().trim();
                if (TextUtils.isEmpty(msg)) return;
                String time = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(new Date());
                HashMap<String, Object> map = new HashMap<>();
                map.put("msg", msg);
                map.put("time", time);
                map.put("sender", uid);
                channelRef.push().setValue(map);
                postInput.setText("");
                Toast.makeText(ChannelsActivity.this, "📢 Broadcast Sent!", Toast.LENGTH_SHORT).show();
            }
        });

        channelRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                postsList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    String m = ds.child("msg").getValue(String.class);
                    String t = ds.child("time").getValue(String.class);
                    if (m != null) {
                        postsList.add("👑 " + m + "\n     🕒 " + (t != null ? t : ""));
                    }
                }
                adapter.notifyDataSetChanged();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
}
