package com.github.markpairdha.whatsapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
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

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundResource(R.drawable.golden_profile_header);
        header.setPadding(44, 44, 44, 40);

        TextView title = new TextView(this);
        title.setText("🔍 Find People");
        title.setTextColor(0xFF1A1200);
        title.setTextSize(24f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        header.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Discover & connect privately on Hello Messenger");
        sub.setTextColor(0xFF3E2723);
        sub.setTextSize(13f);
        header.addView(sub);
        root.addView(header);

        EditText searchEt = new EditText(this);
        searchEt.setHint("Search display name...");
        searchEt.setTextColor(0xFF111111);
        searchEt.setHintTextColor(0xFF8D6E63);
        searchEt.setBackgroundResource(R.drawable.tg_search_pill);
        searchEt.setPadding(36, 26, 36, 26);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sLp.setMargins(32, 28, 32, 20);
        searchEt.setLayoutParams(sLp);
        root.addView(searchEt);

        ListView listView = new ListView(this);
        listView.setDivider(null);
        listView.setDividerHeight(18);
        listView.setPadding(32, 8, 32, 32);
        listView.setClipToPadding(false);

        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, displayList) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                LinearLayout card = new LinearLayout(FindFriendsActivity.this);
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setBackgroundResource(R.drawable.royal_setting_card);
                card.setPadding(30, 26, 30, 26);

                TextView badge = new TextView(FindFriendsActivity.this);
                String raw = displayList.get(position);
                String initial = raw.length() > 3 ? raw.substring(3, 4).toUpperCase(Locale.ROOT) : "H";
                badge.setText(initial);
                badge.setTextColor(0xFF1A1200);
                badge.setTextSize(18f);
                badge.setTypeface(null, android.graphics.Typeface.BOLD);
                badge.setGravity(Gravity.CENTER);
                badge.setBackgroundResource(R.drawable.drawer_gold_circle);
                card.addView(badge, new LinearLayout.LayoutParams(105, 105));

                TextView tv = new TextView(FindFriendsActivity.this);
                tv.setText(raw);
                tv.setTextColor(0xFF111111);
                tv.setTextSize(15f);
                tv.setPadding(28, 0, 12, 0);
                card.addView(tv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                TextView arrow = new TextView(FindFriendsActivity.this);
                arrow.setText("›");
                arrow.setTextColor(0xFF1A1200);
                arrow.setTextSize(22f);
                arrow.setTypeface(null, android.graphics.Typeface.BOLD);
                card.addView(arrow);

                return card;
            }
        };
        listView.setAdapter(adapter);
        root.addView(listView);
        setContentView(root);

        myUid = (FirebaseAuth.getInstance().getCurrentUser() != null ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "");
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
                        allNames.add("👑 " + name + "\n     " + (status != null ? status : "Encrypted on Hello Messenger"));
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
