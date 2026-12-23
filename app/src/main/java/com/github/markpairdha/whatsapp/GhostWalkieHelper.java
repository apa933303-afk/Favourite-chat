package com.github.markpairdha.whatsapp;

import android.content.Context;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.util.Base64;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.HashMap;

public class GhostWalkieHelper {

    private static MediaRecorder recorder;
    private static String tempAudioPath;
    private static boolean isRecording = false;

    public static void toggleWalkieTalkie(final Context ctx, final String senderId, final String receiverId) {
        if (!isRecording) {
            try {
                File outFile = new File(ctx.getCacheDir(), "walkie_tx.3gp");
                tempAudioPath = outFile.getAbsolutePath();
                recorder = new MediaRecorder();
                recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
                recorder.setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP);
                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB);
                recorder.setOutputFile(tempAudioPath);
                recorder.prepare();
                recorder.start();
                isRecording = true;
                HapticHelper.tick(ctx);
                Toast.makeText(ctx, "🎙️ WALKIE LIVE: बोलिए... (भेजने के लिए दोबारा दबाएं)", Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                isRecording = false;
                Toast.makeText(ctx, "Mic Permission दें या दोबारा दबाएं", Toast.LENGTH_SHORT).show();
            }
        } else {
            try {
                recorder.stop();
                recorder.release();
                recorder = null;
                isRecording = false;

                File f = new File(tempAudioPath);
                FileInputStream fis = new FileInputStream(f);
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[1024];
                int n;
                while ((n = fis.read(buf)) != -1) bos.write(buf, 0, n);
                fis.close();
                f.delete();

                String audioB64 = Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP);
                String encAudio = CryptoHelper.encrypt(audioB64, senderId, receiverId);

                DatabaseReference ref = FirebaseDatabase.getInstance().getReference()
                        .child("WalkieStream").child(receiverId).child(senderId);
                HashMap<String, Object> packet = new HashMap<>();
                packet.put("audio", encAudio);
                packet.put("ts", System.currentTimeMillis());
                ref.push().setValue(packet);

                HapticHelper.success(ctx);
                Toast.makeText(ctx, "📡 Walkie Voice Transmitted & Wiped!", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                isRecording = false;
            }
        }
    }

    public static void listenIncomingWalkie(final Context ctx, final String myId, final String friendId) {
        final DatabaseReference ref = FirebaseDatabase.getInstance().getReference()
                .child("WalkieStream").child(myId).child(friendId);

        ref.addChildEventListener(new ChildEventListener() {
            @Override
            public void onChildAdded(@NonNull DataSnapshot snapshot, String prev) {
                if (!snapshot.exists()) return;
                String encAudio = snapshot.child("audio").getValue(String.class);
                snapshot.getRef().removeValue();
                if (encAudio == null) return;

                try {
                    String b64 = CryptoHelper.decrypt(encAudio, myId, friendId);
                    byte[] bytes = Base64.decode(b64, Base64.NO_WRAP);
                    final File rxFile = new File(ctx.getCacheDir(), "walkie_rx_" + System.currentTimeMillis() + ".3gp");
                    FileOutputStream fos = new FileOutputStream(rxFile);
                    fos.write(bytes);
                    fos.close();

                    Toast.makeText(ctx, "📻 Incoming Ghost Walkie Voice...", Toast.LENGTH_SHORT).show();
                    MediaPlayer mp = new MediaPlayer();
                    mp.setDataSource(rxFile.getAbsolutePath());
                    mp.prepare();
                    mp.start();
                    mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                        @Override public void onCompletion(MediaPlayer mediaPlayer) {
                            mediaPlayer.release();
                            rxFile.delete();
                        }
                    });
                } catch (Exception ignored) {}
            }
            @Override public void onChildChanged(@NonNull DataSnapshot s, String p) {}
            @Override public void onChildRemoved(@NonNull DataSnapshot s) {}
            @Override public void onChildMoved(@NonNull DataSnapshot s, String p) {}
            @Override public void onCancelled(@NonNull DatabaseError e) {}
        });
    }
}
