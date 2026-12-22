package com.github.markpairdha.whatsapp;
import android.view.WindowManager;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;
import androidx.appcompat.app.AppCompatActivity;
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
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        currentUser = mAuth.getCurrentUser();
        if (currentUser != null) { currentUserID = currentUser.getUid(); CryptoHelper.ensureKeys(this, currentUserID); checkForAppUpdate(); }
        RootRef = FirebaseDatabase.getInstance().getReference();

        mToolbar = (Toolbar) findViewById(R.id.main_page_toolbar);
        setSupportActionBar(mToolbar);
        getSupportActionBar().setTitle("Favourite chat");

        myViewPager = (ViewPager) findViewById(R.id.main_tabs_pager);
        myTabsAccessorAdapter = new TabsAccessorAdapter(getSupportFragmentManager());
        myViewPager.setAdapter(myTabsAccessorAdapter);

        myTabLayout = (TabLayout) findViewById(R.id.main_tabs);
        myTabLayout.setupWithViewPager(myViewPager);
    }

    @Override
    protected void onStart()
    {
        super.onStart();
        if (currentUser == null)
        {
            SendUserToLoginActivity();
        }
        else
        {
            VerifyUserExistence();
        }
    }

    @Override
    protected void onStop()
    {
        super.onStop();

        if (currentUser != null)
        {
            updateUserStatus("offline");
        }
    }



    @Override
    protected void onDestroy()
    {
        super.onDestroy();

        if (currentUser != null)
        {
            updateUserStatus("offline");
        }
    }

    private void VerifyUserExistence() {
        String currentUserID = mAuth.getCurrentUser().getUid();
        RootRef.child("Users").child(currentUserID).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if((dataSnapshot.child("name").exists()))
                {
                    Toast.makeText(MainActivity.this, "Welcome", Toast.LENGTH_SHORT).show();
                }
                else
                {
                    startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {

            }
        });
    }


    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        super.onCreateOptionsMenu(menu);
        getMenuInflater().inflate(R.menu.options_menu,menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.main_quick_menu) {
            final String[] items = {
                "🔐 Secret QR Connect (One-Time)",
                "⏱ Storage & Chat Limit",
                "🔍 Find Friends",
                "👥 Create Group",
                "⚙️ Settings (Change Name = Wipe)",
                "🚪 Logout"
            };
            new AlertDialog.Builder(MainActivity.this)
                .setTitle("Favourite chat — Menu")
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) startActivity(new Intent(MainActivity.this, SecretQRActivity.class));
                        else if (which == 1) startActivity(new Intent(MainActivity.this, StorageLimitActivity.class));
                        else if (which == 2) startActivity(new Intent(MainActivity.this, FindFriendsActivity.class));
                        else if (which == 3) RequestNewGroup();
                        else if (which == 4) startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                        else if (which == 5) {
                            updateUserStatus("offline");
                            mAuth.signOut();
                            SendUserToLoginActivity();
                        }
                    }
                }).show();
            return true;
        }
        return super.onOptionsItemSelected(item);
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
                                startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)));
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

    private void RequestNewGroup()
    {
       AlertDialog.Builder builder = new AlertDialog.Builder(MainActivity.this,R.style.AlertDialog);
       builder.setTitle("Create Group");
       final EditText groupNameField = new EditText(MainActivity.this);
       groupNameField.setHint("Eg. ThunderBuddies");
       builder.setView(groupNameField);

       builder.setPositiveButton("Create", new DialogInterface.OnClickListener()
       {
           @Override
           public void onClick(DialogInterface dialogInterface, int i)
           {
              String groupName = groupNameField.getText().toString();

               if (TextUtils.isEmpty(groupName))
               {
                   Toast.makeText(MainActivity.this, "Please write Group Name...", Toast.LENGTH_SHORT).show();
               }
               else
               {
                   CreateNewGroup(groupName);
               }

           }
       });
       builder.setNegativeButton("Cancel", new DialogInterface.OnClickListener()
       {
           @Override
           public void onClick(DialogInterface dialogInterface, int i) {
              dialogInterface.cancel();
           }
       });
       builder.show();
    }

    private void CreateNewGroup(final String groupName)
    {
      RootRef.child("Groups").child(groupName).setValue("").addOnCompleteListener(new OnCompleteListener<Void>() {
          @Override
          public void onComplete(@NonNull Task<Void> task) {
              if (task.isSuccessful())
              {
                  Toast.makeText(MainActivity.this, groupName + " group is Created Successfully...", Toast.LENGTH_SHORT).show();
              }
          }
      });
    }

    private void SendUserToLoginActivity() {
        Intent loginIntent = new Intent(MainActivity.this, LoginActivity.class);
        loginIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(loginIntent);
    }

    private void SendUserToSettingsActivity() {
        Intent settingsIntent = new Intent(MainActivity.this, SettingsActivity.class);
        startActivity(settingsIntent);
    }
    private void SendUserToFindFriendsActivity()
    {
        Intent findFriendsIntent = new Intent(MainActivity.this, FindFriendsActivity.class);
        startActivity(findFriendsIntent);
    }
    private void updateUserStatus(String state)
    {
        String saveCurrentTime, saveCurrentDate;

        Calendar calendar = Calendar.getInstance();

        SimpleDateFormat currentDate = new SimpleDateFormat("MMM dd, yyyy");
        saveCurrentDate = currentDate.format(calendar.getTime());

        SimpleDateFormat currentTime = new SimpleDateFormat("hh:mm a");
        saveCurrentTime = currentTime.format(calendar.getTime());

        HashMap<String, Object> onlineStateMap = new HashMap<>();
        onlineStateMap.put("time", saveCurrentTime);
        onlineStateMap.put("date", saveCurrentDate);
        onlineStateMap.put("state", state);

        if (currentUserID != null) RootRef.child("Users").child(currentUserID).child("userState")
                .updateChildren(onlineStateMap);

    }
}