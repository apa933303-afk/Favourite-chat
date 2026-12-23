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

        findViewById(R.id.btn_step1_phone_email).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                CharSequence[] choices = {"📱 Login with Phone Number (OTP)", "✉️ Login / Register with Email"};
                new androidx.appcompat.app.AlertDialog.Builder(LoginActivity.this)
                    .setTitle("Optional Account Sign-In")
                    .setItems(choices, new android.content.DialogInterface.OnClickListener() {
                        @Override public void onClick(android.content.DialogInterface d, int w) {
                            if (w == 0) {
                                startActivity(new Intent(LoginActivity.this, PhoneLoginActivity.class));
                            } else {
                                showEmailLoginDialog();
                            }
                        }
                    }).show();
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

    private void showEmailLoginDialog() {
        android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.setPadding(50, 30, 50, 10);
        final EditText emailEt = new EditText(this);
        emailEt.setHint("Email Address...");
        final EditText passEt = new EditText(this);
        passEt.setHint("Password (min 6 chars)...");
        passEt.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        box.addView(emailEt);
        box.addView(passEt);

        new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Email Sign-In / Sign-Up")
            .setView(box)
            .setPositiveButton("Login", new android.content.DialogInterface.OnClickListener() {
                @Override public void onClick(android.content.DialogInterface d, int w) {
                    String em = emailEt.getText().toString().trim();
                    String pw = passEt.getText().toString().trim();
                    if (TextUtils.isEmpty(em) || TextUtils.isEmpty(pw)) return;
                    mAuth.signInWithEmailAndPassword(em, pw).addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                        @Override public void onComplete(@NonNull Task<AuthResult> task) {
                            if (task.isSuccessful()) {
                                startActivity(new Intent(LoginActivity.this, MainActivity.class));
                                finish();
                            } else {
                                Toast.makeText(LoginActivity.this, "Login failed or account not found", Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                }
            })
            .setNeutralButton("Create Account", new android.content.DialogInterface.OnClickListener() {
                @Override public void onClick(android.content.DialogInterface d, int w) {
                    String em = emailEt.getText().toString().trim();
                    String pw = passEt.getText().toString().trim();
                    if (TextUtils.isEmpty(em) || pw.length() < 6) return;
                    mAuth.createUserWithEmailAndPassword(em, pw).addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                        @Override public void onComplete(@NonNull Task<AuthResult> task) {
                            if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                                String uid = mAuth.getCurrentUser().getUid();
                                RootRef.child("Users").child(uid).child("uid").setValue(uid);
                                startActivity(new Intent(LoginActivity.this, MainActivity.class));
                                finish();
                            }
                        }
                    });
                }
            })
            .show();
    }
}