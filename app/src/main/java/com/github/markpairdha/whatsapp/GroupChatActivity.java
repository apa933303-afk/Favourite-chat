package com.github.markpairdha.whatsapp;

import android.content.DialogInterface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Random;

public class GroupChatActivity extends AppCompatActivity {

    private Toolbar mToolbar;
    private ImageButton SendMessageButton;
    private EditText userMessageInput;
    private ScrollView mScrollView;
    private TextView displayTextMessages;
    private FirebaseAuth mAuth;
    private DatabaseReference UsersRef, GroupNameRef, GroupMessageKeyRef;
    private String currentGroupName, currentUserID, currentUserName, currentDate, currentTime;
    private boolean isGroupMasked = false;
    private int maskId;

    private static final String[] TRUTHS = {
        "अपना सबसे बड़ा सीक्रेट बताओ जो किसी को नहीं पता!",
        "इस ग्रुप में सबसे ज़्यादा किस पर भरोसा करते हो?",
        "आखिरी बार किस बात पर झूठ बोला था?",
        "अपने फोन की आखिरी सर्च हिस्ट्री क्या थी?"
    };

    private static final String[] DARES = {
        "ग्रुप में एक मज़ेदार शायरी लिखकर भेजो!",
        "अगले 5 मिनट तक हर मैसेज के साथ 👑 लगाओ!",
        "अपने सबसे अच्छे दोस्त की एक तारीफ़ लिखो!"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_group_chat);

        currentGroupName = getIntent().getExtras().get("groupName").toString();
        maskId = 100 + new Random().nextInt(899);

        mAuth = FirebaseAuth.getInstance();
        currentUserID = (mAuth.getCurrentUser() != null ? mAuth.getCurrentUser().getUid() : "");
        UsersRef = FirebaseDatabase.getInstance().getReference().child("Users");
        GroupNameRef = FirebaseDatabase.getInstance().getReference().child("Groups").child(currentGroupName);

        InitializeFields();
        GetUserInfo();

