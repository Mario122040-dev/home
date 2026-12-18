import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Romantikus Rózsa Animáció
 * Futtatás: javac RomanticRose.java && java RomanticRose
 * Visual Studio Code-ban nyisd meg, és futtasd (ha van JDK telepítve).
 */
public class RomanticRose extends JPanel {
    private final List<Petal> petals = new ArrayList<>();
    private final List<Heart> hearts = new ArrayList<>();
    private final List<Sparkle> sparkles = new ArrayList<>();
    private final Random rand = new Random();
    private double time = 0;
    private final int W = 900, H = 650;

    public RomanticRose() {
        setPreferredSize(new Dimension(W, H));
        setBackground(Color.BLACK);

        // Sok szirom, szív, csillogás
        for (int i = 0; i < 120; i++) petals.add(new Petal());
        for (int i = 0; i < 25; i++) hearts.add(new Heart());
        for (int i = 0; i < 40; i++) sparkles.add(new Sparkle());

        // Animáció timer (~30 FPS)
        new Timer(33, e -> {
            time += 0.03;
            updateAll();
            repaint();
        }).start();
    }

    private void updateAll() {
        petals.forEach(Petal::update);
        hearts.forEach(Heart::update);
        sparkles.forEach(Sparkle::update);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        // Romantikus háttér gradient
        GradientPaint bg = new GradientPaint(0, 0, new Color(40, 0, 30),
                                             0, H, new Color(120, 20, 60));
        g2.setPaint(bg);
        g2.fillRect(0, 0, getWidth(), getHeight());

        // Soft glow overlay
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.15f));
        g2.setColor(new Color(255, 100, 150));
        g2.fillOval(-100, H/2 - 100, 400, 400);
        g2.fillOval(W - 300, H/2 - 150, 450, 450);
        g2.setComposite(AlphaComposite.SrcOver);

        // Rózsák (matematikai rose curve + egyszerű formák)
        drawRoseBouquet(g2);

        // Szirom eső
        for (Petal p : petals) p.draw(g2);

        // Lebegő szívek
        for (Heart h : hearts) h.draw(g2);

        // Csillogás
        for (Sparkle s : sparkles) s.draw(g2);

        // Romantikus szöveg
        drawRomanticText(g2);
    }

    private void drawRoseBouquet(Graphics2D g2) {
        // Több rózsa elhelyezve
        drawMathRose(g2, 250, 420, 90, 5, new Color(200, 30, 60), 0.9f);
        drawMathRose(g2, 450, 460, 110, 6, new Color(230, 50, 80), 1.0f);
        drawMathRose(g2, 650, 400, 85, 4, new Color(180, 20, 50), 0.85f);
        drawMathRose(g2, 350, 380, 70, 7, new Color(255, 80, 120), 0.75f);

        // Egyszerű szirmok a rózsák körül a jobb kinézetért
        drawSimpleRosePetals(g2, 450, 430, 140);
    }

    private void drawMathRose(Graphics2D g2, double cx, double cy, double size, int n, Color color, float alpha) {
        Path2D path = new Path2D.Double();
        boolean first = true;
        double sway = Math.sin(time * 0.8 + cx * 0.01) * 0.15; // enyhe lengés

        for (double t = 0; t <= Math.PI * 2; t += 0.02) {
            double r = Math.abs(Math.sin(n * t)) * size;
            double x = cx + r * Math.cos(t + sway);
            double y = cy + r * Math.sin(t + sway);
            if (first) {
                path.moveTo(x, y);
                first = false;
            } else {
                path.lineTo(x, y);
            }
        }
        path.closePath();

        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        GradientPaint roseGrad = new GradientPaint((float)cx, (float)(cy - size), color.brighter(),
                                                   (float)cx, (float)(cy + size/2), color.darker());
        g2.setPaint(roseGrad);
        g2.fill(path);

        // Szár
        g2.setColor(new Color(40, 100, 40, (int)(alpha * 255)));
        g2.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine((int)cx, (int)cy, (int)cx, (int)(cy + 180));
        g2.setComposite(AlphaComposite.SrcOver);
    }

    private void drawSimpleRosePetals(Graphics2D g2, double cx, double cy, double size) {
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.6f));
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6 + time * 0.2;
            double dist = size * 0.35;
            double px = cx + Math.cos(angle) * dist;
            double py = cy + Math.sin(angle) * dist * 0.8;
            g2.setColor(new Color(255, 60 + i * 8, 100, 180));
            g2.fillOval((int)(px - 25), (int)(py - 18), 50, 36);
        }
        // Közép
        g2.setColor(new Color(255, 220, 50));
        g2.fillOval((int)cx - 15, (int)cy - 15, 30, 30);
        g2.setComposite(AlphaComposite.SrcOver);
    }

    private void drawRomanticText(Graphics2D g2) {
        g2.setFont(new Font("Serif", Font.ITALIC | Font.BOLD, 52));
        String text = "Szeretlek Angelika ♥";
        FontMetrics fm = g2.getFontMetrics();
        int x = (getWidth() - fm.stringWidth(text)) / 2;
        int y = 90;

        // Árnyék
        g2.setColor(new Color(0, 0, 0, 120));
        g2.drawString(text, x + 3, y + 3);

        // Szöveg gradient
        GradientPaint textGrad = new GradientPaint(x, y - 30, new Color(255, 180, 200),
                                                   x, y + 10, new Color(255, 80, 120));
        g2.setPaint(textGrad);
        g2.drawString(text, x, y);

        // Alul kisebb szöveg
        g2.setFont(new Font("Serif", Font.ITALIC, 22));
        g2.setColor(new Color(255, 200, 220, 200));
        String sub = "Örök szerelem • Rózsa összeállítás";
        int sx = (getWidth() - g2.getFontMetrics().stringWidth(sub)) / 2;
        g2.drawString(sub, sx, H - 40);
    }

    // ===== Belső osztályok =====

    class Petal {
        double x, y, vx, vy, angle, rotSpeed, size;
        Color color;

        Petal() {
            reset(true);
        }

        void reset(boolean randomY) {
            x = rand.nextDouble() * W;
            y = randomY ? rand.nextDouble() * H : -20 - rand.nextDouble() * 100;
            vy = 0.8 + rand.nextDouble() * 1.8;
            vx = (rand.nextDouble() - 0.5) * 0.8;
            angle = rand.nextDouble() * Math.PI * 2;
            rotSpeed = (rand.nextDouble() - 0.5) * 0.08;
            size = 6 + rand.nextDouble() * 12;
            int r = 200 + rand.nextInt(55);
            int g = 50 + rand.nextInt(80);
            int b = 80 + rand.nextInt(80);
            color = new Color(r, g, b, 140 + rand.nextInt(80));
        }

        void update() {
            y += vy;
            x += vx + Math.sin(time + x * 0.01) * 0.3;
            angle += rotSpeed;
            if (y > H + 20) reset(false);
        }

        void draw(Graphics2D g2) {
            AffineTransform old = g2.getTransform();
            g2.translate(x, y);
            g2.rotate(angle);
            g2.setColor(color);
            // Szirom alak
            g2.fill(new Ellipse2D.Double(-size / 2, -size * 0.7, size, size * 1.4));
            g2.setTransform(old);
        }
    }

    class Heart {
        double x, y, speed, wobble;

        Heart() {
            x = rand.nextDouble() * W;
            y = H + rand.nextDouble() * 200;
            speed = 0.4 + rand.nextDouble() * 0.8;
            wobble = rand.nextDouble() * 100;
        }

        void update() {
            y -= speed;
            x += Math.sin((y + wobble) * 0.02) * 0.6;
            if (y < -30) {
                y = H + 20;
                x = rand.nextDouble() * W;
            }
        }

        void draw(Graphics2D g2) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.75f));
            drawHeartShape(g2, (int) x, (int) y, 12 + (int)(Math.sin(time * 2 + x) * 3));
            g2.setComposite(AlphaComposite.SrcOver);
        }
    }

    class Sparkle {
        double x, y, size, phase;

        Sparkle() {
            x = rand.nextDouble() * W;
            y = rand.nextDouble() * H;
            size = 2 + rand.nextDouble() * 4;
            phase = rand.nextDouble() * Math.PI * 2;
        }

        void update() {
            y -= 0.3;
            if (y < 0) {
                y = H;
                x = rand.nextDouble() * W;
            }
        }

        void draw(Graphics2D g2) {
            float alpha = (float) (0.4 + 0.6 * Math.abs(Math.sin(time * 3 + phase)));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g2.setColor(new Color(255, 220, 230));
            int s = (int) size;
            g2.fillOval((int) x - s / 2, (int) y - s / 2, s, s);
            // Kis kereszt
            g2.setStroke(new BasicStroke(1f));
            g2.drawLine((int) x - s, (int) y, (int) x + s, (int) y);
            g2.drawLine((int) x, (int) y - s, (int) x, (int) y + s);
            g2.setComposite(AlphaComposite.SrcOver);
        }
    }

    private void drawHeartShape(Graphics2D g2, int x, int y, int size) {
        g2.setColor(new Color(255, 40, 90));
        // Két kör + alul háromszög közelítés
        g2.fillOval(x - size, y - size / 2, size, size);
        g2.fillOval(x, y - size / 2, size, size);
        int[] xs = {x - size, x + size, x};
        int[] ys = {y + size / 4, y + size / 4, y + size};
        g2.fillPolygon(xs, ys, 3);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Romantikus Rózsa Animáció ♥");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);
            RomanticRose panel = new RomanticRose();
            frame.add(panel);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
