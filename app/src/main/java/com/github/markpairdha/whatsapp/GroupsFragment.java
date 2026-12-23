package com.github.markpairdha.whatsapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;

public class GroupsFragment extends Fragment {

    private View groupFragmentView;
    private ListView list_view;
    private ArrayAdapter<String> arrayAdapter;
    private ArrayList<String> list_of_groups = new ArrayList<>();
    private DatabaseReference GroupRef;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        groupFragmentView = inflater.inflate(R.layout.fragment_groups, container, false);
        GroupRef = FirebaseDatabase.getInstance().getReference().child("Groups");

        list_view = groupFragmentView.findViewById(R.id.list_view);
        list_view.setDivider(null);
        list_view.setDividerHeight(14);
        list_view.setPadding(16, 12, 16, 20);
        list_view.setClipToPadding(false);

        arrayAdapter = new ArrayAdapter<String>(getContext(), android.R.layout.simple_list_item_1, list_of_groups) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                LinearLayout card = new LinearLayout(getContext());
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setBackgroundResource(R.drawable.royal_setting_card);
                card.setPadding(28, 24, 28, 24);

                String gName = list_of_groups.get(position);

                TextView badge = new TextView(getContext());
                badge.setText(!gName.isEmpty() ? gName.substring(0, 1).toUpperCase(Locale.ROOT) : "G");
                badge.setTextColor(0xFF1A1200);
                badge.setTextSize(18f);
                badge.setTypeface(null, android.graphics.Typeface.BOLD);
                badge.setGravity(Gravity.CENTER);
                badge.setBackgroundResource(R.drawable.drawer_gold_circle);
                card.addView(badge, new LinearLayout.LayoutParams(105, 105));

                TextView tv = new TextView(getContext());
                tv.setText("👥 " + gName + "\n     🛡️ End-to-End Encrypted Group");
                tv.setTextColor(0xFF111111);
                tv.setTextSize(15f);
                tv.setPadding(26, 0, 12, 0);
                card.addView(tv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                TextView arrow = new TextView(getContext());
                arrow.setText("›");
                arrow.setTextColor(0xFF1A1200);
                arrow.setTextSize(22f);
                arrow.setTypeface(null, android.graphics.Typeface.BOLD);
                card.addView(arrow);

                return card;
            }
        };
        list_view.setAdapter(arrayAdapter);

        GroupRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                Set<String> set = new HashSet<>();
                Iterator iterator = dataSnapshot.getChildren().iterator();
                while (iterator.hasNext()) {
                    set.add(((DataSnapshot) iterator.next()).getKey());
                }
                list_of_groups.clear();
                list_of_groups.addAll(set);
                arrayAdapter.notifyDataSetChanged();
            }
            @Override public void onCancelled(@NonNull DatabaseError databaseError) {}
        });

        list_view.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> adapterView, View view, int position, long id) {
                String currentGroupName = adapterView.getItemAtPosition(position).toString();
                Intent groupChatIntent = new Intent(getContext(), GroupChatActivity.class);
                groupChatIntent.putExtra("groupName", currentGroupName);
                startActivity(groupChatIntent);
            }
        });

        return groupFragmentView;
    }
}
