package com.github.markpairdha.whatsapp;
import android.view.WindowManager;

import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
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
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread t, final Throwable e) {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        Toast.makeText(MainActivity.this, "Err: " + e.toString(), Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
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
            getSupportActionBar().setTitle("");
        }

        drawerLayout = findViewById(R.id.drawer_layout);
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, mToolbar, R.string.app_name, R.string.app_name);
        toggle.getDrawerArrowDrawable().setColor(0xFF1A1200);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        myViewPager = findViewById(R.id.main_tabs_pager);
        myTabsAccessorAdapter = new TabsAccessorAdapter(getSupportFragmentManager());
        myViewPager.setAdapter(myTabsAccessorAdapter);

        myTabLayout = findViewById(R.id.main_tabs);
        myTabLayout.setupWithViewPager(myViewPager);

        bindAllClicksSafely();
        View accSecBtn = findViewById(R.id.drawer_account_security);
        if (accSecBtn != null) accSecBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                drawerLayout.closeDrawer(GravityCompat.START);
                openScreen(AccountSecurityActivity.class, false);
            }
        });
        FontStyleHelper.applyUniformStyle(this, getWindow().getDecorView());
        View cgBtn = findViewById(R.id.drawer_creator_grid);
        if (cgBtn != null) cgBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                drawerLayout.closeDrawer(GravityCompat.START);
                openScreen(AccountSecurityActivity.class, false);
            }
        });
        View tabStories = findViewById(R.id.tab_pill_stories);
        if (tabStories != null) tabStories.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openScreen(AccountSecurityActivity.class, false); }
        });
        View shBtn = findViewById(R.id.drawer_stories_hub);
        if (shBtn != null) shBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                drawerLayout.closeDrawer(GravityCompat.START);
                openScreen(AccountSecurityActivity.class, false);
            }
        });
        View pcBtn = findViewById(R.id.drawer_pro_camera);
        if (pcBtn != null) pcBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                drawerLayout.closeDrawer(GravityCompat.START);
                openScreen(AccountSecurityActivity.class, false);
            }
        });
        View tsBtn = findViewById(R.id.drawer_theme_studio);
        if (tsBtn != null) tsBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                drawerLayout.closeDrawer(GravityCompat.START);
                openScreen(ThemeStudioActivity.class, false);
            }
        });
        View devBtn = findViewById(R.id.drawer_devices_sessions);
        if (devBtn != null) devBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                drawerLayout.closeDrawer(GravityCompat.START);
                openScreen(AccountSecurityActivity.class, false);
            }
        });
        View pvBtn = findViewById(R.id.drawer_pass_vault);
        if (pvBtn != null) pvBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                drawerLayout.closeDrawer(GravityCompat.START);
                openScreen(PasswordVaultActivity.class, false);
            }
        });
        View gsBtn = findViewById(R.id.drawer_ghost_switch);
        if (gsBtn != null) gsBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                drawerLayout.closeDrawer(GravityCompat.START);
                GhostAccountSwitcher.showSwitcherDialog(MainActivity.this);
            }
        });
        View dCalc = findViewById(R.id.drawer_decoy_calc);
        if (dCalc != null) {
            dCalc.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                    final android.content.SharedPreferences sp = getSharedPreferences("FavChatPrefs", MODE_PRIVATE);
                    boolean cur = sp.getBoolean("decoy_calc_enabled", false);
                    final EditText pinEt = new EditText(MainActivity.this);
                    pinEt.setHint("Set 4-digit secret code (Default: 1234)");
                    pinEt.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
                    new AlertDialog.Builder(MainActivity.this)
                        .setTitle(cur ? "🧮 Decoy Calculator is ON" : "🧮 Enable Decoy Calculator")
                        .setMessage("App खोलने पर पहले असली Calculator दिखेगा। अपना गुप्त कोड लिखकर '=' दबाते ही Hello Messenger खुल जाएगा!")
                        .setView(pinEt)
                        .setPositiveButton("Turn ON", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                String code = pinEt.getText().toString().trim();
                                if (code.isEmpty()) code = "1234";
                                sp.edit().putBoolean("decoy_calc_enabled", true).putString("decoy_calc_pin", code).apply();
                                Toast.makeText(MainActivity.this, "✅ Decoy Calculator ON! Secret Code: " + code + "=", Toast.LENGTH_LONG).show();
                            }
                        })
                        .setNegativeButton("Turn OFF", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                sp.edit().putBoolean("decoy_calc_enabled", false).apply();
                                Toast.makeText(MainActivity.this, "Decoy Calculator OFF", Toast.LENGTH_SHORT).show();
                            }
                        })
                        .show();
                }
            });
        }
        View shk = findViewById(R.id.drawer_shake);
        if (shk != null) {
            shk.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                    openScreen(AccountSecurityActivity.class, false);
                }
            });
        }
        View fabRight = findViewById(R.id.fab_right_new_chat);
        if (fabRight != null) {
            fabRight.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { openScreen(FindFriendsActivity.class, false); }
            });
        }
        View micBtn = findViewById(R.id.btn_search_mic);
        if (micBtn != null) {
            micBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    EditText sb = findViewById(R.id.tg_search_bar);
                    if (sb != null) sb.requestFocus();
                    Toast.makeText(MainActivity.this, "Type name to filter chats instantly", Toast.LENGTH_SHORT).show();
                }
            });
        }
        View cChan = findViewById(R.id.chip_channels);
        if (cChan != null) cChan.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openScreen(AccountSecurityActivity.class, false); }
        });
        View instantLockBtn = findViewById(R.id.btn_header_instant_lock);
        if (instantLockBtn != null) {
            instantLockBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    boolean hasPin = getSharedPreferences("FavChatPrefs", MODE_PRIVATE).getBoolean("app_lock_enabled", false);
                    if (hasPin) {
                        startActivity(new Intent(MainActivity.this, AppLockActivity.class));
                        finish();
                    } else {
                        openScreen(AppLockActivity.class, true);
                    }
                }
            });
        }
        EditText searchInput = findViewById(R.id.tg_search_bar);
        ViewPager pagerRoot = findViewById(R.id.main_tabs_pager);
        LiveSearchHelper.attach(searchInput, pagerRoot);
        View savedVaultCard = findViewById(R.id.pinned_saved_vault_card);
        if (savedVaultCard != null) {
            savedVaultCard.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    openScreen(SavedVaultActivity.class, false);
                }
            });
        }
        InAppUpdater.check(this);
    }

    private void openScreen(Class<?> cls, boolean setupMode) {
        try {
            Intent i = new Intent(MainActivity.this, cls);
            if (setupMode) i.putExtra("setup_mode", true);
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void bindAllClicksSafely() {
        int[] qrIds = {R.id.drawer_qr, R.id.chip_qr, R.id.fab_new_conversation};
        for (int id : qrIds) {
            View v = findViewById(id);
            if (v != null) {
                v.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View view) {
                        if (drawerLayout != null) drawerLayout.closeDrawer(GravityCompat.START);
                        openScreen(SecretQRActivity.class, false);
                    }
                });
            }
        }

        int[] friendIds = {R.id.drawer_friends, R.id.chip_friends, R.id.dock_qr};
        for (int id : friendIds) {
            View v = findViewById(id);
            if (v != null) {
                v.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View view) {
                        if (drawerLayout != null) drawerLayout.closeDrawer(GravityCompat.START);
                        openScreen(FindFriendsActivity.class, false);
                    }
                });
            }
        }

        int[] vaultIds = {R.id.drawer_applock, R.id.dock_vault};
        for (int id : vaultIds) {
            View v = findViewById(id);
            if (v != null) {
                v.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View view) {
                        if (drawerLayout != null) drawerLayout.closeDrawer(GravityCompat.START);
                        openScreen(AppLockActivity.class, true);
                    }
                });
            }
        }

        int[] profileIds = {R.id.drawer_settings, R.id.dock_profile};
        for (int id : profileIds) {
            View v = findViewById(id);
            if (v != null) {
                v.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View view) {
                        if (drawerLayout != null) drawerLayout.closeDrawer(GravityCompat.START);
                        openScreen(SettingsActivity.class, false);
                    }
                });
            }
        }

        View rec = findViewById(R.id.drawer_recovery);
        if (rec != null) {
            rec.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                    openScreen(RecoveryActivity.class, false);
                }
            });
        }

        View stor = findViewById(R.id.drawer_storage);
        if (stor != null) {
            stor.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                    openScreen(StorageLimitActivity.class, false);
                }
            });
        }

        View grp = findViewById(R.id.drawer_group);
        if (grp != null) {
            grp.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                    RequestNewGroup();
                }
            });
        }

        View cAll = findViewById(R.id.chip_all);
        if (cAll != null) cAll.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                myViewPager.setCurrentItem(0);
                TextView rHeader = findViewById(R.id.recent_chats_header);
                if (rHeader != null) rHeader.setText("🔥 Recent Chats");
            }
        });
        View dChats = findViewById(R.id.dock_chats);
        if (dChats != null) dChats.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { myViewPager.setCurrentItem(0); }
        });
        View cGrp = findViewById(R.id.chip_groups);
        if (cGrp != null) cGrp.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                myViewPager.setCurrentItem(1);
                TextView rHeader = findViewById(R.id.recent_chats_header);
                if (rHeader != null) rHeader.setText("👥 Encrypted Groups (Tap + or Drawer to Create)");
            }
        });

        View thm = findViewById(R.id.drawer_theme);
        if (thm != null) {
            thm.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                    SharedPreferences sp = getSharedPreferences("FavChatPrefs", MODE_PRIVATE);
                    boolean nextLight = !sp.getBoolean("light_mode", false);
                    sp.edit().putBoolean("light_mode", nextLight).apply();
                    View rl = findViewById(R.id.main_root_layout);
                    if (rl != null) rl.setBackgroundColor(nextLight ? 0xFFF7F8FA : 0xFF0B141A);
                    Toast.makeText(MainActivity.this, nextLight ? "Light Mode" : "Deep Dark Mode", Toast.LENGTH_SHORT).show();
                }
            });
        }

        View hlp = findViewById(R.id.drawer_help);
        if (hlp != null) {
            hlp.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                    new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Hello Messenger • Security")
                        .setMessage("• Zero-Knowledge Per-Message Dynamic Encryption\n• One-Time QR & Expiring Invite Links\n• 12-Word Secret Recovery Phrase\n• Panic Wipe PIN & Invisible Ink")
                        .setPositiveButton("OK", null)
                        .show();
                }
            });
        }

        View lout = findViewById(R.id.drawer_logout);
        if (lout != null) {
            lout.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                    updateUserStatus("offline");
                    mAuth.signOut();
                    SendUserToLoginActivity();
                }
            });
        }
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
        String uid = (mAuth.getCurrentUser() != null ? mAuth.getCurrentUser().getUid() : "");
        RootRef.child("Users").child(uid).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (!(dataSnapshot.child("name").exists())) {
                    openScreen(SettingsActivity.class, false);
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
