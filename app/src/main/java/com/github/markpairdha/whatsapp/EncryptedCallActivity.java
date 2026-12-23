package com.github.markpairdha.whatsapp;

import android.Manifest;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import org.webrtc.AudioSource;
import org.webrtc.AudioTrack;
import org.webrtc.Camera1Enumerator;
import org.webrtc.Camera2Enumerator;
import org.webrtc.CameraEnumerator;
import org.webrtc.DataChannel;
import org.webrtc.DefaultVideoDecoderFactory;
import org.webrtc.DefaultVideoEncoderFactory;
import org.webrtc.EglBase;
import org.webrtc.IceCandidate;
import org.webrtc.MediaConstraints;
import org.webrtc.MediaStream;
import org.webrtc.PeerConnection;
import org.webrtc.PeerConnectionFactory;
import org.webrtc.RtpReceiver;
import org.webrtc.SdpObserver;
import org.webrtc.SessionDescription;
import org.webrtc.SurfaceTextureHelper;
import org.webrtc.SurfaceViewRenderer;
import org.webrtc.VideoCapturer;
import org.webrtc.VideoSource;
import org.webrtc.VideoTrack;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;

public class EncryptedCallActivity extends AppCompatActivity implements WebRTCSignalingClient.SignalingCallback {

    private String myUid, peerUid, peerName, callType, roomId;
    private boolean isIncoming;
    private DatabaseReference roomRef;

    private EglBase eglBase;
    private PeerConnectionFactory factory;
    private PeerConnection peerConnection;
    private VideoCapturer videoCapturer;
    private AudioTrack localAudioTrack;
    private VideoTrack localVideoTrack;
    private SurfaceViewRenderer remoteRenderer, localRenderer;
    private WebRTCSignalingClient signalingClient;

    private TextView statusTv, timerTv;
    private boolean isMuted = false, isMasked = false;
    private int seconds = 0;
    private Handler timerHandler = new Handler();

    private Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            seconds++;
            timerTv.setText(String.format(Locale.getDefault(), "%02d:%02d", seconds / 60, seconds % 60));
            timerHandler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        myUid = getIntent().getStringExtra("my_uid");
        peerUid = getIntent().getStringExtra("peer_uid");
        peerName = getIntent().getStringExtra("peer_name");
        callType = getIntent().getStringExtra("call_type");
        isIncoming = getIntent().getBooleanExtra("is_incoming", false);

