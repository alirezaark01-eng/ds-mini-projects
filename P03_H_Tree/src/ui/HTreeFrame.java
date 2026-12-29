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
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.File;
import java.io.IOException;

public class HTreeFrame extends JFrame {

    private final HTreePanel canvas = new HTreePanel();
    private final JSpinner depthSpinner = new JSpinner(new SpinnerNumberModel(4, 1, HTreeGenerator.MAX_SAFE_DEPTH, 1));
    private final JComboBox<ScaleMode> modeCombo = new JComboBox<>(ScaleMode.values());
    private final JSlider speedSlider = new JSlider(1, 60, 12);
    private final JLabel statusLabel = new JLabel("Ready");

    public HTreeFrame() {
        super("P03 - H-Tree Fractal Visualizer");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1024, 768);
        setLocationRelativeTo(null);

        setLayout(new BorderLayout());
        add(buildToolbar(), BorderLayout.NORTH);
        add(canvas, BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        canvas.setOnProgress(statusLabel::setText);
        SwingUtilities.invokeLater(() -> canvas.rebuild(getSelectedDepth(), getSelectedMode(), false));
    }

    private JPanel buildToolbar() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));

        JButton drawBtn = new JButton("Draw");
        JButton animateBtn = new JButton("Animate");
        JButton stepBtn = new JButton("Step");
        JButton showAllBtn = new JButton("Show All");
        JButton pngBtn = new JButton("Export PNG");
        JButton svgBtn = new JButton("Export SVG");

        drawBtn.addActionListener(e -> canvas.rebuild(getSelectedDepth(), getSelectedMode(), false));
        animateBtn.addActionListener(e -> canvas.rebuild(getSelectedDepth(), getSelectedMode(), true));
        stepBtn.addActionListener(e -> canvas.stepOnce());
        showAllBtn.addActionListener(e -> canvas.showAll());
        pngBtn.addActionListener(e -> exportPng());
        svgBtn.addActionListener(e -> exportSvg());

        speedSlider.setToolTipText("Animation delay (ms)");
        speedSlider.addChangeListener(e -> canvas.setAnimationDelayMs(speedSlider.getValue()));

        panel.add(new JLabel("Depth:"));
        panel.add(depthSpinner);
        panel.add(new JLabel("Ratio:"));
        panel.add(modeCombo);
        panel.add(drawBtn);
        panel.add(animateBtn);
        panel.add(stepBtn);
        panel.add(showAllBtn);
        panel.add(new JLabel("Delay (ms):"));
        panel.add(speedSlider);
        panel.add(pngBtn);
        panel.add(svgBtn);

        return panel;
    }

    private JPanel buildStatusBar() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.setBorder(BorderFactory.createEtchedBorder());
        panel.add(statusLabel);
        return panel;
    }

    private int getSelectedDepth() {
        return (Integer) depthSpinner.getValue();
    }

    private ScaleMode getSelectedMode() {
        return (ScaleMode) modeCombo.getSelectedItem();
    }

    private void exportPng() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("PNG Image", "png"));
        chooser.setSelectedFile(new File("htree_depth" + getSelectedDepth() + ".png"));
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
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("SVG Vector", "svg"));
        chooser.setSelectedFile(new File("htree_depth" + getSelectedDepth() + ".svg"));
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