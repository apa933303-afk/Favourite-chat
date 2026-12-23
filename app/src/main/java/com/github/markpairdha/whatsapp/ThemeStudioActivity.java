package com.github.markpairdha.whatsapp;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class ThemeStudioActivity extends AppCompatActivity {

    private LinearLayout previewBox;
    private TextView previewSender, previewReceiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFFFFFDF5);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundResource(R.drawable.golden_profile_header);
        header.setPadding(44, 44, 44, 40);

        TextView title = new TextView(this);
        title.setText("🎨 Telegram-Style Theme Studio");
        title.setTextColor(0xFF1A1200);
        title.setTextSize(22f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        header.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Create your own theme, edit colors & share with friends");
        sub.setTextColor(0xFF3E2723);
        sub.setTextSize(12f);
        header.addView(sub);
        root.addView(header);

        // Live Chat Preview Card
        previewBox = new LinearLayout(this);
        previewBox.setOrientation(LinearLayout.VERTICAL);
        previewBox.setPadding(32, 32, 32, 32);
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pLp.setMargins(32, 28, 32, 20);
        previewBox.setLayoutParams(pLp);

        previewReceiver = new TextView(this);
        previewReceiver.setText("👋 Hey! Look at my custom Hello Messenger theme!");
        previewReceiver.setPadding(32, 22, 32, 22);
        previewBox.addView(previewReceiver);

        previewSender = new TextView(this);
        previewSender.setText("👑 Looks super clean & royal! Share theme code!");
        previewSender.setPadding(32, 22, 32, 22);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sLp.gravity = Gravity.END;
        sLp.setMargins(0, 18, 0, 0);
        previewSender.setLayoutParams(sLp);
        previewBox.addView(previewSender);
        root.addView(previewBox);

        refreshPreview();

        // Preset Luxury Themes Row
        String[][] presets = {
            {"👑 Royal 24K Gold (Default)", "#FFFDF5", "#FFE082", "#FFFFFF", "#111111"},
            {"🖤 Obsidian Midnight Dark", "#0B0B0E", "#FFC107", "#1C1C22", "#FFFFFF"},
            {"💚 Telegram Classic Mint", "#E7EFEA", "#DCF8C6", "#FFFFFF", "#111111"},
            {"💙 Arctic Ocean Blue", "#EEF5FF", "#BBDEFB", "#FFFFFF", "#0D47A1"},
            {"💜 Royal Amethyst Velvet", "#140D1F", "#CE93D8", "#241934", "#FFFFFF"}
        };

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(32, 10, 32, 32);

        for (final String[] pr : presets) {
            Button b = new Button(this);
            b.setText(pr[0]);
            b.setAllCaps(false);
            b.setBackgroundResource(R.drawable.royal_setting_card);
            b.setTextColor(0xFF111111);
            b.setTypeface(null, android.graphics.Typeface.BOLD);
            LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 125);
            bLp.setMargins(0, 0, 0, 14);
            b.setLayoutParams(bLp);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    ThemeManagerHelper.saveTheme(ThemeStudioActivity.this,
                        Color.parseColor(pr[1]), Color.parseColor(pr[2]), Color.parseColor(pr[3]), Color.parseColor(pr[4]));
                    refreshPreview();
                    HapticHelper.success(ThemeStudioActivity.this);
                    Toast.makeText(ThemeStudioActivity.this, "✅ Applied: " + pr[0], Toast.LENGTH_SHORT).show();
                }
            });
            list.addView(b);
        }

        // Custom Hex Color Editor (Create New Theme)
        Button customBtn = new Button(this);
        customBtn.setText("🖌️ Create New Theme (Custom Hex Colors)");
        customBtn.setAllCaps(false);
        customBtn.setBackgroundResource(R.drawable.btn_emerald_pill);
        customBtn.setTextColor(0xFF1A1200);
        customBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 130);
        cLp.setMargins(0, 10, 0, 14);
        customBtn.setLayoutParams(cLp);
        customBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showCustomColorDialog(); }
        });
        list.addView(customBtn);

        // Share Theme Code
        Button shareBtn = new Button(this);
        shareBtn.setText("📤 Share My Theme Code");
        shareBtn.setAllCaps(false);
        shareBtn.setBackgroundResource(R.drawable.drawer_privacy_pill);
        shareBtn.setTextColor(0xFF1A1200);
        shareBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams shLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 125);
        shLp.setMargins(0, 0, 0, 14);
        shareBtn.setLayoutParams(shLp);
        shareBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String code = ThemeManagerHelper.exportThemeCode(ThemeStudioActivity.this);
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("HelloTheme", code));
                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("text/plain");
                share.putExtra(Intent.EXTRA_TEXT, code);
                startActivity(Intent.createChooser(share, "Share Theme Code"));
            }
        });
        list.addView(shareBtn);

        // Import Theme Code
        Button importBtn = new Button(this);
        importBtn.setText("📥 Import Friend's Theme Code");
        importBtn.setAllCaps(false);
        importBtn.setBackgroundResource(R.drawable.royal_setting_card);
        importBtn.setTextColor(0xFF1A1200);
        importBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams imLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 125);
        imLp.setMargins(0, 0, 0, 14);
        importBtn.setLayoutParams(imLp);
        importBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                final EditText et = new EditText(ThemeStudioActivity.this);
                et.setHint("Paste HELLOTHEME#... code here");
                new AlertDialog.Builder(ThemeStudioActivity.this)
                    .setTitle("Import Theme")
                    .setView(et)
                    .setPositiveButton("Apply Theme", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            if (ThemeManagerHelper.importThemeCode(ThemeStudioActivity.this, et.getText().toString())) {
                                refreshPreview();
                                Toast.makeText(ThemeStudioActivity.this, "🎨 Custom Theme Applied!", Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(ThemeStudioActivity.this, "Invalid Theme Code", Toast.LENGTH_SHORT).show();
                            }
                        }
                    }).setNegativeButton("Cancel", null).show();
            }
        });
        list.addView(importBtn);

        // Telegram-style 'Send with Enter' Switch
        Switch enterSwitch = new Switch(this);
        enterSwitch.setText("⌨️ Send Message with Enter Key");
        enterSwitch.setTextColor(0xFF111111);
        enterSwitch.setTextSize(15f);
        enterSwitch.setPadding(24, 24, 24, 24);
        enterSwitch.setChecked(ThemeManagerHelper.isSendWithEnter(this));
        enterSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                getSharedPreferences("HelloThemePrefs", MODE_PRIVATE).edit().putBoolean("send_with_enter", isChecked).apply();
            }
        });
        list.addView(enterSwitch);

        // Reset to Default
        Button resetBtn = new Button(this);
        resetBtn.setText("🔄 Reset to Default Royal Gold");
        resetBtn.setAllCaps(false);
        resetBtn.setBackgroundColor(0xFFFFEBEE);
        resetBtn.setTextColor(0xFFC62828);
        resetBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ThemeManagerHelper.resetToDefault(ThemeStudioActivity.this);
                refreshPreview();
                Toast.makeText(ThemeStudioActivity.this, "Reset to Default Royal Gold", Toast.LENGTH_SHORT).show();
            }
        });
        list.addView(resetBtn);

        root.addView(list);
        scroll.addView(root);
        setContentView(scroll);
    }

    private void refreshPreview() {
        previewBox.setBackgroundColor(ThemeManagerHelper.getChatBgColor(this));
        previewSender.setBackground(ThemeManagerHelper.makeBubbleDrawable(ThemeManagerHelper.getSenderBubbleColor(this), true));
        previewSender.setTextColor(Color.BLACK);
        previewReceiver.setBackground(ThemeManagerHelper.makeBubbleDrawable(ThemeManagerHelper.getReceiverBubbleColor(this), false));
        previewReceiver.setTextColor(ThemeManagerHelper.getBubbleTextColor(this));
    }

    private void showCustomColorDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 24, 48, 10);

        final EditText bgEt = new EditText(this); bgEt.setHint("Chat Background Hex (Eg. #121212)");
        final EditText sEt = new EditText(this); sEt.setHint("My Bubble Hex (Eg. #FFD54F)");
        final EditText rEt = new EditText(this); rEt.setHint("Friend Bubble Hex (Eg. #263238)");
        final EditText tEt = new EditText(this); tEt.setHint("Text Color Hex (Eg. #FFFFFF)");
        box.addView(bgEt); box.addView(sEt); box.addView(rEt); box.addView(tEt);

        new AlertDialog.Builder(this)
            .setTitle("Create Custom Theme")
            .setView(box)
            .setPositiveButton("Apply & Save", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    try {
                        int bg = Color.parseColor(bgEt.getText().toString().trim());
                        int sc = Color.parseColor(sEt.getText().toString().trim());
                        int rc = Color.parseColor(rEt.getText().toString().trim());
                        int tc = Color.parseColor(tEt.getText().toString().trim());
                        ThemeManagerHelper.saveTheme(ThemeStudioActivity.this, bg, sc, rc, tc);
                        refreshPreview();
                        Toast.makeText(ThemeStudioActivity.this, "🎨 New Theme Created!", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        Toast.makeText(ThemeStudioActivity.this, "Use valid hex like #121212", Toast.LENGTH_SHORT).show();
                    }
                }
            }).setNegativeButton("Cancel", null).show();
    }
}
