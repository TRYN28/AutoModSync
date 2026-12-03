package com.automodsync.client.instance;

import java.nio.file.Path;

public record InstanceInfo(
        String launcherId,
        String launcherName,
        String instanceName,
        Path rootDir,
        Path modsDir,
        String minecraftVersion,
        String loader,
        String loaderVersion
) {}
