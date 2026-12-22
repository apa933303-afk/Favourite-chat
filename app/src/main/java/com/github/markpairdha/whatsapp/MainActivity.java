package com.github.markpairdha.whatsapp;

import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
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
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            currentUserID = currentUser.getUid();
            CryptoHelper.ensureKeys(this, currentUserID);
        }
        RootRef = FirebaseDatabase.getInstance().getReference();

        mToolbar = (Toolbar) findViewById(R.id.main_page_toolbar);
        setSupportActionBar(mToolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Favourite chat");
        }

        myViewPager = (ViewPager) findViewById(R.id.main_tabs_pager);
        myTabsAccessorAdapter = new TabsAccessorAdapter(getSupportFragmentManager());
        myViewPager.setAdapter(myTabsAccessorAdapter);

        myTabLayout = (TabLayout) findViewById(R.id.main_tabs);
        myTabLayout.setupWithViewPager(myViewPager);

        myViewPager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
            @Override
            public void onPageSelected(int position) {
                android.widget.TextView nc = findViewById(R.id.nav_chats);
                android.widget.TextView ng = findViewById(R.id.nav_groups);
                if (nc != null && ng != null) {
                    nc.setTextColor(position == 0 ? 0xFF00E676 : 0xFFB0BEC5);
                    ng.setTextColor(position == 1 ? 0xFF00E676 : 0xFFB0BEC5);
                }
            }
        });

        final android.view.View rootLayout = findViewById(R.id.main_root_layout);
        boolean isDark = getSharedPreferences("FavChatPrefs", MODE_PRIVATE).getBoolean("dark_mode", false);
        if (rootLayout != null) {
            rootLayout.setBackgroundColor(isDark ? 0xFF0B141A : 0xFFF0F5F4);
        }

        android.view.View heroQr = findViewById(R.id.hero_btn_qr);
        android.view.View heroFriends = findViewById(R.id.hero_btn_friends);
        if (heroQr != null) {
            heroQr.setOnClickListener(new android.view.View.OnClickListener() {
                @Override public void onClick(android.view.View v) {
                    startActivity(new Intent(MainActivity.this, SecretQRActivity.class));
                }
            });
        }
        if (heroFriends != null) {
            heroFriends.setOnClickListener(new android.view.View.OnClickListener() {
                @Override public void onClick(android.view.View v) {
                    startActivity(new Intent(MainActivity.this, FindFriendsActivity.class));
                }
            });
        }

        final android.widget.TextView navChats = findViewById(R.id.nav_chats);
        final android.widget.TextView navQr = findViewById(R.id.nav_qr);
        final android.widget.TextView navGroups = findViewById(R.id.nav_groups);
        final android.widget.TextView navProfile = findViewById(R.id.nav_profile);

        if (navChats != null) {
            navChats.setOnClickListener(new android.view.View.OnClickListener() {
                @Override
                public void onClick(android.view.View v) {
                    myViewPager.setCurrentItem(0);
                    navChats.setTextColor(0xFF00E676);
                    navGroups.setTextColor(0xFFB0BEC5);
                }
            });
            navQr.setOnClickListener(new android.view.View.OnClickListener() {
                @Override
                public void onClick(android.view.View v) {
                    startActivity(new Intent(MainActivity.this, SecretQRActivity.class));
                }
            });
            navGroups.setOnClickListener(new android.view.View.OnClickListener() {
                @Override
                public void onClick(android.view.View v) {
                    myViewPager.setCurrentItem(1);
                    navGroups.setTextColor(0xFF00E676);
                    navChats.setTextColor(0xFFB0BEC5);
                }
            });
            navProfile.setOnClickListener(new android.view.View.OnClickListener() {
                @Override
                public void onClick(android.view.View v) {
                    startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                }
            });
        }

        InAppUpdater.check(this);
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

    @Override
    protected void onStop() {
        super.onStop();
        if (currentUser != null) {
            updateUserStatus("offline");
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (currentUser != null) {
            updateUserStatus("offline");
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

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        super.onCreateOptionsMenu(menu);
        getMenuInflater().inflate(R.menu.options_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.main_quick_menu) {
            final com.google.android.material.bottomsheet.BottomSheetDialog sheet =
                new com.google.android.material.bottomsheet.BottomSheetDialog(MainActivity.this);
            android.view.View v = getLayoutInflater().inflate(R.layout.bottom_sheet_menu, null);
            sheet.setContentView(v);

            v.findViewById(R.id.menu_row_theme).setOnClickListener(new android.view.View.OnClickListener() {
                @Override public void onClick(android.view.View view) {
                    sheet.dismiss();
                    android.content.SharedPreferences sp = getSharedPreferences("FavChatPrefs", MODE_PRIVATE);
                    boolean nextDark = !sp.getBoolean("dark_mode", false);
                    sp.edit().putBoolean("dark_mode", nextDark).apply();
                    android.view.View rl = findViewById(R.id.main_root_layout);
                    if (rl != null) rl.setBackgroundColor(nextDark ? 0xFF0B141A : 0xFFF0F5F4);
                    Toast.makeText(MainActivity.this, nextDark ? "🌙 Dark Mode Activated" : "☀️ Light Mode Activated", Toast.LENGTH_SHORT).show();
                }
            });
            v.findViewById(R.id.menu_row_applock).setOnClickListener(new android.view.View.OnClickListener() {
                @Override public void onClick(android.view.View view) {
                    sheet.dismiss();
                    Intent i = new Intent(MainActivity.this, AppLockActivity.class);
                    i.putExtra("setup_mode", true);
                    startActivity(i);
                }
            });
            v.findViewById(R.id.menu_row_qr).setOnClickListener(new android.view.View.OnClickListener() {
                @Override public void onClick(android.view.View view) {
                    sheet.dismiss();
                    startActivity(new Intent(MainActivity.this, SecretQRActivity.class));
                }
            });
            v.findViewById(R.id.menu_row_storage).setOnClickListener(new android.view.View.OnClickListener() {
                @Override public void onClick(android.view.View view) {
                    sheet.dismiss();
                    startActivity(new Intent(MainActivity.this, StorageLimitActivity.class));
                }
            });
            v.findViewById(R.id.menu_row_friends).setOnClickListener(new android.view.View.OnClickListener() {
                @Override public void onClick(android.view.View view) {
                    sheet.dismiss();
                    startActivity(new Intent(MainActivity.this, FindFriendsActivity.class));
                }
            });
            v.findViewById(R.id.menu_row_group).setOnClickListener(new android.view.View.OnClickListener() {
                @Override public void onClick(android.view.View view) {
                    sheet.dismiss();
                    RequestNewGroup();
                }
            });
            v.findViewById(R.id.menu_row_settings).setOnClickListener(new android.view.View.OnClickListener() {
                @Override public void onClick(android.view.View view) {
                    sheet.dismiss();
                    startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                }
            });
            v.findViewById(R.id.menu_row_logout).setOnClickListener(new android.view.View.OnClickListener() {
                @Override public void onClick(android.view.View view) {
                    sheet.dismiss();
                    updateUserStatus("offline");
                    mAuth.signOut();
                    SendUserToLoginActivity();
                }
            });

            sheet.show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void RequestNewGroup() {
        AlertDialog.Builder builder = new AlertDialog.Builder(MainActivity.this);
        builder.setTitle("Create Group");
        final EditText groupNameField = new EditText(MainActivity.this);
        groupNameField.setHint("Eg. India Secure Group");
        builder.setView(groupNameField);

        builder.setPositiveButton("Create", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                String groupName = groupNameField.getText().toString();
                if (TextUtils.isEmpty(groupName)) {
                    Toast.makeText(MainActivity.this, "Please write Group Name...", Toast.LENGTH_SHORT).show();
                } else {
                    CreateNewGroup(groupName);
                }
            }
        });
        builder.setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                dialogInterface.cancel();
            }
        });
        builder.show();
    }

    private void CreateNewGroup(final String groupName) {
        RootRef.child("Groups").child(groupName).setValue("").addOnCompleteListener(new OnCompleteListener<Void>() {
            @Override
            public void onComplete(@NonNull Task<Void> task) {
                if (task.isSuccessful()) {
                    Toast.makeText(MainActivity.this, groupName + " group Created!", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void SendUserToLoginActivity() {
        Intent loginIntent = new Intent(MainActivity.this, LoginActivity.class);
        loginIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(loginIntent);
    }

    private void updateUserStatus(String state) {
        if (currentUserID == null) return;
        Calendar calendar = Calendar.getInstance();
        String saveCurrentDate = new SimpleDateFormat("MMM dd, yyyy").format(calendar.getTime());
        String saveCurrentTime = new SimpleDateFormat("hh:mm a").format(calendar.getTime());

        HashMap<String, Object> onlineStateMap = new HashMap<>();
        onlineStateMap.put("time", saveCurrentTime);
        onlineStateMap.put("date", saveCurrentDate);
        onlineStateMap.put("state", state);

        RootRef.child("Users").child(currentUserID).child("userState").updateChildren(onlineStateMap);
    }

    private void checkForAppUpdate() {
        final int CURRENT_VERSION = 2;
        RootRef.child("AppUpdate").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Integer latest = snapshot.child("version").getValue(Integer.class);
                final String url = snapshot.child("apkUrl").getValue(String.class);
                if (latest != null && latest > CURRENT_VERSION && url != null && !url.isEmpty()) {
                    new AlertDialog.Builder(MainActivity.this)
                        .setTitle("New Update Available!")
                        .setMessage("Favourite chat का नया वर्जन तैयार है। सीधे अपडेट करें:")
                        .setPositiveButton("Update Now", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                            }
                        })
                        .setNegativeButton("Later", null)
                        .show();
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
}
