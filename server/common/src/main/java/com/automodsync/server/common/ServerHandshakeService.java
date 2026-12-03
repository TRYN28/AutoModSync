package com.automodsync.server.common;

import com.automodsync.common.protocol.SyncProtocol;

public class ServerHandshakeService {

    private final ServerPlatformDetector.PlatformInfo platformInfo;
    private final String minecraftVersion;
    private final String loaderVersion;
    private final ServerModpackConfig config;

    public ServerHandshakeService(ServerPlatformDetector.PlatformInfo platformInfo, String minecraftVersion, String loaderVersion, ServerModpackConfig config) {
        this.platformInfo = platformInfo;
        this.minecraftVersion = minecraftVersion;
        this.loaderVersion = loaderVersion != null ? loaderVersion : "*";
        this.config = config;
    }

    public SyncProtocol.Packet buildRequirementsPacket() {
        SyncProtocol.Packet pkt = new SyncProtocol.Packet();
        pkt.type = SyncProtocol.MessageType.REQUIREMENTS;
        pkt.platform = platformInfo.platformName();
        pkt.minecraftVersion = minecraftVersion;
        pkt.loader = platformInfo.integratedLoader();
        pkt.loaderVersion = loaderVersion;
        pkt.packId = config.packId;
        pkt.requiredPackVersion = config.requiredPackVersion;
        pkt.manifestUrl = config.manifestUrl;
        pkt.trustedPublicKey = config.trustedPublicKey;
        pkt.requiredModIds.addAll(config.requiredModIds);
        pkt.optionalModIds.addAll(config.optionalModIds);
        return pkt;
    }

    public byte[] handleIncoming(byte[] rawPayload) {
        SyncProtocol.Packet incoming = SyncProtocol.decode(rawPayload);
        if (incoming.type == SyncProtocol.MessageType.HELLO) {
            return SyncProtocol.encode(buildRequirementsPacket());
        }
        SyncProtocol.Packet ack = new SyncProtocol.Packet();
        ack.type = SyncProtocol.MessageType.ACK;
        ack.packId = config.packId;
        ack.requiredPackVersion = config.requiredPackVersion;
        return SyncProtocol.encode(ack);
    }
}
