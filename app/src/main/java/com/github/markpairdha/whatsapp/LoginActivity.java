package com.github.markpairdha.whatsapp;
import android.view.WindowManager;

import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;

public class LoginActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private ProgressDialog loadingBar;
    private DatabaseReference RootRef;
    private String chosenName = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();
        RootRef = FirebaseDatabase.getInstance().getReference();
        loadingBar = new ProgressDialog(this);

        final LinearLayout step1 = findViewById(R.id.onboard_step1);
        final LinearLayout step2 = findViewById(R.id.onboard_step2);
        final LinearLayout step3 = findViewById(R.id.onboard_step3);
        final EditText nameInput = findViewById(R.id.onboard_name_input);

        findViewById(R.id.btn_step1_create).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                step1.setVisibility(View.GONE);
                step2.setVisibility(View.VISIBLE);
            }
        });

        findViewById(R.id.btn_step1_restore).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(LoginActivity.this, RecoveryActivity.class);
                i.putExtra("restore_mode", true);
                startActivity(i);
            }
        });

        findViewById(R.id.btn_step2_continue).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                chosenName = nameInput.getText().toString().trim();
                if (TextUtils.isEmpty(chosenName)) {
                    Toast.makeText(LoginActivity.this, "Please enter a display name", Toast.LENGTH_SHORT).show();
                    return;
                }
                step2.setVisibility(View.GONE);
                step3.setVisibility(View.VISIBLE);
            }
        });

        findViewById(R.id.btn_step3_finish).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                loadingBar.setTitle("Setting Up Vault");
                loadingBar.setMessage("Zero-Knowledge ID तैयार हो रही है...");
                loadingBar.setCanceledOnTouchOutside(false);
                loadingBar.show();

                mAuth.signInAnonymously().addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        loadingBar.dismiss();
                        if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                            String uid = mAuth.getCurrentUser().getUid();
                            HashMap<String, Object> map = new HashMap<>();
                            map.put("uid", uid);
                            map.put("name", chosenName);
                            map.put("status", "Encrypted on Hello Messenger");
                            RootRef.child("Users").child(uid).updateChildren(map);

                            Intent mainIntent = new Intent(LoginActivity.this, MainActivity.class);
                            mainIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(mainIntent);
                            finish();
                        } else {
                            String err = task.getException() != null ? task.getException().getMessage() : "Error";
                            Toast.makeText(LoginActivity.this, "Error: " + err, Toast.LENGTH_LONG).show();
                        }
                    }
                });
            }
        });
    }
}
