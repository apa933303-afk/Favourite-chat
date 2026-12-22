package com.github.markpairdha.whatsapp;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class InAppUpdater {
    public static void check(final Activity activity) {
        final int currentVersion = BuildConfig.VERSION_CODE;
        FirebaseDatabase.getInstance().getReference().child("AppUpdate")
            .addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    Integer latest = snapshot.child("version").getValue(Integer.class);
                    final String apkUrl = snapshot.child("apkUrl").getValue(String.class);
                    if (latest != null && latest > currentVersion && apkUrl != null && !apkUrl.isEmpty()) {
                        new AlertDialog.Builder(activity)
                            .setTitle("🚀 New Update Available (v" + latest + ")")
                            .setMessage("Favourite chat का नया वर्जन तैयार है! बिना ब्राउज़र खोले सीधे यहीं से अपडेट करें:")
                            .setCancelable(false)
                            .setPositiveButton("Update Now", new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    downloadAndInstall(activity, apkUrl);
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

    private static void downloadAndInstall(final Activity activity, final String apkUrl) {
        final ProgressDialog pd = new ProgressDialog(activity);
        pd.setTitle("Downloading Update...");
        pd.setMessage("कृपया प्रतीक्षा करें, नया वर्जन डाउनलोड हो रहा है...");
        pd.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        pd.setMax(100);
        pd.setCancelable(false);
        pd.show();

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    URL url = new URL(apkUrl);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setInstanceFollowRedirects(true);
                    conn.connect();
                    int totalSize = conn.getContentLength();

                    File outFile = new File(activity.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "favchat_update.apk");
                    if (outFile.exists()) outFile.delete();

                    InputStream is = conn.getInputStream();
                    FileOutputStream fos = new FileOutputStream(outFile);
                    byte[] buffer = new byte[4096];
                    int len;
                    long downloaded = 0;
                    while ((len = is.read(buffer)) != -1) {
                        downloaded += len;
                        fos.write(buffer, 0, len);
                        if (totalSize > 0) {
                            final int progress = (int) ((downloaded * 100) / totalSize);
                            activity.runOnUiThread(new Runnable() {
                                @Override
                                public void run() { pd.setProgress(progress); }
                            });
                        }
                    }
                    fos.close();
                    is.close();

                    activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            pd.dismiss();
                            installApk(activity, outFile);
                        }
                    });
                } catch (final Exception e) {
                    activity.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            pd.dismiss();
                            Toast.makeText(activity, "Update failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }

    private static void installApk(Activity activity, File file) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        Uri uri;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            uri = FileProvider.getUriForFile(activity, activity.getPackageName() + ".provider", file);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } else {
            uri = Uri.fromFile(file);
        }
        intent.setDataAndType(uri, "application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        activity.startActivity(intent);
    }
}
