package com.github.markpairdha.whatsapp;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import org.webrtc.IceCandidate;
import org.webrtc.SessionDescription;

import java.util.HashMap;

public class WebRTCSignalingClient {

    public interface SignalingCallback {
        void onRemoteOfferReceived(SessionDescription sdp);
        void onRemoteAnswerReceived(SessionDescription sdp);
        void onRemoteIceCandidateReceived(IceCandidate candidate);
        void onCallEnded();
    }

    private final DatabaseReference roomRef;
    private final String myUid;
    private final SignalingCallback callback;

    public WebRTCSignalingClient(String roomId, String myUid, SignalingCallback callback) {
        this.roomRef = FirebaseDatabase.getInstance().getReference().child("CallRooms").child(roomId);
        this.myUid = myUid;
        this.callback = callback;
        startListening();
    }

    public void sendOffer(SessionDescription sdp) {
        HashMap<String, Object> offerMap = new HashMap<>();
        offerMap.put("type", sdp.type.canonicalForm());
        offerMap.put("sdp", sdp.description);
        roomRef.child("offer").setValue(offerMap);
    }

    public void sendAnswer(SessionDescription sdp) {
        HashMap<String, Object> answerMap = new HashMap<>();
        answerMap.put("type", sdp.type.canonicalForm());
        answerMap.put("sdp", sdp.description);
        roomRef.child("answer").setValue(answerMap);
        roomRef.child("status").setValue("connected");
    }

    public void sendIceCandidate(IceCandidate candidate) {
        HashMap<String, Object> iceMap = new HashMap<>();
        iceMap.put("sdpMid", candidate.sdpMid);
        iceMap.put("sdpMLineIndex", candidate.sdpMLineIndex);
        iceMap.put("sdp", candidate.sdp);
        roomRef.child("ice").child(myUid).push().setValue(iceMap);
    }

    private void startListening() {
        roomRef.child("offer").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) return;
                String sdpStr = snapshot.child("sdp").getValue(String.class);
                if (sdpStr != null && callback != null) {
                    callback.onRemoteOfferReceived(new SessionDescription(SessionDescription.Type.OFFER, sdpStr));
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });

        roomRef.child("answer").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) return;
                String sdpStr = snapshot.child("sdp").getValue(String.class);
                if (sdpStr != null && callback != null) {
                    callback.onRemoteAnswerReceived(new SessionDescription(SessionDescription.Type.ANSWER, sdpStr));
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });

        roomRef.child("ice").addChildEventListener(new ChildEventListener() {
            @Override
            public void onChildAdded(@NonNull DataSnapshot userNode, @Nullable String s) {
                if (userNode.getKey() != null && userNode.getKey().equals(myUid)) return;
                for (DataSnapshot candSnap : userNode.getChildren()) {
                    parseAndNotifyIce(candSnap);
                }
                userNode.getRef().addChildEventListener(new ChildEventListener() {
                    @Override public void onChildAdded(@NonNull DataSnapshot cs, @Nullable String p) { parseAndNotifyIce(cs); }
                    @Override public void onChildChanged(@NonNull DataSnapshot cs, @Nullable String p) {}
                    @Override public void onChildRemoved(@NonNull DataSnapshot cs) {}
                    @Override public void onChildMoved(@NonNull DataSnapshot cs, @Nullable String p) {}
                    @Override public void onCancelled(@NonNull DatabaseError e) {}
                });
            }
            @Override public void onChildChanged(@NonNull DataSnapshot s, @Nullable String p) {}
            @Override public void onChildRemoved(@NonNull DataSnapshot s) {}
            @Override public void onChildMoved(@NonNull DataSnapshot s, @Nullable String p) {}
            @Override public void onCancelled(@NonNull DatabaseError e) {}
        });

        roomRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists() && callback != null) {
                    callback.onCallEnded();
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void parseAndNotifyIce(DataSnapshot cs) {
        String mid = cs.child("sdpMid").getValue(String.class);
        Integer idx = cs.child("sdpMLineIndex").getValue(Integer.class);
        String sdp = cs.child("sdp").getValue(String.class);
        if (mid != null && idx != null && sdp != null && callback != null) {
            callback.onRemoteIceCandidateReceived(new IceCandidate(mid, idx, sdp));
        }
    }

    public void destroyRoom() {
        roomRef.removeValue();
    }
}
