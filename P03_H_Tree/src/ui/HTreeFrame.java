package ui;

import logic.HTreeGenerator;
import logic.ScaleMode;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JSlider;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.File;
import java.io.IOException;

public class HTreeFrame extends JFrame {

    private static final Color BG_BAR = new Color(0x11, 0x18, 0x27);
    private static final Color BG_CARD = new Color(0x1f, 0x29, 0x37);
    private static final Color FG_TEXT = new Color(0xe5, 0xe7, 0xeb);
    private static final Color FG_MUTED = new Color(0x9c, 0xa3, 0xaf);
    private static final Color ACCENT_PRIMARY = new Color(0x25, 0x63, 0xeb);
    private static final Color ACCENT_EXPORT = new Color(0x0d, 0x94, 0x88);
    private static final Color BORDER_SUBTLE = new Color(0x37, 0x41, 0x51);

    private final HTreePanel canvas = new HTreePanel();
    private final JTextField depthField = new JTextField(4);
    private final JComboBox<ScaleMode> modeCombo = new JComboBox<>(ScaleMode.values());
    private final JSlider speedSlider = new JSlider(1, 200, 100);
    private final JLabel statusLabel = new JLabel("Enter depth and ratio, then click Draw or Animate.");

    public HTreeFrame() {
        super("P03 - H-Tree Fractal Visualizer");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(560, 460));
        setSize(940, 820);
        setLocationRelativeTo(null);

        setLayout(new BorderLayout());
        getContentPane().setBackground(BG_BAR);
        add(buildToolbar(), BorderLayout.NORTH);
        add(canvas, BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        canvas.setOnProgress(statusLabel::setText);
    }

    private JComponent buildToolbar() {
        JPanel topContainer = new JPanel();
        topContainer.setLayout(new BoxLayout(topContainer, BoxLayout.Y_AXIS));
        topContainer.setBackground(BG_BAR);
        topContainer.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_SUBTLE));

        JPanel row1 = createRowPanel();
        JPanel row2 = createRowPanel();

        styleField(depthField);
        depthField.setToolTipText("Depth (1.." + HTreeGenerator.MAX_SAFE_DEPTH + ")");

        modeCombo.setBackground(BG_CARD);
        modeCombo.setForeground(FG_TEXT);
        modeCombo.setFocusable(false);

        JButton drawBtn = createButton("Draw", ACCENT_PRIMARY);
        JButton animateBtn = createButton("Animate", BG_CARD);
        JButton stepBtn = createButton("Step", BG_CARD);
        JButton showAllBtn = createButton("Show All", BG_CARD);
        JButton pngBtn = createButton("Export PNG", ACCENT_EXPORT);
        JButton svgBtn = createButton("Export SVG", ACCENT_EXPORT);

        drawBtn.addActionListener(e -> runWithUserInput(false));
        animateBtn.addActionListener(e -> runWithUserInput(true));
        stepBtn.addActionListener(e -> canvas.stepOnce());
        showAllBtn.addActionListener(e -> canvas.showAll());
        pngBtn.addActionListener(e -> exportPng());
        svgBtn.addActionListener(e -> exportSvg());

        speedSlider.setOpaque(false);
        speedSlider.setForeground(FG_TEXT);
        speedSlider.setPreferredSize(new Dimension(130, 24));
        speedSlider.setToolTipText("Animation delay (ms)");
        speedSlider.addChangeListener(e -> canvas.setAnimationDelayMs(speedSlider.getValue()));

        row1.add(createLabel("Depth:"));
        row1.add(depthField);
        row1.add(Box.createHorizontalStrut(6));
        row1.add(createLabel("Ratio:"));
        row1.add(modeCombo);
        row1.add(createSeparator());
        row1.add(drawBtn);
        row1.add(animateBtn);
        row1.add(stepBtn);
        row1.add(showAllBtn);

        row2.add(createLabel("Delay (ms):"));
        row2.add(speedSlider);
        row2.add(createSeparator());
        row2.add(pngBtn);
        row2.add(svgBtn);

        topContainer.add(wrapInHorizontalScroll(row1));
        topContainer.add(wrapInHorizontalScroll(row2));
        return topContainer;
    }

    private JPanel createRowPanel() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        row.setBackground(BG_BAR);
        return row;
    }

    private JScrollPane wrapInHorizontalScroll(JPanel row) {
        JScrollPane scroll = new JScrollPane(
                row,
                JScrollPane.VERTICAL_SCROLLBAR_NEVER,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED
        );
        scroll.setBorder(null);
        scroll.getViewport().setBackground(BG_BAR);
        scroll.getHorizontalScrollBar().setUnitIncrement(16);
        scroll.setPreferredSize(new Dimension(0, 44));
        return scroll;
    }

    private JLabel createLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(FG_MUTED);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
        return label;
    }

    private JSeparator createSeparator() {
        JSeparator sep = new JSeparator(SwingConstants.VERTICAL);
        sep.setPreferredSize(new Dimension(2, 22));
        sep.setForeground(BORDER_SUBTLE);
        return sep;
    }

    private void styleField(JTextField field) {
        field.setBackground(BG_CARD);
        field.setForeground(FG_TEXT);
        field.setCaretColor(FG_TEXT);
        field.setHorizontalAlignment(JTextField.CENTER);
        field.setFont(field.getFont().deriveFont(Font.BOLD, 13f));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE, 1, true),
                new EmptyBorder(4, 6, 4, 6)
        ));
    }

    private JButton createButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setFont(btn.getFont().deriveFont(Font.BOLD, 12f));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE, 1, true),
                new EmptyBorder(6, 12, 6, 12)
        ));
        return btn;
    }

    private JPanel buildStatusBar() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        panel.setBackground(BG_BAR);
        panel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_SUBTLE));
        statusLabel.setForeground(FG_MUTED);
        statusLabel.setFont(statusLabel.getFont().deriveFont(12f));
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