package com.github.markpairdha.whatsapp;

import android.content.DialogInterface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Random;

public class GroupChatActivity extends AppCompatActivity {

    private EditText userMessageInput;
    private ListView groupListView;
    private ArrayList<String> groupMsgs = new ArrayList<>();
    private ArrayList<Boolean> isMineList = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    private DatabaseReference UsersRef, GroupNameRef;
    private String currentGroupName, currentUserID, currentUserName = "Member";
    private boolean isGroupMasked = false;
    private int maskId;

    private static final String[] TRUTHS = {
        "अपना सबसे बड़ा सीक्रेट बताओ जो किसी को नहीं पता!",
        "इस ग्रुप में सबसे ज़्यादा किस पर भरोसा करते हो?",
        "आखिरी बार किस बात पर झूठ बोला था?"
    };

    private static final String[] DARES = {
        "ग्रुप में एक मज़ेदार शायरी लिखकर भेजो!",
        "अगले 5 मिनट तक हर मैसेज के साथ 👑 लगाओ!"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        currentGroupName = getIntent().getExtras() != null && getIntent().getExtras().get("groupName") != null
            ? getIntent().getExtras().get("groupName").toString() : "Encrypted Group";
        maskId = 100 + new Random().nextInt(899);

        currentUserID = SafeSessionHelper.getUid();
        UsersRef = FirebaseDatabase.getInstance().getReference().child("Users");
        GroupNameRef = FirebaseDatabase.getInstance().getReference().child("Groups").child(currentGroupName);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFFFFDF5);

        // Telegram + Royal Gold Group Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundResource(R.drawable.golden_profile_header);
        header.setPadding(36, 36, 36, 32);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView gTitle = new TextView(this);
        gTitle.setText("👥 " + currentGroupName);
        gTitle.setTextColor(0xFF1A1200);
        gTitle.setTextSize(20f);
        gTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        titleCol.addView(gTitle);

