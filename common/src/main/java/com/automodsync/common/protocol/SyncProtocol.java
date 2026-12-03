package com.automodsync.common.protocol;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class SyncProtocol {

    public static final String CHANNEL_ID = "automodsync:sync";
    public static final int PROTOCOL_VERSION = 1;
    public static final int MAX_PAYLOAD_BYTES = 16 * 1024;

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    public enum MessageType {
        HELLO,
        REQUIREMENTS,
        ACK,
        ERROR
    }

    public static class Packet {
        public int protocolVersion = PROTOCOL_VERSION;
        public MessageType type;
        public String platform;
        public String minecraftVersion;
        public String loader;
        public String loaderVersion;
        public String packId;
        public String requiredPackVersion;
        public String manifestUrl;
        public String trustedPublicKey;
        public List<String> requiredModIds = new ArrayList<>();
        public List<String> optionalModIds = new ArrayList<>();
        public String errorMessage;
    }

    public static byte[] encode(Packet packet) {
        String json = GSON.toJson(packet);
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_PAYLOAD_BYTES) {
            throw new IllegalArgumentException("Mensaje de protocolo excede límite de " + MAX_PAYLOAD_BYTES + " bytes.");
        }
        return bytes;
    }

    public static Packet decode(byte[] payload) {
        if (payload == null || payload.length == 0 || payload.length > MAX_PAYLOAD_BYTES) {
            throw new IllegalArgumentException("Tamaño de payload inválido.");
        }
        String json = new String(payload, StandardCharsets.UTF_8);
        Packet pkt = GSON.fromJson(json, Packet.class);
        if (pkt == null || pkt.type == null || pkt.protocolVersion != PROTOCOL_VERSION) {
            throw new IllegalArgumentException("Paquete de protocolo inválido o versión incompatible.");
        }
        return pkt;
    }
}
