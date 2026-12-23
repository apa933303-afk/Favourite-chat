package com.github.markpairdha.whatsapp;

import android.app.ProgressDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.Continuation;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.OnProgressListener;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;
import com.squareup.picasso.Picasso;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import de.hdodenhof.circleimageview.CircleImageView;

public class ChatActivity extends AppCompatActivity {

    private String messageReceiverID, messageReceiverName, messageReceiverImage, messageSenderID;
    private TextView userName, userLastSeen;
    private CircleImageView userImage;
    private Toolbar ChatToolBar;
    private FirebaseAuth mAuth;
    private DatabaseReference RootRef;
    private ImageButton SendMessageButton, SendFilesButton;
    private EditText MessageInputText;

    private final List<Messages> messagesList = new ArrayList<>();
    private LinearLayoutManager linearLayoutManager;
    private MessageAdapter messageAdapter;
    private RecyclerView userMessagesList;

    private String saveCurrentTime, saveCurrentDate;
    private String checker = "", myUrl = "";
    private UploadTask uploadTask;
    private Uri fileUri;
    private ProgressDialog loadingBar;

    private int disappearSeconds = 0;
    private boolean isInvisibleInk = false;
    private boolean isVanishMode = false;
    private String chatIncognitoAlias = "";
    private final List<String> vanishKeys = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        mAuth = FirebaseAuth.getInstance();
        messageSenderID = (mAuth.getCurrentUser() != null ? mAuth.getCurrentUser().getUid() : "");
        RootRef = FirebaseDatabase.getInstance().getReference();

        android.os.Bundle ex = getIntent().getExtras();
        messageReceiverID = (ex != null && ex.get("visit_user_id") != null) ? ex.get("visit_user_id").toString() : "";
        messageReceiverName = (ex != null && ex.get("visit_user_name") != null) ? ex.get("visit_user_name").toString() : "Encrypted Contact";
        messageReceiverImage = (ex != null && ex.get("visit_user_image") != null) ? ex.get("visit_user_image").toString() : "default_image";
        if (messageReceiverID.isEmpty()) { finish(); return; }

        InitializeControllers();

        userName.setText(messageReceiverName);
        chatIncognitoAlias = getSharedPreferences("FavChatPrefs", MODE_PRIVATE).getString("alias_" + messageReceiverID, "");
        Picasso.get().load(messageReceiverImage).placeholder(R.drawable.profile_image).into(userImage);

