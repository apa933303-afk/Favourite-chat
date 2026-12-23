package com.github.markpairdha.whatsapp;
import android.view.WindowManager;

import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.viewpager.widget.ViewPager;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;

public class MainActivity extends AppCompatActivity {

    private Toolbar mToolbar;
    private DrawerLayout drawerLayout;
    private ViewPager myViewPager;
    private TabLayout myTabLayout;
    private TabsAccessorAdapter myTabsAccessorAdapter;
    private FirebaseUser currentUser;
    private FirebaseAuth mAuth;
    private DatabaseReference RootRef;
    private String currentUserID;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            currentUserID = currentUser.getUid();
            CryptoHelper.ensureKeys(this, currentUserID);
        }
        RootRef = FirebaseDatabase.getInstance().getReference();

        mToolbar = findViewById(R.id.main_page_toolbar);
        setSupportActionBar(mToolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Hello Messenger");
        }

        drawerLayout = findViewById(R.id.drawer_layout);
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, mToolbar, R.string.app_name, R.string.app_name);
        toggle.getDrawerArrowDrawable().setColor(0xFFFFC107);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        myViewPager = findViewById(R.id.main_tabs_pager);
        myTabsAccessorAdapter = new TabsAccessorAdapter(getSupportFragmentManager());
        myViewPager.setAdapter(myTabsAccessorAdapter);

        myTabLayout = findViewById(R.id.main_tabs);
        myTabLayout.setupWithViewPager(myViewPager);

        setupDrawerClicks();
        findViewById(R.id.chip_all).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { myViewPager.setCurrentItem(0); }
        });
        findViewById(R.id.chip_groups).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { myViewPager.setCurrentItem(1); }
        });
        findViewById(R.id.chip_qr).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(MainActivity.this, SecretQRActivity.class)); }
        });
        findViewById(R.id.dock_chats).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { myViewPager.setCurrentItem(0); }
        });
        findViewById(R.id.dock_qr).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(MainActivity.this, SecretQRActivity.class)); }
        });
        findViewById(R.id.dock_vault).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(MainActivity.this, AppLockActivity.class);
                i.putExtra("setup_mode", true);
                startActivity(i);
            }
        });
        findViewById(R.id.dock_profile).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(MainActivity.this, SettingsActivity.class)); }
        });
        View fab = findViewById(R.id.fab_new_conversation);
        if (fab != null) {
            fab.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    startActivity(new Intent(MainActivity.this, SecretQRActivity.class));
                }
            });
        }
        InAppUpdater.check(this);
    }

    private void setupDrawerClicks() {
        findViewById(R.id.drawer_qr).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                drawerLayout.closeDrawer(GravityCompat.START);
                startActivity(new Intent(MainActivity.this, SecretQRActivity.class));
            }
        });
        findViewById(R.id.drawer_friends).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                drawerLayout.closeDrawer(GravityCompat.START);
                startActivity(new Intent(MainActivity.this, FindFriendsActivity.class));
            }
        });
        findViewById(R.id.drawer_group).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                drawerLayout.closeDrawer(GravityCompat.START);
                RequestNewGroup();
            }
        });
        findViewById(R.id.drawer_recovery).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                drawerLayout.closeDrawer(GravityCompat.START);
                startActivity(new Intent(MainActivity.this, RecoveryActivity.class));
            }
        });
        findViewById(R.id.drawer_applock).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                drawerLayout.closeDrawer(GravityCompat.START);
                Intent i = new Intent(MainActivity.this, AppLockActivity.class);
                i.putExtra("setup_mode", true);
                startActivity(i);
            }
        });
        findViewById(R.id.drawer_storage).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                drawerLayout.closeDrawer(GravityCompat.START);
                startActivity(new Intent(MainActivity.this, StorageLimitActivity.class));
            }
        });
        findViewById(R.id.drawer_settings).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                drawerLayout.closeDrawer(GravityCompat.START);
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
        findViewById(R.id.drawer_theme).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                drawerLayout.closeDrawer(GravityCompat.START);
                SharedPreferences sp = getSharedPreferences("FavChatPrefs", MODE_PRIVATE);
                boolean nextDark = !sp.getBoolean("dark_mode", false);
                sp.edit().putBoolean("dark_mode", nextDark).apply();
                View rl = findViewById(R.id.main_root_layout);
                if (rl != null) rl.setBackgroundColor(nextDark ? 0xFF121212 : 0xFFF7F8FA);
                Toast.makeText(MainActivity.this, nextDark ? "Dark Mode ON" : "Light Mode ON", Toast.LENGTH_SHORT).show();
            }
        });
        findViewById(R.id.drawer_help).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                drawerLayout.closeDrawer(GravityCompat.START);
                new AlertDialog.Builder(MainActivity.this)
                    .setTitle("Hello Messenger • Help & Security")
                    .setMessage("• No Phone Number or Email required.\n• Messages are End-to-End Encrypted.\n• Changing Username wipes old chats.\n• Use Secret QR for one-time private connection.")
                    .setPositiveButton("Got It", null)
                    .show();
            }
        });
        findViewById(R.id.drawer_logout).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                drawerLayout.closeDrawer(GravityCompat.START);
                updateUserStatus("offline");
                mAuth.signOut();
                SendUserToLoginActivity();
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (currentUser == null) {
            SendUserToLoginActivity();
        } else {
            VerifyUserExistence();
        }
    }

    private void VerifyUserExistence() {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();
        RootRef.child("Users").child(uid).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (!(dataSnapshot.child("name").exists())) {
                    startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {}
        });
    }

    private void RequestNewGroup() {
        AlertDialog.Builder builder = new AlertDialog.Builder(MainActivity.this);
        builder.setTitle("Create Encrypted Group");
        final EditText groupNameField = new EditText(MainActivity.this);
        groupNameField.setHint("Group Name...");
        builder.setView(groupNameField);

        builder.setPositiveButton("Create", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                String groupName = groupNameField.getText().toString();
                if (!TextUtils.isEmpty(groupName)) {
                    RootRef.child("Groups").child(groupName).setValue("").addOnCompleteListener(new OnCompleteListener<Void>() {
                        @Override
                        public void onComplete(@NonNull Task<Void> task) {
                            if (task.isSuccessful()) {
                                Toast.makeText(MainActivity.this, "Group Created!", Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                }
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void SendUserToLoginActivity() {
        Intent loginIntent = new Intent(MainActivity.this, LoginActivity.class);
        loginIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(loginIntent);
    }

    private void updateUserStatus(String state) {
        if (currentUserID == null) return;
        Calendar calendar = Calendar.getInstance();
        HashMap<String, Object> onlineStateMap = new HashMap<>();
        onlineStateMap.put("time", new SimpleDateFormat("hh:mm a").format(calendar.getTime()));
        onlineStateMap.put("date", new SimpleDateFormat("MMM dd, yyyy").format(calendar.getTime()));
        onlineStateMap.put("state", state);
        RootRef.child("Users").child(currentUserID).child("userState").updateChildren(onlineStateMap);
    }
}
