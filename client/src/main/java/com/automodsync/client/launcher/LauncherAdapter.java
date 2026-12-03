package com.automodsync.client.launcher;

import com.automodsync.client.instance.InstanceInfo;

import java.nio.file.Path;
import java.util.List;

public interface LauncherAdapter {

    String launcherId();

    String displayName();

    List<Path> defaultDataDirectories();

    List<InstanceInfo> detectInstances(Path dataDir);
}
