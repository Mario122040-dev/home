import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Valodi 3D, forgo, dobogo sziv (szoftveres renderelo, kulso konyvtar nelkul).
 *
 * Futtatas:  javac -encoding UTF-8 Heart3D.java && java Heart3D
 *
 * Iranyitas:  egerrel huzva forgathato  |  SZOKOZ = szunet
 */
public class Heart3D extends JPanel {
    private static final int W = 900, H = 700;

    // ===== ITT ALLITHATOD A SZOVEGEKET =====
    private static final String MAIN_TEXT = "Szeretlek Angelika";
    private static final String SUB_TEXT = "\u00d6r\u00f6k szerelem";   // "Örök szerelem"

    // ===== 3D szív: pontfelhő a felszínen + normálvektorok =====
    private float[] gx, gy, gz, gnx, gny, gnz;
    private int count;

    private final BufferedImage layer = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
    private final int[] pix = ((DataBufferInt) layer.getRaster().getDataBuffer()).getData();
    private final float[] zbuf = new float[W * H];
    private final BufferedImage glowImg = new BufferedImage(W / 6, H / 6, BufferedImage.TYPE_INT_ARGB);
    private final Path2D heartShape = makeHeartShape();

    private final Random rnd = new Random(7);
    private final List<Petal> petals = new ArrayList<>();
    private final List<MiniHeart> miniHearts = new ArrayList<>();
    private final List<Sparkle> sparkles = new ArrayList<>();

    private double time = 0, beat = 0;
    private double yaw = 0.4, pitch = 0.15;
    private boolean paused = false, dragging = false;
    private int lastX, lastY;
    private long lastNanos = System.nanoTime();

