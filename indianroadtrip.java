import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import javax.swing.*;

public class IndiaRoadTrip extends JPanel implements ActionListener, KeyListener {
    static final int W = 1100, H = 650, SEG = 200, DRAW = 160, ROAD = 2000;
    static final String[] CITY = {"Delhi","Agra","Jaipur","Ahmedabad","Mumbai","Goa","Bengaluru","Chennai"};
    static final double[][] GEO = {{77.2,28.6},{78.0,27.2},{75.8,26.9},{72.6,23.0},{72.9,19.1},{74.1,15.3},{77.6,13.0},{80.3,13.1}};
    static final double LEG = 120000;
    // name, top speed, acceleration, steering
    static final String[] CAR = {"Chhotu (hatchback)","Sherpa (SUV)","Tuk (auto rickshaw)"};
    static final double[][] STAT = {{9000,3600,2.4},{11000,3000,2.0},{6000,2600,3.0}};
    static final Color[] PAINT = {new Color(200,30,40), new Color(35,60,95), new Color(30,140,70)};

    double pos, x, speed, skyShift;
    int car = 0, hits;
    final Set<Integer> keys = new HashSet<>();
    final double[][] traffic = new double[14][3]; // z, lane, type
    final Random rnd = new Random();
    long last = System.nanoTime();

    IndiaRoadTrip() {
        setPreferredSize(new Dimension(W, H));
        setFocusable(true);
        addKeyListener(this);
        reset();
        new javax.swing.Timer(16, this).start();
    }

    void reset() {
        pos = x = speed = 0; hits = 0;
        for (int i = 0; i < traffic.length; i++)
            traffic[i] = new double[]{4000 + i * 3000, (rnd.nextInt(3) - 1) * 0.62, rnd.nextInt(3)};
    }

    double curve(int i) { return Math.sin(i / 90.0) * Math.sin(i / 37.0) * 4; }
    int leg() { return (int) Math.min(pos / LEG, CITY.length - 2); }
    boolean done() { return pos >= LEG * (CITY.length - 1); }

    public void actionPerformed(ActionEvent e) {
        long now = System.nanoTime();
        double dt = Math.min((now - last) / 1e9, 0.05);
        last = now;
        double[] s = STAT[car];
        if (!done()) {
            if (keys.contains(KeyEvent.VK_UP)) speed += s[1] * dt;
            else if (keys.contains(KeyEvent.VK_DOWN)) speed -= 7000 * dt;
            else speed -= 1500 * dt;
            double grip = Math.min(1, speed / 3000);
            if (keys.contains(KeyEvent.VK_LEFT)) x -= s[2] * grip * dt;
            if (keys.contains(KeyEvent.VK_RIGHT)) x += s[2] * grip * dt;
            x -= curve((int) (pos / SEG)) * speed / s[0] * 0.3 * dt;
            if (Math.abs(x) > 1.05 && speed > 2500) speed -= 6000 * dt;
            speed = Math.max(0, Math.min(speed, s[0]));
            x = Math.max(-2, Math.min(2, x));
            pos += speed * dt;
            skyShift += curve((int) (pos / SEG)) * speed * dt * 0.004;
            for (double[] t : traffic) {
                t[0] += 2500 * dt;
                double gap = t[0] - pos;
                if (gap < 900 && gap > 500 && Math.abs(t[1] - x) < 0.45 && speed > 2500) {
                    speed = 1500; hits++; t[0] += 1200;
                }
                if (gap < 0) {
                    t[0] = pos + DRAW * SEG + rnd.nextInt(12000);
                    t[1] = (rnd.nextInt(3) - 1) * 0.62;
                }
            }
        }
        repaint();
    }

    static void quad(Graphics2D g, Color c, double x1, double y1, double w1, double x2, double y2, double w2) {
        Path2D p = new Path2D.Double();
        p.moveTo(x1 - w1, y1); p.lineTo(x2 - w2, y2); p.lineTo(x2 + w2, y2); p.lineTo(x1 + w1, y1); p.closePath();
        g.setColor(c); g.fill(p);
    }

