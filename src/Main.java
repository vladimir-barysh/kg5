import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.text.DecimalFormat;
import javax.imageio.ImageIO;

public class Main extends JFrame {

    // Панели UI
    private final ImagePanel imagePanel = new ImagePanel();
    private final JTabbedPane histTabs = new JTabbedPane();

    // Изображения
    private BufferedImage original;
    private BufferedImage current;

    // Гистограммы
    private final HistView histR = new HistView("Красный", Color.RED);
    private final HistView histG = new HistView("Зелёный", Color.GREEN);
    private final HistView histB = new HistView("Синий", Color.BLUE);
    private final HistView histY = new HistView("Яркость", Color.DARK_GRAY);

    // Параметры изображения
    private int toneDelta = 0;         // яркость
    private double toneK = 1.0;        // контраст
    private boolean binOn = false;     // бинаризация
    private int binThresh = 128;       // порог T
    private boolean grayOn = false;    // оттенки серого
    private boolean negativeOn = false;// негатив

    private final JLabel avgYLabel = new JLabel("Средняя яркость: —");

    private final JSlider brightnessSlider = new JSlider(-128, 128, 0);
    private final JButton resetBrightnessBtn = new JButton("Сбросить яркость");

    private final JFormattedTextField contrastField = new JFormattedTextField(new DecimalFormat("#0.00"));
    private final JButton applyContrastBtn = new JButton("Применить контраст");
    private final JButton resetContrastBtn = new JButton("Сбросить контраст");

    private final JCheckBox binCheck = new JCheckBox("Бинаризация");
    private final JSlider binThreshSlider = new JSlider(0, 255, 128);

    private final JCheckBox grayCheck = new JCheckBox("Оттенки серого");
    private final JCheckBox negativeCheck = new JCheckBox("Негатив");

    private final JButton resetBtn = new JButton("Сбросить все настройки");

    public Main() {
        super("5 лабораторная работа");

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Левая часть — изображение
        JScrollPane imageScroll = new JScrollPane(imagePanel);
        add(imageScroll, BorderLayout.CENTER);

        // Правая часть — гистограммы + управление
        JPanel right = new JPanel(new BorderLayout());
        right.setPreferredSize(new Dimension(420, 600));
        add(right, BorderLayout.EAST);

        histTabs.addTab("R", histR);
        histTabs.addTab("G", histG);
        histTabs.addTab("B", histB);
        histTabs.addTab("Y", histY);
        right.add(histTabs, BorderLayout.CENTER);

        // Меню
        JMenuBar mb = new JMenuBar();
        JMenu file = new JMenu("Файл");
        JMenuItem open = new JMenuItem("Открыть изображение");
        open.addActionListener(this::onOpenImage);
        file.add(open);
        mb.add(file);
        setJMenuBar(mb);

        // Панель управления
        JPanel controls = buildControlsPanel();
        right.add(controls, BorderLayout.SOUTH);

        setSize(1200, 800);
        setLocationRelativeTo(null);
    }

    private JPanel buildControlsPanel() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        avgYLabel.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        p.add(avgYLabel);
        p.add(Box.createVerticalStrut(8));

        // Яркость
        JLabel brLbl = new JLabel("Яркость:");
        brightnessSlider.setMajorTickSpacing(32);
        brightnessSlider.setPaintTicks(true);
        brightnessSlider.setPaintLabels(true);
        brightnessSlider.addChangeListener(e -> {
            if (!ensureImage()) return;
            toneDelta = brightnessSlider.getValue();
            render();
        });
        resetBrightnessBtn.addActionListener(e -> {
            if (!ensureImage()) return;
            toneDelta = 0;
            brightnessSlider.setValue(0);
            render();
        });

        // Контраст
        JLabel cLbl = new JLabel("Контраст:");
        contrastField.setValue(1.00);
        applyContrastBtn.addActionListener(e -> {
            if (!ensureImage()) return;
            toneK = parseContrast();
            render();
        });
        resetContrastBtn.addActionListener(e -> {
            if (!ensureImage()) return;
            toneK = 1.0;
            contrastField.setValue(1.00);
            render();
        });



