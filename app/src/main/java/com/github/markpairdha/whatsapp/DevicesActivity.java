package com.github.markpairdha.whatsapp;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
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

public class DevicesActivity extends AppCompatActivity {

    private DatabaseReference sessionsRef;
    private String uid, myDeviceId, deviceModel;
    private ArrayList<String> sessionList = new ArrayList<>();
    private ArrayList<String> sessionKeys = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        uid = SafeSessionHelper.getUid();
        myDeviceId = Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID);
        if (myDeviceId == null) myDeviceId = "device_primary";
        deviceModel = Build.MANUFACTURER.toUpperCase(Locale.ROOT) + " " + Build.MODEL;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFFFFDF5);

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundResource(R.drawable.golden_profile_header);
        header.setPadding(44, 44, 44, 40);

        TextView title = new TextView(this);
        title.setText("📱 Devices & Active Sessions");
        title.setTextColor(0xFF1A1200);
        title.setTextSize(22f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        header.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Review logged-in devices or terminate remote sessions");
        sub.setTextColor(0xFF3E2723);
        sub.setTextSize(12f);
        header.addView(sub);
        root.addView(header);

        // Link Desktop QR Button
        Button addDeviceBtn = new Button(this);
        addDeviceBtn.setText("📷 Link Desktop / Web Device via QR");
        addDeviceBtn.setAllCaps(false);
        addDeviceBtn.setBackgroundResource(R.drawable.btn_emerald_pill);
        addDeviceBtn.setTextColor(0xFF1A1200);
        addDeviceBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 125);
        aLp.setMargins(32, 24, 32, 14);
        addDeviceBtn.setLayoutParams(aLp);
        addDeviceBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(DevicesActivity.this, WebCompanionActivity.class));
            }
        });
        root.addView(addDeviceBtn);

        // This Device Card
        LinearLayout thisDevCard = new LinearLayout(this);
        thisDevCard.setOrientation(LinearLayout.VERTICAL);
        thisDevCard.setBackgroundResource(R.drawable.royal_setting_card);
        thisDevCard.setPadding(32, 24, 32, 24);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tLp.setMargins(32, 8, 32, 16);
        thisDevCard.setLayoutParams(tLp);

        TextView tdLabel = new TextView(this);
        tdLabel.setText("THIS DEVICE");
        tdLabel.setTextColor(0xFFB28704);
        tdLabel.setTextSize(11f);
        tdLabel.setTypeface(null, android.graphics.Typeface.BOLD);
        thisDevCard.addView(tdLabel);

        TextView tdName = new TextView(this);
        tdName.setText("📱 " + deviceModel + "\n     Hello Messenger Android • India • online");
        tdName.setTextColor(0xFF111111);
        tdName.setTextSize(14f);
        tdName.setPadding(0, 8, 0, 16);
        thisDevCard.addView(tdName);

        Button terminateBtn = new Button(this);
        terminateBtn.setText("✋ Terminate All Other Sessions");
        terminateBtn.setAllCaps(false);
        terminateBtn.setBackgroundColor(0xFFFFEBEE);
        terminateBtn.setTextColor(0xFFC62828);
        terminateBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        terminateBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (sessionsRef == null) return;
                for (String k : sessionKeys) {
                    if (!k.equals(myDeviceId)) {
                        sessionsRef.child(k).removeValue();
                    }
                }
                HapticHelper.success(DevicesActivity.this);
                Toast.makeText(DevicesActivity.this, "✅ All other sessions terminated!", Toast.LENGTH_LONG).show();
            }
        });
        thisDevCard.addView(terminateBtn);
        root.addView(thisDevCard);

        // Active Sessions List
        ListView lv = new ListView(this);
        lv.setDivider(null);
        lv.setDividerHeight(14);
        lv.setPadding(32, 8, 32, 32);
        lv.setClipToPadding(false);
        lv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, sessionList) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                LinearLayout card = new LinearLayout(DevicesActivity.this);
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setBackgroundResource(R.drawable.royal_setting_card);
                card.setPadding(28, 22, 28, 22);

                TextView tv = new TextView(DevicesActivity.this);
                tv.setText(sessionList.get(position));
                tv.setTextColor(0xFF111111);
                tv.setTextSize(14f);
                card.addView(tv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                return card;
            }
        };
        lv.setAdapter(adapter);
        root.addView(lv);
        setContentView(root);

        if (uid.isEmpty()) return;
        sessionsRef = FirebaseDatabase.getInstance().getReference().child("UserSessions").child(uid);

        String nowStr = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(new Date());
        HashMap<String, Object> curMap = new HashMap<>();
        curMap.put("model", deviceModel);
        curMap.put("lastSeen", nowStr);
        curMap.put("location", "India");
        sessionsRef.child(myDeviceId).setValue(curMap);

        sessionsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                sessionList.clear();
                sessionKeys.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    String mod = ds.child("model").getValue(String.class);
                    String seen = ds.child("lastSeen").getValue(String.class);
                    String loc = ds.child("location").getValue(String.class);
                    if (mod != null) {
                        boolean isThis = ds.getKey() != null && ds.getKey().equals(myDeviceId);
                        sessionList.add((isThis ? "🟢 " : "💻 ") + mod + (isThis ? " (This Device)" : "") + "\n     " + (loc != null ? loc : "India") + " • " + (seen != null ? seen : ""));
                        sessionKeys.add(ds.getKey());
                    }
                }
                adapter.notifyDataSetChanged();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
}