        mToolbar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showGroupToolsDialog();
            }
        });

        SendMessageButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                SaveMessageInfoToDatabase();
                userMessageInput.setText("");
                mScrollView.fullScroll(ScrollView.FOCUS_DOWN);
            }
        });
    }

    private void showGroupToolsDialog() {
        CharSequence[] options = {
            isGroupMasked ? "👤 Turn OFF Group Mask (Show Real Name)" : "🎭 Turn ON Anonymous Group Mask",
            "📊 Create Live Group Poll (Voting)",
            "🎲 Play /truth Mini-Game",
            "🔥 Play /dare Mini-Game"
        };
        new AlertDialog.Builder(this)
            .setTitle("Group Super Powers • " + currentGroupName)
            .setItems(options, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    if (which == 0) {
                        isGroupMasked = !isGroupMasked;
                        if (getSupportActionBar() != null) {
                            getSupportActionBar().setSubtitle(isGroupMasked ? "🎭 Mask ON: Masked Member #" + maskId : "Tap bar for Mask, Poll & Games");
                        }
                        Toast.makeText(GroupChatActivity.this, isGroupMasked ? "🎭 Anonymous Mask ON!" : "Real Name Restored", Toast.LENGTH_SHORT).show();
                    } else if (which == 1) {
                        showCreatePollDialog();
                    } else if (which == 2) {
                        postSystemBotMessage("🎲 TRUTH CHALLENGE: " + TRUTHS[new Random().nextInt(TRUTHS.length)]);
                    } else if (which == 3) {
                        postSystemBotMessage("🔥 DARE CHALLENGE: " + DARES[new Random().nextInt(DARES.length)]);
                    }
                }
            }).show();
    }

    private void showCreatePollDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 24, 48, 10);
        final EditText qEt = new EditText(this);
        qEt.setHint("Poll Question (Eg. Kal kaha milna hai?)");
        final EditText o1Et = new EditText(this);
        o1Et.setHint("Option 1 (Eg. Cafe)");
        final EditText o2Et = new EditText(this);
        o2Et.setHint("Option 2 (Eg. Movie)");
        box.addView(qEt);
        box.addView(o1Et);
        box.addView(o2Et);

        new AlertDialog.Builder(this)
            .setTitle("📊 Create Live Group Poll")
            .setView(box)
            .setPositiveButton("Post Poll", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    String q = qEt.getText().toString().trim();
                    String o1 = o1Et.getText().toString().trim();
                    String o2 = o2Et.getText().toString().trim();
                    if (TextUtils.isEmpty(q) || TextUtils.isEmpty(o1) || TextUtils.isEmpty(o2)) return;
                    String pollText = "📊 LIVE POLL: " + q + "\n   1️⃣ " + o1 + "\n   2️⃣ " + o2 + "\n   (Reply 1 or 2 to vote!)";
                    postSystemBotMessage(pollText);
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void postSystemBotMessage(String botText) {
        String messageKey = GroupNameRef.push().getKey();
        if (messageKey == null) return;
        Calendar cal = Calendar.getInstance();
        String date = new SimpleDateFormat("MMM dd, yyyy").format(cal.getTime());
        String time = new SimpleDateFormat("hh:mm a").format(cal.getTime());

        HashMap<String, Object> map = new HashMap<>();
        map.put("name", "👑 Hello Bot");
        map.put("message", botText);
        map.put("date", date);
        map.put("time", time);
        GroupNameRef.child(messageKey).updateChildren(map);
    }

    @Override
    protected void onStart() {
        super.onStart();
        GroupNameRef.addChildEventListener(new ChildEventListener() {
            @Override
            public void onChildAdded(@NonNull DataSnapshot dataSnapshot, @Nullable String s) {
                if (dataSnapshot.exists()) DisplayMessages(dataSnapshot);
            }
            @Override
            public void onChildChanged(@NonNull DataSnapshot dataSnapshot, @Nullable String s) {
                if (dataSnapshot.exists()) DisplayMessages(dataSnapshot);
            }
            @Override public void onChildRemoved(@NonNull DataSnapshot dataSnapshot) {}
            @Override public void onChildMoved(@NonNull DataSnapshot dataSnapshot, @Nullable String s) {}
            @Override public void onCancelled(@NonNull DatabaseError databaseError) {}
        });
    }

    private void InitializeFields() {
        mToolbar = findViewById(R.id.group_chat_bar_layout);
        setSupportActionBar(mToolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(currentGroupName);
            getSupportActionBar().setSubtitle("Tap bar for 🎭 Mask, 📊 Poll & Games");
        }
        SendMessageButton = findViewById(R.id.send_message_button);
        userMessageInput = findViewById(R.id.input_group_message);
        displayTextMessages = findViewById(R.id.group_chat_text_display);
        mScrollView = findViewById(R.id.my_scroll_view);
    }

    private void GetUserInfo() {
        UsersRef.child(currentUserID).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    currentUserName = dataSnapshot.child("name").getValue().toString();
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError databaseError) {}
        });
    }

    private void SaveMessageInfoToDatabase() {
        String message = userMessageInput.getText().toString().trim();
        String messageKey = GroupNameRef.push().getKey();

        if (TextUtils.isEmpty(message) || messageKey == null) return;

        if (message.equalsIgnoreCase("/truth")) {
            postSystemBotMessage("🎲 TRUTH CHALLENGE: " + TRUTHS[new Random().nextInt(TRUTHS.length)]);
            return;
        }
        if (message.equalsIgnoreCase("/dare")) {
            postSystemBotMessage("🔥 DARE CHALLENGE: " + DARES[new Random().nextInt(DARES.length)]);
            return;
        }

        Calendar calForDate = Calendar.getInstance();
        currentDate = new SimpleDateFormat("MMM dd, yyyy").format(calForDate.getTime());
        currentTime = new SimpleDateFormat("hh:mm a").format(calForDate.getTime());

        String senderDisplay = isGroupMasked ? ("🎭 Masked Member #" + maskId) : (currentUserName != null ? currentUserName : "User");

        GroupNameRef.updateChildren(new HashMap<String, Object>());
        GroupMessageKeyRef = GroupNameRef.child(messageKey);

        HashMap<String, Object> messageInfoMap = new HashMap<>();
        messageInfoMap.put("name", senderDisplay);
        messageInfoMap.put("message", message);
        messageInfoMap.put("date", currentDate);
        messageInfoMap.put("time", currentTime);
        GroupMessageKeyRef.updateChildren(messageInfoMap);
    }

    private void DisplayMessages(DataSnapshot dataSnapshot) {
        Iterator iterator = dataSnapshot.getChildren().iterator();
        while (iterator.hasNext()) {
            String chatDate = (String) ((DataSnapshot) iterator.next()).getValue();
            String chatMessage = (String) ((DataSnapshot) iterator.next()).getValue();
            String chatName = (String) ((DataSnapshot) iterator.next()).getValue();
            String chatTime = (String) ((DataSnapshot) iterator.next()).getValue();

            displayTextMessages.append(chatName + " :\n" + chatMessage + "\n" + chatTime + "     " + chatDate + "\n\n\n");
            mScrollView.fullScroll(ScrollView.FOCUS_DOWN);
        }
    }
}
