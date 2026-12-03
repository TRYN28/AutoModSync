package com.automodsync.server.common;

public final class ServerPlatformDetector {

    public record PlatformInfo(String platformName, String integratedLoader, boolean hybrid) {}

    private ServerPlatformDetector() {}

    public static PlatformInfo detect(String serverBrandOrVersion) {
        String brand = serverBrandOrVersion != null ? serverBrandOrVersion.toLowerCase() : "";

        String loader = "none";
        if (classExists("net.neoforged.fml.loading.FMLLoader")) loader = "neoforge";
        else if (classExists("net.minecraftforge.fml.loading.FMLLoader")) loader = "forge";
        else if (classExists("org.quiltmc.loader.api.QuiltLoader")) loader = "quilt";
        else if (classExists("net.fabricmc.loader.api.FabricLoader")) loader = "fabric";

        if (brand.contains("mohist") || classExists("com.mohistmc.MohistMC")) {
            return new PlatformInfo("Mohist", "none".equals(loader) ? "forge" : loader, true);
        }
        if (brand.contains("magma") || classExists("org.magmafoundation.magma.Magma")) {
            return new PlatformInfo("Magma", "none".equals(loader) ? "forge" : loader, true);
        }
        if (brand.contains("arclight") || classExists("io.izzel.arclight.common.ArclightMain")) {
            return new PlatformInfo("Arclight", "none".equals(loader) ? "forge" : loader, true);
        }
        if (brand.contains("banner") || classExists("com.mohistmc.banner.BannerMCStart")) {
            return new PlatformInfo("Banner", "none".equals(loader) ? "fabric" : loader, true);
        }
        if (brand.contains("paper")) return new PlatformInfo("Paper", loader, !"none".equals(loader));
        if (brand.contains("purpur")) return new PlatformInfo("Purpur", loader, !"none".equals(loader));
        if (brand.contains("spigot")) return new PlatformInfo("Spigot", loader, !"none".equals(loader));
        return new PlatformInfo("Bukkit", loader, !"none".equals(loader));
    }

    private static boolean classExists(String name) {
        try {
            Class.forName(name, false, ServerPlatformDetector.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