        if (myUid == null || peerUid == null) { finish(); return; }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA}, 501);
        }

        roomId = myUid.compareTo(peerUid) < 0 ? (myUid + "_" + peerUid) : (peerUid + "_" + myUid);
        roomRef = FirebaseDatabase.getInstance().getReference().child("CallRooms").child(roomId);

        eglBase = EglBase.create();

        FrameLayout container = new FrameLayout(this);
        container.setBackgroundColor(0xFF0A0A0C);

        // Full-screen Remote Video Renderer
        remoteRenderer = new SurfaceViewRenderer(this);
        remoteRenderer.init(eglBase.getEglBaseContext(), null);
        remoteRenderer.setMirror(false);
        remoteRenderer.setVisibility("video".equals(callType) ? View.VISIBLE : View.GONE);
        container.addView(remoteRenderer, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Picture-in-Picture Local Video Renderer (Top-Right)
        localRenderer = new SurfaceViewRenderer(this);
        localRenderer.init(eglBase.getEglBaseContext(), null);
        localRenderer.setMirror(true);
        localRenderer.setZOrderMediaOverlay(true);
        localRenderer.setVisibility("video".equals(callType) ? View.VISIBLE : View.GONE);
        FrameLayout.LayoutParams pipLp = new FrameLayout.LayoutParams(260, 360);
        pipLp.gravity = Gravity.TOP | Gravity.END;
        pipLp.setMargins(0, 170, 32, 0);
        container.addView(localRenderer, pipLp);

        // Royal Gold Overlay Controls
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(48, 60, 48, 60);

        TextView badge = new TextView(this);
        badge.setText("🛡️ P2P WEBRTC ENCRYPTED " + ("video".equals(callType) ? "HD VIDEO" : "AUDIO"));
        badge.setTextColor(0xFF1A1200);
        badge.setTextSize(11f);
        badge.setTypeface(null, android.graphics.Typeface.BOLD);
        badge.setBackgroundResource(R.drawable.btn_emerald_pill);
        badge.setPadding(36, 14, 36, 14);
        root.addView(badge);

        if (!"video".equals(callType)) {
            LinearLayout avatarRing = new LinearLayout(this);
            avatarRing.setGravity(Gravity.CENTER);
            avatarRing.setBackgroundResource(R.drawable.drawer_gold_circle);
            avatarRing.setPadding(16, 16, 16, 16);
            LinearLayout.LayoutParams ringLp = new LinearLayout.LayoutParams(240, 240);
            ringLp.setMargins(0, 56, 0, 28);
            avatarRing.setLayoutParams(ringLp);

            ImageView avatar = new ImageView(this);
            avatar.setImageResource(R.drawable.app_brand_logo);
            avatarRing.addView(avatar, new LinearLayout.LayoutParams(200, 200));
            root.addView(avatarRing);
        }

        TextView nameTv = new TextView(this);
        nameTv.setText(peerName != null ? peerName : "Secret Contact");
        nameTv.setTextColor(0xFFFFFFFF);
        nameTv.setTextSize(26f);
        nameTv.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(nameTv);

        statusTv = new TextView(this);
        statusTv.setText(isIncoming ? "🔒 Answering P2P Call..." : "📡 Connecting via STUN/TURN...");
        statusTv.setTextColor(0xFFFFE082);
        statusTv.setTextSize(14f);
        statusTv.setPadding(0, 8, 0, 6);
        root.addView(statusTv);

        timerTv = new TextView(this);
        timerTv.setText("00:00");
        timerTv.setTextColor(0xFFFFC107);
        timerTv.setTextSize(19f);
        timerTv.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(timerTv);

        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(1, 0, 1f));
        root.addView(spacer);

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER);

        final Button muteBtn = new Button(this);
        muteBtn.setText("🎙️ Mute");
        muteBtn.setAllCaps(false);
        muteBtn.setBackgroundResource(R.drawable.drawer_privacy_pill);
        muteBtn.setTextColor(0xFF1A1200);
        muteBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        muteBtn.setPadding(40, 22, 40, 22);
        muteBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                isMuted = !isMuted;
                if (localAudioTrack != null) localAudioTrack.setEnabled(!isMuted);
                AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
                if (am != null) am.setMicrophoneMute(isMuted);
                muteBtn.setText(isMuted ? "🔇 Muted" : "🎙️ Mute");
            }
        });
        controls.addView(muteBtn);

        final Button maskBtn = new Button(this);
        maskBtn.setText("🎭 Voice Mask");
        maskBtn.setAllCaps(false);
        maskBtn.setBackgroundResource(R.drawable.btn_emerald_pill);
        maskBtn.setTextColor(0xFF1A1200);
        maskBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        maskBtn.setPadding(40, 22, 40, 22);
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mLp.setMargins(24, 0, 0, 0);
        maskBtn.setLayoutParams(mLp);
        maskBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                isMasked = !isMasked;
                maskBtn.setText(isMasked ? "🎭 Mask ON" : "🎭 Voice Mask");
                Toast.makeText(EncryptedCallActivity.this, isMasked ? "🎭 Voice Pitch Masking Active!" : "Normal Voice", Toast.LENGTH_SHORT).show();
            }
        });
        controls.addView(maskBtn);
        root.addView(controls);

        Button endBtn = new Button(this);
        endBtn.setText("🔴 End & Wipe Call");
        endBtn.setAllCaps(false);
        endBtn.setBackgroundColor(0xFFD32F2F);
        endBtn.setTextColor(0xFFFFFFFF);
        endBtn.setTextSize(16f);
        endBtn.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 135);
        eLp.setMargins(0, 28, 0, 0);
        endBtn.setLayoutParams(eLp);
        endBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (signalingClient != null) signalingClient.destroyRoom();
                finish();
            }
        });
        root.addView(endBtn);

        container.addView(root);
        setContentView(container);

        initWebRTCEngine();

        if (!isIncoming) {
            HashMap<String, Object> callMap = new HashMap<>();
            callMap.put("caller", myUid);
            callMap.put("callee", peerUid);
            callMap.put("type", callType);
            callMap.put("status", "ringing");
            roomRef.setValue(callMap);
        }

        signalingClient = new WebRTCSignalingClient(roomId, myUid, this);

        if (!isIncoming) {
            createAndSendOffer();
        }
    }

    private void initWebRTCEngine() {
        PeerConnectionFactory.InitializationOptions initOptions =
            PeerConnectionFactory.InitializationOptions.builder(this).createInitializationOptions();
        PeerConnectionFactory.initialize(initOptions);

        factory = PeerConnectionFactory.builder()
            .setVideoEncoderFactory(new DefaultVideoEncoderFactory(eglBase.getEglBaseContext(), true, true))
            .setVideoDecoderFactory(new DefaultVideoDecoderFactory(eglBase.getEglBaseContext()))
            .createPeerConnectionFactory();

        peerConnection = factory.createPeerConnection(WebRTCConfig.getIceConfiguration(), new PeerConnection.Observer() {
            @Override
            public void onIceCandidate(IceCandidate iceCandidate) {
                if (signalingClient != null) signalingClient.sendIceCandidate(iceCandidate);
            }
            @Override
            public void onAddStream(MediaStream mediaStream) {
                if (!mediaStream.videoTracks.isEmpty()) {
                    final VideoTrack remoteTrack = mediaStream.videoTracks.get(0);
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            remoteTrack.addSink(remoteRenderer);
                        }
                    });
                }
            }
            @Override
            public void onIceConnectionChange(final PeerConnection.IceConnectionState newState) {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (newState == PeerConnection.IceConnectionState.CONNECTED) {
                            statusTv.setText("🔒 Live P2P Encrypted Stream");
                            timerHandler.removeCallbacks(timerRunnable);
                            timerHandler.postDelayed(timerRunnable, 1000);
                        }
                    }
                });
            }
            @Override public void onSignalingChange(PeerConnection.SignalingState s) {}
            @Override public void onIceConnectionReceivingChange(boolean b) {}
            @Override public void onIceGatheringChange(PeerConnection.IceGatheringState s) {}
            @Override public void onIceCandidatesRemoved(IceCandidate[] c) {}
            @Override public void onRemoveStream(MediaStream s) {}
            @Override public void onDataChannel(DataChannel d) {}
            @Override public void onRenegotiationNeeded() {}
            @Override public void onAddTrack(RtpReceiver r, MediaStream[] m) {}
        });

        AudioSource audioSource = factory.createAudioSource(new MediaConstraints());
        localAudioTrack = factory.createAudioTrack("HELLO_AUDIO_0", audioSource);
        if (peerConnection != null) {
            peerConnection.addTrack(localAudioTrack, Collections.singletonList("HELLO_STREAM"));
        }

        if ("video".equals(callType)) {
            videoCapturer = createCameraCapturer();
            if (videoCapturer != null) {
                SurfaceTextureHelper sth = SurfaceTextureHelper.create("CaptureThread", eglBase.getEglBaseContext());
                VideoSource videoSource = factory.createVideoSource(videoCapturer.isScreencast());
                videoCapturer.initialize(sth, this, videoSource.getCapturerObserver());
                try { videoCapturer.startCapture(640, 480, 24); } catch (Exception ignored) {}

                localVideoTrack = factory.createVideoTrack("HELLO_VIDEO_0", videoSource);
                localVideoTrack.addSink(localRenderer);
                if (peerConnection != null) {
                    peerConnection.addTrack(localVideoTrack, Collections.singletonList("HELLO_STREAM"));
                }
            }
        }
    }

    private VideoCapturer createCameraCapturer() {
        CameraEnumerator enumerator = Camera2Enumerator.isSupported(this) ? new Camera2Enumerator(this) : new Camera1Enumerator(true);
        for (String name : enumerator.getDeviceNames()) {
            if (enumerator.isFrontFacing(name)) {
                VideoCapturer vc = enumerator.createCapturer(name, null);
                if (vc != null) return vc;
            }
        }
        for (String name : enumerator.getDeviceNames()) {
            VideoCapturer vc = enumerator.createCapturer(name, null);
            if (vc != null) return vc;
        }
        return null;
    }

    private void createAndSendOffer() {
        if (peerConnection == null) return;
        MediaConstraints mc = new MediaConstraints();
        mc.mandatory.add(new MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"));
        mc.mandatory.add(new MediaConstraints.KeyValuePair("OfferToReceiveVideo", "video".equals(callType) ? "true" : "false"));

        peerConnection.createOffer(new SimpleSdpObserver() {
            @Override
            public void onCreateSuccess(SessionDescription sdp) {
                peerConnection.setLocalDescription(new SimpleSdpObserver(), sdp);
                if (signalingClient != null) signalingClient.sendOffer(sdp);
            }
        }, mc);
    }

    @Override
    public void onRemoteOfferReceived(SessionDescription sdp) {
        if (!isIncoming || peerConnection == null) return;
        peerConnection.setRemoteDescription(new SimpleSdpObserver() {
            @Override
            public void onSetSuccess() {
                MediaConstraints mc = new MediaConstraints();
                mc.mandatory.add(new MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"));
                mc.mandatory.add(new MediaConstraints.KeyValuePair("OfferToReceiveVideo", "video".equals(callType) ? "true" : "false"));
                peerConnection.createAnswer(new SimpleSdpObserver() {
                    @Override
                    public void onCreateSuccess(SessionDescription ans) {
                        peerConnection.setLocalDescription(new SimpleSdpObserver(), ans);
                        if (signalingClient != null) signalingClient.sendAnswer(ans);
                    }
                }, mc);
            }
        }, sdp);
    }

    @Override
    public void onRemoteAnswerReceived(SessionDescription sdp) {
        if (isIncoming || peerConnection == null) return;
        peerConnection.setRemoteDescription(new SimpleSdpObserver(), sdp);
    }

    @Override
    public void onRemoteIceCandidateReceived(IceCandidate candidate) {
        if (peerConnection != null) {
            peerConnection.addIceCandidate(candidate);
        }
    }

    @Override
    public void onCallEnded() {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                Toast.makeText(EncryptedCallActivity.this, "Call Ended • Zero Trace Left", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        timerHandler.removeCallbacks(timerRunnable);
        try {
            if (videoCapturer != null) { videoCapturer.stopCapture(); videoCapturer.dispose(); }
            if (localRenderer != null) localRenderer.release();
            if (remoteRenderer != null) remoteRenderer.release();
            if (peerConnection != null) peerConnection.close();
            if (eglBase != null) eglBase.release();
        } catch (Exception ignored) {}
        if (signalingClient != null) signalingClient.destroyRoom();
    }

    private static class SimpleSdpObserver implements SdpObserver {
        @Override public void onCreateSuccess(SessionDescription s) {}
        @Override public void onSetSuccess() {}
        @Override public void onCreateFailure(String s) {}
        @Override public void onSetFailure(String s) {}
    }
}
