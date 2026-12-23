package com.github.markpairdha.whatsapp;

import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.google.firebase.database.FirebaseDatabase;

public class GhostAccountSwitcher {

    public static void showSwitcherDialog(final Context ctx) {
        final String uid = SafeSessionHelper.getUid();
        if (uid.isEmpty()) return;

        final SharedPreferences sp = ctx.getSharedPreferences("FavChatPrefs", Context.MODE_PRIVATE);
        final boolean isGhost = sp.getBoolean("is_ghost_profile", false);
        final String mainName = sp.getString("saved_main_name", "Main User");
        final String ghostName = sp.getString("saved_ghost_name", "Ghost_Shadow");

        CharSequence[] items = {
            (isGhost ? "👤 Switch to Main Identity (" + mainName + ")" : "✅ Active: Main Identity (" + mainName + ")"),
            (isGhost ? "✅ Active: Ghost Identity (" + ghostName + ")" : "🎭 Switch to Ghost Identity (" + ghostName + ")"),
            "✏️ Edit Ghost Identity Name"
        };

        new AlertDialog.Builder(ctx)
            .setTitle("👻 Multi-Account Ghost Switcher")
            .setItems(items, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    if (which == 0 && isGhost) {
                        sp.edit().putBoolean("is_ghost_profile", false).apply();
                        FirebaseDatabase.getInstance().getReference().child("Users").child(uid).child("name").setValue(mainName);
                        HapticHelper.success(ctx);
                        Toast.makeText(ctx, "👤 Switched to Main Identity: " + mainName, Toast.LENGTH_SHORT).show();
                    } else if (which == 1 && !isGhost) {
                        sp.edit().putBoolean("is_ghost_profile", true).apply();
                        FirebaseDatabase.getInstance().getReference().child("Users").child(uid).child("name").setValue(ghostName);
                        HapticHelper.success(ctx);
                        Toast.makeText(ctx, "🎭 Switched to Ghost Identity: " + ghostName, Toast.LENGTH_SHORT).show();
                    } else if (which == 2) {
                        final EditText et = new EditText(ctx);
                        et.setText(ghostName);
                        new AlertDialog.Builder(ctx)
                            .setTitle("Set Ghost Profile Name")
                            .setView(et)
                            .setPositiveButton("Save", new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface d, int w) {
                                    String g = et.getText().toString().trim();
                                    if (!g.isEmpty()) {
                                        sp.edit().putString("saved_ghost_name", g).apply();
                                        Toast.makeText(ctx, "✅ Ghost Name Saved: " + g, Toast.LENGTH_SHORT).show();
                                    }
                                }
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                    }
                }
            })
            .show();
    }
}