    static Color mix(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    @Override protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.scale(getWidth() / (double) W, getHeight() / (double) H);

        int leg = leg();
        Color haze = new Color(245, 205, 160);
        g.setPaint(new GradientPaint(0, 0, new Color(55, 105, 180), 0, H / 2f, haze));
        g.fillRect(0, 0, W, H);
        g.setPaint(new RadialGradientPaint(820, 120, 90, new float[]{0f, 0.3f, 1f},
                new Color[]{Color.WHITE, new Color(255, 230, 150, 200), new Color(255, 200, 100, 0)}));
        g.fillOval(730, 30, 180, 180);
        for (int layer = 0; layer < 2; layer++) {
            Path2D hill = new Path2D.Double();
            hill.moveTo(0, H / 2.0);
            for (int i = 0; i <= W; i += 10) {
                double u = (i + skyShift * (layer + 1)) / (90.0 - layer * 30);
                hill.lineTo(i, H / 2.0 - 50 + layer * 25 - Math.sin(u) * 22 - Math.sin(u * 2.3) * 9);
            }
            hill.lineTo(W, H / 2.0); hill.closePath();
            g.setColor(mix(new Color(70, 90, 80), haze, 0.6 - layer * 0.3));
            g.fill(hill);
        }

        // ground colour by region: plains, plains, desert, dry, coast, coast, south
        Color[] land = {new Color(95,135,55), new Color(190,150,90), new Color(160,140,80), new Color(75,130,65),
                new Color(45,125,60), new Color(70,135,55), new Color(130,115,60)};
        g.setColor(land[leg]);
        g.fillRect(0, H / 2, W, H / 2);

        int base = (int) (pos / SEG);
        double frac = (pos % SEG) / SEG, camH = 1200, depth = 0.9;
        double[] sx = new double[DRAW + 1], sy = new double[DRAW + 1], sw = new double[DRAW + 1];
        double off = 0, dx = -curve(base) * frac;
        for (int n = 0; n <= DRAW; n++) {
            double z = (n + 1 - frac) * SEG;
            double sc = depth / z;
            sx[n] = W / 2.0 + sc * (off - x * ROAD) * W / 2;
            sy[n] = H / 2.0 + sc * camH * H / 2;
            sw[n] = sc * ROAD * W / 2;
            off += dx * 12; dx += curve(base + n);
        }

        for (int n = DRAW - 1; n >= 0; n--) {
            int i = base + n;
            double fog = Math.pow(n / (double) DRAW, 1.8);
            boolean alt = (i / 3) % 2 == 0;
            Color grass = mix(alt ? land[leg] : land[leg].darker(), haze, fog);
            g.setColor(grass);
            g.fillRect(0, (int) sy[n + 1], W, (int) (sy[n] - sy[n + 1]) + 1);
            quad(g, mix(alt ? new Color(240,200,20) : new Color(30,30,30), haze, fog), sx[n], sy[n], sw[n] * 1.1, sx[n+1], sy[n+1], sw[n+1] * 1.1);
            quad(g, mix(alt ? new Color(62,64,70) : new Color(58,60,66), haze, fog), sx[n], sy[n], sw[n], sx[n+1], sy[n+1], sw[n+1]);
            if (alt) for (int l = -1; l <= 1; l += 2)
                quad(g, mix(Color.WHITE, haze, fog), sx[n] + l * sw[n] / 3, sy[n], sw[n] * 0.012, sx[n+1] + l * sw[n+1] / 3, sy[n+1], sw[n+1] * 0.012);

            if (i % 8 == 0) for (int side = -1; side <= 1; side += 2)
                tree(g, sx[n] + side * sw[n] * 1.55, sy[n], sw[n] * 0.5, leg >= 3 && leg <= 5, mix(new Color(35,100,45), haze, fog));

            for (double[] t : traffic) {
                if ((int) (t[0] / SEG) == i && n > 1)
                    vehicle(g, sx[n] + t[1] * sw[n], sy[n], sw[n] * 0.42, (int) t[2], PAINT[((int) t[2] + 1) % 3]);
            }
        }
        vehicle(g, W / 2.0, H - 30, 260, car, PAINT[car]);
        hud(g, leg);
        g.dispose();
    }

    void tree(Graphics2D g, double cx, double y, double s, boolean palm, Color leaf) {
        if (s < 2) return;
        g.setColor(new Color(100, 70, 45));
        g.fill(new Rectangle2D.Double(cx - s * 0.06, y - s * (palm ? 1.6 : 0.8), s * 0.12, s * (palm ? 1.6 : 0.8)));
        g.setColor(leaf);
        if (palm) for (int a = 0; a < 6; a++) {
            AffineTransform old = g.getTransform();
            g.translate(cx, y - s * 1.6); g.rotate(a * Math.PI / 3);
            g.fill(new Ellipse2D.Double(0, -s * 0.09, s * 0.7, s * 0.18));
            g.setTransform(old);
        } else g.fill(new Ellipse2D.Double(cx - s * 0.55, y - s * 1.6, s * 1.1, s));
    }

