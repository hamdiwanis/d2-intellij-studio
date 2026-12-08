package com.hamdiwanis.d2.gutter;

import com.intellij.ui.JBColor;
import com.intellij.ui.scale.JBUIScale;
import com.intellij.util.ui.GraphicsUtil;
import org.jetbrains.annotations.NotNull;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** A small outline of a D2 shape type, drawn on a 12 x 12 grid. */
public final class D2ShapeIcon implements Icon {

    private static final Color COLOR = new JBColor(0x6C707E, 0xCED0D6);
    private static final Map<String, D2ShapeIcon> ICONS = new ConcurrentHashMap<>();

    private final String shape;

    private D2ShapeIcon(String shape) {
        this.shape = shape;
    }

    /** The icon for a value of {@code shape:}; a name d2 does not know gets a rectangle. */
    public static @NotNull Icon of(@NotNull String shape) {
        return ICONS.computeIfAbsent(shape.toLowerCase().replace('-', '_'), D2ShapeIcon::new);
    }

    @Override
    public int getIconWidth() {
        return JBUIScale.scale(12);
    }

    @Override
    public int getIconHeight() {
        return JBUIScale.scale(12);
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            GraphicsUtil.setupAAPainting(g2);
            g2.translate(x, y);
            double scale = getIconWidth() / 12.0;
            g2.scale(scale, scale);
            g2.setColor(COLOR);
            g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            draw(g2);
        } finally {
            g2.dispose();
        }
    }

    private static Path2D polygon(double... points) {
        Path2D path = new Path2D.Double();
        path.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) {
            path.lineTo(points[i], points[i + 1]);
        }
        path.closePath();
        return path;
    }

    private void draw(Graphics2D g) {
        switch (shape) {
            case "square" -> g.draw(new Rectangle2D.Double(2, 2, 8, 8));
            case "circle" -> g.draw(new Ellipse2D.Double(1.5, 1.5, 9, 9));
            case "oval" -> g.draw(new Ellipse2D.Double(0.5, 2.5, 11, 7));
            case "diamond" -> g.draw(polygon(6, 0.5, 11.5, 6, 6, 11.5, 0.5, 6));
            case "hexagon" -> g.draw(polygon(3, 1.5, 9, 1.5, 11.5, 6, 9, 10.5, 3, 10.5, 0.5, 6));
            case "parallelogram" -> g.draw(polygon(3, 2.5, 11.5, 2.5, 9, 9.5, 0.5, 9.5));
            case "step" -> g.draw(polygon(0.5, 2.5, 8.5, 2.5, 11.5, 6, 8.5, 9.5, 0.5, 9.5, 3.5, 6));
            case "cylinder" -> {
                g.draw(new Ellipse2D.Double(1.5, 0.5, 9, 3.5));
                g.draw(new Line2D.Double(1.5, 2.25, 1.5, 9.5));
                g.draw(new Line2D.Double(10.5, 2.25, 10.5, 9.5));
                g.draw(new Arc2D.Double(1.5, 7.75, 9, 3.5, 180, 180, Arc2D.OPEN));
            }
            case "queue" -> {
                g.draw(new Ellipse2D.Double(8, 2.5, 3.5, 7));
                g.draw(new Line2D.Double(2.25, 2.5, 9.75, 2.5));
                g.draw(new Line2D.Double(2.25, 9.5, 9.75, 9.5));
                g.draw(new Arc2D.Double(0.5, 2.5, 3.5, 7, 90, 180, Arc2D.OPEN));
            }
            case "stored_data" -> {
                g.draw(new Line2D.Double(2.5, 2.5, 11, 2.5));
                g.draw(new Line2D.Double(2.5, 9.5, 11, 9.5));
                g.draw(new Arc2D.Double(0.5, 2.5, 4, 7, 90, 180, Arc2D.OPEN));
                g.draw(new Arc2D.Double(9, 2.5, 4, 7, 90, 180, Arc2D.OPEN));
            }
            case "person", "c4_person" -> {
                g.draw(new Ellipse2D.Double(4, 0.5, 4, 4));
                g.draw(new Arc2D.Double(1.5, 6, 9, 10, 0, 180, Arc2D.CHORD));
            }
            case "cloud" -> {
                Path2D cloud = new Path2D.Double();
                cloud.moveTo(3, 9.5);
                cloud.curveTo(0, 9.5, 0, 5.5, 2.8, 5.5);
                cloud.curveTo(2.8, 1.5, 8, 1.5, 8.5, 4.5);
                cloud.curveTo(12, 4.5, 12, 9.5, 9, 9.5);
                cloud.closePath();
                g.draw(cloud);
            }
            case "page", "document" -> {
                g.draw(polygon(2.5, 0.5, 7.5, 0.5, 10.5, 3.5, 10.5, 11.5, 2.5, 11.5));
                g.draw(new Line2D.Double(7.5, 0.5, 7.5, 3.5));
                g.draw(new Line2D.Double(7.5, 3.5, 10.5, 3.5));
            }
            case "package" -> {
                g.draw(new Rectangle2D.Double(0.5, 3.5, 11, 7));
                g.draw(polygon(0.5, 3.5, 0.5, 1.5, 5, 1.5, 5, 3.5));
            }
            case "callout" -> g.draw(polygon(0.5, 1.5, 11.5, 1.5, 11.5, 8, 6, 8, 3.5, 11, 3.5, 8, 0.5, 8));
            case "sql_table", "class" -> {
                g.draw(new Rectangle2D.Double(0.5, 1.5, 11, 9));
                g.draw(new Line2D.Double(0.5, 4.5, 11.5, 4.5));
                g.draw(new Line2D.Double(0.5, 7.5, 11.5, 7.5));
                if (shape.equals("sql_table")) {
                    g.draw(new Line2D.Double(4.5, 4.5, 4.5, 10.5));
                }
            }
            case "text" -> {
                g.draw(new Line2D.Double(2.5, 2.5, 9.5, 2.5));
                g.draw(new Line2D.Double(6, 2.5, 6, 10));
            }
            case "code" -> {
                g.draw(new Line2D.Double(4, 3, 1, 6));
                g.draw(new Line2D.Double(1, 6, 4, 9));
                g.draw(new Line2D.Double(8, 3, 11, 6));
                g.draw(new Line2D.Double(11, 6, 8, 9));
            }
            case "image" -> {
                g.draw(new Rectangle2D.Double(0.5, 1.5, 11, 9));
                g.draw(new Ellipse2D.Double(2.5, 3.5, 2, 2));
                g.draw(new Line2D.Double(0.5, 9.5, 4.5, 6.5));
                g.draw(new Line2D.Double(4.5, 6.5, 7, 8.5));
                g.draw(new Line2D.Double(7, 8.5, 9, 6.5));
                g.draw(new Line2D.Double(9, 6.5, 11.5, 9));
            }
            case "sequence_diagram" -> {
                g.draw(new Line2D.Double(2.5, 1, 2.5, 11));
                g.draw(new Line2D.Double(9.5, 1, 9.5, 11));
                g.draw(new Line2D.Double(2.5, 4, 9.5, 4));
                g.draw(new Line2D.Double(7.5, 2.5, 9.5, 4));
                g.draw(new Line2D.Double(7.5, 5.5, 9.5, 4));
                g.draw(new Line2D.Double(2.5, 8.5, 9.5, 8.5));
            }
            case "hierarchy" -> {
                g.draw(new Rectangle2D.Double(4, 0.5, 4, 3));
                g.draw(new Rectangle2D.Double(0.5, 8.5, 4, 3));
                g.draw(new Rectangle2D.Double(7.5, 8.5, 4, 3));
                g.draw(new Line2D.Double(6, 3.5, 6, 6));
                g.draw(new Line2D.Double(2.5, 6, 9.5, 6));
                g.draw(new Line2D.Double(2.5, 6, 2.5, 8.5));
                g.draw(new Line2D.Double(9.5, 6, 9.5, 8.5));
            }
            default -> g.draw(new RoundRectangle2D.Double(0.5, 2.5, 11, 7, 2, 2));
        }
    }
}