    public Heart3D() {
        setPreferredSize(new Dimension(W, H));
        setBackground(Color.BLACK);
        buildHeart();

        for (int i = 0; i < 90; i++) petals.add(new Petal());
        for (int i = 0; i < 22; i++) miniHearts.add(new MiniHeart());
        for (int i = 0; i < 50; i++) sparkles.add(new Sparkle());

        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                dragging = true; lastX = e.getX(); lastY = e.getY();
            }
            @Override public void mouseReleased(MouseEvent e) { dragging = false; }
            @Override public void mouseDragged(MouseEvent e) {
                yaw += (e.getX() - lastX) * 0.01;
                pitch += (e.getY() - lastY) * 0.01;
                pitch = Math.max(-1.2, Math.min(1.2, pitch));
                lastX = e.getX(); lastY = e.getY();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);

        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("SPACE"), "pause");
        getActionMap().put("pause", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { paused = !paused; }
        });

        new javax.swing.Timer(16, e -> tick()).start();
    }

    // ---------------------------------------------------------------
    //  Geometria
    // ---------------------------------------------------------------

    /** Implicit 3D szivfelulet: F = 0 a felszin, F < 0 a belseje. (z = fuggoleges, y = melyseg) */
    private static double F(double x, double y, double z) {
        double s = x * x + 2.25 * y * y + z * z - 1;
        return s * s * s - (x * x + 0.1125 * y * y) * z * z * z;
    }

    private void buildHeart() {
        final int TH = 560, PH = 340;
        gx = new float[TH * PH]; gy = new float[TH * PH]; gz = new float[TH * PH];
        gnx = new float[TH * PH]; gny = new float[TH * PH]; gnz = new float[TH * PH];
        int n = 0;
        for (int i = 0; i < TH; i++) {
            double th = 2 * Math.PI * i / TH, ct = Math.cos(th), st = Math.sin(th);
            for (int j = 0; j < PH; j++) {
                double ph = Math.PI * (j + 0.5) / PH, sp = Math.sin(ph);
                double dx = sp * ct, dy = sp * st, dz = Math.cos(ph);

                // sugar a kozeppontbol: kivulrol befele keressuk az elso feluletet
                double r = 1.7;
                boolean found = false;
                for (; r > 0.05; r -= 0.01) {
                    if (F(r * dx, r * dy, r * dz) < 0) { found = true; break; }
                }
                if (!found) continue;
                double lo = r, hi = r + 0.01;
                for (int k = 0; k < 24; k++) {
                    double mid = (lo + hi) / 2;
                    if (F(mid * dx, mid * dy, mid * dz) < 0) lo = mid; else hi = mid;
                }
                double rr = (lo + hi) / 2;
                double x = rr * dx, y = rr * dy, z = rr * dz;

                // normalvektor = F gradiense
                double s = x * x + 2.25 * y * y + z * z - 1, s2 = s * s;
                double fx = 6 * x * s2 - 2 * x * z * z * z;
                double fy = 13.5 * y * s2 - 0.225 * y * z * z * z;
                double fz = 6 * z * s2 - 3 * (x * x + 0.1125 * y * y) * z * z;
                double len = Math.sqrt(fx * fx + fy * fy + fz * fz);
                if (len < 1e-9) continue;

                gx[n] = (float) x; gy[n] = (float) y; gz[n] = (float) (z - 0.1);
                gnx[n] = (float) (fx / len); gny[n] = (float) (fy / len); gnz[n] = (float) (fz / len);
                n++;
            }
        }
        count = n;
    }

    private static Path2D makeHeartShape() {
        Path2D p = new Path2D.Double();
        for (int i = 0; i <= 100; i++) {
            double t = 2 * Math.PI * i / 100;
            double x = 16 * Math.pow(Math.sin(t), 3) / 17.0;
            double y = -(13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t)) / 17.0;
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.closePath();
        return p;
    }

    private void fillHeart2D(Graphics2D g, double cx, double cy, double size, Color c) {
        AffineTransform old = g.getTransform();
        g.translate(cx, cy);
        g.scale(size, size);
        g.setColor(c);
        g.fill(heartShape);
        g.setTransform(old);
    }

    // ---------------------------------------------------------------
    //  Animacio
    // ---------------------------------------------------------------

    private void tick() {
        long now = System.nanoTime();
        double dt = Math.min(0.05, (now - lastNanos) / 1e9);
        lastNanos = now;
        if (!paused) {
            time += dt;
            update(dt);
        }
        repaint();
    }

    private void update(double dt) {
        double ph = (time * 1.1) % 1.0;   // "lub-dub" szívverés
        beat = Math.max(Math.exp(-12 * ph), 0.6 * Math.exp(-14 * Math.abs(ph - 0.25)));

        if (!dragging) {
            yaw += dt * 0.8;
            double target = 0.12 + 0.10 * Math.sin(time * 0.5);
            pitch += (target - pitch) * Math.min(1, dt * 2);
        }
        for (Petal p : petals) p.update(dt);
        for (MiniHeart m : miniHearts) m.update(dt);
        for (Sparkle s : sparkles) s.update(dt);
    }

    private static double easeOutBack(double u) {
        double c1 = 1.70158, c3 = c1 + 1;
        return 1 + c3 * Math.pow(u - 1, 3) + c1 * Math.pow(u - 1, 2);
    }

    // ---------------------------------------------------------------
    //  Rajzolas
    // ---------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        double t = time;
        double grow = easeOutBack(Math.min(1, t / 1.8));

        // hatter
        g.setPaint(new GradientPaint(0, 0, new Color(30, 0, 24), 0, H, new Color(115, 15, 58)));
        g.fillRect(0, 0, W, H);

        // pulzalo fenyudvar a szív mogott
        float glowA = (float) Math.min(1, 0.30 + 0.35 * beat) * (float) Math.min(1, t / 1.5);
        RadialGradientPaint halo = new RadialGradientPaint(new Point2D.Double(W / 2.0, H / 2.0), 340f,
                new float[]{0f, 1f},
                new Color[]{new Color(255, 70, 120, (int) (150 * glowA)), new Color(255, 70, 120, 0)});
        g.setPaint(halo);
        g.fillRect(0, 0, W, H);

        for (Sparkle s : sparkles) s.draw(g);
        for (Petal p : petals) if (!p.front) p.draw(g);
        drawOrbit(g, t, false, grow);

        // === a 3D szív ===
        renderHeart(t, grow);
        int gw = W / 6, gh = H / 6;
        Graphics2D sg = glowImg.createGraphics();
        sg.setComposite(AlphaComposite.Clear);
        sg.fillRect(0, 0, gw, gh);
        sg.setComposite(AlphaComposite.SrcOver);
        sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        sg.drawImage(layer, 0, 0, gw, gh, null);
        sg.dispose();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f));
        g.drawImage(glowImg, 0, 0, W, H, null);
        g.setComposite(AlphaComposite.SrcOver);
        g.drawImage(layer, 0, 0, null);

        drawOrbit(g, t, true, grow);
        for (Petal p : petals) if (p.front) p.draw(g);
        for (MiniHeart m : miniHearts) m.draw(g);
        drawText(g, t);
    }

    private void renderHeart(double t, double grow) {
        Arrays.fill(pix, 0);
        Arrays.fill(zbuf, Float.MAX_VALUE);

        float S = (float) (185 * Math.max(0, grow) * (1 + 0.06 * beat));
        float cx = W / 2f, cy = H / 2f + 5;
        float cosY = (float) Math.cos(yaw), sinY = (float) Math.sin(yaw);
        float cosP = (float) Math.cos(pitch), sinP = (float) Math.sin(pitch);

        // fenyforras (kamera-terben): lassan kering
        double la = t * 0.5;
        float l1x = (float) (Math.cos(la) * 0.6), l1y = -0.7f, l1z = (float) (0.5 + 0.2 * Math.sin(la));
        float l1n = (float) Math.sqrt(l1x * l1x + l1y * l1y + l1z * l1z);
        l1x /= l1n; l1y /= l1n; l1z /= l1n;
        // fenyes visszaverodes: H = normalize(L + V), V = (0,-1,0)
        float hx = l1x, hy = l1y - 1, hz = l1z;
        float hn = (float) Math.sqrt(hx * hx + hy * hy + hz * hz);
        hx /= hn; hy /= hn; hz /= hn;
        // masodik, rozsaszin tolto feny jobbrol
        final float l2x = 0.85f, l2y = -0.25f, l2z = 0.2f;
        float pulse = (float) (0.15 * beat);

        for (int i = 0; i < count; i++) {
            float x = gx[i], y = gy[i], z = gz[i];
            float nx = gnx[i], ny = gny[i], nz = gnz[i];

            // forgatas: fuggoleges tengely (yaw), majd dontes (pitch)
            float x1 = x * cosY - y * sinY, y1 = x * sinY + y * cosY;
            float y2 = y1 * cosP - z * sinP, z2 = y1 * sinP + z * cosP;
            float nx1 = nx * cosY - ny * sinY, ny1 = nx * sinY + ny * cosY;
            float ny2 = ny1 * cosP - nz * sinP, nz2 = ny1 * sinP + nz * cosP;

            if (ny2 > 0.25f) continue;   // hatuljara forduló lapok

            float f = 1f / (1f + 0.10f * y2);
            int sx = (int) (cx + x1 * S * f);
            int sy = (int) (cy - z2 * S * f);
            if (sx < 1 || sx >= W - 1 || sy < 1 || sy >= H - 1) continue;

            float d1 = Math.max(0, nx1 * l1x + ny2 * l1y + nz2 * l1z);
            float ndh = Math.max(0, nx1 * hx + ny2 * hy + nz2 * hz);
            float s2 = ndh * ndh, s4 = s2 * s2, s8 = s4 * s4, s16 = s8 * s8, s32 = s16 * s16;
            float spec = s32 * s8;                       // ndh^40
            float rim = 1f - Math.max(0, -ny2);
            rim = rim * rim * rim;
            float d2 = Math.max(0, nx1 * l2x + ny2 * l2y + nz2 * l2z);
            float k = 0.20f + 0.80f * d1 + pulse;

            int r = (int) (205 * k + 217 * spec + 120 * rim + 90 * d2);
            int gg = (int) (14 * k + 204 * spec + 30 * rim + 20 * d2);
            int b = (int) (48 * k + 204 * spec + 70 * rim + 55 * d2);
            if (r > 255) r = 255;
            if (gg > 255) gg = 255;
            if (b > 255) b = 255;
            int argb = 0xFF000000 | (r << 16) | (gg << 8) | b;

            for (int yy = sy - 1; yy <= sy + 1; yy++) {
                int base = yy * W;
                for (int xx = sx - 1; xx <= sx + 1; xx++) {
                    int idx = base + xx;
                    if (y2 < zbuf[idx]) { zbuf[idx] = y2; pix[idx] = argb; }
                }
            }
        }
    }

    /** Kis szivek, amik a nagy szív körül keringenek (a hatso fele elotte, az elso fele utana rajzolodik). */
    private void drawOrbit(Graphics2D g, double t, boolean front, double grow) {
        int N = 9;
        double gs = Math.max(0, Math.min(1, grow));
        for (int i = 0; i < N; i++) {
            double a = t * 0.7 + i * 2 * Math.PI / N;
            double depth = Math.sin(a);              // > 0: tavolabb
            if ((depth < 0) != front) continue;
            double f = 1 / (1 + 0.25 * depth);
            double x = W / 2.0 + Math.cos(a) * 330 * gs;
            double y = H / 2.0 + 40 - depth * 85 * gs + Math.sin(t * 1.5 + i) * 8;
            double size = 17 * f * gs * (1 + 0.15 * beat);
            float alpha = (float) (0.55 + 0.45 * (-depth + 1) / 2);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0, Math.min(1, alpha))));
            fillHeart2D(g, x, y, size, new Color(255, 70 + (i * 17) % 80, 120 + (i * 23) % 70));
        }
        g.setComposite(AlphaComposite.SrcOver);
    }

    private void drawText(Graphics2D g, double t) {
        float a = (float) Math.max(0, Math.min(1, (t - 1.0) / 1.5));
        if (a <= 0) return;
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));

        g.setFont(new Font("Serif", Font.ITALIC | Font.BOLD, 54));
        FontMetrics fm = g.getFontMetrics();
        int tw = fm.stringWidth(MAIN_TEXT);
        int gap = 16, hw = 40;
        int x = (W - (tw + gap + hw)) / 2;
        int y = 92 + (int) (Math.sin(t * 1.2) * 3);

        g.setColor(new Color(0, 0, 0, 120));
        g.drawString(MAIN_TEXT, x + 3, y + 3);
        g.setPaint(new GradientPaint(x, y - 40, new Color(255, 190, 210), x, y + 10, new Color(255, 80, 120)));
        g.drawString(MAIN_TEXT, x, y);
        fillHeart2D(g, x + tw + gap + hw / 2.0, y - 18, 19 * (1 + 0.12 * beat), new Color(255, 60, 100));

        g.setFont(new Font("Serif", Font.ITALIC, 24));
        g.setColor(new Color(255, 205, 222, 210));
        int sx = (W - g.getFontMetrics().stringWidth(SUB_TEXT)) / 2;
        g.drawString(SUB_TEXT, sx, H - 38);

        g.setComposite(AlphaComposite.SrcOver);
    }

    // ---------------------------------------------------------------
    //  Reszecskek
    // ---------------------------------------------------------------

    private class Petal {
        double x, y, vx, vy, ang, rot, size;
        Color col;
        boolean front;

        Petal() { reset(true); }

        void reset(boolean anyY) {
            x = rnd.nextDouble() * W;
            y = anyY ? rnd.nextDouble() * H : -30 - rnd.nextDouble() * 100;
            vy = 45 + rnd.nextDouble() * 90;
            vx = (rnd.nextDouble() - 0.5) * 30;
            ang = rnd.nextDouble() * Math.PI * 2;
            rot = (rnd.nextDouble() - 0.5) * 3;
            size = 7 + rnd.nextDouble() * 11;
            col = new Color(200 + rnd.nextInt(55), 40 + rnd.nextInt(70), 70 + rnd.nextInt(80), 150 + rnd.nextInt(80));
            front = rnd.nextBoolean();
        }

        void update(double dt) {
            y += vy * dt;
            x += (vx + Math.sin(time * 1.5 + y * 0.02) * 25) * dt;
            ang += rot * dt;
            if (y > H + 30) reset(false);
        }

        void draw(Graphics2D g) {
            AffineTransform old = g.getTransform();
            g.translate(x, y);
            g.rotate(ang);
            g.setColor(col);
            g.fill(new Ellipse2D.Double(-size / 2, -size * 0.7, size, size * 1.4));
            g.setTransform(old);
        }
    }

    private class MiniHeart {
        double x, y, speed, size, phase;

        MiniHeart() { reset(true); }

        void reset(boolean anyY) {
            x = rnd.nextDouble() * W;
            y = anyY ? rnd.nextDouble() * H : H + 20;
            speed = 25 + rnd.nextDouble() * 45;
            size = 6 + rnd.nextDouble() * 8;
            phase = rnd.nextDouble() * 6.28;
        }

        void update(double dt) {
            y -= speed * dt;
            x += Math.sin(time * 2 + phase) * 18 * dt;
            if (y < -20) reset(false);
        }

        void draw(Graphics2D g) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f));
            fillHeart2D(g, x, y, size, new Color(255, 90, 140));
            g.setComposite(AlphaComposite.SrcOver);
        }
    }

    private class Sparkle {
        double x, y, size, phase;

        Sparkle() {
            x = rnd.nextDouble() * W;
            y = rnd.nextDouble() * H;
            size = 2 + rnd.nextDouble() * 4;
            phase = rnd.nextDouble() * Math.PI * 2;
        }

        void update(double dt) {
            y -= 9 * dt;
            if (y < 0) { y = H; x = rnd.nextDouble() * W; }
        }

        void draw(Graphics2D g) {
            float alpha = (float) (0.4 + 0.6 * Math.abs(Math.sin(time * 3 + phase)));
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g.setColor(new Color(255, 220, 230));
            int s = (int) size;
            g.fillOval((int) x - s / 2, (int) y - s / 2, s, s);
            g.setStroke(new BasicStroke(1f));
            g.drawLine((int) x - s, (int) y, (int) x + s, (int) y);
            g.drawLine((int) x, (int) y - s, (int) x, (int) y + s);
            g.setComposite(AlphaComposite.SrcOver);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("3D Sz\u00edv \u2665");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);
            frame.add(new Heart3D());
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