        GhostWalkieHelper.listenIncomingWalkie(this, messageSenderID, messageReceiverID);
        RootRef.child("CallRooms").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                for (DataSnapshot room : snapshot.getChildren()) {
                    String callee = room.child("callee").getValue(String.class);
                    String caller = room.child("caller").getValue(String.class);
                    String status = room.child("status").getValue(String.class);
                    String cType = room.child("type").getValue(String.class);
                    if (messageSenderID.equals(callee) && "ringing".equals(status) && caller != null) {
                        Intent inc = new Intent(ChatActivity.this, EncryptedCallActivity.class);
                        inc.putExtra("my_uid", messageSenderID);
                        inc.putExtra("peer_uid", caller);
                        inc.putExtra("peer_name", messageReceiverName);
                        inc.putExtra("call_type", cType != null ? cType : "audio");
                        inc.putExtra("is_incoming", true);
                        startActivity(inc);
                        break;
                    }
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });

        SendMessageButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                SendMessage();
            }
        });

        SendFilesButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                AttachmentSheetHelper.showTelegramSheet(ChatActivity.this, new AttachmentSheetHelper.AttachmentCallback() {
                    @Override public void onOpenCamera() {
                        if (ContextCompat.checkSelfPermission(ChatActivity.this, android.Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                            ActivityCompat.requestPermissions(ChatActivity.this, new String[]{android.Manifest.permission.CAMERA}, 701);
                            return;
                        }
                        checker = "camera";
                        Intent camIntent = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
                        startActivityForResult(camIntent, 444);
                    }
                    @Override public void onPickImage() {
                        checker = "image";
                        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                        intent.setType("image/*");
                        startActivityForResult(Intent.createChooser(intent, "Select Encrypted Photo"), 443);
                    }
                    @Override public void onPickVideo() {
                        checker = "video";
                        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                        intent.setType("video/*");
                        startActivityForResult(Intent.createChooser(intent, "Select Encrypted Video"), 443);
                    }
                    @Override public void onRecordVoice() {
                        if (ContextCompat.checkSelfPermission(ChatActivity.this, android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                            ActivityCompat.requestPermissions(ChatActivity.this, new String[]{android.Manifest.permission.RECORD_AUDIO}, 301);
                        } else {
                            GhostWalkieHelper.toggleWalkieTalkie(ChatActivity.this, messageSenderID, messageReceiverID);
                        }
                    }
                    @Override public void onPickPdf() {
                        checker = "pdf";
                        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                        intent.setType("application/pdf");
                        startActivityForResult(Intent.createChooser(intent, "Select Encrypted Document"), 443);
                    }
                    @Override public void onSendEncryptedLink() {
                        final EditText linkEt = new EditText(ChatActivity.this);
                        linkEt.setHint("Paste https:// link to encrypt & send...");
                        new AlertDialog.Builder(ChatActivity.this)
                            .setTitle("🔗 Send Encrypted Link")
                            .setView(linkEt)
                            .setPositiveButton("Encrypt & Send", new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface d, int w) {
                                    String url = linkEt.getText().toString().trim();
                                    if (!url.isEmpty()) {
                                        MessageInputText.setText("🔗 " + url);
                                        SendMessage();
                                    }
                                }
                            }).setNegativeButton("Cancel", null).show();
                    }
                });
            }
        });

        DisplayLastSeen();

        RootRef.child("Messages").child(messageSenderID).child(messageReceiverID)
            .addChildEventListener(new ChildEventListener() {
                @Override
                public void onChildAdded(@NonNull DataSnapshot dataSnapshot, @Nullable String s) {
                    Messages messages = dataSnapshot.getValue(Messages.class);
                    if (messages != null) {
                        messagesList.add(messages);
                    int rLimit = getSharedPreferences("FavChatPrefs", MODE_PRIVATE).getInt("rolling_msg_limit", 500);
                    while (messagesList.size() > rLimit) {
                        Messages oldest = messagesList.remove(0);
                        if (oldest != null && oldest.getMessageID() != null) {
                            RootRef.child("Messages").child(messageSenderID).child(messageReceiverID).child(oldest.getMessageID()).removeValue();
                        }
                    }
                        messageAdapter.notifyDataSetChanged();
                        userMessagesList.smoothScrollToPosition(userMessagesList.getAdapter().getItemCount());
                    }
                }
                @Override public void onChildChanged(@NonNull DataSnapshot dataSnapshot, @Nullable String s) {}
                @Override public void onChildRemoved(@NonNull DataSnapshot dataSnapshot) {}
                @Override public void onChildMoved(@NonNull DataSnapshot dataSnapshot, @Nullable String s) {}
                @Override public void onCancelled(@NonNull DatabaseError databaseError) {}
            });
    }

    private void InitializeControllers() {
        ChatToolBar = findViewById(R.id.chat_toolbar);
        setSupportActionBar(ChatToolBar);

        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
            actionBar.setDisplayShowCustomEnabled(true);

            LayoutInflater layoutInflater = (LayoutInflater) this.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
            View actionBarView = layoutInflater.inflate(R.layout.custom_chat_bar, null);
            actionBar.setCustomView(actionBarView);
        }

        userName = findViewById(R.id.custom_profile_name);
        userLastSeen = findViewById(R.id.custom_user_last_seen);
        userImage = findViewById(R.id.custom_profile_image);

        View titleArea = findViewById(R.id.custom_profile_name);
        if (titleArea != null) {
            titleArea.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showChatSuperPowersDialog();
                }
            });
        }

        View topAudio = findViewById(R.id.btn_top_audio_call);
        if (topAudio != null) topAudio.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent callIntent = new Intent(ChatActivity.this, EncryptedCallActivity.class);
                callIntent.putExtra("my_uid", messageSenderID);
                callIntent.putExtra("peer_uid", messageReceiverID);
                callIntent.putExtra("peer_name", messageReceiverName);
                callIntent.putExtra("call_type", "audio");
                callIntent.putExtra("is_incoming", false);
                startActivity(callIntent);
            }
        });
        View topVideo = findViewById(R.id.btn_top_video_call);
        if (topVideo != null) topVideo.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent callIntent = new Intent(ChatActivity.this, EncryptedCallActivity.class);
                callIntent.putExtra("my_uid", messageSenderID);
                callIntent.putExtra("peer_uid", messageReceiverID);
                callIntent.putExtra("peer_name", messageReceiverName);
                callIntent.putExtra("call_type", "video");
                callIntent.putExtra("is_incoming", false);
                startActivity(callIntent);
            }
        });
        View topPowers = findViewById(R.id.btn_top_super_powers);
        if (topPowers != null) topPowers.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                android.widget.PopupMenu pm = new android.widget.PopupMenu(ChatActivity.this, v);
                pm.getMenu().add(0, 1, 0, "⚡ Chat Super Powers (Timer, Ink, Alias)");
                pm.getMenu().add(0, 3, 2, "🔍 Search in Chat");
                pm.getMenu().add(0, 4, 3, "🧹 Clear History");
                pm.getMenu().add(0, 5, 4, "🗑️ Delete Chat");
                        pm.getMenu().add(0, 6, 5, "🚫 Block & Report User");
                pm.setOnMenuItemClickListener(new android.widget.PopupMenu.OnMenuItemClickListener() {
                    @Override public boolean onMenuItemClick(android.view.MenuItem item) {
                        int id = item.getItemId();
                        if (id == 1) showChatSuperPowersDialog();
                        else if (id == 3) {
                            final EditText sEt = new EditText(ChatActivity.this);
                            sEt.setHint("Type word to search in chat...");
                            new AlertDialog.Builder(ChatActivity.this)
                                .setTitle("🔍 Search Messages")
                                .setView(sEt)
                                .setPositiveButton("Find", new DialogInterface.OnClickListener() {
                                    @Override public void onClick(DialogInterface d, int w) {
                                        String q = sEt.getText().toString().trim().toLowerCase();
                                        for (int idx = 0; idx < messagesList.size(); idx++) {
                                            String dec = CryptoHelper.decrypt(messagesList.get(idx).getMessage(), messageSenderID, messageReceiverID);
                                            if (dec.toLowerCase().contains(q)) {
                                                userMessagesList.smoothScrollToPosition(idx);
                                                Toast.makeText(ChatActivity.this, "✅ Found message #" + (idx + 1), Toast.LENGTH_SHORT).show();
                                                return;
                                            }
                                        }
                                        Toast.makeText(ChatActivity.this, "No matching message found", Toast.LENGTH_SHORT).show();
                                    }
                                }).setNegativeButton("Cancel", null).show();
                        }
                        else if (id == 4) {
                            RootRef.child("Messages").child(messageSenderID).child(messageReceiverID).removeValue();
                            messagesList.clear(); messageAdapter.notifyDataSetChanged();
                            Toast.makeText(ChatActivity.this, "🧹 History Cleared", Toast.LENGTH_SHORT).show();
                        } else if (id == 5) {
                            RootRef.child("Messages").child(messageSenderID).child(messageReceiverID).removeValue();
                            RootRef.child("Contacts").child(messageSenderID).child(messageReceiverID).removeValue();
                            Toast.makeText(ChatActivity.this, "🗑️ Chat Deleted", Toast.LENGTH_SHORT).show();
                            finish();
                        }
                        return true;
                    }
                });
                pm.show();
            }
        });
        View mSplit = findViewById(R.id.magic_split);
        if (mSplit != null) mSplit.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                SplitExpenseHelper.showSplitDialog(ChatActivity.this, messageReceiverName, new SplitExpenseHelper.OnExpenseReadyListener() {
                    @Override public void onExpenseFormatted(String card) {
                        MessageInputText.setText(card);
                        SendMessage();
                    }
                });
            }
        });
        View mWalkie = findViewById(R.id.magic_walkie);
        if (mWalkie != null) mWalkie.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (ContextCompat.checkSelfPermission(ChatActivity.this, android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(ChatActivity.this, new String[]{android.Manifest.permission.RECORD_AUDIO}, 301);
                } else {
                    GhostWalkieHelper.toggleWalkieTalkie(ChatActivity.this, messageSenderID, messageReceiverID);
                }
            }
        });
        View mInk = findViewById(R.id.magic_ink);
        if (mInk != null) mInk.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                isInvisibleInk = !isInvisibleInk;
                Toast.makeText(ChatActivity.this, isInvisibleInk ? "Invisible Ink ON!" : "Invisible Ink OFF", Toast.LENGTH_SHORT).show();
            }
        });
        View mTimer = findViewById(R.id.magic_timer);
        if (mTimer != null) mTimer.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                disappearSeconds = (disappearSeconds == 0) ? 10 : 0;
                Toast.makeText(ChatActivity.this, disappearSeconds > 0 ? "⏱ 10s Self-Destruct ON!" : "Timer OFF", Toast.LENGTH_SHORT).show();
            }
        });
        View mCheck = findViewById(R.id.magic_checklist);
        if (mCheck != null) mCheck.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                MessageInputText.setText("SHARED CHECKLIST:\n☐ ");
                MessageInputText.setSelection(MessageInputText.getText().length());
            }
        });
        View mAi = findViewById(R.id.magic_ai);
        if (mAi != null) mAi.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                MessageInputText.setText("@ai password");
                MessageInputText.setSelection(MessageInputText.getText().length());
            }
        });
        SendMessageButton = findViewById(R.id.send_message_btn);
        View chatRoot = findViewById(R.id.chat_root_layout);
        if (chatRoot != null) chatRoot.setBackgroundColor(0xFFF2F2F7);

        final TextView trBar = findViewById(R.id.chat_translate_bar);
        if (trBar != null) {
            trBar.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    boolean active = trBar.getText().toString().contains("ON");
                    trBar.setText(active ? "🌐 Translate Messages (Tap to Toggle Hindi / English)" : "🌐 Auto-Translate: ON (Hindi ⇄ English Active)");
                    Toast.makeText(ChatActivity.this, active ? "Translate OFF" : "🌐 Smart Translate ON!", Toast.LENGTH_SHORT).show();
                }
            });
        }

        if (ThemeManagerHelper.isSendWithEnter(this)) {
            MessageInputText.setOnEditorActionListener(new TextView.OnEditorActionListener() {
                @Override
                public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                    SendMessage();
                    return true;
                }
            });
        }
        SendFilesButton = findViewById(R.id.send_files_btn);
        MessageInputText = findViewById(R.id.input_message);

        messageAdapter = new MessageAdapter(messagesList);
        userMessagesList = findViewById(R.id.private_messages_list_of_users);
        linearLayoutManager = new LinearLayoutManager(this);
        userMessagesList.setLayoutManager(linearLayoutManager);
        userMessagesList.setAdapter(messageAdapter);

        loadingBar = new ProgressDialog(this);

        Calendar calendar = Calendar.getInstance();
        saveCurrentDate = new SimpleDateFormat("MMM dd, yyyy").format(calendar.getTime());
        saveCurrentTime = new SimpleDateFormat("hh:mm a").format(calendar.getTime());
    }

    private void showChatSuperPowersDialog() {
        CharSequence[] opts = {
            "Encrypted Audio Call",
                        "⏱ Set Disappearing Timer (1s-24h)",
            isInvisibleInk ? "Turn OFF Invisible Ink" : "Turn ON Invisible Ink (Apple Style)",
            isVanishMode ? "Turn OFF Vanish Mode" : "Turn ON Vanish Mode (Messenger Style)",
            "Hello Incognito Alias",
            "Schedule Secret Message (15s)",
            "Shared Encrypted Checklist (To-Do)",
            "Apple Safety Check-In (15m Travel Alert)",
            "Send Silent Message (No Sound)"
        };
        new AlertDialog.Builder(ChatActivity.this)
            .setTitle("Hello Messenger • Chat Controls")
            .setItems(opts, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int w) {
                    if (w == 0 || w == 1) {
                        Intent callIntent = new Intent(ChatActivity.this, EncryptedCallActivity.class);
                        callIntent.putExtra("my_uid", messageSenderID);
                        callIntent.putExtra("peer_uid", messageReceiverID);
                        callIntent.putExtra("peer_name", messageReceiverName);
                        callIntent.putExtra("call_type", w == 1 ? "video" : "audio");
                        callIntent.putExtra("is_incoming", false);
                        startActivity(callIntent);
                    } else if (w == 2) {
                        final String[] labels = {"Off", "1 Second", "5 Seconds", "10 Seconds", "1 Minute", "1 Hour", "24 Hours"};
                        final int[] secs = {0, 1, 5, 10, 60, 3600, 86400};
                        new AlertDialog.Builder(ChatActivity.this)
                            .setTitle("Disappearing Timer")
                            .setItems(labels, new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface di, int idx) {
                                    disappearSeconds = secs[idx];
                                    Toast.makeText(ChatActivity.this, "Timer: " + labels[idx], Toast.LENGTH_SHORT).show();
                                }
                            }).show();
                    } else if (w == 3) {
                        isInvisibleInk = !isInvisibleInk;
                        Toast.makeText(ChatActivity.this, isInvisibleInk ? "Invisible Ink ON!" : "Invisible Ink OFF", Toast.LENGTH_SHORT).show();
                    } else if (w == 4) {
                        isVanishMode = !isVanishMode;
                        Toast.makeText(ChatActivity.this, isVanishMode ? "Vanish Mode ON!" : "Vanish Mode OFF", Toast.LENGTH_SHORT).show();
                    } else if (w == 5) {
                        final EditText aliasInput = new EditText(ChatActivity.this);
                        aliasInput.setHint("Eg. Shadow_IN (Empty = Real Name)");
                        aliasInput.setText(chatIncognitoAlias);
                        new AlertDialog.Builder(ChatActivity.this)
                            .setTitle("Hello Messenger • Per-Chat Alias")
                            .setView(aliasInput)
                            .setPositiveButton("Apply", new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface di, int whichBtn) {
                                    chatIncognitoAlias = aliasInput.getText().toString().trim();
                                    getSharedPreferences("FavChatPrefs", MODE_PRIVATE).edit()
                                        .putString("alias_" + messageReceiverID, chatIncognitoAlias).apply();
                                    Toast.makeText(ChatActivity.this, chatIncognitoAlias.isEmpty() ? "Real Name Restored" : "Alias: " + chatIncognitoAlias, Toast.LENGTH_SHORT).show();
                                }
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                    } else if (w == 6) {
                        final String draft = MessageInputText.getText().toString().trim();
                        if (TextUtils.isEmpty(draft)) {
                            Toast.makeText(ChatActivity.this, "पहले नीचे मैसेज टाइप करें!", Toast.LENGTH_SHORT).show();
                        } else {
                            MessageInputText.setText("");
                            Toast.makeText(ChatActivity.this, "Scheduled! 15 सेकंड में अपने आप डिलीवर होगा", Toast.LENGTH_LONG).show();
                            new Handler().postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    MessageInputText.setText("[Scheduled] " + draft);
                                    SendMessage();
                                }
                            }, 15000);
                        }
                    } else if (w == 7) {
                        final EditText todoEt = new EditText(ChatActivity.this);
                        todoEt.setHint("Eg. 1. Ticket book, 2. Hotel confirm");
                        new AlertDialog.Builder(ChatActivity.this)
                            .setTitle("Send Shared Encrypted Checklist")
                            .setView(todoEt)
                            .setPositiveButton("Send Checklist", new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface di, int whichBtn) {
                                    String item = todoEt.getText().toString().trim();
                                    if (!TextUtils.isEmpty(item)) {
                                        MessageInputText.setText("SHARED CHECKLIST:\n☐ " + item);
                                        SendMessage();
                                    }
                                }
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                    } else if (w == 8) {
                        MessageInputText.setText("APPLE SAFETY CHECK-IN STARTED (15 Mins):\n📍 I am travelling safely. Will check-in within 15 mins!");
                        SendMessage();
                        new Handler().postDelayed(new Runnable() {
                            @Override public void run() {
                                Toast.makeText(ChatActivity.this, "Safety Check-In Reminder: Confirm you reached safely!", Toast.LENGTH_LONG).show();
                            }
                        }, 15000);
                    } else if (w == 9) {
                        String draft = MessageInputText.getText().toString().trim();
                        if (!TextUtils.isEmpty(draft)) {
                            MessageInputText.setText("[Silent] " + draft);
                            SendMessage();
                        } else {
                            Toast.makeText(ChatActivity.this, "पहले नीचे मैसेज लिखें फिर Silent चुनें!", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
            }).show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 444 && resultCode == RESULT_OK && data != null && data.getExtras() != null) {
            android.graphics.Bitmap photo = (android.graphics.Bitmap) data.getExtras().get("data");
            if (photo != null) {
                android.graphics.Bitmap cleanBmp = photo.copy(android.graphics.Bitmap.Config.ARGB_8888, false);
                java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                cleanBmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 78, baos);
                String b64 = "BASE64:" + android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP);
                String messageSenderRef = "Messages/" + messageSenderID + "/" + messageReceiverID;
                String messageReceiverRef = "Messages/" + messageReceiverID + "/" + messageSenderID;
                String messagePushID = RootRef.child("Messages").child(messageSenderID).child(messageReceiverID).push().getKey();

                Map<String, Object> messageTextBody = new HashMap<>();
                messageTextBody.put("message", ClientMediaEncryptor.wrapAndEncryptMedia(b64, messageSenderID, messageReceiverID));
                messageTextBody.put("name", "camera.jpg");
                messageTextBody.put("type", "image");
                messageTextBody.put("from", messageSenderID);
                messageTextBody.put("to", messageReceiverID);
                messageTextBody.put("messageID", messagePushID);
                messageTextBody.put("time", saveCurrentTime);
                messageTextBody.put("date", saveCurrentDate);

                Map<String, Object> details = new HashMap<>();
                details.put(messageSenderRef + "/" + messagePushID, messageTextBody);
                details.put(messageReceiverRef + "/" + messagePushID, messageTextBody);
                RootRef.updateChildren(details);
                return;
            }
        }
        if (requestCode == 443 && resultCode == RESULT_OK && data != null && data.getData() != null) {
            loadingBar.setTitle("Sending File");
            loadingBar.setMessage("Please wait, encrypting & sending...");
            loadingBar.setCanceledOnTouchOutside(false);
            loadingBar.show();

            fileUri = ImageCompressorHelper.compressToCache(this, data.getData());

            final String messageSenderRef = "Messages/" + messageSenderID + "/" + messageReceiverID;
            final String messageReceiverRef = "Messages/" + messageReceiverID + "/" + messageSenderID;
            DatabaseReference userMessageKeyRef = RootRef.child("Messages")
                .child(messageSenderID).child(messageReceiverID).push();
            final String messagePushID = userMessageKeyRef.getKey();
            if (isVanishMode && messagePushID != null) vanishKeys.add(messagePushID);

            if (checker.equals("image") || checker.equals("view_once")) {
                try {
                    java.io.InputStream is = getContentResolver().openInputStream(fileUri);
                    android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeStream(is);
                    if (bmp != null) {
                        int maxW = 640;
                        if (bmp.getWidth() > maxW) {
                            int nh = (int) (bmp.getHeight() * ((float) maxW / bmp.getWidth()));
                            bmp = android.graphics.Bitmap.createScaledBitmap(bmp, maxW, nh, true);
                        }
                        java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                        bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 70, baos);
                        String b64 = "BASE64:" + android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP);

                        Map<String, Object> messageTextBody = new HashMap<>();
                        messageTextBody.put("message", ClientMediaEncryptor.wrapAndEncryptMedia(b64, messageSenderID, messageReceiverID));
                        messageTextBody.put("name", "photo.jpg");
                        messageTextBody.put("type", checker);
                        messageTextBody.put("from", messageSenderID);
                        messageTextBody.put("to", messageReceiverID);
                        messageTextBody.put("messageID", messagePushID);
                        messageTextBody.put("time", saveCurrentTime);
                        messageTextBody.put("date", saveCurrentDate);

                        Map<String, Object> messageBodyDetails = new HashMap<>();
                        messageBodyDetails.put(messageSenderRef + "/" + messagePushID, messageTextBody);
                        messageBodyDetails.put(messageReceiverRef + "/" + messagePushID, messageTextBody);
                        RootRef.updateChildren(messageBodyDetails);
                    }
                } catch (Exception ignored) {}
                loadingBar.dismiss();
                return;
            }
            if (!checker.equals("image") && !checker.equals("view_once")) {
                StorageReference storageReference = FirebaseStorage.getInstance().getReference().child("Document Files");
                final StorageReference filePath = storageReference.child(messagePushID + "." + checker);

                filePath.putFile(fileUri).addOnCompleteListener(new OnCompleteListener<UploadTask.TaskSnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<UploadTask.TaskSnapshot> task) {
                        if (task.isSuccessful()) {
                            filePath.getDownloadUrl().addOnCompleteListener(new OnCompleteListener<Uri>() {
                                @Override
                                public void onComplete(@NonNull Task<Uri> urlTask) {
                                    loadingBar.dismiss();
                                    if (urlTask.isSuccessful() && urlTask.getResult() != null) {
                                        myUrl = urlTask.getResult().toString();
                                        Map<String, Object> messageTextBody = new HashMap<>();
                                        messageTextBody.put("message", myUrl);
                                        messageTextBody.put("name", fileUri.getLastPathSegment());
                                        messageTextBody.put("type", checker);
                                        messageTextBody.put("from", messageSenderID);
                                        messageTextBody.put("to", messageReceiverID);
                                        messageTextBody.put("messageID", messagePushID);
                                        messageTextBody.put("time", saveCurrentTime);
                                        messageTextBody.put("date", saveCurrentDate);
                                        if (!chatIncognitoAlias.isEmpty()) messageTextBody.put("senderAlias", chatIncognitoAlias);
                                        if (disappearSeconds > 0) messageTextBody.put("expireAt", System.currentTimeMillis() + (disappearSeconds * 1000L));

                                        Map<String, Object> messageBodyDetails = new HashMap<>();
                                        messageBodyDetails.put(messageSenderRef + "/" + messagePushID, messageTextBody);
                                        messageBodyDetails.put(messageReceiverRef + "/" + messagePushID, messageTextBody);
                                        RootRef.updateChildren(messageBodyDetails);
                                    }
                                }
                            });
                        } else {
                            loadingBar.dismiss();
                            Toast.makeText(ChatActivity.this, "Upload Failed", Toast.LENGTH_SHORT).show();
                        }
                    }
                }).addOnProgressListener(new OnProgressListener<UploadTask.TaskSnapshot>() {
                    @Override
                    public void onProgress(@NonNull UploadTask.TaskSnapshot taskSnapshot) {
                        double p = (100.0 * taskSnapshot.getBytesTransferred()) / taskSnapshot.getTotalByteCount();
                        loadingBar.setMessage((int) p + " % Uploading...");
                    }
                });
            } else {
                StorageReference storageReference = FirebaseStorage.getInstance().getReference().child("Image Files");
                final StorageReference filePath = storageReference.child(messagePushID + ".jpg");
                uploadTask = filePath.putFile(fileUri);

                uploadTask.continueWithTask(new Continuation() {
                    @Override
                    public Object then(@NonNull Task task) throws Exception {
                        if (!task.isSuccessful()) throw task.getException();
                        return filePath.getDownloadUrl();
                    }
                }).addOnCompleteListener(new OnCompleteListener<Uri>() {
                    @Override
                    public void onComplete(@NonNull Task<Uri> task) {
                        loadingBar.dismiss();
                        if (task.isSuccessful() && task.getResult() != null) {
                            myUrl = task.getResult().toString();
                            Map<String, Object> messageTextBody = new HashMap<>();
                            messageTextBody.put("message", myUrl);
                            messageTextBody.put("name", fileUri.getLastPathSegment());
                            messageTextBody.put("type", checker);
                            messageTextBody.put("from", messageSenderID);
                            messageTextBody.put("to", messageReceiverID);
                            messageTextBody.put("messageID", messagePushID);
                            messageTextBody.put("time", saveCurrentTime);
                            messageTextBody.put("date", saveCurrentDate);
                            if (!chatIncognitoAlias.isEmpty()) messageTextBody.put("senderAlias", chatIncognitoAlias);
                            if (disappearSeconds > 0) messageTextBody.put("expireAt", System.currentTimeMillis() + (disappearSeconds * 1000L));

                            Map<String, Object> messageBodyDetails = new HashMap<>();
                            messageBodyDetails.put(messageSenderRef + "/" + messagePushID, messageTextBody);
                            messageBodyDetails.put(messageReceiverRef + "/" + messagePushID, messageTextBody);
                            RootRef.updateChildren(messageBodyDetails);
                        }
                    }
                });
            }
        }
    }

    private void DisplayLastSeen() {
        RootRef.child("Users").child(messageReceiverID)
            .addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    if (dataSnapshot.child("userState").hasChild("state")) {
                        String state = dataSnapshot.child("userState").child("state").getValue().toString();
                        String date = dataSnapshot.child("userState").child("date").getValue().toString();
                        String time = dataSnapshot.child("userState").child("time").getValue().toString();
                        if (state.equals("online")) {
                                    String currentFingerprint = CryptoHelper.computeSafetyFingerprint(messageSenderID, messageReceiverID);
        userLastSeen.setText("E2EE • Key: " + currentFingerprint);
        android.content.SharedPreferences keyPrefs = getSharedPreferences("HelloKeyPins", MODE_PRIVATE);
        String savedPin = keyPrefs.getString("pin_" + messageReceiverID, "");
        if (savedPin.isEmpty()) {
            keyPrefs.edit().putString("pin_" + messageReceiverID, currentFingerprint).apply();
        } else if (!savedPin.equals(currentFingerprint)) {
            keyPrefs.edit().putString("pin_" + messageReceiverID, currentFingerprint).apply();
            new AlertDialog.Builder(ChatActivity.this)
                .setTitle("⚠️ Security Key Changed (MITM Check)")
                .setMessage("Your contact's cryptographic session key has changed (New Key: " + currentFingerprint + "). Verify via One-Time QR before sharing sensitive information.")
                .setPositiveButton("Verified & Continue", null)
                .show();
        }
                        } else {
                            userLastSeen.setText("Last Seen: " + date + " " + time);
                        }
                    } else {
                        userLastSeen.setText("E2EE • Key: " + CryptoHelper.computeSafetyFingerprint(messageSenderID, messageReceiverID));
                    }
                }
                @Override public void onCancelled(@NonNull DatabaseError databaseError) {}
            });
    }

    private void SendMessage() {
        String messageText = MessageInputText.getText().toString();
        if (TextUtils.isEmpty(messageText)) {
            Toast.makeText(this, "First write your message...", Toast.LENGTH_SHORT).show();
            return;
        }

        if (HelloAIAssistant.isSuspiciousLink(messageText)) {
            Toast.makeText(this, "⚠️ Hello AI Shield: Dangerous / Phishing Link Blocked!", Toast.LENGTH_LONG).show();
            return;
        }

        String aiReply = HelloAIAssistant.processAICommand(messageText);
        if (aiReply != null) {
            messageText = aiReply;
        }

        String low = messageText.toLowerCase();
        if (low.contains("birthday") || low.contains("congrats") || low.contains("jai hind") || low.contains("congratulations")) {
            Toast.makeText(this, "🎆✨🎉 CELEBRATION MODE TRIGGERED! 🎉✨🎆", Toast.LENGTH_LONG).show();
        }

        String messageSenderRef = "Messages/" + messageSenderID + "/" + messageReceiverID;
        String messageReceiverRef = "Messages/" + messageReceiverID + "/" + messageSenderID;

        DatabaseReference userMessageKeyRef = RootRef.child("Messages")
            .child(messageSenderID).child(messageReceiverID).push();
        String messagePushID = userMessageKeyRef.getKey();
        if (isVanishMode && messagePushID != null) vanishKeys.add(messagePushID);

        String encryptedText = CryptoHelper.encrypt(messageText, messageSenderID, messageReceiverID);

        Map<String, Object> messageTextBody = new HashMap<>();
        messageTextBody.put("message", encryptedText);
        messageTextBody.put("type", "text");
        messageTextBody.put("from", messageSenderID);
        messageTextBody.put("to", messageReceiverID);
        messageTextBody.put("messageID", messagePushID);
        messageTextBody.put("time", saveCurrentTime);
        messageTextBody.put("date", saveCurrentDate);
        if (!chatIncognitoAlias.isEmpty()) messageTextBody.put("senderAlias", chatIncognitoAlias);
        if (isInvisibleInk) messageTextBody.put("invisible", true);
        if (disappearSeconds > 0) messageTextBody.put("expireAt", System.currentTimeMillis() + (disappearSeconds * 1000L));

        Map<String, Object> messageBodyDetails = new HashMap<>();
        messageBodyDetails.put(messageSenderRef + "/" + messagePushID, messageTextBody);
        messageBodyDetails.put(messageReceiverRef + "/" + messagePushID, messageTextBody);

        RootRef.updateChildren(messageBodyDetails);
        MessageInputText.setText("");
    }

    @Override
    protected void onResume() {
        super.onResume();
        View chatRoot = findViewById(R.id.chat_root_layout);
        if (chatRoot != null) chatRoot.setBackgroundColor(0xFFF2F2F7);
        if (messageAdapter != null) messageAdapter.notifyDataSetChanged();

        final TextView trBar = findViewById(R.id.chat_translate_bar);
        if (trBar != null) {
            if (EncryptedCallActivity.isCallMinimized) {
                trBar.setBackgroundColor(0xFF2E7D32);
                trBar.setTextColor(0xFFFFFFFF);
                trBar.setText("🟢 Active Encrypted Call in Background • Tap to Return");
                trBar.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        EncryptedCallActivity.isCallMinimized = false;
                        Intent ret = new Intent(ChatActivity.this, EncryptedCallActivity.class);
                        ret.putExtra("my_uid", messageSenderID);
                        ret.putExtra("peer_uid", messageReceiverID);
                        ret.putExtra("peer_name", messageReceiverName);
                        ret.putExtra("call_type", "audio");
                        ret.putExtra("is_incoming", true);
                        startActivity(ret);
                    }
                });
            } else {
                trBar.setBackgroundColor(0xFFFFF8E1);
                trBar.setTextColor(0xFF3E2723);
                trBar.setText("🌐 Translate Messages (Tap to Toggle Hindi / English)");
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isVanishMode && !vanishKeys.isEmpty()) {
            for (String k : vanishKeys) {
                RootRef.child("Messages").child(messageSenderID).child(messageReceiverID).child(k).removeValue();
                RootRef.child("Messages").child(messageReceiverID).child(messageSenderID).child(k).removeValue();
            }
        }
    }
}