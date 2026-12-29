package ui;

import logic.HTreeGenerator;
import logic.ScaleMode;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.File;
import java.io.IOException;

public class HTreeFrame extends JFrame {

    private final HTreePanel canvas = new HTreePanel();
    private final JTextField depthField = new JTextField(4);
    private final JComboBox<ScaleMode> modeCombo = new JComboBox<>(ScaleMode.values());
    private final JSlider speedSlider = new JSlider(1, 200, 100);
    private final JLabel statusLabel = new JLabel("Enter depth and ratio, then click Draw or Animate.");

    public HTreeFrame() {
        super("P03 - H-Tree Fractal Visualizer");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 820);
        setLocationRelativeTo(null);

        setLayout(new BorderLayout());
        add(buildToolbar(), BorderLayout.NORTH);
        add(canvas, BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        canvas.setOnProgress(statusLabel::setText);
    }

    private JPanel buildToolbar() {
        JPanel topContainer = new JPanel();
        topContainer.setLayout(new BoxLayout(topContainer, BoxLayout.Y_AXIS));

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));

        JButton drawBtn = new JButton("Draw");
        JButton animateBtn = new JButton("Animate");
        JButton stepBtn = new JButton("Step");
        JButton showAllBtn = new JButton("Show All");
        JButton pngBtn = new JButton("Export PNG");
        JButton svgBtn = new JButton("Export SVG");

        depthField.setToolTipText("Depth (1.." + HTreeGenerator.MAX_SAFE_DEPTH + ")");

        drawBtn.addActionListener(e -> runWithUserInput(false));
        animateBtn.addActionListener(e -> runWithUserInput(true));
        stepBtn.addActionListener(e -> canvas.stepOnce());
        showAllBtn.addActionListener(e -> canvas.showAll());
        pngBtn.addActionListener(e -> exportPng());
        svgBtn.addActionListener(e -> exportSvg());

        speedSlider.setToolTipText("Animation delay (ms)");
        speedSlider.addChangeListener(e -> canvas.setAnimationDelayMs(speedSlider.getValue()));

        row1.add(new JLabel("Depth:"));
        row1.add(depthField);
        row1.add(new JLabel("Ratio:"));
        row1.add(modeCombo);
        row1.add(drawBtn);
        row1.add(animateBtn);
        row1.add(stepBtn);
        row1.add(showAllBtn);

        row2.add(new JLabel("Delay (ms):"));
        row2.add(speedSlider);
        row2.add(pngBtn);
        row2.add(svgBtn);

        topContainer.add(row1);
        topContainer.add(row2);
        return topContainer;
    }

    private JPanel buildStatusBar() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.setBorder(BorderFactory.createEtchedBorder());
        panel.add(statusLabel);
        return panel;
    }

    private void runWithUserInput(boolean animate) {
        Integer depth = parseDepthInput();
        if (depth == null) {
            return;
        }
        canvas.rebuild(depth, getSelectedMode(), animate);
    }

    private Integer parseDepthInput() {
        String raw = depthField.getText().trim();
        if (raw.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please enter a depth between 1 and " + HTreeGenerator.MAX_SAFE_DEPTH + ".",
                    "Input Required",
                    JOptionPane.WARNING_MESSAGE
            );
            depthField.requestFocusInWindow();
            return null;
        }
        try {
            int depth = Integer.parseInt(raw);
            if (depth < 1 || depth > HTreeGenerator.MAX_SAFE_DEPTH) {
                JOptionPane.showMessageDialog(
                        this,
                        "Depth must be between 1 and " + HTreeGenerator.MAX_SAFE_DEPTH + ".",
                        "Invalid Depth",
                        JOptionPane.WARNING_MESSAGE
                );
                depthField.requestFocusInWindow();
                return null;
            }
            return depth;
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Depth must be a valid integer.",
                    "Invalid Input",
                    JOptionPane.ERROR_MESSAGE
            );
            depthField.requestFocusInWindow();
            return null;
        }
    }

    private ScaleMode getSelectedMode() {
        return (ScaleMode) modeCombo.getSelectedItem();
    }

    private void exportPng() {
        if (!canvas.hasSegments()) {
            JOptionPane.showMessageDialog(this, "Generate an H-Tree first.", "Nothing to Export", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("PNG Image", "png"));
        chooser.setSelectedFile(new File("htree_depth" + depthField.getText().trim() + ".png"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File target = ensureExtension(chooser.getSelectedFile(), ".png");
            try {
                canvas.exportPng(target);
                JOptionPane.showMessageDialog(this, "Saved PNG to:\n" + target.getAbsolutePath());
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "PNG export failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void exportSvg() {
        if (!canvas.hasSegments()) {
            JOptionPane.showMessageDialog(this, "Generate an H-Tree first.", "Nothing to Export", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("SVG Vector", "svg"));
        chooser.setSelectedFile(new File("htree_depth" + depthField.getText().trim() + ".svg"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File target = ensureExtension(chooser.getSelectedFile(), ".svg");
            try {
                canvas.exportSvg(target);
                JOptionPane.showMessageDialog(this, "Saved SVG to:\n" + target.getAbsolutePath());
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "SVG export failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private File ensureExtension(File file, String ext) {
        String name = file.getName().toLowerCase();
        if (!name.endsWith(ext)) {
            return new File(file.getParentFile(), file.getName() + ext);
        }
        return file;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new HTreeFrame().setVisible(true));
    }
}