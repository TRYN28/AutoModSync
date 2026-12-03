package com.automodsync.server.bukkit;

import com.automodsync.common.protocol.SyncProtocol;
import com.automodsync.server.common.ServerHandshakeService;
import com.automodsync.server.common.ServerModpackConfig;
import com.automodsync.server.common.ServerPlatformDetector;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;

public class AutoModSyncBukkitPlugin extends JavaPlugin implements Listener, PluginMessageListener {

    private ServerPlatformDetector.PlatformInfo platformInfo;
    private ServerModpackConfig modpackConfig;
    private ServerHandshakeService handshakeService;

    @Override
    public void onEnable() {
        saveDefaultConfigIfMissing();
        this.modpackConfig = loadModpackConfig();
        this.platformInfo = ServerPlatformDetector.detect(Bukkit.getName() + " " + Bukkit.getVersion());
        this.handshakeService = new ServerHandshakeService(platformInfo, Bukkit.getMinecraftVersion(), "*", modpackConfig);

        getServer().getMessenger().registerOutgoingPluginChannel(this, SyncProtocol.CHANNEL_ID);
        getServer().getMessenger().registerIncomingPluginChannel(this, SyncProtocol.CHANNEL_ID, this);
        getServer().getPluginManager().registerEvents(this, this);

        getLogger().info("AutoModSync Server habilitado | Plataforma=" + platformInfo.platformName()
                + " | Loader=" + platformInfo.integratedLoader() + " | Híbrido=" + platformInfo.hybrid());
    }

    @Override
    public void onDisable() {
        getServer().getMessenger().unregisterOutgoingPluginChannel(this);
        getServer().getMessenger().unregisterIncomingPluginChannel(this);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (modpackConfig.manifestUrl == null || modpackConfig.manifestUrl.isBlank()) return;
        byte[] payload = SyncProtocol.encode(handshakeService.buildRequirementsPacket());
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (event.getPlayer().isOnline()) {
                event.getPlayer().sendPluginMessage(this, SyncProtocol.CHANNEL_ID, payload);
            }
        }, 20L);
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!SyncProtocol.CHANNEL_ID.equals(channel)) return;
        try {
            byte[] reply = handshakeService.handleIncoming(message);
            player.sendPluginMessage(this, SyncProtocol.CHANNEL_ID, reply);
        } catch (IllegalArgumentException ex) {
            getLogger().warning("Paquete inválido de " + player.getName() + ": " + ex.getMessage());
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("automodsync.admin") && !sender.isOp()) {
            sender.sendMessage(ChatColor.RED + "No tienes permiso.");
            return true;
        }
        sender.sendMessage(ChatColor.AQUA + "[AutoModSync] Plataforma: " + platformInfo.platformName()
                + " | Loader: " + platformInfo.integratedLoader()
                + " | Pack: " + modpackConfig.packId + " v" + modpackConfig.requiredPackVersion);
        sender.sendMessage(ChatColor.GRAY + "Manifest URL: " + (modpackConfig.manifestUrl.isBlank() ? "(sin configurar)" : modpackConfig.manifestUrl));
        return true;
    }

    private void saveDefaultConfigIfMissing() {
        getConfig().addDefault("packId", "automodsync-pack");
        getConfig().addDefault("requiredPackVersion", "1.0.0");
        getConfig().addDefault("manifestUrl", "https://raw.githubusercontent.com/TRYN28/automodsync-modpack/main/manifest.json");
        getConfig().addDefault("trustedPublicKey", "");
        getConfig().addDefault("requiredModIds", java.util.List.of());
        getConfig().addDefault("optionalModIds", java.util.List.of());
        getConfig().options().copyDefaults(true);
        saveConfig();
    }

    private ServerModpackConfig loadModpackConfig() {
        ServerModpackConfig cfg = new ServerModpackConfig();
        cfg.packId = getConfig().getString("packId", "automodsync-pack");
        cfg.requiredPackVersion = getConfig().getString("requiredPackVersion", "1.0.0");
        cfg.manifestUrl = getConfig().getString("manifestUrl", "");
        cfg.trustedPublicKey = getConfig().getString("trustedPublicKey", "");
        cfg.requiredModIds = getConfig().getStringList("requiredModIds");
        cfg.optionalModIds = getConfig().getStringList("optionalModIds");
        return cfg;
    }
}
