package ui;

import logic.CrawlConfig;
import logic.CrawlConfig.CrawlMode;
import logic.CrawlResult;
import logic.GraphExporter;
import logic.WikiCrawlerEngine;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CrawlerFrame extends JFrame {
    private static final Color BG_DARK = new Color(18, 22, 28);
    private static final Color PANEL_DARK = new Color(27, 33, 42);
    private static final Color ACCENT_BLUE = new Color(56, 189, 248);
    private static final Color ACCENT_AMBER = new Color(251, 191, 36);
    private static final Color TEXT_LIGHT = new Color(226, 232, 240);

    private final JRadioButton dfsRadio = new JRadioButton("DFS");
    private final JRadioButton bfsRadio = new JRadioButton("BFS");
    private final JRadioButton bothRadio = new JRadioButton("Both", true);

    private final JTextField depthField = new JTextField("3", 3);
    private final JTextField maxNodesField = new JTextField("150", 4);
    private final JTextField maxLinksField = new JTextField("10", 4);

    private final GraphCanvasPanel graphCanvas = new GraphCanvasPanel();
    private final JComboBoxViewSelector viewModeBox = new JComboBoxViewSelector();
    private final DefaultTableModel comparisonModel = new DefaultTableModel(
            new Object[]{"Metric", "DFS (ManualStack)", "BFS (ManualQueue)"}, 0
    );
    private final JTextArea logArea = new JTextArea();
    private final JLabel statusLabel = new JLabel("Ready  |  en.wikipedia.org  |  Battle of Waterloo");

    private final WikiCrawlerEngine engine = new WikiCrawlerEngine();
    private CrawlResult lastDfs;
    private CrawlResult lastBfs;

    public CrawlerFrame() {
        super("P04 - English Wikipedia Waterloo Crawler (DFS / BFS Visual Dashboard)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 760);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_DARK);

        ButtonGroup group = new ButtonGroup();
        group.add(dfsRadio);
        group.add(bfsRadio);
        group.add(bothRadio);

        add(buildTopBar(), BorderLayout.NORTH);
        add(buildCenterTabs(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        initComparisonTable();
    }

    private JPanel buildTopBar() {
        JPanel container = new JPanel(new BorderLayout());
        container.setBackground(PANEL_DARK);
        container.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        row.setBackground(PANEL_DARK);

        JLabel titleLbl = new JLabel("Battle of Waterloo (EN)");
        titleLbl.setForeground(ACCENT_BLUE);
        titleLbl.setFont(new Font("Segoe UI", Font.BOLD, 13));

        styleRadio(dfsRadio, ACCENT_AMBER);
        styleRadio(bfsRadio, ACCENT_BLUE);
        styleRadio(bothRadio, TEXT_LIGHT);

        JButton runBtn = new JButton("Run Crawl");
        JButton exportBtn = new JButton("Export JSON & Report");
        JButton resetZoomBtn = new JButton("Reset View");

        runBtn.addActionListener(e -> runCrawl(runBtn, exportBtn));
        exportBtn.addActionListener(e -> exportResults());
        resetZoomBtn.addActionListener(e -> graphCanvas.resetView());

        row.add(titleLbl);
        row.add(dfsRadio);
        row.add(bfsRadio);
        row.add(bothRadio);
        row.add(label("Depth:"));
        row.add(depthField);
        row.add(label("Nodes:"));
        row.add(maxNodesField);
        row.add(label("Links:"));
        row.add(maxLinksField);
        row.add(runBtn);
        row.add(resetZoomBtn);
        row.add(exportBtn);

        JScrollPane scroll = new JScrollPane(row);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        container.add(scroll, BorderLayout.CENTER);
        return container;
    }

    private JTabbedPane buildCenterTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(PANEL_DARK);
        tabs.setForeground(TEXT_LIGHT);

        JPanel graphTab = new JPanel(new BorderLayout());
        graphTab.setBackground(BG_DARK);

        JPanel graphHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        graphHeader.setBackground(PANEL_DARK);
        graphHeader.add(label("Graph Layer:"));
        graphHeader.add(viewModeBox);
        JLabel hint = new JLabel("Drag to pan  |  Scroll to zoom  |  Hover node to inspect");
        hint.setForeground(new Color(148, 163, 184));
        graphHeader.add(hint);

        viewModeBox.addActionListener(e -> refreshGraphCanvas());

        graphTab.add(graphHeader, BorderLayout.NORTH);
        graphTab.add(graphCanvas, BorderLayout.CENTER);

        JTable table = new JTable(comparisonModel);
        table.setRowHeight(28);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setBackground(PANEL_DARK);
        table.setForeground(TEXT_LIGHT);
        table.getTableHeader().setBackground(new Color(15, 23, 42));
        table.getTableHeader().setForeground(ACCENT_BLUE);

        logArea.setEditable(false);
        logArea.setBackground(new Color(15, 23, 42));
        logArea.setForeground(new Color(203, 213, 225));
        logArea.setFont(new Font("Consolas", Font.PLAIN, 12));

        tabs.addTab("Interactive Graph", graphTab);
        tabs.addTab("Comparison Table", new JScrollPane(table));
        tabs.addTab("Live Crawl Log", new JScrollPane(logArea));
        return tabs;
    }

    private JPanel buildStatusBar() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.setBackground(PANEL_DARK);
        panel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(51, 65, 85)));
        statusLabel.setForeground(TEXT_LIGHT);
        panel.add(statusLabel);
        return panel;
    }

    private void initComparisonTable() {
        comparisonModel.setRowCount(0);
        comparisonModel.addRow(new Object[]{"Nodes Discovered", "-", "-"});
        comparisonModel.addRow(new Object[]{"Edges Built", "-", "-"});
        comparisonModel.addRow(new Object[]{"Max Depth Reached", "-", "-"});
        comparisonModel.addRow(new Object[]{"Top Hub (Degree)", "-", "-"});
        comparisonModel.addRow(new Object[]{"Elapsed (ms)", "-", "-"});
    }

    private CrawlMode selectedMode() {
        if (dfsRadio.isSelected()) return CrawlMode.DFS;
        if (bfsRadio.isSelected()) return CrawlMode.BFS;
        return CrawlMode.BOTH;
    }

    private void runCrawl(JButton runBtn, JButton exportBtn) {
        int maxDepth, maxNodes, maxLinks;
        try {
            maxDepth = Integer.parseInt(depthField.getText().trim());
            maxNodes = Integer.parseInt(maxNodesField.getText().trim());
            maxLinks = Integer.parseInt(maxLinksField.getText().trim());
            if (maxDepth < 1 || maxNodes < 1 || maxLinks < 1) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter positive integers for depth, nodes, and links.", "Input Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        CrawlMode mode = selectedMode();
        CrawlConfig config = new CrawlConfig(
                CrawlConfig.WATERLOO_TITLE,
                mode,
                maxDepth,
                maxNodes,
                maxLinks,
                180L,
                "DSA_MiniProject04_WikiCrawler/1.0 (student-project@example.edu)"
        );

        logArea.setText("");
        runBtn.setEnabled(false);
        exportBtn.setEnabled(false);
        statusLabel.setText("Running " + mode.label() + " on en.wikipedia.org...");

        new SwingWorker<WikiCrawlerEngine.CrawlBatch, String>() {
            @Override
            protected WikiCrawlerEngine.CrawlBatch doInBackground() throws Exception {
                return engine.crawl(config, this::publish);
            }

            @Override
            protected void process(List<String> chunks) {
                for (String line : chunks) {
                    logArea.append(line + "\n");
                }
            }

            @Override
            protected void done() {
                runBtn.setEnabled(true);
                exportBtn.setEnabled(true);
                try {
                    WikiCrawlerEngine.CrawlBatch batch = get();
                    lastDfs = batch.dfs();
                    lastBfs = batch.bfs();
                    updateComparisonTable();
                    if (lastBfs != null) {
                        viewModeBox.setSelectedItem("BFS");
                    } else if (lastDfs != null) {
                        viewModeBox.setSelectedItem("DFS");
                    }
                    refreshGraphCanvas();
                    logArea.append("\n" + GraphExporter.buildComparisonText(lastDfs, lastBfs));
                    statusLabel.setText("Completed (" + mode.label() + ")  |  DFS: "
                            + (lastDfs == null ? "-" : lastDfs.discoveryOrder().size())
                            + "  |  BFS: " + (lastBfs == null ? "-" : lastBfs.discoveryOrder().size()));
                } catch (Exception ex) {
                    statusLabel.setText("Crawl failed");
                    JOptionPane.showMessageDialog(CrawlerFrame.this, "Error: " + ex.getMessage(), "Crawl Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void updateComparisonTable() {
        comparisonModel.setRowCount(0);
        comparisonModel.addRow(new Object[]{
                "Nodes Discovered",
                lastDfs == null ? "-" : lastDfs.discoveryOrder().size(),
                lastBfs == null ? "-" : lastBfs.discoveryOrder().size()
        });
        comparisonModel.addRow(new Object[]{
                "Edges Built",
                lastDfs == null ? "-" : lastDfs.edgeCount(),
                lastBfs == null ? "-" : lastBfs.edgeCount()
        });
        comparisonModel.addRow(new Object[]{
                "Max Depth Reached",
                lastDfs == null ? "-" : lastDfs.maxDepthReached(),
                lastBfs == null ? "-" : lastBfs.maxDepthReached()
        });
        comparisonModel.addRow(new Object[]{
                "Top Hub (Degree)",
                lastDfs == null ? "-" : lastDfs.topHubNode(),
                lastBfs == null ? "-" : lastBfs.topHubNode()
        });
        comparisonModel.addRow(new Object[]{
                "Elapsed (ms)",
                lastDfs == null ? "-" : lastDfs.elapsedMillis(),
                lastBfs == null ? "-" : lastBfs.elapsedMillis()
        });
    }

    private void refreshGraphCanvas() {
        String selected = (String) viewModeBox.getSelectedItem();
        if ("DFS".equals(selected) && lastDfs != null) {
            graphCanvas.setResult(lastDfs, ACCENT_AMBER);
        } else if ("BFS".equals(selected) && lastBfs != null) {
            graphCanvas.setResult(lastBfs, ACCENT_BLUE);
        } else if (lastBfs != null) {
            graphCanvas.setResult(lastBfs, ACCENT_BLUE);
        } else {
            graphCanvas.setResult(lastDfs, ACCENT_AMBER);
        }
    }

    private void exportResults() {
        if (lastDfs == null && lastBfs == null) {
            JOptionPane.showMessageDialog(this, "Run DFS or BFS first.", "Nothing to Export", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            if (lastDfs != null) {
                GraphExporter.exportJson(new File("outputs/dfs_graph.json"), lastDfs);
            }
            if (lastBfs != null) {
                GraphExporter.exportJson(new File("outputs/bfs_graph.json"), lastBfs);
            }
            GraphExporter.exportComparison(new File("outputs/comparison_summary.txt"), lastDfs, lastBfs);
            JOptionPane.showMessageDialog(this, "Exported available graphs and summary to outputs/");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(TEXT_LIGHT);
        return l;
    }

    private void styleRadio(JRadioButton btn, Color fg) {
        btn.setBackground(PANEL_DARK);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
    }

    private static final class JComboBoxViewSelector extends javax.swing.JComboBox<String> {
        JComboBoxViewSelector() {
            super(new String[]{"BFS", "DFS"});
        }
    }

    private static final class GraphCanvasPanel extends JPanel {
        private CrawlResult result;
        private Color nodeColor = ACCENT_BLUE;
        private double zoom = 1.0;
        private double panX = 0.0;
        private double panY = 0.0;
        private Point lastDrag;
        private String hoveredNode;
        private final Map<String, Point> positions = new LinkedHashMap<>();

        GraphCanvasPanel() {
            setBackground(BG_DARK);
            setPreferredSize(new Dimension(900, 560));

            MouseAdapter ma = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    lastDrag = e.getPoint();
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    if (lastDrag != null) {
                        panX += e.getX() - lastDrag.x;
                        panY += e.getY() - lastDrag.y;
                        lastDrag = e.getPoint();
                        repaint();
                    }
                }

                @Override
                public void mouseMoved(MouseEvent e) {
                    hoveredNode = findNodeAt(e.getX(), e.getY());
                    setToolTipText(hoveredNode);
                }

                @Override
                public void mouseWheelMoved(MouseWheelEvent e) {
                    double factor = e.getWheelRotation() < 0 ? 1.12 : 0.89;
                    zoom = Math.max(0.35, Math.min(2.8, zoom * factor));
                    repaint();
                }
            };
            addMouseListener(ma);
            addMouseMotionListener(ma);
            addMouseWheelListener(ma);
        }

        void setResult(CrawlResult result, Color nodeColor) {
            this.result = result;
            this.nodeColor = nodeColor;
            computeLayout();
            repaint();
        }

        void resetView() {
            zoom = 1.0;
            panX = 0.0;
            panY = 0.0;
            repaint();
        }

        private void computeLayout() {
            positions.clear();
            if (result == null || result.discoveryOrder().isEmpty()) {
                return;
            }
            Map<Integer, List<String>> byDepth = new LinkedHashMap<>();
            for (String node : result.discoveryOrder()) {
                int d = result.depthByNode().getOrDefault(node, 0);
                byDepth.computeIfAbsent(d, k -> new ArrayList<>()).add(node);
            }
            int colGap = 240;
            int rowGap = 44;
            for (Map.Entry<Integer, List<String>> entry : byDepth.entrySet()) {
                int d = entry.getKey();
                List<String> nodes = entry.getValue();
                int totalHeight = nodes.size() * rowGap;
                int startY = -totalHeight / 2;
                for (int i = 0; i < nodes.size(); i++) {
                    positions.put(nodes.get(i), new Point(d * colGap, startY + i * rowGap));
                }
            }
        }

        private String findNodeAt(int sx, int sy) {
            double cx = getWidth() / 2.0 + panX;
            double cy = getHeight() / 2.0 + panY;
            for (Map.Entry<String, Point> entry : positions.entrySet()) {
                double nx = cx + entry.getValue().x * zoom;
                double ny = cy + entry.getValue().y * zoom;
                double r = Math.max(7.0, 10.0 * zoom);
                if (Math.hypot(sx - nx, sy - ny) <= r + 4) {
                    return entry.getKey() + " (depth " + result.depthByNode().getOrDefault(entry.getKey(), 0) + ")";
                }
            }
            return null;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (result == null || positions.isEmpty()) {
                g2.setColor(new Color(148, 163, 184));
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 15));
                g2.drawString("Run DFS, BFS, or Both to visualize the Waterloo link graph.", 36, 60);
                g2.dispose();
                return;
            }

            double cx = getWidth() / 2.0 + panX;
            double cy = getHeight() / 2.0 + panY;

            g2.setStroke(new BasicStroke(1.2f));
            g2.setColor(new Color(71, 85, 105, 150));
            for (Map.Entry<String, Set<String>> entry : result.adjacency().entrySet()) {
                Point p1 = positions.get(entry.getKey());
                if (p1 == null) continue;
                int x1 = (int) (cx + p1.x * zoom);
                int y1 = (int) (cy + p1.y * zoom);
                for (String dst : entry.getValue()) {
                    Point p2 = positions.get(dst);
                    if (p2 == null) continue;
                    int x2 = (int) (cx + p2.x * zoom);
                    int y2 = (int) (cy + p2.y * zoom);
                    g2.drawLine(x1, y1, x2, y2);
                }
            }

            int r = Math.max(6, (int) (9 * zoom));
            g2.setFont(new Font("Segoe UI", Font.PLAIN, Math.max(10, (int) (11 * zoom))));
            for (Map.Entry<String, Point> entry : positions.entrySet()) {
                String node = entry.getKey();
                Point p = entry.getValue();
                int x = (int) (cx + p.x * zoom);
                int y = (int) (cy + p.y * zoom);

                boolean isRoot = node.equals(result.startTitle());
                g2.setColor(isRoot ? new Color(34, 197, 94) : nodeColor);
                g2.fillOval(x - r, y - r, r * 2, r * 2);

                g2.setColor(Color.WHITE);
                g2.drawString(node, x + r + 4, y + 4);
            }

            g2.dispose();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new CrawlerFrame().setVisible(true));
    }
}