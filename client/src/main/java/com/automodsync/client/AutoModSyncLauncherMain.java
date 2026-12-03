package com.automodsync.client;

import com.automodsync.client.instance.InstanceInfo;
import com.automodsync.client.launcher.LauncherDetector;
import com.automodsync.client.ui.AutoModSyncFrame;

import javax.swing.SwingUtilities;
import java.util.List;

public class AutoModSyncLauncherMain {
    public static void main(String[] args) {
        LauncherDetector detector = new LauncherDetector();
        List<InstanceInfo> instances = detector.detectAll();
        SwingUtilities.invokeLater(() -> {
            AutoModSyncFrame frame = new AutoModSyncFrame();
            if (!instances.isEmpty()) {
                InstanceInfo first = instances.get(0);
                frame.updateStats("Sin asociar", first.instanceName(), first.minecraftVersion() + " (" + first.loader() + ")", "-", 0, 0, 0, 0);
            }
            frame.setVisible(true);
        });
    }
}
