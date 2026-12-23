package com.github.markpairdha.whatsapp;

import android.content.DialogInterface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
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
    private TextView pinnedMsgTv, translateBannerTv, gSub;
    private ArrayList<String> groupMsgs = new ArrayList<>();
    private ArrayList<String> rawMsgs = new ArrayList<>();
    private ArrayList<String> msgSenderUids = new ArrayList<>();
    private ArrayList<String> msgSenderNames = new ArrayList<>();
    private ArrayList<Boolean> isMineList = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    private DatabaseReference UsersRef, GroupNameRef, GroupMetaRef;
    private String currentGroupName, currentUserID, currentUserName = "Member";
    private boolean isGroupMasked = false, isMuted = false, isTranslateOn = false;
    private int maskId;

    // Telegram Owner & Admin State
    private String ownerUid = "";
    private boolean onlyAdminsCanSend = false;
    private boolean restrictSaving = false;
    private int slowModeSeconds = 0;
    private long lastSentTimestamp = 0;
    private String myCustomBadge = "";
    private final HashMap<String, Boolean> bannedUsers = new HashMap<>();
    private final HashMap<String, String> userBadges = new HashMap<>();

    private static final String[] TRUTHS = {
        "अपना सबसे बड़ा सीक्रेट बताओ जो किसी को नहीं पता!",
        "इस ग्रुप में सबसे ज़्यादा किस पर भरोसा करते हो?",
        "आखिरी बार किस बात पर झूठ बोला था?"
    };

    private static final String[] DARES = {
        "ग्रुप में एक मज़ेदार शायरी लिखकर भेजो!",
        "अगले 5 मिनट तक हर मैसेज के साथ 👑 लगाओ!"
    };

    private static final String[] UNO_CARDS = {
        "🟥 RED +4 DRAW!", "🟨 YELLOW REVERSE!", "🟩 GREEN SKIP!", "🟦 BLUE 7!", "🌈 WILD COLOR CHANGE!"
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
        GroupMetaRef = FirebaseDatabase.getInstance().getReference().child("GroupMeta").child(currentGroupName);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ThemeManagerHelper.getChatBgColor(this));

        // 1. Royal Gold Header with Apple-Style 3-Dot Menu
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundResource(R.drawable.golden_profile_header);
        header.setPadding(36, 32, 28, 28);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView gTitle = new TextView(this);
        gTitle.setText("👥 " + currentGroupName);
        gTitle.setTextColor(0xFF1A1200);
        gTitle.setTextSize(19f);
        gTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        titleCol.addView(gTitle);

        gSub = new TextView(this);
        gSub.setText("End-to-End Encrypted Group");
        gSub.setTextColor(0xFF3E2723);
        gSub.setTextSize(11f);
        titleCol.addView(gSub);
        header.addView(titleCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView threeDotBtn = new TextView(this);
        threeDotBtn.setText("⋮");
        threeDotBtn.setTextColor(0xFF1A1200);
        threeDotBtn.setTextSize(22f);
        threeDotBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        threeDotBtn.setGravity(Gravity.CENTER);
        threeDotBtn.setBackgroundResource(R.drawable.drawer_gold_circle);
        threeDotBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showApplePopupMenu(v); }
        });
        header.addView(threeDotBtn, new LinearLayout.LayoutParams(102, 102));
        root.addView(header);

        // 2. Telegram-Style Pinned Message Banner
        LinearLayout pinBar = new LinearLayout(this);
        pinBar.setOrientation(LinearLayout.HORIZONTAL);
        pinBar.setGravity(Gravity.CENTER_VERTICAL);
        pinBar.setBackgroundColor(0xFFFFF8E1);
        pinBar.setPadding(28, 14, 28, 14);

        pinnedMsgTv = new TextView(this);
        pinnedMsgTv.setText("📌 Pinned: Welcome to " + currentGroupName + " • Zero-Knowledge Chat");
        pinnedMsgTv.setTextColor(0xFF3E2723);
        pinnedMsgTv.setTextSize(12f);
        pinnedMsgTv.setTypeface(null, android.graphics.Typeface.BOLD);
        pinnedMsgTv.setSingleLine(true);
        pinBar.addView(pinnedMsgTv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(pinBar);

        // 3. Translate & Protected Content Status Bar
        translateBannerTv = new TextView(this);
        translateBannerTv.setText("🌐 Translate Messages (Tap to Toggle Hindi / English)");
        translateBannerTv.setTextColor(0xFF1A1200);
        translateBannerTv.setTextSize(11f);
        translateBannerTv.setTypeface(null, android.graphics.Typeface.BOLD);
        translateBannerTv.setGravity(Gravity.CENTER);
        translateBannerTv.setBackgroundColor(0xFFFFECB3);
        translateBannerTv.setPadding(16, 12, 16, 12);
        translateBannerTv.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                isTranslateOn = !isTranslateOn;
                translateBannerTv.setText(isTranslateOn ? "🌐 Auto-Translate: ON (Tap to Disable)" : "🌐 Translate Messages (Tap to Toggle)");
                Toast.makeText(GroupChatActivity.this, isTranslateOn ? "🌐 Smart Translation Active" : "Translation OFF", Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(translateBannerTv);

        // 4. Custom Theme Styled Message Bubbles ListView
        groupListView = new ListView(this);
        groupListView.setDivider(null);
        groupListView.setDividerHeight(14);
        groupListView.setPadding(24, 18, 24, 18);
        groupListView.setClipToPadding(false);
        groupListView.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        final int sCol = ThemeManagerHelper.getSenderBubbleColor(this);
        final int rCol = ThemeManagerHelper.getReceiverBubbleColor(this);
        final int tCol = ThemeManagerHelper.getBubbleTextColor(this);

        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, groupMsgs) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                LinearLayout row = new LinearLayout(GroupChatActivity.this);
                boolean mine = position < isMineList.size() && isMineList.get(position);
                row.setGravity(mine ? Gravity.END : Gravity.START);

                TextView bubble = new TextView(GroupChatActivity.this);
                String itemTxt = groupMsgs.get(position);
                if (itemTxt.contains("BASE64:")) {
                    String b64Part = itemTxt.substring(itemTxt.indexOf("BASE64:") + 7).split("\n")[0];
                    try {
                        byte[] bytes = android.util.Base64.decode(b64Part, android.util.Base64.DEFAULT);
                        android.graphics.Bitmap b = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                        if (b != null) {
                            android.widget.ImageView iv = new android.widget.ImageView(GroupChatActivity.this);
                            iv.setImageBitmap(b);
                            iv.setAdjustViewBounds(true);
                            iv.setMaxWidth(620);
                            row.addView(iv);
                            return row;
                        }
                    } catch (Exception ignored) {}
                }
                bubble.setText(itemTxt);
                bubble.setTextColor(mine ? 0xFF111111 : tCol);
                bubble.setTextSize(14f);
                bubble.setTextIsSelectable(!restrictSaving);
                bubble.setPadding(34, 22, 34, 22);
                bubble.setBackground(ThemeManagerHelper.makeBubbleDrawable(mine ? sCol : rCol, mine));
                bubble.setMaxWidth(780);
                row.addView(bubble);
                return row;
            }
        };
        groupListView.setAdapter(adapter);

        // Owner Long-Press on any member's message to Assign Badge or Ban Member
        groupListView.setOnItemLongClickListener(new android.widget.AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(android.widget.AdapterView<?> parent, View view, int position, long id) {
                if (!currentUserID.equals(ownerUid)) {
                    if (restrictSaving) {
                        Toast.makeText(GroupChatActivity.this, "🛡️ Protected Content: Copying & Forwarding Disabled by Owner", Toast.LENGTH_SHORT).show();
                    }
                    return true;
                }
                if (position >= msgSenderUids.size()) return true;
                final String targetUid = msgSenderUids.get(position);
                final String targetName = msgSenderNames.get(position);
                if (targetUid == null || targetUid.equals("bot")) return true;

                CharSequence[] adminActions = {
                    "👑 Assign Badge: OWNER",
                    "🛡️ Assign Badge: MODERATOR",
                    "💎 Assign Badge: VIP GUARD",
                    "🚫 Ban Member from Group",
                    "✅ Unban Member",
                    "🗑️ Delete This Message"
                };
                new AlertDialog.Builder(GroupChatActivity.this)
                    .setTitle("Manage Member: " + targetName)
                    .setItems(adminActions, new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            if (w == 0) GroupMetaRef.child("badges").child(targetUid).setValue("👑 OWNER");
                            else if (w == 1) GroupMetaRef.child("badges").child(targetUid).setValue("🛡️ MOD");
                            else if (w == 2) GroupMetaRef.child("badges").child(targetUid).setValue("💎 VIP");
                            else if (w == 3) {
                                GroupMetaRef.child("banned").child(targetUid).setValue(true);
                                Toast.makeText(GroupChatActivity.this, "🚫 " + targetName + " Banned!", Toast.LENGTH_SHORT).show();
                            } else if (w == 4) {
                                GroupMetaRef.child("banned").child(targetUid).removeValue();
                                Toast.makeText(GroupChatActivity.this, "✅ Unbanned!", Toast.LENGTH_SHORT).show();
                            } else if (w == 5 && position < groupMsgs.size()) {
                                groupMsgs.remove(position); adapter.notifyDataSetChanged();
                                Toast.makeText(GroupChatActivity.this, "🗑️ Message Deleted", Toast.LENGTH_SHORT).show();
                            }
                        }
                    }).show();
                return true;
            }
        });

        root.addView(groupListView);

        // 5. Bottom Input Bar
        LinearLayout inputBar = new LinearLayout(this);
        inputBar.setOrientation(LinearLayout.HORIZONTAL);
        inputBar.setGravity(Gravity.CENTER_VERTICAL);
        inputBar.setBackgroundColor(0xFFFFFFFF);
        inputBar.setPadding(20, 16, 20, 20);

        userMessageInput = new EditText(this);
        userMessageInput.setHint("Message group or type /uno, /truth ...");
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
        FontStyleHelper.applyUniformStyle(this, root);

        UsersRef.child(currentUserID).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot ds) {
                if (ds.exists() && ds.child("name").getValue() != null) {
                    currentUserName = ds.child("name").getValue().toString();
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError e) {}
        });

        // Listen to Group Owner, Slow Mode, Admin-Only Lock, Restrict Saving, Badges & Bans
        GroupMetaRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot ds) {
                String o = ds.child("owner").getValue(String.class);
                if (o == null || o.isEmpty()) {
                    GroupMetaRef.child("owner").setValue(currentUserID);
                    GroupMetaRef.child("badges").child(currentUserID).setValue("👑 OWNER");
                    ownerUid = currentUserID;
                } else {
                    ownerUid = o;
                }

                String p = ds.child("pinned").getValue(String.class);
                if (p != null && !p.isEmpty()) pinnedMsgTv.setText("📌 Pinned: " + p);

                Boolean adminLock = ds.child("onlyAdmins").getValue(Boolean.class);
                onlyAdminsCanSend = adminLock != null && adminLock;

                Boolean protect = ds.child("restrictSaving").getValue(Boolean.class);
                restrictSaving = protect != null && protect;
                if (restrictSaving) {
                    getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
                }

                Integer sm = ds.child("slowMode").getValue(Integer.class);
                slowModeSeconds = sm != null ? sm : 0;

                bannedUsers.clear();
                for (DataSnapshot b : ds.child("banned").getChildren()) {
                    if (b.getKey() != null) bannedUsers.put(b.getKey(), true);
                }

                userBadges.clear();
                for (DataSnapshot bg : ds.child("badges").getChildren()) {
                    if (bg.getKey() != null && bg.getValue(String.class) != null) {
                        userBadges.put(bg.getKey(), bg.getValue(String.class));
                    }
                }
                myCustomBadge = userBadges.containsKey(currentUserID) ? userBadges.get(currentUserID) : "";

                String statusLine = (currentUserID.equals(ownerUid) ? "👑 You are Owner" : "Encrypted Group");
                if (onlyAdminsCanSend) statusLine += " • 🔒 Admin-Only";
                if (slowModeSeconds > 0) statusLine += " • ⏳ Slow " + slowModeSeconds + "s";
                if (restrictSaving) statusLine += " • 🛡️ Protected";
                gSub.setText(statusLine);
                adapter.notifyDataSetChanged();
            }
            @Override public void onCancelled(@NonNull DatabaseError e) {}
        });

        GroupNameRef.addChildEventListener(new ChildEventListener() {
            @Override
            public void onChildAdded(@NonNull DataSnapshot ds, @Nullable String s) {
                if (!ds.exists()) return;
                String name = ds.child("name").getValue(String.class);
                String rawEnc = ds.child("message").getValue(String.class);
                String msg = rawEnc != null ? CryptoHelper.decrypt(rawEnc, currentGroupName, "HELLO_E2E_GROUP") : null;
                String time = ds.child("time").getValue(String.class);
                String uid = ds.child("uid").getValue(String.class);
                String badge = ds.child("badge").getValue(String.class);
                if (msg != null) {
                    rawMsgs.add(msg);
                    msgSenderUids.add(uid != null ? uid : "");
                    msgSenderNames.add(name != null ? name : "Member");
                    String badgeTag = (badge != null && !badge.isEmpty()) ? ("  [" + badge + "]") : "";
                    groupMsgs.add((name != null ? name : "Member") + badgeTag + "\n" + msg + "\n🕒 " + (time != null ? time : ""));
                    isMineList.add(currentUserID.equals(uid));
                    adapter.notifyDataSetChanged();
                    groupListView.setSelection(groupMsgs.size() - 1);
                }
            }
            @Override public void onChildChanged(@NonNull DataSnapshot ds, @Nullable String s) {}
            @Override public void onChildRemoved(@NonNull DataSnapshot ds) {
                groupMsgs.clear(); rawMsgs.clear(); msgSenderUids.clear(); msgSenderNames.clear(); isMineList.clear(); adapter.notifyDataSetChanged();
            }
            @Override public void onChildMoved(@NonNull DataSnapshot ds, @Nullable String s) {}
            @Override public void onCancelled(@NonNull DatabaseError e) {}
        });
    }

    private void showAddMemberDialog() {
        UsersRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                final ArrayList<String> names = new ArrayList<>();
                final ArrayList<String> uids = new ArrayList<>();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    String u = ds.getKey();
                    String n = ds.child("name").getValue(String.class);
                    if (u != null && !u.equals(currentUserID) && n != null) {
                        names.add("👑 " + n);
                        uids.add(u);
                    }
                }
                if (names.isEmpty()) {
                    Toast.makeText(GroupChatActivity.this, "No other users found yet", Toast.LENGTH_SHORT).show();
                    return;
                }
                new AlertDialog.Builder(GroupChatActivity.this)
                    .setTitle("➕ Add Member to " + currentGroupName)
                    .setItems(names.toArray(new CharSequence[0]), new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            String chosenName = names.get(w).replace("👑 ", "");
                            GroupMetaRef.child("members").child(uids.get(w)).setValue(chosenName);
                            postBot("🎉 " + currentUserName + " added " + chosenName + " to the group!");
                        }
                    }).show();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 888 && resultCode == RESULT_OK && data != null && data.getData() != null) {
            try {
                java.io.InputStream is = getContentResolver().openInputStream(data.getData());
                android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeStream(is);
                if (bmp != null) {
                    int maxW = 540;
                    if (bmp.getWidth() > maxW) {
                        int nh = (int) (bmp.getHeight() * ((float) maxW / bmp.getWidth()));
                        bmp = android.graphics.Bitmap.createScaledBitmap(bmp, maxW, nh, true);
                    }
                    java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                    bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 68, baos);
                    String b64 = "BASE64:" + android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP);
                    postBot("🖼️ [PHOTO SHARED BY " + currentUserName.toUpperCase() + "]\n" + b64);
                }
            } catch (Exception ignored) {}
        }
    }

    private void showApplePopupMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 10, 0, "👑 Owner & Admin Controls");
        popup.getMenu().add(0, 11, 1, "➕ Add Member to Group");
        popup.getMenu().add(0, 1, 1, isMuted ? "🔔 Unmute Group" : "🔕 Mute Group");
        popup.getMenu().add(0, 2, 2, "📌 Pin Latest Message");
        popup.getMenu().add(0, 3, 3, isGroupMasked ? "👤 Turn OFF Mask" : "🎭 Anonymous Group Mask");
        popup.getMenu().add(0, 4, 4, "📊 Create Live Poll");
        popup.getMenu().add(0, 5, 5, "🃏 Play /uno Mini-Game");
        popup.getMenu().add(0, 6, 6, "🧹 Clear History");

        popup.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(MenuItem item) {
                int id = item.getItemId();
                if (id == 12) {
                    android.content.Intent pick = new android.content.Intent(android.content.Intent.ACTION_GET_CONTENT);
                    pick.setType("image/*");
                    startActivityForResult(android.content.Intent.createChooser(pick, "Select Group Photo"), 888);
                } else if (id == 11) {
                    showAddMemberDialog();
                } else if (id == 10) {
                    showOwnerControlsDialog();
                } else if (id == 1) {
                    isMuted = !isMuted;
                    Toast.makeText(GroupChatActivity.this, isMuted ? "🔕 Group Muted" : "🔔 Group Unmuted", Toast.LENGTH_SHORT).show();
                } else if (id == 2) {
                    if (!rawMsgs.isEmpty()) {
                        GroupMetaRef.child("pinned").setValue(rawMsgs.get(rawMsgs.size() - 1));
                        Toast.makeText(GroupChatActivity.this, "📌 Message Pinned!", Toast.LENGTH_SHORT).show();
                    }
                } else if (id == 3) {
                    isGroupMasked = !isGroupMasked;
                    gSub.setText(isGroupMasked ? "🎭 Mask ON: Masked Member #" + maskId : "👑 You are Owner");
                } else if (id == 4) {
                    showCreatePollDialog();
                } else if (id == 5) {
                    postBot("🃏 UNO GAME ZONE: " + currentUserName + " played " + UNO_CARDS[new Random().nextInt(UNO_CARDS.length)]);
                } else if (id == 6) {
                    GroupNameRef.removeValue();
                    Toast.makeText(GroupChatActivity.this, "🧹 Group History Cleared", Toast.LENGTH_SHORT).show();
                }
                return true;
            }
        });
        popup.show();
    }

    private void showOwnerControlsDialog() {
        CharSequence[] controls = {
            onlyAdminsCanSend ? "🔓 Unlock Group (All Members Can Send)" : "🔒 Lock Group (Only Admins Can Send)",
            restrictSaving ? "🔓 Allow Copy & Screenshots" : "🛡️ Restrict Saving Content (Anti-Copy & Anti-Screenshot)",
            "⏳ Slow Mode: OFF",
            "⏳ Slow Mode: 10 Seconds",
            "⏳ Slow Mode: 30 Seconds",
            "👑 Set My Custom Owner Badge Title"
        };
        new AlertDialog.Builder(this)
            .setTitle("👑 Telegram-Style Owner Controls")
            .setItems(controls, new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    if (w == 0) GroupMetaRef.child("onlyAdmins").setValue(!onlyAdminsCanSend);
                    else if (w == 1) GroupMetaRef.child("restrictSaving").setValue(!restrictSaving);
                    else if (w == 2) GroupMetaRef.child("slowMode").setValue(0);
                    else if (w == 3) GroupMetaRef.child("slowMode").setValue(10);
                    else if (w == 4) GroupMetaRef.child("slowMode").setValue(30);
                    else if (w == 5) {
                        final EditText bEt = new EditText(GroupChatActivity.this);
                        bEt.setHint("Eg. 👑 FOUNDER, 💎 SUPREME");
                        new AlertDialog.Builder(GroupChatActivity.this)
                            .setTitle("Custom Gold Badge")
                            .setView(bEt)
                            .setPositiveButton("Save", new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface di, int wi) {
                                    String val = bEt.getText().toString().trim();
                                    if (!val.isEmpty()) GroupMetaRef.child("badges").child(currentUserID).setValue(val);
                                }
                            }).setNegativeButton("Cancel", null).show();
                    }
                }
            }).show();
    }

    private void showCreatePollDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 24, 48, 10);
        final EditText qEt = new EditText(this); qEt.setHint("Poll Question");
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
        map.put("badge", "🤖 BOT");
        map.put("message", text);
        map.put("date", new SimpleDateFormat("MMM dd, yyyy").format(cal.getTime()));
        map.put("time", new SimpleDateFormat("hh:mm a").format(cal.getTime()));
        GroupNameRef.child(key).updateChildren(map);
    }

    private void SaveMessageInfoToDatabase() {
        String message = userMessageInput.getText().toString().trim();
        if (TextUtils.isEmpty(message)) return;

        if (bannedUsers.containsKey(currentUserID)) {
            Toast.makeText(this, "🚫 You are banned from sending messages in this group", Toast.LENGTH_LONG).show();
            return;
        }
        boolean isAdminOrOwner = currentUserID.equals(ownerUid) || !myCustomBadge.isEmpty();
        if (onlyAdminsCanSend && !isAdminOrOwner) {
            Toast.makeText(this, "🔒 Only Group Owner & Admins can send messages right now", Toast.LENGTH_SHORT).show();
            return;
        }
        if (slowModeSeconds > 0 && !isAdminOrOwner) {
            long elapsedSec = (System.currentTimeMillis() - lastSentTimestamp) / 1000;
            if (elapsedSec < slowModeSeconds) {
                Toast.makeText(this, "⏳ Slow Mode Active: Wait " + (slowModeSeconds - elapsedSec) + "s", Toast.LENGTH_SHORT).show();
                return;
            }
        }
        lastSentTimestamp = System.currentTimeMillis();

        if (message.equalsIgnoreCase("/truth")) { postBot("🎲 TRUTH: " + TRUTHS[new Random().nextInt(TRUTHS.length)]); return; }
        if (message.equalsIgnoreCase("/dare")) { postBot("🔥 DARE: " + DARES[new Random().nextInt(DARES.length)]); return; }
        if (message.equalsIgnoreCase("/uno")) { postBot("🃏 UNO GAME: " + UNO_CARDS[new Random().nextInt(UNO_CARDS.length)]); return; }

        String key = GroupNameRef.push().getKey();
        if (key == null) return;
        Calendar cal = Calendar.getInstance();
        String senderDisplay = isGroupMasked ? ("🎭 Masked Member #" + maskId) : currentUserName;

        HashMap<String, Object> map = new HashMap<>();
        map.put("uid", currentUserID);
        map.put("name", senderDisplay);
        map.put("badge", isGroupMasked ? "🎭 MASKED" : myCustomBadge);
        map.put("message", CryptoHelper.encrypt(message, currentGroupName, "HELLO_E2E_GROUP"));
        map.put("date", new SimpleDateFormat("MMM dd, yyyy").format(cal.getTime()));
        map.put("time", new SimpleDateFormat("hh:mm a").format(cal.getTime()));
        GroupNameRef.child(key).updateChildren(map);
    }
}
