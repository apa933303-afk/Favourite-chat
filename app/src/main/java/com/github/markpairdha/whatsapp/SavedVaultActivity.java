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
        root.setBackgroundColor(0xFFFFFDF5);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundResource(R.drawable.golden_profile_header);
        header.setPadding(44, 44, 44, 40);

        TextView title = new TextView(this);
        title.setText("👑 Saved Vault • Personal Cloud");
        title.setTextColor(0xFF1A1200);
        title.setTextSize(22f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        header.addView(title);

        TextView sub = new TextView(this);
        sub.setText("AES-256 Encrypted Private Locker • Tap any card to delete");
        sub.setTextColor(0xFF3E2723);
        sub.setTextSize(12f);
        header.addView(sub);
        root.addView(header);

        ListView listView = new ListView(this);
        listView.setDivider(null);
        listView.setDividerHeight(16);
        listView.setPadding(32, 24, 32, 16);
        listView.setClipToPadding(false);
        LinearLayout.LayoutParams listLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        listView.setLayoutParams(listLp);

        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, notesList) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                LinearLayout card = new LinearLayout(SavedVaultActivity.this);
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setBackgroundResource(R.drawable.royal_setting_card);
                card.setPadding(30, 26, 30, 26);

                TextView tv = new TextView(SavedVaultActivity.this);
                tv.setText(notesList.get(position));
                tv.setTextColor(0xFF111111);
                tv.setTextSize(15f);
                card.addView(tv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                TextView del = new TextView(SavedVaultActivity.this);
                del.setText("🗑️");
                del.setTextSize(16f);
                card.addView(del);

                return card;
            }
        };
        listView.setAdapter(adapter);
        root.addView(listView);

        LinearLayout inputBar = new LinearLayout(this);
        inputBar.setOrientation(LinearLayout.HORIZONTAL);
        inputBar.setPadding(28, 16, 28, 28);

        final EditText noteInput = new EditText(this);
        noteInput.setHint("Write encrypted note to self...");
        noteInput.setTextColor(0xFF111111);
        noteInput.setHintTextColor(0xFF8D6E63);
        noteInput.setBackgroundResource(R.drawable.tg_search_pill);
        noteInput.setPadding(32, 24, 32, 24);
        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        etLp.setMargins(0, 0, 16, 0);
        noteInput.setLayoutParams(etLp);
        inputBar.addView(noteInput);

        Button saveBtn = new Button(this);
        saveBtn.setText("Save");
        saveBtn.setBackgroundResource(R.drawable.btn_emerald_pill);
        saveBtn.setTextColor(0xFF1A1200);
        saveBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        inputBar.addView(saveBtn);

        root.addView(inputBar);
        setContentView(root);

        uid = (FirebaseAuth.getInstance().getCurrentUser() != null ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "");
        if (uid.isEmpty()) return;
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
                Toast.makeText(SavedVaultActivity.this, "🔒 Encrypted & Saved!", Toast.LENGTH_SHORT).show();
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
