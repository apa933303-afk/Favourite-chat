package com.github.markpairdha.whatsapp;

import org.webrtc.PeerConnection;
import java.util.ArrayList;
import java.util.List;

public class WebRTCConfig {

    public static PeerConnection.RTCConfiguration getIceConfiguration() {
        List<PeerConnection.IceServer> iceServers = new ArrayList<>();

        // Google Public STUN Servers (Fast NAT Discovery)
        iceServers.add(PeerConnection.IceServer.builder("stun:google.com").createIceServer());
        iceServers.add(PeerConnection.IceServer.builder("stun:google.com").createIceServer());
        iceServers.add(PeerConnection.IceServer.builder("stun:google.com").createIceServer());

        // Public TURN Relay Servers (For Strict Carrier-Grade NAT like Jio/Airtel 4G/5G)
        iceServers.add(
            PeerConnection.IceServer.builder("turn:openrelay.metered.ca:80")
                .setUsername("openrelayproject")
                .setPassword("openrelayproject")
                .createIceServer()
        );
        iceServers.add(
            PeerConnection.IceServer.builder("turn:openrelay.metered.ca:443")
                .setUsername("openrelayproject")
                .setPassword("openrelayproject")
                .createIceServer()
        );

        PeerConnection.RTCConfiguration rtcConfig = new PeerConnection.RTCConfiguration(iceServers);
        rtcConfig.sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN;
        rtcConfig.continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY;
        return rtcConfig;
    }
}
