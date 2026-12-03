package com.automodsync.client.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

public class AutoModSyncFrame extends JFrame {

    private static final Color BG = new Color(22, 22, 26);
    private static final Color CARD = new Color(32, 33, 39);
    private static final Color ACCENT = new Color(76, 175, 130);
    private static final Color TEXT = new Color(238, 240, 245);
    private static final Color MUTED = new Color(160, 165, 180);

    private final JLabel serverLabel = valueLabel("-");
    private final JLabel modpackLabel = valueLabel("-");
    private final JLabel installedVersionLabel = valueLabel("-");
    private final JLabel availableVersionLabel = valueLabel("-");
    private final JLabel filesSummaryLabel = valueLabel("0 archivos (0 nuevos, 0 modificados, 0 eliminados)");
    private final JLabel sizeSpeedLabel = valueLabel("0 MB | 0 KB/s");
    private final JLabel verificationLabel = valueLabel("Pendiente");
    private final JLabel installStateLabel = valueLabel("En espera");
    private final JLabel restartStateLabel = valueLabel("No requerido");
    private final JProgressBar progressBar = new JProgressBar(0, 100);

    public final JButton syncButton = styledButton("Sincronizar", VectorIcons.syncIcon(TEXT), ACCENT);
    public final JButton cancelButton = styledButton("Cancelar", VectorIcons.cancelIcon(TEXT), new Color(190, 70, 70));
    public final JButton retryButton = styledButton("Reintentar", VectorIcons.syncIcon(TEXT), new Color(70, 120, 190));
    public final JButton viewFilesButton = styledButton("Ver archivos", VectorIcons.folderIcon(TEXT), CARD);
    public final JButton historyButton = styledButton("Consultar historial", VectorIcons.shieldIcon(TEXT), CARD);
    public final JButton settingsButton = styledButton("Configuracion", VectorIcons.shieldIcon(TEXT), CARD);

    public AutoModSyncFrame() {
        super("AutoModSync");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(720, 440);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout(12, 12));

        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 10));
        header.setBackground(CARD);
        JLabel title = new JLabel("AutoModSync", VectorIcons.shieldIcon(ACCENT), JLabel.LEFT);
        title.setForeground(TEXT);
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        header.add(title);
        add(header, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(9, 2, 10, 6));
        grid.setBackground(BG);
        grid.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        addRow(grid, "Servidor asociado:", serverLabel);
        addRow(grid, "Modpack:", modpackLabel);
        addRow(grid, "Version instalada:", installedVersionLabel);
        addRow(grid, "Version disponible:", availableVersionLabel);
        addRow(grid, "Resumen de archivos:", filesSummaryLabel);
        addRow(grid, "Tamano / Velocidad:", sizeSpeedLabel);
        addRow(grid, "Estado de verificacion:", verificationLabel);
        addRow(grid, "Estado de instalacion:", installStateLabel);
        addRow(grid, "Estado de reinicio:", restartStateLabel);
        add(grid, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(8, 8));
        bottom.setBackground(BG);
        bottom.setBorder(BorderFactory.createEmptyBorder(0, 16, 12, 16));
        progressBar.setStringPainted(true);
        progressBar.setPreferredSize(new Dimension(680, 24));
        progressBar.setForeground(ACCENT);
        progressBar.setBackground(CARD);
        bottom.add(progressBar, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 6));
        buttons.setBackground(BG);
        buttons.add(syncButton);
        buttons.add(cancelButton);
        buttons.add(retryButton);
        buttons.add(viewFilesButton);
        buttons.add(historyButton);
        buttons.add(settingsButton);
        bottom.add(buttons, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);
    }

    public void updateStats(String server, String modpack, String installed, String available,
                            int totalFiles, int added, int modified, int removed) {
        SwingUtilities.invokeLater(() -> {
            serverLabel.setText(server);
            modpackLabel.setText(modpack);
            installedVersionLabel.setText(installed);
            availableVersionLabel.setText(available);
            filesSummaryLabel.setText(totalFiles + " archivos (" + added + " nuevos, " + modified + " modificados, " + removed + " eliminados)");
        });
    }

    public void updateProgress(int percent, String sizeAndSpeed, String verifyState, String installState, String restartState) {
        SwingUtilities.invokeLater(() -> {
            progressBar.setValue(Math.max(0, Math.min(100, percent)));
            sizeSpeedLabel.setText(sizeAndSpeed);
            verificationLabel.setText(verifyState);
            installStateLabel.setText(installState);
            restartStateLabel.setText(restartState);
        });
    }

    private void addRow(JPanel panel, String label, JLabel value) {
        JLabel l = new JLabel(label);
        l.setForeground(MUTED);
        l.setFont(new Font("SansSerif", Font.PLAIN, 13));
        panel.add(l);
        panel.add(value);
    }

    private static JLabel valueLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(TEXT);
        l.setFont(new Font("SansSerif", Font.BOLD, 13));
        return l;
    }

    private static JButton styledButton(String text, javax.swing.Icon icon, Color bg) {
        JButton b = new JButton(text, icon);
        b.setBackground(bg);
        b.setForeground(TEXT);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        return b;
    }
}
