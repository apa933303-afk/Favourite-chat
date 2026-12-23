package com.github.markpairdha.whatsapp;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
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
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;

public class PasswordVaultActivity extends AppCompatActivity {

    private DatabaseReference passRef;
    private String uid;
    private ArrayList<String> titleList = new ArrayList<>();
    private ArrayList<String> secretList = new ArrayList<>();
    private ArrayList<String> keyList = new ArrayList<>();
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
        title.setText("🔐 Encrypted Password & ID Vault");
        title.setTextColor(0xFF1A1200);
        title.setTextSize(21f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        header.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Tap card to copy secret • Long-press to delete (AES-256)");
        sub.setTextColor(0xFF3E2723);
        sub.setTextSize(12f);
        header.addView(sub);
        root.addView(header);

        ListView listView = new ListView(this);
        listView.setDivider(null);
        listView.setDividerHeight(16);
        listView.setPadding(32, 24, 32, 16);
        listView.setClipToPadding(false);
        listView.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, titleList) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                LinearLayout card = new LinearLayout(PasswordVaultActivity.this);
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setBackgroundResource(R.drawable.royal_setting_card);
                card.setPadding(30, 26, 30, 26);

                TextView tv = new TextView(PasswordVaultActivity.this);
                tv.setText("🔑  " + titleList.get(position) + "\n      •••••••••••• (Tap to Copy)");
                tv.setTextColor(0xFF111111);
                tv.setTextSize(15f);
                card.addView(tv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                TextView copyIcon = new TextView(PasswordVaultActivity.this);
                copyIcon.setText("📋");
                copyIcon.setTextSize(18f);
                card.addView(copyIcon);
                return card;
            }
        };
        listView.setAdapter(adapter);
        root.addView(listView);

        Button addNewBtn = new Button(this);
        addNewBtn.setText("➕ Add New Password / Secret ID");
        addNewBtn.setBackgroundResource(R.drawable.btn_emerald_pill);
        addNewBtn.setTextColor(0xFF1A1200);
        addNewBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 130);
        bLp.setMargins(32, 12, 32, 32);
        addNewBtn.setLayoutParams(bLp);
        root.addView(addNewBtn);

        setContentView(root);

        uid = SafeSessionHelper.getUid();
        if (uid.isEmpty()) return;
        passRef = FirebaseDatabase.getInstance().getReference().child("SavedVault").child(uid).child("Passwords");

        addNewBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                LinearLayout box = new LinearLayout(PasswordVaultActivity.this);
                box.setOrientation(LinearLayout.VERTICAL);
                box.setPadding(48, 24, 48, 10);

                final EditText labelEt = new EditText(PasswordVaultActivity.this);
                labelEt.setHint("Account / ID Name (Eg. Gmail, Bank PIN, PAN)");
                final EditText secretEt = new EditText(PasswordVaultActivity.this);
                secretEt.setHint("Secret Password or Number");
                box.addView(labelEt);
                box.addView(secretEt);

                new AlertDialog.Builder(PasswordVaultActivity.this)
                    .setTitle("Save to AES-256 Locker")
                    .setView(box)
                    .setPositiveButton("Encrypt & Save", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface dialog, int which) {
                            String lbl = labelEt.getText().toString().trim();
                            String sec = secretEt.getText().toString().trim();
                            if (TextUtils.isEmpty(lbl) || TextUtils.isEmpty(sec)) return;
                            HashMap<String, Object> m = new HashMap<>();
                            m.put("label", CryptoHelper.encrypt(lbl, uid, uid));
                            m.put("secret", CryptoHelper.encrypt(sec, uid, uid));
                            passRef.push().setValue(m);
                            HapticHelper.success(PasswordVaultActivity.this);
                            Toast.makeText(PasswordVaultActivity.this, "🔒 Encrypted & Locked!", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            }
        });

        passRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                titleList.clear(); secretList.clear(); keyList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    String encLbl = ds.child("label").getValue(String.class);
                    String encSec = ds.child("secret").getValue(String.class);
                    if (encLbl != null && encSec != null) {
                        titleList.add(CryptoHelper.decrypt(encLbl, uid, uid));
                        secretList.add(CryptoHelper.decrypt(encSec, uid, uid));
                        keyList.add(ds.getKey());
                    }
                }
                adapter.notifyDataSetChanged();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });

        listView.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(android.widget.AdapterView<?> parent, View view, int position, long id) {
                if (position < secretList.size()) {
                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(ClipData.newPlainText("HelloVault", secretList.get(position)));
                        HapticHelper.tick(PasswordVaultActivity.this);
                        Toast.makeText(PasswordVaultActivity.this, "📋 Secret Copied to Clipboard!", Toast.LENGTH_SHORT).show();
                    }
                }
            }
        });

        listView.setOnItemLongClickListener(new android.widget.AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(android.widget.AdapterView<?> parent, View view, int position, long id) {
                if (position < keyList.size() && keyList.get(position) != null) {
                    passRef.child(keyList.get(position)).removeValue();
                    Toast.makeText(PasswordVaultActivity.this, "Deleted from Vault", Toast.LENGTH_SHORT).show();
                }
                return true;
            }
        });
    }
}
