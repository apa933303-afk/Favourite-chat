package com.github.markpairdha.whatsapp;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;
import com.squareup.picasso.Picasso;

import java.util.HashMap;

import de.hdodenhof.circleimageview.CircleImageView;

public class SettingsActivity extends AppCompatActivity {

    private DatabaseReference RootRef;
    private FirebaseAuth mAuth;
    private String currentUserID;
    private String oldUserName = "";
    private Button UpdateAccountSettings;
    private EditText userName, userStatus;
    private CircleImageView userProfileImage;
    private static final int GalleryPick = 1;
    private StorageReference UserProfileImagesRef;
    private ProgressDialog loadingBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        mAuth = FirebaseAuth.getInstance();
        currentUserID = (mAuth.getCurrentUser() != null ? mAuth.getCurrentUser().getUid() : "");
        RootRef = FirebaseDatabase.getInstance().getReference();
        UserProfileImagesRef = FirebaseStorage.getInstance().getReference().child("Profile Images");

        InitializeFields();

        findViewById(R.id.card_saved_vault_row).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(SettingsActivity.this, SavedVaultActivity.class)); }
        });
        findViewById(R.id.bot_go_home).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        findViewById(R.id.bot_go_chats).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        findViewById(R.id.bot_center_orb).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(SettingsActivity.this, SecretQRActivity.class)); }
        });
        findViewById(R.id.bot_go_contacts).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(SettingsActivity.this, SecretQRActivity.class)); }
        });
        findViewById(R.id.card_privacy_vault).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(SettingsActivity.this, AppLockActivity.class);
                i.putExtra("setup_mode", true);
                startActivity(i);
            }
        });
        findViewById(R.id.card_recovery_key).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, RecoveryActivity.class));
            }
        });
        findViewById(R.id.card_chat_limits).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, StorageLimitActivity.class));
            }
        });
        findViewById(R.id.card_secret_qr).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, SecretQRActivity.class));
            }
        });
        findViewById(R.id.card_help_support).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                new androidx.appcompat.app.AlertDialog.Builder(SettingsActivity.this).setTitle("Hello Messenger • Security & Help").setMessage("• Zero-Knowledge Per-Message Dynamic Encryption\n• One-Time Secret QR & Expiring Invite Links\n• 12-Word Secret Recovery Key\n• Shake to Connect & Panic Wipe PIN\n• Made in India 🇮🇳").setPositiveButton("Got It", null).show();
            }
        });
        findViewById(R.id.card_logout_btn).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                mAuth.signOut();
                Intent loginIntent = new Intent(SettingsActivity.this, LoginActivity.class);
                loginIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(loginIntent);
                finish();
            }
        });
        userName.setVisibility(View.VISIBLE);

        UpdateAccountSettings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                UpdateSettings();
            }
        });

        RetrieveUserInfo();

        userProfileImage.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent galleryIntent = new Intent();
                galleryIntent.setAction(Intent.ACTION_GET_CONTENT);
                galleryIntent.setType("image/*");
                startActivityForResult(galleryIntent,GalleryPick);
            }
        });
    }



    private void UpdateSettings() {
        final String setUserName = userName.getText().toString().trim();
        final String setStatus = userStatus.getText().toString().trim();

        if (TextUtils.isEmpty(setUserName)) {
            Toast.makeText(this, "Please enter your display name", Toast.LENGTH_SHORT).show();
            return;
        }

        final android.content.SharedPreferences sp = getSharedPreferences("FavChatPrefs", MODE_PRIVATE);
        final String oldName = sp.getString("current_session_username", "");

        // If username is unchanged, simply update bio/status safely
        if (oldName.isEmpty() || oldName.equals(setUserName)) {
            sp.edit().putString("current_session_username", setUserName).apply();
            HashMap<String, Object> profileMap = new HashMap<>();
            profileMap.put("uid", currentUserID);
            profileMap.put("name", setUserName);
            profileMap.put("status", TextUtils.isEmpty(setStatus) ? "End-to-End Encrypted" : setStatus);
            RootRef.child("Users").child(currentUserID).updateChildren(profileMap);
            Toast.makeText(this, "Profile Saved!", Toast.LENGTH_SHORT).show();
            return;
        }

        // Anti-Spam Rate Limit (60-second cooldown between session wipes)
        long lastWipe = sp.getLong("last_username_wipe_ts", 0L);
        if (System.currentTimeMillis() - lastWipe < 60000L) {
            Toast.makeText(this, "Please wait 60 seconds before resetting your session again.", Toast.LENGTH_LONG).show();
            return;
        }

        // Mandatory Google Play & UX Safety Warning Dialog before wiping account
        new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("⚠️ Username-Reset Wipe")
            .setMessage("Changing your username from '" + oldName + "' to '" + setUserName + "' will permanently destroy your current session, delete all messages, contacts, and vault notes, and invalidate all old QR codes.\n\nDo you want to wipe everything and start a fresh registration?")
            .setPositiveButton("Yes, Wipe & Start Fresh", new android.content.DialogInterface.OnClickListener() {
                @Override
                public void onClick(android.content.DialogInterface dialog, int which) {
                    sp.edit().putLong("last_username_wipe_ts", System.currentTimeMillis()).remove("current_session_username").apply();

                    // 1. Reserve old username in Anti-Spoofing table so nobody else can impersonate it
                    RootRef.child("ReservedNames").child(oldName.toLowerCase()).setValue(System.currentTimeMillis());

                    // 2. Revoke & destroy all old One-Time QR tokens
                    RootRef.child("OneTimeQR").orderByChild("uid").equalTo(currentUserID)
                        .addListenerForSingleValueEvent(new ValueEventListener() {
                            @Override public void onDataChange(@NonNull DataSnapshot snap) {
                                for (DataSnapshot d : snap.getChildren()) d.getRef().removeValue();
                            }
                            @Override public void onCancelled(@NonNull DatabaseError e) {}
                        });

                    // 3. Permanently wipe all messages, contacts, vault notes & old profile
                    RootRef.child("Messages").child(currentUserID).removeValue();
                    RootRef.child("Contacts").child(currentUserID).removeValue();
                    RootRef.child("SavedVault").child(currentUserID).removeValue();
                    RootRef.child("Users").child(currentUserID).removeValue();

                    // 4. Wipe local cache & sign out to fresh registration
                    try {
                        java.io.File c = getCacheDir();
                        if (c != null && c.listFiles() != null) {
                            for (java.io.File f : c.listFiles()) {
                                try {
                                    byte[] zeros = new byte[(int) Math.min(f.length(), 4096)];
                                    java.io.FileOutputStream fos = new java.io.FileOutputStream(f);
                                    fos.write(zeros);
                                    fos.flush();
                                    fos.close();
                                } catch (Exception ignored) {}
                                f.delete();
                            }
                        }
                    } catch (Exception ignored) {}

                    KeystoreVaultHelper.destroyHardwareKey();
                    FirebaseAuth.getInstance().signOut();
                    Toast.makeText(SettingsActivity.this, "Session Destroyed & Data Wiped! Please register fresh.", Toast.LENGTH_LONG).show();
                    Intent freshIntent = new Intent(SettingsActivity.this, RegisterActivity.class);
                    freshIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(freshIntent);
                    finish();
                }
            })
            .setNegativeButton("Keep Current Name", new android.content.DialogInterface.OnClickListener() {
                @Override public void onClick(android.content.DialogInterface dialog, int which) {
                    userName.setText(oldName);
                }
            })
            .show();
    }

    private void RetrieveUserInfo()
    {
      RootRef.child("Users").child(currentUserID).addValueEventListener(new ValueEventListener() {
          @Override
          public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
              if((dataSnapshot.exists()) && (dataSnapshot.hasChild("name") && (dataSnapshot.hasChild("image"))))
              {
                  String retrieveUserName = dataSnapshot.child("name").toString();
                  String retrieveStatus = dataSnapshot.child("status").toString();
                  String retrieveProfilePhoto = dataSnapshot.child("image").toString();

                  userName.setText(retrieveUserName);
                    getSharedPreferences("FavChatPrefs", MODE_PRIVATE).edit().putString("current_session_username", retrieveUserName).apply();
                  userStatus.setText(retrieveStatus);
                  Picasso.get().load(retrieveProfilePhoto).into(userProfileImage);
               }
              else if ((dataSnapshot.exists()) && (dataSnapshot.hasChild("name")))
              {
                  String retrieveUserName = dataSnapshot.child("name").getValue().toString();
                  oldUserName = retrieveUserName;
                  String retrievesStatus = dataSnapshot.child("status").getValue().toString();

                  userName.setText(retrieveUserName);
                    getSharedPreferences("FavChatPrefs", MODE_PRIVATE).edit().putString("current_session_username", retrieveUserName).apply();
                  userStatus.setText(retrievesStatus);
              }
              else
              {
                  userName.setVisibility(View.VISIBLE);
                  Toast.makeText(SettingsActivity.this, "Please set & update your profile information...", Toast.LENGTH_SHORT).show();
              }
          }

          @Override
          public void onCancelled(@NonNull DatabaseError databaseError) {

          }
      });
    }

    private void SendUserToMainActivity()
    {
        Intent mainIntent = new Intent(SettingsActivity.this, MainActivity.class);
        mainIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(mainIntent);
        finish();
    }

    private void InitializeFields()
    {
        UpdateAccountSettings = (Button) findViewById(R.id.update_settings_button);
        userName = (EditText) findViewById(R.id.set_user_name);
        userStatus = (EditText) findViewById(R.id.set_profile_status);
        userProfileImage = (CircleImageView) findViewById(R.id.set_profile_image);

        loadingBar = new ProgressDialog(this);

    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode==GalleryPick  &&  resultCode==RESULT_OK  &&  data!=null)
        {
            {
                loadingBar.setTitle("Set Profile Image");
                loadingBar.setMessage("Please wait, your profile image is updating...");
                loadingBar.setCanceledOnTouchOutside(false);
                loadingBar.show();

                Uri resultUri = data.getData();


                StorageReference filePath = UserProfileImagesRef.child(currentUserID + ".jpg");

                filePath.putFile(resultUri).addOnCompleteListener(new OnCompleteListener<UploadTask.TaskSnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<UploadTask.TaskSnapshot> task)
                    {
                        if (task.isSuccessful())
                        {
                            Toast.makeText(SettingsActivity.this, "Profile Image uploaded Successfully...", Toast.LENGTH_SHORT).show();

                            final String downloaedUrl = task.getResult().getMetadata().getReference().getDownloadUrl().toString();

                            RootRef.child("Users").child(currentUserID).child("image")
                                    .setValue(downloaedUrl)
                                    .addOnCompleteListener(new OnCompleteListener<Void>() {
                                        @Override
                                        public void onComplete(@NonNull Task<Void> task)
                                        {
                                            if (task.isSuccessful())
                                            {
                                                Toast.makeText(SettingsActivity.this, "Image save in Database, Successfully...", Toast.LENGTH_SHORT).show();
                                                loadingBar.dismiss();
                                            }
                                            else
                                            {
                                                String message = task.getException().toString();
                                                // Default avatar active
                                                loadingBar.dismiss();
                                            }
                                        }
                                    });
                        }
                        else
                        {
                            String message = task.getException().toString();
                            // Default avatar active
                            loadingBar.dismiss();
                        }
                    }
                });
            }
        }

    }
}