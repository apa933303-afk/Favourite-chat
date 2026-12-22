package com.github.markpairdha.whatsapp;

import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.viewpager.widget.ViewPager;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.bottomsheet.BottomSheetDialog;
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
            getSupportActionBar().setTitle("Hello Messenger");
        }

        myViewPager = (ViewPager) findViewById(R.id.main_tabs_pager);
        myTabsAccessorAdapter = new TabsAccessorAdapter(getSupportFragmentManager());
        myViewPager.setAdapter(myTabsAccessorAdapter);

        myTabLayout = (TabLayout) findViewById(R.id.main_tabs);
        myTabLayout.setupWithViewPager(myViewPager);

        final View rootLayout = findViewById(R.id.main_root_layout);
        boolean isDark = getSharedPreferences("FavChatPrefs", MODE_PRIVATE).getBoolean("dark_mode", false);
        if (rootLayout != null) {
            rootLayout.setBackgroundColor(isDark ? 0xFF0B141A : 0xFFF0F5F4);
        }

        // Hero Card Buttons (100% Working)
        Button heroQr = findViewById(R.id.hero_btn_qr);
        Button heroFriends = findViewById(R.id.hero_btn_friends);
        if (heroQr != null) {
            heroQr.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    startActivity(new Intent(MainActivity.this, SecretQRActivity.class));
                }
            });
        }
        if (heroFriends != null) {
            heroFriends.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    startActivity(new Intent(MainActivity.this, FindFriendsActivity.class));
                }
            });
        }

        // Floating Bottom Dock Clicks (100% Working)
        View navChats = findViewById(R.id.nav_chats);
        View navQr = findViewById(R.id.nav_qr);
        View navGroups = findViewById(R.id.nav_groups);
        View navProfile = findViewById(R.id.nav_profile);
        final TextView navChatsTxt = findViewById(R.id.nav_chats_txt);
        final TextView navGroupsTxt = findViewById(R.id.nav_groups_txt);

        if (navChats != null) {
            navChats.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    myViewPager.setCurrentItem(0);
                    if (navChatsTxt != null) navChatsTxt.setTextColor(0xFF00E676);
                    if (navGroupsTxt != null) navGroupsTxt.setTextColor(0xFFB0BEC5);
                }
            });
        }
        if (navQr != null) {
            navQr.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    startActivity(new Intent(MainActivity.this, SecretQRActivity.class));
                }
            });
        }
        if (navGroups != null) {
            navGroups.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    myViewPager.setCurrentItem(1);
                    if (navGroupsTxt != null) navGroupsTxt.setTextColor(0xFF00E676);
                    if (navChatsTxt != null) navChatsTxt.setTextColor(0xFFB0BEC5);
                }
            });
        }
        if (navProfile != null) {
            navProfile.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                }
            });
        }

        myViewPager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
            @Override
            public void onPageSelected(int position) {
                if (navChatsTxt != null && navGroupsTxt != null) {
                    navChatsTxt.setTextColor(position == 0 ? 0xFF00E676 : 0xFFB0BEC5);
                    navGroupsTxt.setTextColor(position == 1 ? 0xFF00E676 : 0xFFB0BEC5);
                }
            }
        });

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
            final BottomSheetDialog sheet = new BottomSheetDialog(MainActivity.this);
            View v = getLayoutInflater().inflate(R.layout.bottom_sheet_menu, null);
            sheet.setContentView(v);

            v.findViewById(R.id.menu_row_qr).setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    sheet.dismiss();
                    startActivity(new Intent(MainActivity.this, SecretQRActivity.class));
                }
            });
            v.findViewById(R.id.menu_row_applock).setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    sheet.dismiss();
                    Intent i = new Intent(MainActivity.this, AppLockActivity.class);
                    i.putExtra("setup_mode", true);
                    startActivity(i);
                }
            });
            v.findViewById(R.id.menu_row_storage).setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    sheet.dismiss();
                    startActivity(new Intent(MainActivity.this, StorageLimitActivity.class));
                }
            });
            v.findViewById(R.id.menu_row_friends).setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    sheet.dismiss();
                    startActivity(new Intent(MainActivity.this, FindFriendsActivity.class));
                }
            });
            v.findViewById(R.id.menu_row_group).setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    sheet.dismiss();
                    RequestNewGroup();
                }
            });
            v.findViewById(R.id.menu_row_theme).setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    sheet.dismiss();
                    SharedPreferences sp = getSharedPreferences("FavChatPrefs", MODE_PRIVATE);
                    boolean nextDark = !sp.getBoolean("dark_mode", false);
                    sp.edit().putBoolean("dark_mode", nextDark).apply();
                    View rl = findViewById(R.id.main_root_layout);
                    if (rl != null) rl.setBackgroundColor(nextDark ? 0xFF0B141A : 0xFFF0F5F4);
                    Toast.makeText(MainActivity.this, nextDark ? "Dark Mode Activated" : "Light Mode Activated", Toast.LENGTH_SHORT).show();
                }
            });
            v.findViewById(R.id.menu_row_settings).setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    sheet.dismiss();
                    startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                }
            });
            v.findViewById(R.id.menu_row_logout).setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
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
        builder.setTitle("Create Encrypted Group");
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
}
