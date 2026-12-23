package com.github.markpairdha.whatsapp;
import android.view.WindowManager;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                boolean locked = getSharedPreferences("FavChatPrefs", MODE_PRIVATE).getBoolean("app_lock_enabled", false);
                if (locked) {
                    startActivity(new Intent(SplashActivity.this, AppLockActivity.class));
                } else {
                            boolean decoyOn = getSharedPreferences("FavChatPrefs", MODE_PRIVATE).getBoolean("decoy_calc_enabled", false);
        if (decoyOn) {
            startActivity(new Intent(SplashActivity.this, CalculatorDecoyActivity.class));
            finish();
            return;
        }
                startActivity(new Intent(SplashActivity.this, MainActivity.class));
                }
                finish();
            }
        }, 1500);
    }
}
