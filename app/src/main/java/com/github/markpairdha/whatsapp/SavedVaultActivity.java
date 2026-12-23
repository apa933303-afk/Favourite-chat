package com.github.markpairdha.whatsapp;

import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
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

public class SavedVaultActivity extends AppCompatActivity {

    private DatabaseReference vaultRef;
    private String uid;
    private ArrayList<String> notesList = new ArrayList<>();
    private ArrayList<String> keysList = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0D0D0D);
        root.setPadding(40, 50, 40, 40);

        TextView title = new TextView(this);
        title.setText("🔐 Saved Vault • Personal Cloud");
        title.setTextColor(0xFFFFC107);
        title.setTextSize(22f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("AES-256 Encrypted Private Locker (Tap any note to delete)");
        sub.setTextColor(0xFFBDBDBD);
        sub.setTextSize(12f);
        sub.setPadding(0, 8, 0, 24);
        root.addView(sub);

        ListView listView = new ListView(this);
        LinearLayout.LayoutParams listLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        listView.setLayoutParams(listLp);

        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, notesList) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                TextView tv = v.findViewById(android.R.id.text1);
                tv.setTextColor(Color.WHITE);
                tv.setTextSize(15f);
                tv.setBackgroundColor(0xFF1A1A1A);
                tv.setPadding(28, 24, 28, 24);
                return v;
            }
        };
        listView.setAdapter(adapter);
        root.addView(listView);

        LinearLayout inputBar = new LinearLayout(this);
        inputBar.setOrientation(LinearLayout.HORIZONTAL);
        inputBar.setPadding(0, 20, 0, 0);

        final EditText noteInput = new EditText(this);
        noteInput.setHint("Write encrypted note to self...");
        noteInput.setTextColor(0xFFFFFFFF);
        noteInput.setHintTextColor(0xFF9E9E9E);
        noteInput.setBackgroundColor(0xFF1F1F1F);
        noteInput.setPadding(30, 24, 30, 24);
        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        noteInput.setLayoutParams(etLp);
        inputBar.addView(noteInput);

        Button saveBtn = new Button(this);
        saveBtn.setText("Save");
        saveBtn.setBackgroundColor(0xFFFFC107);
        saveBtn.setTextColor(0xFF111111);
        inputBar.addView(saveBtn);

        root.addView(inputBar);
        setContentView(root);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) return;
        uid = (FirebaseAuth.getInstance().getCurrentUser() != null ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "");
        vaultRef = FirebaseDatabase.getInstance().getReference().child("SavedVault").child(uid);

        saveBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String raw = noteInput.getText().toString().trim();
                if (TextUtils.isEmpty(raw)) return;
                String enc = CryptoHelper.encrypt(raw, uid, uid);
                String time = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(new Date());
                HashMap<String, Object> m = new HashMap<>();
                m.put("text", enc);
                m.put("time", time);
                vaultRef.push().setValue(m);
                noteInput.setText("");
                Toast.makeText(SavedVaultActivity.this, "Encrypted & Saved!", Toast.LENGTH_SHORT).show();
            }
        });

        vaultRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                notesList.clear();
                keysList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    String enc = ds.child("text").getValue(String.class);
                    String time = ds.child("time").getValue(String.class);
                    if (enc != null) {
                        String plain = CryptoHelper.decrypt(enc, uid, uid);
                        notesList.add("🔒  " + plain + "\n      🕒 " + (time != null ? time : ""));
                        keysList.add(ds.getKey());
                    }
                }
                adapter.notifyDataSetChanged();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });

        listView.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(android.widget.AdapterView<?> parent, View view, int position, long id) {
                if (position < keysList.size() && keysList.get(position) != null) {
                    vaultRef.child(keysList.get(position)).removeValue();
                    Toast.makeText(SavedVaultActivity.this, "Note Deleted", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }
}
