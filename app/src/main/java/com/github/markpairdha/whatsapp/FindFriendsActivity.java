package com.github.markpairdha.whatsapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Locale;

public class FindFriendsActivity extends AppCompatActivity {

    private DatabaseReference usersRef;
    private String myUid;
    private ArrayList<String> displayList = new ArrayList<>();
    private ArrayList<String> uidList = new ArrayList<>();
    private ArrayList<String> allNames = new ArrayList<>();
    private ArrayList<String> allUids = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFFFFDF5);
        root.setPadding(36, 48, 36, 36);

        TextView title = new TextView(this);
        title.setText("🔍 Find People on Hello Messenger");
        title.setTextColor(0xFF1A1200);
        title.setTextSize(20f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(title);

        EditText searchEt = new EditText(this);
        searchEt.setHint("Type display name to search...");
        searchEt.setTextColor(0xFF111111);
        searchEt.setHintTextColor(0xFF757575);
        searchEt.setBackgroundColor(0xFFFFF8E1);
        searchEt.setPadding(28, 22, 28, 22);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sLp.setMargins(0, 20, 0, 20);
        searchEt.setLayoutParams(sLp);
        root.addView(searchEt);

        ListView listView = new ListView(this);
        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, displayList) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                TextView tv = v.findViewById(android.R.id.text1);
                tv.setTextColor(0xFF111111);
                tv.setTextSize(16f);
                tv.setBackgroundColor(0xFFFFFFFF);
                tv.setPadding(28, 26, 28, 26);
                return v;
            }
        };
        listView.setAdapter(adapter);
        root.addView(listView);
        setContentView(root);

        myUid = FirebaseAuth.getInstance().getCurrentUser() != null ? (FirebaseAuth.getInstance().getCurrentUser() != null ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "") : "";
        usersRef = FirebaseDatabase.getInstance().getReference().child("Users");

        usersRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                allNames.clear();
                allUids.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    String uid = ds.getKey();
                    String name = ds.child("name").getValue(String.class);
                    String status = ds.child("status").getValue(String.class);
                    if (uid != null && !uid.equals(myUid) && name != null) {
                        allNames.add("👑  " + name + "\n      " + (status != null ? status : "Encrypted User"));
                        allUids.add(uid);
                    }
                }
                filter("");
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });

        searchEt.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filter(s.toString().toLowerCase(Locale.ROOT).trim());
            }
        });

        listView.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(android.widget.AdapterView<?> parent, View view, int position, long id) {
                if (position < uidList.size()) {
                    Intent profileIntent = new Intent(FindFriendsActivity.this, ProfileActivity.class);
                    profileIntent.putExtra("visit_user_id", uidList.get(position));
                    startActivity(profileIntent);
                }
            }
        });
    }

    private void filter(String q) {
        displayList.clear();
        uidList.clear();
        for (int i = 0; i < allNames.size(); i++) {
            if (q.isEmpty() || allNames.get(i).toLowerCase(Locale.ROOT).contains(q)) {
                displayList.add(allNames.get(i));
                uidList.add(allUids.get(i));
            }
        }
        adapter.notifyDataSetChanged();
    }
}
