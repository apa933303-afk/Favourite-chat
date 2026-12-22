package com.github.markpairdha.whatsapp;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class StorageLimitActivity extends AppCompatActivity {

    private RadioGroup radioGroup;
    private EditText customInput;
    private TextView currentLabel;
    private Button saveBtn;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.activity_storage_limit);

        prefs = getSharedPreferences("FavChatPrefs", MODE_PRIVATE);
        radioGroup = findViewById(R.id.limit_radio_group);
        customInput = findViewById(R.id.custom_limit_input);
        currentLabel = findViewById(R.id.current_limit_label);
        saveBtn = findViewById(R.id.btn_save_limit);

        int savedLimit = prefs.getInt("chat_msg_limit", 0);
        updateLabel(savedLimit);

        if (savedLimit == 0) radioGroup.check(R.id.rb_no_limit);
        else if (savedLimit == 5000) radioGroup.check(R.id.rb_5000);
        else if (savedLimit == 1000) radioGroup.check(R.id.rb_1000);
        else if (savedLimit == 500) radioGroup.check(R.id.rb_500);
        else if (savedLimit == 100) radioGroup.check(R.id.rb_100);
        else {
            radioGroup.check(R.id.rb_custom);
            customInput.setText(String.valueOf(savedLimit));
        }

        saveBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int id = radioGroup.getCheckedRadioButtonId();
                int limit = 0;
                if (id == R.id.rb_5000) limit = 5000;
                else if (id == R.id.rb_1000) limit = 1000;
                else if (id == R.id.rb_500) limit = 500;
                else if (id == R.id.rb_100) limit = 100;
                else if (id == R.id.rb_custom) {
                    String val = customInput.getText().toString().trim();
                    if (TextUtils.isEmpty(val) || Integer.parseInt(val) <= 0) {
                        Toast.makeText(StorageLimitActivity.this, "कृपया 1 या उससे बड़ी संख्या डालें", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    limit = Integer.parseInt(val);
                }
                prefs.edit().putInt("chat_msg_limit", limit).apply();
                updateLabel(limit);
                Toast.makeText(StorageLimitActivity.this, "Chat Limit Saved!", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void updateLabel(int limit) {
        currentLabel.setText(limit == 0 ? "Current Limit: No Limit" : "Current Limit: " + limit + " मैसेज");
    }
}
