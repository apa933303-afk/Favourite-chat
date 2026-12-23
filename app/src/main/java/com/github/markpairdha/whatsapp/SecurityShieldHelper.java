package com.github.markpairdha.whatsapp;

import android.app.Activity;
import android.content.DialogInterface;
import android.os.Debug;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.io.File;

public class SecurityShieldHelper {

    public static boolean isDeviceRooted() {
        String[] paths = {
            "/system/app/Superuser.apk", "/sbin/su", "/system/bin/su",
            "/system/xbin/su", "/data/local/xbin/su", "/data/local/bin/su",
            "/system/sd/xbin/su", "/system/bin/failsafe/su", "/data/local/su", "/su/bin/su"
        };
        for (String path : paths) {
            if (new File(path).exists()) return true;
        }
        return false;
    }

    public static boolean isDebuggerAttached() {
        return Debug.isDebuggerConnected() || Debug.waitingForDebugger();
    }

    public static void auditEnvironment(final Activity act) {
        if (isDebuggerAttached()) {
            Toast.makeText(act, "Security Alert: Debugger detected. Closing session.", Toast.LENGTH_LONG).show();
            act.finishAffinity();
            return;
        }
        if (isDeviceRooted()) {
            new AlertDialog.Builder(act)
                .setTitle("Security Warning: Rooted Device")
                .setMessage("This device appears to be rooted. On rooted devices, OS-level tools may access screen or RAM despite end-to-end encryption.")
                .setPositiveButton("I Understand", null)
                .show();
        }
    }
}