        // Бинаризация
        JLabel binLbl = new JLabel("Бинаризация:");
        binThreshSlider.setMajorTickSpacing(64);
        binThreshSlider.setPaintTicks(true);
        binThreshSlider.setPaintLabels(true);
        binThreshSlider.addChangeListener(e -> {
            if (!ensureImage()) return;
            binThresh = binThreshSlider.getValue();
            if (binOn) render();
        });
        binCheck.addActionListener(e -> {
            if (!ensureImage()) return;
            binOn = binCheck.isSelected();
            render();
        });

        // Серый/Негатив
        grayCheck.addActionListener(e -> {
            if (!ensureImage()) return;
            grayOn = grayCheck.isSelected();
            render();
        });
        negativeCheck.addActionListener(e -> {
            if (!ensureImage()) return;
            negativeOn = negativeCheck.isSelected();
            render();
        });

        // Сброс всех параметров
        resetBtn.addActionListener(e -> {
            if (!ensureImage()) return;
            resetParamsToDefaults();
            render();
        });

        // Компоновка
        p.add(brLbl);
        p.add(brightnessSlider);
        p.add(Box.createVerticalStrut(6));
        p.add(resetBrightnessBtn);
        p.add(Box.createVerticalStrut(12));

        p.add(cLbl);
        p.add(contrastField);
        p.add(Box.createVerticalStrut(6));
        p.add(applyContrastBtn);
        p.add(Box.createVerticalStrut(6));
        p.add(resetContrastBtn);
        p.add(Box.createVerticalStrut(12));

        p.add(binLbl);
        p.add(binCheck);
        p.add(binThreshSlider);
        p.add(Box.createVerticalStrut(12));

        p.add(grayCheck);
        p.add(Box.createVerticalStrut(3));
        p.add(negativeCheck);
        p.add(Box.createVerticalStrut(3));

        p.add(resetBtn);

