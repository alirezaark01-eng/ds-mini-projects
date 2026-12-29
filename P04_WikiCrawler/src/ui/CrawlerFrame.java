package ui;

import logic.CrawlConfig;
import logic.CrawlResult;
import logic.GraphExporter;
import logic.WikiCrawlerEngine;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.File;

public class CrawlerFrame extends JFrame {
    private final JTextField depthField = new JTextField("2", 4);
    private final JTextField maxNodesField = new JTextField("60", 5);
    private final JTextField maxLinksField = new JTextField("20", 5);
    private final JTextArea outputArea = new JTextArea();
    private final JLabel statusLabel = new JLabel("Ready (en.wikipedia.org - Battle of Waterloo)");

    private final WikiCrawlerEngine engine = new WikiCrawlerEngine();
    private CrawlResult lastDfs;
    private CrawlResult lastBfs;

    public CrawlerFrame() {
        super("P04 - English Wikipedia Waterloo Crawler (DFS vs BFS)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(960, 680);
        setLocationRelativeTo(null);

        add(buildToolbar(), BorderLayout.NORTH);
        outputArea.setEditable(false);
        add(new JScrollPane(outputArea), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
    }

    private JPanel buildToolbar() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));

        JButton runBtn = new JButton("Run DFS & BFS");
        JButton exportBtn = new JButton("Export JSON & Report");

        runBtn.addActionListener(e -> runCrawl(runBtn, exportBtn));
        exportBtn.addActionListener(e -> exportResults());

        panel.add(new JLabel("Start: Battle of Waterloo (en)"));
        panel.add(new JLabel("Max Depth:"));
        panel.add(depthField);
        panel.add(new JLabel("Max Nodes:"));
        panel.add(maxNodesField);
        panel.add(new JLabel("Links/Page:"));
        panel.add(maxLinksField);
        panel.add(runBtn);
        panel.add(exportBtn);

        return panel;
    }

    private JPanel buildStatusBar() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.setBorder(BorderFactory.createEtchedBorder());
        panel.add(statusLabel);
        return panel;
    }

    private void runCrawl(JButton runBtn, JButton exportBtn) {
        int maxDepth;
        int maxNodes;
        int maxLinks;
        try {
            maxDepth = Integer.parseInt(depthField.getText().trim());
            maxNodes = Integer.parseInt(maxNodesField.getText().trim());
            maxLinks = Integer.parseInt(maxLinksField.getText().trim());
            if (maxDepth < 1 || maxNodes < 1 || maxLinks < 1) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter positive integers for depth, max nodes, and links/page.", "Input Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        CrawlConfig config = new CrawlConfig(
                CrawlConfig.WATERLOO_TITLE,
                maxDepth,
                maxNodes,
                maxLinks,
                180L,
                "DSA_MiniProject04_WikiCrawler/1.0 (student-project@example.edu)"
        );

        outputArea.setText("");
        runBtn.setEnabled(false);
        exportBtn.setEnabled(false);
        statusLabel.setText("Crawling English Wikipedia with DFS and BFS...");

        new SwingWorker<Void, String>() {
            @Override
            protected Void doInBackground() throws Exception {
                lastDfs = engine.crawlDfs(config, this::publish);
                publish("--- Switching to BFS ---");
                lastBfs = engine.crawlBfs(config, this::publish);
                return null;
            }

            @Override
            protected void process(java.util.List<String> chunks) {
                for (String line : chunks) {
                    outputArea.append(line + "\n");
                }
            }

            @Override
            protected void done() {
                runBtn.setEnabled(true);
                exportBtn.setEnabled(true);
                try {
                    get();
                    outputArea.append("\n" + GraphExporter.buildComparisonText(lastDfs, lastBfs));
                    statusLabel.setText("Done (en.wikipedia.org). DFS nodes: " + lastDfs.discoveryOrder().size()
                            + " | BFS nodes: " + lastBfs.discoveryOrder().size());
                } catch (Exception ex) {
                    statusLabel.setText("Crawl failed");
                    JOptionPane.showMessageDialog(CrawlerFrame.this, "Error: " + ex.getMessage(), "Crawl Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void exportResults() {
        if (lastDfs == null || lastBfs == null) {
            JOptionPane.showMessageDialog(this, "Run DFS & BFS first.", "Nothing to Export", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            GraphExporter.exportJson(new File("outputs/dfs_graph.json"), lastDfs);
            GraphExporter.exportJson(new File("outputs/bfs_graph.json"), lastBfs);
            GraphExporter.exportComparison(new File("outputs/comparison_summary.txt"), lastDfs, lastBfs);
            JOptionPane.showMessageDialog(this, "Exported dfs_graph.json, bfs_graph.json, and comparison_summary.txt to outputs/");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new CrawlerFrame().setVisible(true));
    }
}