    // rear view; w = body width
    void vehicle(Graphics2D g, double cx, double y, double w, int type, Color paint) {
        double h = w * (type == 0 ? 0.62 : type == 1 ? 0.72 : 0.85);
        g.setColor(new Color(0, 0, 0, 90));
        g.fill(new Ellipse2D.Double(cx - w * 0.6, y - h * 0.1, w * 1.2, h * 0.2));
        g.setColor(new Color(20, 20, 22));
        for (int s = -1; s <= 1; s += 2)
            g.fill(new RoundRectangle2D.Double(cx + s * w * 0.36 - w * 0.09, y - h * 0.28, w * 0.18, h * 0.28, w * 0.06, w * 0.06));
        g.setPaint(new GradientPaint((float) cx, (float) (y - h), paint.brighter(), (float) cx, (float) y, paint.darker()));
        g.fill(new RoundRectangle2D.Double(cx - w / 2, y - h * 0.6, w, h * 0.46, w * 0.15, w * 0.15));
        double top = type == 2 ? 0.34 : type == 1 ? 0.4 : 0.3;
        g.fill(new RoundRectangle2D.Double(cx - w * (top + 0.06), y - h, w * (top + 0.06) * 2, h * 0.5, w * 0.25, w * 0.25));
        if (type == 2) { g.setColor(new Color(240, 200, 20)); g.fill(new RoundRectangle2D.Double(cx - w * 0.42, y - h * 1.03, w * 0.84, h * 0.18, w * 0.2, w * 0.2)); }
        g.setColor(new Color(130, 180, 215));
        g.fill(new RoundRectangle2D.Double(cx - w * top, y - h * 0.84, w * top * 2, h * 0.23, w * 0.08, w * 0.08));
        g.setColor(new Color(255, 45, 30));
        for (int s = -1; s <= 1; s += 2) g.fill(new Ellipse2D.Double(cx + s * w * 0.38 - w * 0.06, y - h * 0.48, w * 0.12, h * 0.09));
        g.setColor(Color.WHITE);
        g.fill(new Rectangle2D.Double(cx - w * 0.14, y - h * 0.33, w * 0.28, h * 0.11));
    }

    void hud(Graphics2D g, int leg) {
        g.setColor(new Color(0, 0, 0, 140));
        g.fillRoundRect(12, 12, 360, 108, 16, 16);
        g.fillRoundRect(W - 232, 12, 220, 260, 16, 16);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        g.drawString(CITY[leg] + "  →  " + CITY[leg + 1], 26, 40);
        g.drawString((int) (speed / 75) + " km/h    Crashes: " + hits, 26, 68);
        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        g.drawString(CAR[car] + "  (keys 1, 2, 3 to change)", 26, 92);
        g.drawString("Arrows: drive    R: restart", 26, 110);
        g.drawString("Route map", W - 220, 32);
        double px = 0, py = 0;
        for (int i = 0; i < CITY.length; i++) {
            double mx = W - 215 + (GEO[i][0] - 72) * 18, my = 50 + (29 - GEO[i][1]) * 12.5;
            g.setColor(i <= leg ? Color.ORANGE : Color.GRAY);
            if (i > 0) g.draw(new Line2D.Double(px, py, mx, my));
            g.fill(new Ellipse2D.Double(mx - 4, my - 4, 8, 8));
            g.setColor(Color.WHITE);
            g.drawString(CITY[i], (float) mx + 7, (float) my + 4);
            if (i == leg + 1) {
                double f = Math.min(1, pos / LEG - leg), ax = px + (mx - px) * f, ay = py + (my - py) * f;
                g.setColor(Color.RED); g.fill(new Ellipse2D.Double(ax - 5, ay - 5, 10, 10));
            }
            px = mx; py = my;
        }
        if (done()) {
            g.setFont(new Font("SansSerif", Font.BOLD, 44));
            g.drawString("Welcome to Chennai! Press R", 230, 250);
        }
    }

    public void keyPressed(KeyEvent e) {
        int k = e.getKeyCode();
        keys.add(k);
        if (k >= KeyEvent.VK_1 && k <= KeyEvent.VK_3) { car = k - KeyEvent.VK_1; speed = Math.min(speed, STAT[car][0]); }
        if (k == KeyEvent.VK_R) reset();
    }
    public void keyReleased(KeyEvent e) { keys.remove(e.getKeyCode()); }
    public void keyTyped(KeyEvent e) {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("India Road Trip");
            IndiaRoadTrip game = new IndiaRoadTrip();
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.add(game); f.pack(); f.setLocationRelativeTo(null); f.setVisible(true);
            game.requestFocusInWindow();
        });
    }
}
