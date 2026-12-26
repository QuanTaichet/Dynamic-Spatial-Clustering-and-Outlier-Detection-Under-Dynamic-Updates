package ui;

import algorithm.KMeansBaseline;
import dynamic.DynamicClusterEngine;
import dynamic.DynamicUpdateResult;
import generator.DatasetGenerator;
import index.KDTree;
import index.LinearIndex;
import index.SpatialGrid;
import index.SpatialIndex;
import model.ClusterResult;
import model.Point2D;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

public class SpatialClusteringGUI extends JFrame {
    private static final Color[] PALETTE = {
            new Color(30, 136, 229),
            new Color(67, 160, 71),
            new Color(229, 57, 53),
            new Color(142, 36, 170),
            new Color(251, 140, 0),
            new Color(0, 172, 193),
            new Color(109, 76, 65)
    };

    private final JComboBox<String> indexBox = new JComboBox<>(new String[]{"SpatialGrid", "KDTree", "LinearScan"});
    private final JComboBox<String> modeBox = new JComboBox<>(new String[]{"DBSCAN (Local Update)", "DBSCAN (Full Recompute)", "KMeans++ (Baseline)"});
    private final JComboBox<String> mouseActionBox = new JComboBox<>(new String[]{"Insert Point", "Delete Nearest", "Inspect Radius"});
    private final JTextField epsField = new JTextField("0.45", 5);
    private final JTextField minPtsField = new JTextField("6", 4);
    private final JTextField pointsCountField = new JTextField("1500", 6);
    private final JTextArea metricsArea = new JTextArea(6, 55);

    private DynamicClusterEngine engine;
    private Point2D inspectedPoint = null;
    private final CanvasPanel canvas = new CanvasPanel();

    public SpatialClusteringGUI() {
        super("Dynamic Spatial Clustering & Outlier Detection (DSA Project)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));

        add(buildControlPanel(), BorderLayout.NORTH);
        add(canvas, BorderLayout.CENTER);
        add(buildMetricsPanel(), BorderLayout.SOUTH);

        regenerateData();
        pack();
        setLocationRelativeTo(null);
    }

    private JPanel buildControlPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        panel.add(new JLabel("Points:"));
        panel.add(pointsCountField);
        panel.add(new JLabel("eps:"));
        panel.add(epsField);
        panel.add(new JLabel("minPts:"));
        panel.add(minPtsField);
        panel.add(new JLabel("Index:"));
        panel.add(indexBox);
        panel.add(new JLabel("Algorithm:"));
        panel.add(modeBox);
        panel.add(new JLabel("Click:"));
        panel.add(mouseActionBox);

        JButton genBtn = new JButton("Generate & Run");
        genBtn.addActionListener(e -> regenerateData());
        panel.add(genBtn);

        return panel;
    }

    private JPanel buildMetricsPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Metrics & Dynamic Update Log"));
        metricsArea.setEditable(false);
        metricsArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        panel.add(new JScrollPane(metricsArea), BorderLayout.CENTER);
        return panel;
    }

    private double parseEps() {
        try {
            double v = Double.parseDouble(epsField.getText().trim());
            return v > 0 ? v : 0.45;
        } catch (NumberFormatException ex) {
            return 0.45;
        }
    }

    private int parseMinPts() {
        try {
            int v = Integer.parseInt(minPtsField.getText().trim());
            return v >= 1 ? v : 6;
        } catch (NumberFormatException ex) {
            return 6;
        }
    }

    private int parsePointCount() {
        try {
            int v = Integer.parseInt(pointsCountField.getText().trim());
            return Math.max(10, Math.min(20000, v));
        } catch (NumberFormatException ex) {
            return 1500;
        }
    }

    private SpatialIndex createIndex(double eps) {
        String selected = (String) indexBox.getSelectedItem();
        if ("KDTree".equals(selected)) return new KDTree();
        if ("LinearScan".equals(selected)) return new LinearIndex();
        return new SpatialGrid(eps);
    }

    private void regenerateData() {
        double eps = parseEps();
        int minPts = parseMinPts();
        int n = parsePointCount();
        inspectedPoint = null;

        List<Point2D> data = DatasetGenerator.concentricRingsWithNoise(n, 0.04, System.currentTimeMillis() & 0xffffL);
        String algoMode = (String) modeBox.getSelectedItem();

        if (algoMode != null && algoMode.startsWith("KMeans++")) {
            ClusterResult km = KMeansBaseline.run(data, 3, 100, 1.5, 42);
            engine = new DynamicClusterEngine(eps, minPts, createIndex(eps));
            engine.getPoints().clear();
            engine.getPoints().addAll(km.points);
            metricsArea.setText(km.toString() + "\n");
        } else {
            engine = new DynamicClusterEngine(eps, minPts, createIndex(eps));
            ClusterResult res = engine.fullRecompute(data);
            metricsArea.setText("Initial " + res + "\n");
        }
        canvas.repaint();
    }

    private class CanvasPanel extends JPanel {
        private static final double WORLD_MAX = 10.0;

        CanvasPanel() {
            setPreferredSize(new Dimension(680, 620));
            setBackground(Color.WHITE);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (engine == null) return;
                    double wx = (e.getX() / (double) Math.max(1, getWidth())) * WORLD_MAX;
                    double wy = (1.0 - (e.getY() / (double) Math.max(1, getHeight()))) * WORLD_MAX;

                    String action = (String) mouseActionBox.getSelectedItem();
                    String algoMode = (String) modeBox.getSelectedItem();
                    boolean local = algoMode != null && algoMode.contains("Local Update");

                    if ("Insert Point".equals(action)) {
                        DynamicUpdateResult upd = engine.insertPoint(wx, wy, local);
                        metricsArea.append(upd + "\n");
                    } else if ("Delete Nearest".equals(action)) {
                        DynamicUpdateResult upd = engine.deleteNearestPoint(wx, wy, local);
                        metricsArea.append(upd + "\n");
                    } else {
                        inspectedPoint = new Point2D(-1, wx, wy);
                    }
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (engine == null) return;
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            for (Point2D p : engine.getPoints()) {
                int sx = (int) ((p.x / WORLD_MAX) * w);
                int sy = (int) ((1.0 - (p.y / WORLD_MAX)) * h);

                if (p.isOutlier || p.clusterId == Point2D.NOISE) {
                    g2.setColor(Color.BLACK);
                    g2.fillRect(sx - 2, sy - 2, 5, 5);
                } else {
                    int idx = Math.abs(p.clusterId - 1) % PALETTE.length;
                    g2.setColor(PALETTE[idx]);
                    g2.fillOval(sx - 3, sy - 3, 6, 6);
                }
            }

            if (inspectedPoint != null) {
                double eps = parseEps();
                int cx = (int) ((inspectedPoint.x / WORLD_MAX) * w);
                int cy = (int) ((1.0 - (inspectedPoint.y / WORLD_MAX)) * h);
                int rx = (int) ((eps / WORLD_MAX) * w);
                int ry = (int) ((eps / WORLD_MAX) * h);
                g2.setColor(new Color(0, 0, 0, 140));
                g2.drawOval(cx - rx, cy - ry, rx * 2, ry * 2);
            }
        }
    }
}