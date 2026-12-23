package com.github.markpairdha.whatsapp;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.app.ProgressDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.auth.api.signin.internal.Storage;
import com.google.android.gms.tasks.Continuation;
import com.google.android.gms.tasks.OnCanceledListener;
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
import com.google.firebase.storage.StorageTask;
import com.google.firebase.storage.UploadTask;
import com.squareup.picasso.Picasso;


import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import de.hdodenhof.circleimageview.CircleImageView;

public class ChatActivity extends AppCompatActivity
{  private String messageReceiverID, messageReceiverName, messageReceiverImage, messageSenderID;
    private long disappearSeconds = 0;
    private boolean isInvisibleInk = false;
    private boolean isVanishMode = false;
    private String chatIncognitoAlias = "";
    private java.util.List<String> vanishKeys = new java.util.ArrayList<>();
    private android.os.Handler cleanupHandler = new android.os.Handler();
    private Runnable cleanupRunnable;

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

    private ProgressDialog loadingBar;


    private String saveCurrentTime, saveCurrentDate;
    private String checker = "",myUrl="";
    private Uri fileUri;
    private StorageTask uploadTask;
    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        mAuth = FirebaseAuth.getInstance();
        messageSenderID = (mAuth.getCurrentUser() != null ? mAuth.getCurrentUser().getUid() : "");
        RootRef = FirebaseDatabase.getInstance().getReference();


        messageReceiverID = getIntent().getExtras().get("visit_user_id").toString();
        messageReceiverName = getIntent().getExtras().get("visit_user_name").toString();
        messageReceiverImage = getIntent().getExtras().get("visit_image").toString();


        IntializeControllers();