        final TextView gSub = new TextView(this);
        gSub.setText("End-to-End Encrypted Group • Tap ⚡ for Tools");
        gSub.setTextColor(0xFF3E2723);
        gSub.setTextSize(11f);
        titleCol.addView(gSub);
        header.addView(titleCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView powerBtn = new TextView(this);
        powerBtn.setText("⚡");
        powerBtn.setTextSize(18f);
        powerBtn.setGravity(Gravity.CENTER);
        powerBtn.setBackgroundResource(R.drawable.drawer_gold_circle);
        powerBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showGroupToolsDialog(gSub); }
        });
        header.addView(powerBtn, new LinearLayout.LayoutParams(105, 105));
        root.addView(header);

        // Telegram-Style Message Bubbles ListView
        groupListView = new ListView(this);
        groupListView.setDivider(null);
        groupListView.setDividerHeight(14);
        groupListView.setPadding(24, 20, 24, 20);
        groupListView.setClipToPadding(false);
        groupListView.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, groupMsgs) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                LinearLayout row = new LinearLayout(GroupChatActivity.this);
                boolean mine = position < isMineList.size() && isMineList.get(position);
                row.setGravity(mine ? Gravity.END : Gravity.START);

                TextView bubble = new TextView(GroupChatActivity.this);
                bubble.setText(groupMsgs.get(position));
                bubble.setTextColor(0xFF111111);
                bubble.setTextSize(14f);
                bubble.setBackgroundResource(mine ? R.drawable.sender_messages_layout : R.drawable.receiver_messages_layout);
                bubble.setMaxWidth(780);
                row.addView(bubble);
                return row;
            }
        };
        groupListView.setAdapter(adapter);
        root.addView(groupListView);

        // Bottom Pill Input Bar
        LinearLayout inputBar = new LinearLayout(this);
        inputBar.setOrientation(LinearLayout.HORIZONTAL);
        inputBar.setGravity(Gravity.CENTER_VERTICAL);
        inputBar.setBackgroundColor(0xFFFFFFFF);
        inputBar.setPadding(20, 16, 20, 20);

        userMessageInput = new EditText(this);
        userMessageInput.setHint("Message group or type /truth ...");
        userMessageInput.setTextColor(0xFF111111);
        userMessageInput.setHintTextColor(0xFF8D6E63);
        userMessageInput.setBackgroundResource(R.drawable.tg_search_pill);
        userMessageInput.setPadding(36, 24, 36, 24);
        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        etLp.setMargins(0, 0, 18, 0);
        userMessageInput.setLayoutParams(etLp);
        inputBar.addView(userMessageInput);

        ImageButton sendBtn = new ImageButton(this);
        sendBtn.setBackgroundResource(R.drawable.gold_icon_circle);
        sendBtn.setImageResource(R.drawable.ic_vec_send_plane);
        sendBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                SaveMessageInfoToDatabase();
                userMessageInput.setText("");
            }
        });
        inputBar.addView(sendBtn, new LinearLayout.LayoutParams(120, 120));

        root.addView(inputBar);
        setContentView(root);

        UsersRef.child(currentUserID).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot ds) {
                if (ds.exists() && ds.child("name").getValue() != null) {
                    currentUserName = ds.child("name").getValue().toString();
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError e) {}
        });

        GroupNameRef.addChildEventListener(new ChildEventListener() {
            @Override
            public void onChildAdded(@NonNull DataSnapshot ds, @Nullable String s) {
                if (!ds.exists()) return;
                String name = ds.child("name").getValue(String.class);
                String msg = ds.child("message").getValue(String.class);
                String time = ds.child("time").getValue(String.class);
                String uid = ds.child("uid").getValue(String.class);
                if (msg != null) {
                    groupMsgs.add("👑 " + (name != null ? name : "Member") + "\n" + msg + "\n🕒 " + (time != null ? time : ""));
                    isMineList.add(currentUserID.equals(uid));
                    adapter.notifyDataSetChanged();
                    groupListView.setSelection(groupMsgs.size() - 1);
                }
            }
            @Override public void onChildChanged(@NonNull DataSnapshot ds, @Nullable String s) {}
            @Override public void onChildRemoved(@NonNull DataSnapshot ds) {}
            @Override public void onChildMoved(@NonNull DataSnapshot ds, @Nullable String s) {}
            @Override public void onCancelled(@NonNull DatabaseError e) {}
        });
    }

    private void showGroupToolsDialog(final TextView subTv) {
        CharSequence[] options = {
            isGroupMasked ? "👤 Turn OFF Group Mask" : "🎭 Turn ON Anonymous Group Mask",
            "📊 Create Live Group Poll",
            "🎲 Play /truth Challenge",
            "🔥 Play /dare Challenge"
        };
        new AlertDialog.Builder(this)
            .setTitle("Group Super Powers")
            .setItems(options, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    if (which == 0) {
                        isGroupMasked = !isGroupMasked;
                        subTv.setText(isGroupMasked ? "🎭 Mask ON: Masked Member #" + maskId : "End-to-End Encrypted Group");
                    } else if (which == 1) {
                        showCreatePollDialog();
                    } else if (which == 2) {
                        postBot("🎲 TRUTH: " + TRUTHS[new Random().nextInt(TRUTHS.length)]);
                    } else if (which == 3) {
                        postBot("🔥 DARE: " + DARES[new Random().nextInt(DARES.length)]);
                    }
                }
            }).show();
    }

    private void showCreatePollDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 24, 48, 10);
        final EditText qEt = new EditText(this); qEt.setHint("Question");
        final EditText o1Et = new EditText(this); o1Et.setHint("Option 1");
        final EditText o2Et = new EditText(this); o2Et.setHint("Option 2");
        box.addView(qEt); box.addView(o1Et); box.addView(o2Et);

        new AlertDialog.Builder(this)
            .setTitle("📊 Create Live Group Poll")
            .setView(box)
            .setPositiveButton("Post Poll", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    String q = qEt.getText().toString().trim();
                    String o1 = o1Et.getText().toString().trim();
                    String o2 = o2Et.getText().toString().trim();
                    if (!q.isEmpty() && !o1.isEmpty() && !o2.isEmpty()) {
                        postBot("📊 LIVE POLL: " + q + "\n1️⃣ " + o1 + "\n2️⃣ " + o2);
                    }
                }
            }).setNegativeButton("Cancel", null).show();
    }

    private void postBot(String text) {
        String key = GroupNameRef.push().getKey();
        if (key == null) return;
        Calendar cal = Calendar.getInstance();
        HashMap<String, Object> map = new HashMap<>();
        map.put("uid", "bot");
        map.put("name", "Hello Bot");
        map.put("message", text);
        map.put("date", new SimpleDateFormat("MMM dd, yyyy").format(cal.getTime()));
        map.put("time", new SimpleDateFormat("hh:mm a").format(cal.getTime()));
        GroupNameRef.child(key).updateChildren(map);
    }

    private void SaveMessageInfoToDatabase() {
        String message = userMessageInput.getText().toString().trim();
        if (TextUtils.isEmpty(message)) return;
        if (message.equalsIgnoreCase("/truth")) { postBot("🎲 TRUTH: " + TRUTHS[new Random().nextInt(TRUTHS.length)]); return; }
        if (message.equalsIgnoreCase("/dare")) { postBot("🔥 DARE: " + DARES[new Random().nextInt(DARES.length)]); return; }

        String key = GroupNameRef.push().getKey();
        if (key == null) return;
        Calendar cal = Calendar.getInstance();
        String senderDisplay = isGroupMasked ? ("🎭 Masked Member #" + maskId) : currentUserName;

        HashMap<String, Object> map = new HashMap<>();
        map.put("uid", currentUserID);
        map.put("name", senderDisplay);
        map.put("message", message);
        map.put("date", new SimpleDateFormat("MMM dd, yyyy").format(cal.getTime()));
        map.put("time", new SimpleDateFormat("hh:mm a").format(cal.getTime()));
        GroupNameRef.child(key).updateChildren(map);
    }
}
