package com.automodsync.client.ui;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

public final class VectorIcons {

    @FunctionalInterface
    private interface Painter {
        void paint(Graphics2D g2, int x, int y);
    }

    private VectorIcons() {}

    public static Icon syncIcon(Color color) {
        return icon16(color, (g2, x, y) -> {
            g2.drawArc(x + 2, y + 2, 12, 12, 30, 260);
            g2.drawLine(x + 12, y + 3, x + 14, y + 6);
            g2.drawLine(x + 12, y + 3, x + 9, y + 4);
        });
    }

    public static Icon cancelIcon(Color color) {
        return icon16(color, (g2, x, y) -> {
            g2.drawLine(x + 3, y + 3, x + 13, y + 13);
            g2.drawLine(x + 13, y + 3, x + 3, y + 13);
        });
    }

    public static Icon folderIcon(Color color) {
        return icon16(color, (g2, x, y) -> {
            g2.drawRect(x + 2, y + 5, 12, 9);
            g2.drawLine(x + 2, y + 5, x + 5, y + 3);
            g2.drawLine(x + 5, y + 3, x + 8, y + 3);
            g2.drawLine(x + 8, y + 3, x + 9, y + 5);
        });
    }

    public static Icon shieldIcon(Color color) {
        return icon16(color, (g2, x, y) -> {
            int[] xs = {x + 8, x + 14, x + 13, x + 8, x + 3, x + 2};
            int[] ys = {y + 1, y + 4, y + 10, y + 15, y + 10, y + 4};
            g2.drawPolygon(xs, ys, 6);
        });
    }

    private static Icon icon16(Color color, Painter painter) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                painter.paint(g2, x, y);
                g2.dispose();
            }

            @Override public int getIconWidth() { return 16; }
            @Override public int getIconHeight() { return 16; }
        };
    }
}