                userName.setText(messageReceiverName);
        GhostWalkieHelper.listenIncomingWalkie(this, messageSenderID, messageReceiverID);
        chatIncognitoAlias = getSharedPreferences("FavChatPrefs", MODE_PRIVATE).getString("alias_" + messageReceiverID, "");
        userLastSeen.setText("⏱ Timer: Off | ✨ Ink: Off");
        userLastSeen.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                CharSequence[] opts = {
                    "⏱ Set Disappearing Timer (1s-24h)",
                    isInvisibleInk ? "✨ Turn OFF Invisible Ink" : "✨ Turn ON Invisible Ink (Apple Style)",
                    isVanishMode ? "👻 Turn OFF Vanish Mode" : "👻 Turn ON Vanish Mode (Messenger Style)",
                    "🎭 Hello Incognito Alias (This Chat Only)"
                };
                new AlertDialog.Builder(ChatActivity.this)
                    .setTitle("Secret Chat Controls")
                    .setItems(opts, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            if (w == 0) {
                                showDisappearTimerDialog();
                            } else if (w == 1) {
                                isInvisibleInk = !isInvisibleInk;
                                userLastSeen.setText((isVanishMode ? "👻 VANISH MODE" : "⏱ Timer") + (isInvisibleInk ? " | ✨ Ink: ON" : " | ✨ Ink: Off"));
                                Toast.makeText(ChatActivity.this, isInvisibleInk ? "✨ Apple Invisible Ink ON!" : "Invisible Ink OFF", Toast.LENGTH_SHORT).show();
                            } else if (w == 2) {
                                isVanishMode = !isVanishMode;
                                View rootChat = findViewById(R.id.private_messages_list_of_users);
                                if (rootChat != null && rootChat.getParent() instanceof View) {
                                    ((View) rootChat.getParent()).setBackgroundColor(isVanishMode ? 0xFF0B141A : 0xFFE7EFEA);
                                }
                                userLastSeen.setText(isVanishMode ? "👻 VANISH MODE ON (Auto-wipe on exit)" : "⏱ Timer: Off | ✨ Ink: Off");
                                Toast.makeText(ChatActivity.this, isVanishMode ? "👻 Vanish Mode ON! Chats wipe on exit." : "Vanish Mode OFF", Toast.LENGTH_SHORT).show();
                            } else if (w == 3) {
                                final EditText aliasInput = new EditText(ChatActivity.this);
                                aliasInput.setHint("Eg. Shadow_IN (Leave empty for Real Name)");
                                aliasInput.setText(chatIncognitoAlias);
                                new AlertDialog.Builder(ChatActivity.this)
                                    .setTitle("Hello Messenger • Per-Chat Alias")
                                    .setView(aliasInput)
                                    .setPositiveButton("Apply", new DialogInterface.OnClickListener() {
                                        @Override public void onClick(DialogInterface di, int whichBtn) {
                                            chatIncognitoAlias = aliasInput.getText().toString().trim();
                                            getSharedPreferences("FavChatPrefs", MODE_PRIVATE).edit()
                                                .putString("alias_" + messageReceiverID, chatIncognitoAlias).apply();
                                            Toast.makeText(ChatActivity.this, chatIncognitoAlias.isEmpty() ? "Real Name Restored" : "🎭 Incognito: " + chatIncognitoAlias, Toast.LENGTH_SHORT).show();
                                        }
                                    })
                                    .setNegativeButton("Cancel", null)
                                    .show();
                            }                            } else if (w == 6) {
                                if (androidx.core.content.ContextCompat.checkSelfPermission(ChatActivity.this, android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                    androidx.core.app.ActivityCompat.requestPermissions(ChatActivity.this, new String[]{android.Manifest.permission.RECORD_AUDIO}, 301);
                                } else {
                                    GhostWalkieHelper.toggleWalkieTalkie(ChatActivity.this, messageSenderID, messageReceiverID);
                                }
                            }                            } else if (w == 7 || w == 8) {
                                android.content.Intent callIntent = new android.content.Intent(ChatActivity.this, EncryptedCallActivity.class);
                                callIntent.putExtra("my_uid", messageSenderID);
                                callIntent.putExtra("peer_uid", messageReceiverID);
                                callIntent.putExtra("peer_name", messageReceiverName);
                                callIntent.putExtra("call_type", w == 8 ? "video" : "audio");
                                callIntent.putExtra("is_incoming", false);
                                startActivity(callIntent);
                            } else if (w == 4) {
                                final String draft = MessageInputText.getText().toString().trim();
                                if (TextUtils.isEmpty(draft)) {
                                    Toast.makeText(ChatActivity.this, "पहले नीचे मैसेज टाइप करें!", Toast.LENGTH_SHORT).show();
                                } else {
                                    MessageInputText.setText("");
                                    Toast.makeText(ChatActivity.this, "⏰ Scheduled! 15 सेकंड में अपने आप डिलीवर होगा", Toast.LENGTH_LONG).show();
                                    new android.os.Handler().postDelayed(new Runnable() {
                                        @Override public void run() {
                                            MessageInputText.setText("⏰ [Scheduled] " + draft);
                                            SendMessage();
                                        }
                                    }, 15000);
                                }
                            } else if (w == 5) {
                                final EditText todoEt = new EditText(ChatActivity.this);
                                todoEt.setHint("Eg. 1. Ticket book, 2. Hotel confirm");
                                new AlertDialog.Builder(ChatActivity.this)
                                    .setTitle("☑️ Send Shared Encrypted Checklist")
                                    .setView(todoEt)
                                    .setPositiveButton("Send Checklist", new DialogInterface.OnClickListener() {
                                        @Override public void onClick(DialogInterface d, int whichBtn) {
                                            String item = todoEt.getText().toString().trim();
                                            if (!TextUtils.isEmpty(item)) {
                                                MessageInputText.setText("☑️ SHARED CHECKLIST:\n☐ " + item);
                                                SendMessage();
                                            }
                                        }
                                    })
                                    .setNegativeButton("Cancel", null)
                                    .show();
                            }                            } else if (w == 6) {
                                if (androidx.core.content.ContextCompat.checkSelfPermission(ChatActivity.this, android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                    androidx.core.app.ActivityCompat.requestPermissions(ChatActivity.this, new String[]{android.Manifest.permission.RECORD_AUDIO}, 301);
                                } else {
                                    GhostWalkieHelper.toggleWalkieTalkie(ChatActivity.this, messageSenderID, messageReceiverID);
                                }
                            }                            } else if (w == 7 || w == 8) {
                                android.content.Intent callIntent = new android.content.Intent(ChatActivity.this, EncryptedCallActivity.class);
                                callIntent.putExtra("my_uid", messageSenderID);
                                callIntent.putExtra("peer_uid", messageReceiverID);
                                callIntent.putExtra("peer_name", messageReceiverName);
                                callIntent.putExtra("call_type", w == 8 ? "video" : "audio");
                                callIntent.putExtra("is_incoming", false);
                                startActivity(callIntent);
                            }
                        }
                    }).show();
            }
        });
        startAutoCleanEngine();
        Picasso.get().load(messageReceiverImage).placeholder(R.drawable.profile_image).into(userImage);

        SendMessageButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                SendMessage();
            }
        });
        DisplayLastSeen();
        SendFilesButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                CharSequence options[] = new CharSequence[]
                        {
                               "👁️ View Once Secret Photo",
                               "🎙️ Voice Note (Quick Audio)",
                               "Images",
                               "Pdf Files",
                               "MS Word Files"
                        };
                AlertDialog.Builder builder = new AlertDialog.Builder(ChatActivity.this);
                builder.setTitle("Select the File");
                builder.setItems(options, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int i) {
                        if(i==0)
                        {
                            if (androidx.core.content.ContextCompat.checkSelfPermission(ChatActivity.this, android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                androidx.core.app.ActivityCompat.requestPermissions(ChatActivity.this, new String[]{android.Manifest.permission.RECORD_AUDIO}, 201);
                                return;
                            }
                            Toast.makeText(ChatActivity.this, "🎙️ Voice Note Engine Ready!", Toast.LENGTH_SHORT).show();
                        }
                        if(i==100)
                        {
                            checker = "view_once";
                            Intent intent = new Intent();
                            intent.setAction(Intent.ACTION_GET_CONTENT);
                            intent.setType("image/*");
                            startActivityForResult(intent.createChooser(intent,"Select View Once Photo"),443);
                        }
                        if(i==1)
                        {
                           checker = "image";
                            Intent intent = new Intent();
                            intent.setAction(Intent.ACTION_GET_CONTENT);
                            intent.setType("image/*");
                            startActivityForResult(intent.createChooser(intent,"Select Image"),443);
                        }
                        if(i==2)
                        {
                            checker = "pdf";
                            Intent intent = new Intent();
                            intent.setAction(Intent.ACTION_GET_CONTENT);
                            intent.setType("application/pdf");
                            startActivityForResult(intent.createChooser(intent,"Select PDF"),443);
                        }
                        if(i==3)
                        {
                            checker = "docx";
                            Intent intent = new Intent();
                            intent.setAction(Intent.ACTION_GET_CONTENT);
                            intent.setType("application/msword");
                            startActivityForResult(intent.createChooser(intent,"Select MSWORD FILE"),443);
                        }
                    }
                });
                builder.show();
            }
        });
    }

    private void IntializeControllers() {
        ChatToolBar = (Toolbar) findViewById(R.id.chat_toolbar);
        setSupportActionBar(ChatToolBar);

        ActionBar actionBar = getSupportActionBar();
        actionBar.setDefaultDisplayHomeAsUpEnabled(true);
        actionBar.setDisplayShowCustomEnabled(true);

        LayoutInflater layoutInflater = (LayoutInflater) this.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        View actionBarView = layoutInflater.inflate(R.layout.custom_chat_bar,null);
        actionBar.setCustomView(actionBarView);

        loadingBar = new ProgressDialog(this);

        userName = (TextView) findViewById(R.id.custom_profile_image);
        userImage = (CircleImageView) findViewById(R.id.custom_profile_image);
        userLastSeen = (TextView) findViewById(R.id.custom_user_last_seen);

        SendMessageButton = (ImageButton) findViewById(R.id.send_message_button);
        SendFilesButton = (ImageButton) findViewById(R.id.send_files_btn);
        MessageInputText = (EditText) findViewById(R.id.input_message);

        messageAdapter = new MessageAdapter(messagesList);
        userMessagesList = (RecyclerView) findViewById(R.id.private_messages_list_of_users);
        linearLayoutManager = new LinearLayoutManager(this);
        userMessagesList.setLayoutManager(linearLayoutManager);
        userMessagesList.setAdapter(messageAdapter);

        Calendar calendar = Calendar.getInstance();

        SimpleDateFormat currentDate = new SimpleDateFormat("MMM dd, yyyy");
        saveCurrentDate = currentDate.format(calendar.getTime());

        SimpleDateFormat currentTime = new SimpleDateFormat("hh:mm a");
        saveCurrentTime = currentTime.format(calendar.getTime());

    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if(requestCode == 443 && resultCode == RESULT_OK && data != null && data.getData() != null)
        {
            loadingBar.setTitle("Sending File");
            loadingBar.setMessage("Please wait, we are sending....");
            loadingBar.setCanceledOnTouchOutside(false);
            loadingBar.show();

           fileUri = data.getData();
           if(!checker.equals("image"))
           {
               StorageReference storageReference = FirebaseStorage.getInstance().getReference().child("Image Files");
               final String messageSenderRef = "Messages/" + messageSenderID + "/" + messageReceiverID;
               final String messageReceiverRef = "Messages/" + messageReceiverID + "/" + messageSenderID;

               DatabaseReference userMessageKeyRef = RootRef.child("Messages")
                       .child(messageSenderID).child(messageReceiverID).push();

               final String messagePushID = userMessageKeyRef.getKey();
            if (isVanishMode && messagePushID != null) { vanishKeys.add(messagePushID); }

               final StorageReference filePath = storageReference.child(messagePushID + "." + checker);

               filePath.putFile(fileUri).addOnCompleteListener(new OnCompleteListener<UploadTask.TaskSnapshot>() {
                   @Override
                   public void onComplete(@NonNull Task<UploadTask.TaskSnapshot> task) {
                           if(task.isSuccessful())
                           {
                               Map messageTextBody = new HashMap();
                               messageTextBody.put("message", myUrl);
                               messageTextBody.put("name",fileUri.getLastPathSegment());
                               if(checker.equals("pdf"))
                               {
                                   messageTextBody.put("type", checker);
                               }
                               else
                               {
                                   messageTextBody.put("type", checker);
                               }

                               messageTextBody.put("from", messageSenderID);
                               messageTextBody.put("to", messageReceiverID);
                               messageTextBody.put("messageID", messagePushID);
                               messageTextBody.put("time", saveCurrentTime);
                               messageTextBody.put("date", saveCurrentDate);
            if (!chatIncognitoAlias.isEmpty()) { messageTextBody.put("senderAlias", chatIncognitoAlias); }
            if (disappearSeconds > 0) { messageTextBody.put("expireAt", System.currentTimeMillis() + (disappearSeconds * 1000L)); }

                               Map messageBodyDetails = new HashMap();
                               messageBodyDetails.put(messageSenderRef + "/" + messagePushID, messageTextBody);
                               messageBodyDetails.put( messageReceiverRef + "/" + messagePushID, messageTextBody);

                               RootRef.updateChildren(messageBodyDetails);
                               loadingBar.dismiss();
                           }
                   }
               }).addOnFailureListener(new OnFailureListener() {
                   @Override
                   public void onFailure(@NonNull Exception e) {
                     loadingBar.dismiss();
                     Toast.makeText(ChatActivity.this,e.getMessage(),Toast.LENGTH_SHORT).show();
                   }
               }).addOnProgressListener(new OnProgressListener<UploadTask.TaskSnapshot>() {
                   @Override
                   public void onProgress(UploadTask.TaskSnapshot taskSnapshot) {
                       double p = (100.0 * taskSnapshot.getBytesTransferred())/taskSnapshot.getTotalByteCount();
                       loadingBar.setMessage((int)p + "% Uploading...");

                   }
               });
           }
           else if(checker.equals("image"))
           {
               StorageReference storageReference = FirebaseStorage.getInstance().getReference().child("Image Files");
               final String messageSenderRef = "Messages/" + messageSenderID + "/" + messageReceiverID;
               final String messageReceiverRef = "Messages/" + messageReceiverID + "/" + messageSenderID;

               DatabaseReference userMessageKeyRef = RootRef.child("Messages")
                       .child(messageSenderID).child(messageReceiverID).push();

               final String messagePushID = userMessageKeyRef.getKey();
            if (isVanishMode && messagePushID != null) { vanishKeys.add(messagePushID); }

               final StorageReference filePath = storageReference.child(messagePushID + "." + "jpg");

               uploadTask = filePath.putFile(fileUri);
               uploadTask.continueWithTask(new Continuation() {
                   @Override
                   public Object then(@NonNull Task task) throws Exception {
                       if(!task.isSuccessful())
                       {
                           throw task.getException();
                       }
                       return filePath.getDownloadUrl();
                   }
               }).addOnCompleteListener(new OnCompleteListener<Uri>() {
                   @Override
                   public void onComplete(@NonNull Task<Uri> task) {
                       Uri downloadUrl = task.getResult();
                       myUrl = downloadUrl.toString();

                       Map messageTextBody = new HashMap();
                       messageTextBody.put("message", myUrl);
                       messageTextBody.put("name",fileUri.getLastPathSegment());
                       messageTextBody.put("type", checker);
                       messageTextBody.put("from", messageSenderID);
                       messageTextBody.put("to", messageReceiverID);
                       messageTextBody.put("messageID", messagePushID);
                       messageTextBody.put("time", saveCurrentTime);
                       messageTextBody.put("date", saveCurrentDate);
            if (!chatIncognitoAlias.isEmpty()) { messageTextBody.put("senderAlias", chatIncognitoAlias); }
            if (disappearSeconds > 0) { messageTextBody.put("expireAt", System.currentTimeMillis() + (disappearSeconds * 1000L)); }

                       Map messageBodyDetails = new HashMap();
                       messageBodyDetails.put(messageSenderRef + "/" + messagePushID, messageTextBody);
                       messageBodyDetails.put( messageReceiverRef + "/" + messagePushID, messageTextBody);

                       RootRef.updateChildren(messageBodyDetails).addOnCompleteListener(new OnCompleteListener() {
                           @Override
                           public void onComplete(@NonNull Task task)
                           {
                               if (task.isSuccessful())
                               {
                                   Toast.makeText(ChatActivity.this, "Message Sent Successfully...", Toast.LENGTH_SHORT).show();
                               }
                               else
                               {
                                   Toast.makeText(ChatActivity.this, "Error", Toast.LENGTH_SHORT).show();
                               }
                               loadingBar.dismiss();
                               MessageInputText.setText("");
                           }
                       });
                   }
               });

           }
           else
           {
               loadingBar.dismiss();
               Toast.makeText(this,"nothing selected,error",Toast.LENGTH_SHORT).show();
           }
        }
    }

    private void DisplayLastSeen()
    {
        RootRef.child("Users").child(messageReceiverID)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot dataSnapshot)
                    {
                        if (dataSnapshot.child("userState").hasChild("state"))
                        {
                            String state = dataSnapshot.child("userState").child("state").getValue().toString();
                            String date = dataSnapshot.child("userState").child("date").getValue().toString();
                            String time = dataSnapshot.child("userState").child("time").getValue().toString();

                            if (state.equals("online"))
                            {
                                userLastSeen.setText("online");
                            }
                            else if (state.equals("offline"))
                            {
                                userLastSeen.setText("Last Seen: " + date + " " + time);
                            }
                        }
                        else
                        {
                            userLastSeen.setText("offline");
                        }
                    }

                    @Override
                    public void onCancelled(DatabaseError databaseError) {

                    }
                });
    }


    @Override
    protected void onStart()
    {
        super.onStart();
        RootRef.child("Messages").child(messageSenderID).child(messageReceiverID)
                .addChildEventListener(new ChildEventListener() {
                    @Override
                    public void onChildAdded(@NonNull DataSnapshot dataSnapshot, @Nullable String s)
                    {
                     Messages messages = dataSnapshot.getValue(Messages.class);
                     messagesList.add(messages);
                     messageAdapter.notifyDataSetChanged();
                     userMessagesList.smoothScrollToPosition(userMessagesList.getAdapter().getItemCount());
                    }

                    @Override
                    public void onChildChanged(@NonNull DataSnapshot dataSnapshot, @Nullable String s)
                    {

                    }

                    @Override
                    public void onChildRemoved(@NonNull DataSnapshot dataSnapshot)
                    {

                    }

                    @Override
                    public void onChildMoved(@NonNull DataSnapshot dataSnapshot, @Nullable String s)
                    {

                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError)
                    {

                    }
                });
    }

    private void SendMessage()
    {
        String messageText = MessageInputText.getText().toString();
        if (HelloAIAssistant.isSuspiciousLink(messageText)) {
            Toast.makeText(this, "⚠️ Hello AI Shield: Dangerous / Phishing Link Blocked!", Toast.LENGTH_LONG).show();
            return;
        }
        String aiReply = HelloAIAssistant.processAICommand(messageText);
        if (aiReply != null) {
            MessageInputText.setText(aiReply);
            messageText = aiReply;
        }
        String low = messageText.toLowerCase();
        if (low.contains("birthday") || low.contains("congrats") || low.contains("jai hind") || low.contains("congratulations")) {
            Toast.makeText(this, "🎆✨🎉 CELEBRATION MODE TRIGGERED! 🎉✨🎆", Toast.LENGTH_LONG).show();
        }

        if (TextUtils.isEmpty(messageText))
        {
            Toast.makeText(this, "first write your message...", Toast.LENGTH_SHORT).show();
        }
        else
        {
            String messageSenderRef = "Messages/" + messageSenderID + "/" + messageReceiverID;
            String messageReceiverRef = "Messages/" + messageReceiverID + "/" + messageSenderID;

            DatabaseReference userMessageKeyRef = RootRef.child("Messages")
                    .child(messageSenderID).child(messageReceiverID).push();

            String messagePushID = userMessageKeyRef.getKey();
            if (isVanishMode && messagePushID != null) { vanishKeys.add(messagePushID); }

            Map messageTextBody = new HashMap();
            messageTextBody.put("message", CryptoHelper.encrypt((isInvisibleInk ? "[INK]" + messageText : messageText), messageSenderID, messageReceiverID));
            messageTextBody.put("type", "text");
            messageTextBody.put("from", messageSenderID);
            messageTextBody.put("to", messageReceiverID);
            messageTextBody.put("messageID", messagePushID);
            messageTextBody.put("time", saveCurrentTime);
            messageTextBody.put("date", saveCurrentDate);
            if (!chatIncognitoAlias.isEmpty()) { messageTextBody.put("senderAlias", chatIncognitoAlias); }
            if (disappearSeconds > 0) { messageTextBody.put("expireAt", System.currentTimeMillis() + (disappearSeconds * 1000L)); }

            Map messageBodyDetails = new HashMap();
            messageBodyDetails.put(messageSenderRef + "/" + messagePushID, messageTextBody);
            messageBodyDetails.put( messageReceiverRef + "/" + messagePushID, messageTextBody);

            RootRef.updateChildren(messageBodyDetails).addOnCompleteListener(new OnCompleteListener() {
                @Override
                public void onComplete(@NonNull Task task)
                {
                    if (task.isSuccessful())
                    {
                        Toast.makeText(ChatActivity.this, "Message Sent Successfully...", Toast.LENGTH_SHORT).show();
                    }
                    else
                    {
                        Toast.makeText(ChatActivity.this, "Error", Toast.LENGTH_SHORT).show();
                    }
                    MessageInputText.setText("");
                }
            });
        }
    }
    private void showDisappearTimerDialog() {
        final String[] labels = {"Off", "1s", "2s", "3s", "4s", "5s", "10s", "1m", "3m", "5m", "10m", "15m", "30m", "1h", "2h", "4h", "8h", "12h", "24h"};
        final long[] secs = {0, 1, 2, 3, 4, 5, 10, 60, 180, 300, 600, 900, 1800, 3600, 7200, 14400, 28800, 43200, 86400};
        new AlertDialog.Builder(this)
            .setTitle("Disappearing Timer (Max 24h)")
            .setItems(labels, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    disappearSeconds = secs[which];
                    userLastSeen.setText("⏱ Timer: " + labels[which]);
                    Toast.makeText(ChatActivity.this, "Timer set to " + labels[which], Toast.LENGTH_SHORT).show();
                }
            }).show();
    }

    private void startAutoCleanEngine() {
        cleanupRunnable = new Runnable() {
            @Override
            public void run() {
                enforceTimerAndChatLimit();
                cleanupHandler.postDelayed(this, 1000);
            }
        };
        cleanupHandler.post(cleanupRunnable);
    }

    private void enforceTimerAndChatLimit() {
        if (messageSenderID == null || messageReceiverID == null) return;
        final int maxLimit = getSharedPreferences("FavChatPrefs", MODE_PRIVATE).getInt("chat_msg_limit", 0);
        final long now = System.currentTimeMillis();
        RootRef.child("Messages").child(messageSenderID).child(messageReceiverID)
            .addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    java.util.List<String> validKeys = new java.util.ArrayList<>();
                    for (DataSnapshot msgSnap : snapshot.getChildren()) {
                        String key = msgSnap.getKey();
                        if (key == null) continue;
                        Long expireAt = msgSnap.child("expireAt").getValue(Long.class);
                        if (expireAt != null && now >= expireAt) {
                            RootRef.child("Messages").child(messageSenderID).child(messageReceiverID).child(key).removeValue();
                            RootRef.child("Messages").child(messageReceiverID).child(messageSenderID).child(key).removeValue();
                        } else {
                            validKeys.add(key);
                        }
                    }
                    if (maxLimit > 0 && validKeys.size() > maxLimit) {
                        int toDelete = validKeys.size() - maxLimit;
                        for (int i = 0; i < toDelete; i++) {
                            String oldKey = validKeys.get(i);
                            RootRef.child("Messages").child(messageSenderID).child(messageReceiverID).child(oldKey).removeValue();
                            RootRef.child("Messages").child(messageReceiverID).child(messageSenderID).child(oldKey).removeValue();
                        }
                    }
                }
                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (!vanishKeys.isEmpty() && messageSenderID != null && messageReceiverID != null) {
            for (String vk : vanishKeys) {
                RootRef.child("Messages").child(messageSenderID).child(messageReceiverID).child(vk).removeValue();
                RootRef.child("Messages").child(messageReceiverID).child(messageSenderID).child(vk).removeValue();
            }
            vanishKeys.clear();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cleanupHandler != null && cleanupRunnable != null) {
            cleanupHandler.removeCallbacks(cleanupRunnable);
        }
    }
}