        return p;
    }

    private void resetParamsToDefaults() {
        toneDelta = 0;
        toneK = 1.0;
        grayOn = false;
        negativeOn = false;
        binOn = false;
        binThresh = 128;

        brightnessSlider.setValue(0);
        contrastField.setValue(1.00);
        grayCheck.setSelected(false);
        negativeCheck.setSelected(false);
        binCheck.setSelected(false);
        binThreshSlider.setValue(128);
    }

    private boolean ensureImage() {
        if (original == null) {
            JOptionPane.showMessageDialog(this, "Сначала откройте изображение");
            return false;
        }
        return true;
    }

    private void onOpenImage(ActionEvent e) {
        JFileChooser fc = new JFileChooser();
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File f = fc.getSelectedFile();
            try {
                BufferedImage img = ImageIO.read(f);
                if (img == null) throw new Exception("Не поддерживается/пустой файл");
                original = toARGB(img);
                resetParamsToDefaults();
                render();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Ошибка чтения: " + ex.getMessage());
            }
        }
    }

    private void render() {
        if (original == null) return;

        BufferedImage img = deepCopy(original);

        // 1) Яркость
        if (toneDelta != 0) {
            img = adjustBrightness(img, toneDelta);
        }
        // 2) Контраст (с сохранением среднего по каналам)
        if (Math.abs(toneK - 1.0) > 1e-9) {
            img = adjustContrastKeepingMean(img, toneK);
        }
        // 3) Бинаризация (по яркости Y, Ч/Б)
        if (binOn) {
            img = binarizeByLuma(img, binThresh);
        }
        // 4) Оттенки серого (по яркости Y)
        if (grayOn) {
            img = toGrayscale(img);
        }
        // 5) Негатив
        if (negativeOn) {
            img = negative(img);
        }
        current = img;
        afterImageChanged();
    }

    private void afterImageChanged() {
        imagePanel.setImage(current);
        recomputeHistogram();
    }

    // Обработка изображений

    private static BufferedImage toARGB(BufferedImage src) {
        if (src.getType() == BufferedImage.TYPE_INT_ARGB) return src;
        BufferedImage dst = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = dst.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return dst;
    }

    private static BufferedImage deepCopy(BufferedImage src) {
        BufferedImage dst = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        dst.getGraphics().drawImage(src, 0, 0, null);
        return dst;
    }

    private static int clamp(int v) {
        if (v < 0) return 0;
        if (v > 255) return 255;
        return v;
    }

    private static BufferedImage adjustBrightness(BufferedImage src, int delta) {
        BufferedImage dst = deepCopy(src);
        final int wDst = dst.getWidth();
        final int hDst = dst.getHeight();
        for (int y = 0; y < hDst; y++) {
            for (int x = 0; x < wDst; x++) {
                int argb = src.getRGB(x, y);
                int a = (argb >>> 24) & 0xFF;
                int r = (argb >>> 16) & 0xFF;
                int g = (argb >>> 8) & 0xFF;
                int b = (argb) & 0xFF;

                r = clamp(r + delta);
                g = clamp(g + delta);
                b = clamp(b + delta);

                dst.setRGB(x, y, (a << 24) | (r << 16) | (g << 8) | b);
            }
        }
        return dst;
    }

    private static BufferedImage adjustContrastKeepingMean(BufferedImage src, double K) {

        final int w = src.getWidth();
        final int h = src.getHeight();
        final long N = (long) w * h;

        long sumR = 0, sumG = 0, sumB = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = src.getRGB(x, y);
                sumR += (argb >>> 16) & 0xFF;
                sumG += (argb >>> 8) & 0xFF;
                sumB += (argb) & 0xFF;
            }
        }
        double avgR = sumR / (double) N;
        double avgG = sumG / (double) N;
        double avgB = sumB / (double) N;

        BufferedImage dst = deepCopy(src);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = src.getRGB(x, y);
                int a = (argb >>> 24) & 0xFF;
                int r = (argb >>> 16) & 0xFF;
                int g = (argb >>> 8) & 0xFF;
                int b = (argb) & 0xFF;

                int nr = clamp((int) Math.round(K * (r - avgR) + avgR));
                int ng = clamp((int) Math.round(K * (g - avgG) + avgG));
                int nb = clamp((int) Math.round(K * (b - avgB) + avgB));

                dst.setRGB(x, y, (a << 24) | (nr << 16) | (ng << 8) | nb);
            }
        }
        return dst;
    }

    private static double luma(double r, double g, double b) {
        return 0.299 * r + 0.5876 * g + 0.114 * b;
    }

    private static BufferedImage binarizeByLuma(BufferedImage src, int T) {
        T = clamp(T);

        BufferedImage dst = deepCopy(src);
        final int w = dst.getWidth();
        final int h = dst.getHeight();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = dst.getRGB(x, y);
                int a = (argb >>> 24) & 0xFF;
                int r = (argb >>> 16) & 0xFF;
                int g = (argb >>> 8) & 0xFF;
                int b = (argb) & 0xFF;

                int Y = (int) Math.round(luma(r, g, b));
                int v = (Y >= T) ? 255 : 0;
                dst.setRGB(x, y, (a << 24) | (v << 16) | (v << 8) | v);

                // 8 цветов
                // int Rb = (r >= T) ? 255 : 0;
                // int Gb = (g >= T) ? 255 : 0;
                // int Bb = (b >= T) ? 255 : 0;
                // dst.setRGB(x, y, (a << 24) | (Rb << 16) | (Gb << 8) | Bb);
            }
        }
        return dst;
    }

    private static BufferedImage toGrayscale(BufferedImage src) {
        BufferedImage dst = deepCopy(src);
        final int w = dst.getWidth();
        final int h = dst.getHeight();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = dst.getRGB(x, y);
                int a = (argb >>> 24) & 0xFF;
                int r = (argb >>> 16) & 0xFF;
                int g = (argb >>> 8) & 0xFF;
                int b = (argb) & 0xFF;
                int Y = clamp((int) Math.round(luma(r, g, b)));
                dst.setRGB(x, y, (a << 24) | (Y << 16) | (Y << 8) | Y);
            }
        }
        return dst;
    }

    private static BufferedImage negative(BufferedImage src) {
        BufferedImage dst = deepCopy(src);
        final int w = dst.getWidth();
        final int h = dst.getHeight();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = dst.getRGB(x, y);
                int a = (argb >>> 24) & 0xFF;
                int r = (argb >>> 16) & 0xFF;
                int g = (argb >>> 8) & 0xFF;
                int b = (argb) & 0xFF;
                r = 255 - r;
                g = 255 - g;
                b = 255 - b;
                dst.setRGB(x, y, (a << 24) | (r << 16) | (g << 8) | b);
            }
        }
        return dst;
    }

    // Гистограммы

    private void recomputeHistogram() {
        if (current == null) return;
        int[] hR = new int[256];
        int[] hG = new int[256];
        int[] hB = new int[256];
        int[] hY = new int[256];

        final int w = current.getWidth();
        final int h = current.getHeight();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = current.getRGB(x, y);
                int r = (argb >>> 16) & 0xFF;
                int g = (argb >>> 8) & 0xFF;
                int b = (argb) & 0xFF;
                int Y = clamp((int) Math.round(luma(r, g, b)));

                hR[r]++; hG[g]++; hB[b]++; hY[Y]++;
            }
        }

        histR.setHistogram(hR);
        histG.setHistogram(hG);
        histB.setHistogram(hB);
        histY.setHistogram(hY);

        histR.repaint();
        histG.repaint();
        histB.repaint();
        histY.repaint();

        long total = (long) w * h;
        long sumY = 0;
        for (int i = 0; i < 256; i++) sumY += (long) i * hY[i];
        double avgY = (total > 0) ? (sumY / (double) total) : 0.0;

        avgYLabel.setText(String.format("Средняя яркость: %.2f", avgY));
    }

    // Панель изображения

    private static class ImagePanel extends JPanel {
        private BufferedImage img;

        public void setImage(BufferedImage img) {
            this.img = img;
            revalidate();
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            if (img == null) return new Dimension(800, 600);
            return new Dimension(Math.max(800, img.getWidth()), Math.max(600, img.getHeight()));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (img == null) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(Color.LIGHT_GRAY);
            g2.fillRect(0, 0, getWidth(), getHeight());

            g2.drawImage(img, 0, 0, img.getWidth(), img.getHeight(), null);
            g2.dispose();
        }
    }

    // Виджет гистограммы

    private static class HistView extends JPanel {
        private int[] hist = new int[256];
        private final String title;
        private final Color color;

        public HistView(String title, Color color) {
            this.title = title;
            this.color = color;
            setPreferredSize(new Dimension(400, 180));
        }

        public void setHistogram(int[] h) {
            if (h == null || h.length != 256) return;
            this.hist = h.clone();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            g2.setColor(new Color(245, 245, 245));
            g2.fillRect(0, 0, w, h);

            g2.setColor(Color.DARK_GRAY);
            g2.drawRect(0, 0, w - 1, h - 1);
            g2.drawString(title, 10, 16);

            int max = 1;
            for (int v : hist) if (v > max) max = v;

            int left = 10, right = w - 10, bottom = h - 20, top = 25;
            int width = right - left;
            int height = bottom - top;
            g2.setColor(Color.GRAY);
            g2.drawLine(left, bottom, right, bottom);

            g2.setColor(color);
            double barW = width / 256.0;
            for (int i = 0; i < 256; i++) {
                int v = hist[i];
                int bh = (int) Math.round((v / (double) max) * (height - 1));
                int x = (int) Math.round(left + i * barW);
                g2.fillRect(x, bottom - bh, Math.max(1, (int) Math.ceil(barW)), bh);
            }

            g2.dispose();
        }
    }

    // Парсинг контраста

    private double parseContrast() {
        try { contrastField.commitEdit(); } catch (Exception ignored) {}
        Object val = contrastField.getValue();
        double K;
        if (val instanceof Number) {
            K = ((Number) val).doubleValue();
        } else {
            try { K = Double.parseDouble(contrastField.getText().replace(',', '.')); }
            catch (Exception e) { K = 1.0; }
        }
        contrastField.setValue(K);
        return K;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main().setVisible(true));
    }
}
