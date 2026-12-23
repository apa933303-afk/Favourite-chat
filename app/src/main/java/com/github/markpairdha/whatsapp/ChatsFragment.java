package com.github.markpairdha.whatsapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.firebase.ui.database.FirebaseRecyclerAdapter;
import com.firebase.ui.database.FirebaseRecyclerOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.squareup.picasso.Picasso;

import de.hdodenhof.circleimageview.CircleImageView;

public class ChatsFragment extends Fragment {

    private View PrivateChatsView;
    private RecyclerView chatsList;
    private DatabaseReference ChatsRef, UsersRef;
    private FirebaseAuth mAuth;
    private String currentUserID = "";

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        PrivateChatsView = inflater.inflate(R.layout.fragment_chats, container, false);

        mAuth = FirebaseAuth.getInstance();
        currentUserID = SafeSessionHelper.getUid();

        LinearLayout wrapper = new LinearLayout(getContext());
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setBackgroundColor(0xFFF2F2F7);
        wrapper.setPadding(24, 12, 24, 12);

        // 1. SimpleX-Style 'Saved Messages (Note to Self)' Always-Clickable Card
        LinearLayout selfCard = makePinnedRow(
            "Saved Messages (Note to Self)",
            "End-to-End Encrypted • Tap to test chat, photos & files",
            R.drawable.ic_ios_shield
        );
        selfCard.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (currentUserID.isEmpty()) return;
                Intent chatIntent = new Intent(getContext(), ChatActivity.class);
                chatIntent.putExtra("visit_user_id", currentUserID);
                chatIntent.putExtra("visit_user_name", "Saved Messages");
                chatIntent.putExtra("visit_image", "default_image");
                startActivity(chatIntent);
            }
        });
        wrapper.addView(selfCard);

        // 2. SimpleX-Style 'Connect a Contact (1-Time QR / Link)' Quick Card
        LinearLayout connectCard = makePinnedRow(
            "Connect via One-Time QR or Link",
            "No phone numbers • Share or scan invite pass",
            R.drawable.ic_ios_qr
        );
        connectCard.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(getContext(), SecretQRActivity.class));
            }
        });
        wrapper.addView(connectCard);

        // 3. Connected Contacts List
        chatsList = PrivateChatsView.findViewById(R.id.chats_list);
        if (chatsList != null && chatsList.getParent() instanceof ViewGroup) {
            ((ViewGroup) chatsList.getParent()).removeView(chatsList);
        }
        if (chatsList != null) {
            chatsList.setLayoutManager(new LinearLayoutManager(getContext()));
            wrapper.addView(chatsList, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        }

        if (!currentUserID.isEmpty()) {
            ChatsRef = FirebaseDatabase.getInstance().getReference().child("Contacts").child(currentUserID);
            UsersRef = FirebaseDatabase.getInstance().getReference().child("Users");
        }

        return wrapper;
    }

    private LinearLayout makePinnedRow(String title, String sub, int iconRes) {
        LinearLayout card = new LinearLayout(getContext());
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.royal_setting_card);
        card.setElevation(2f);
        card.setPadding(28, 24, 28, 24);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 14);
        card.setLayoutParams(lp);

        ImageView iv = new ImageView(getContext());
        iv.setImageResource(iconRes);
        iv.setColorFilter(0xFFF59E0B);
        iv.setBackgroundResource(R.drawable.drawer_gold_circle);
        iv.setPadding(20, 20, 20, 20);
        card.addView(iv, new LinearLayout.LayoutParams(104, 104));

        LinearLayout col = new LinearLayout(getContext());
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(24, 0, 12, 0);

        TextView t1 = new TextView(getContext());
        t1.setText(title);
        t1.setTextColor(0xFF000000);
        t1.setTextSize(15f);
        t1.setTypeface(null, android.graphics.Typeface.BOLD);
        col.addView(t1);

        TextView t2 = new TextView(getContext());
        t2.setText(sub);
        t2.setTextColor(0xFF8E8E93);
        t2.setTextSize(12f);
        t2.setPadding(0, 4, 0, 0);
        col.addView(t2);

        card.addView(col, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView arrow = new TextView(getContext());
        arrow.setText("›");
        arrow.setTextColor(0xFFC7C7CC);
        arrow.setTextSize(22f);
        card.addView(arrow);

        return card;
    }

    @Override
    public void onStart() {
        super.onStart();
        if (ChatsRef == null || UsersRef == null) return;

        FirebaseRecyclerOptions<Contacts> options =
            new FirebaseRecyclerOptions.Builder<Contacts>()
                .setQuery(ChatsRef, Contacts.class)
                .build();

        FirebaseRecyclerAdapter<Contacts, ChatsViewHolder> adapter =
            new FirebaseRecyclerAdapter<Contacts, ChatsViewHolder>(options) {
                @Override
                protected void onBindViewHolder(@NonNull final ChatsViewHolder holder, int position, @NonNull Contacts model) {
                    final String usersIDs = getRef(position).getKey();
                    if (usersIDs == null || usersIDs.equals(currentUserID)) {
                        holder.itemView.setVisibility(View.GONE);
                        holder.itemView.setLayoutParams(new RecyclerView.LayoutParams(0, 0));
                        return;
                    }
                    final String[] retImage = {"default_image"};

                    UsersRef.child(usersIDs).addValueEventListener(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                            if (dataSnapshot.exists()) {
                                if (dataSnapshot.hasChild("image")) {
                                    retImage[0] = dataSnapshot.child("image").getValue().toString();
                                    Picasso.get().load(retImage[0]).placeholder(R.drawable.profile_image).into(holder.profileImage);
                                }
                                final String retName = dataSnapshot.hasChild("name") ? dataSnapshot.child("name").getValue().toString() : "Encrypted Contact";
                                holder.userName.setText(retName);
                                holder.userStatus.setText("SimpleX E2EE • End-to-End Encrypted");

                                holder.itemView.setOnClickListener(new View.OnClickListener() {
                                    @Override
                                    public void onClick(View view) {
                                        Intent chatIntent = new Intent(getContext(), ChatActivity.class);
                                        chatIntent.putExtra("visit_user_id", usersIDs);
                                        chatIntent.putExtra("visit_user_name", retName);
                                        chatIntent.putExtra("visit_image", retImage[0]);
                                        startActivity(chatIntent);
                                    }
                                });
                            }
                        }
                        @Override public void onCancelled(@NonNull DatabaseError databaseError) {}
                    });
                }

                @NonNull
                @Override
                public ChatsViewHolder onCreateViewHolder(@NonNull ViewGroup viewGroup, int i) {
                    View view = LayoutInflater.from(viewGroup.getContext()).inflate(R.layout.users_display_layout, viewGroup, false);
                    return new ChatsViewHolder(view);
                }
            };

        chatsList.setAdapter(adapter);
        adapter.startListening();
    }

    public static class ChatsViewHolder extends RecyclerView.ViewHolder {
        CircleImageView profileImage;
        TextView userStatus, userName;

        public ChatsViewHolder(@NonNull View itemView) {
            super(itemView);
            profileImage = itemView.findViewById(R.id.users_profile_image);
            userName = itemView.findViewById(R.id.user_profile_name);
            userStatus = itemView.findViewById(R.id.user_status);
        }
    }
}
