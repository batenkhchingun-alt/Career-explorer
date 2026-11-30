import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FileDialog;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Random;
import java.util.UUID;
import java.util.function.Consumer;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.JViewport;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;


@SuppressWarnings("serial")
public class CareerExplorer {

    static final String APP = "CareerExplorer";

    static final String[][] ADMINS = {
        {"90028299", "12345678", "Pro agaa"},
        {"95558748", "10203040", "Suga batsaan"}};
    static boolean isAdmin;
    static String adminName = "";
    static boolean isAdminPhone(String ph) { for (String[] a : ADMINS) if (a[0].equals(ph)) return true; return false; }

    static final boolean DEV_MODE = true;

    /* ───────────── Өнгөний сэдэв ───────────── */
    static final Color GRAD1 = new Color(0x6D28D9), GRAD2 = new Color(0x2563EB),
            PRIMARY = new Color(0x5B4BDB), ACCENT = new Color(0xF59E0B), PINK = new Color(0xEC4899),
            GREEN = new Color(0x059669), RED = new Color(0xDC2626), SLATE = new Color(0x64748B);
    static Color BG, SURFACE, FIELD, TEXT, MUTED, LINE, SOFT;
    static boolean dark;
    static void applyTheme(boolean d) {
        dark = d;
        BG      = new Color(d ? 0x0F1020 : 0xF4F5FC);
        SURFACE = new Color(d ? 0x1A1C33 : 0xFFFFFF);
        FIELD   = new Color(d ? 0x23264A : 0xF8F8FE);
        TEXT    = new Color(d ? 0xECEDFB : 0x1E1B4B);
        MUTED   = new Color(d ? 0x9EA3CC : 0x666A91);
        LINE    = new Color(d ? 0x32365E : 0xE0E2F2);
        SOFT    = new Color(d ? 0x2A2C55 : 0xEEEDFC);
    }

    static final File SETTINGS = new File("careerexplorer_settings.properties");
    static void loadSettings() {
        Properties p = new Properties();
        if (SETTINGS.exists()) try (InputStream in = new FileInputStream(SETTINGS)) { p.load(in); }
        catch (IOException | IllegalArgumentException e) { e.printStackTrace(); }
        applyTheme(Boolean.parseBoolean(p.getProperty("dark", "false")));
    }
    static void saveSettings() {
        Properties p = new Properties(); p.setProperty("dark", String.valueOf(dark));
        try (OutputStream out = new FileOutputStream(SETTINGS)) { p.store(out, APP); }
        catch (IOException e) { e.printStackTrace(); }
    }

    static Font F = new Font("Segoe UI", Font.PLAIN, 14);
    static Font font(int style, float size) { return F.deriveFont(style, size); }

    /* ───────────── Өгөгдөл ───────────── */
    static class User implements Serializable {
        private static final long serialVersionUID = 3L;
        String role, name, phone, regno, photo, contact, location, salt, hash;
        boolean banned, termsOk;
    }
    static final File DB = new File("careerexplorer_users.dat"), FLAG = new File("careerexplorer_seeded.flag"), PHOTOS = new File("photos");
    static List<User> users = new ArrayList<>();
    static User me;
    static String startTab = "home";
    static String loadWarning;

    @SuppressWarnings("unchecked")
    static void load() {
        users = new ArrayList<>();
        if (DB.exists()) {
            try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(DB))) { users = (List<User>) in.readObject(); }
            catch (Exception e) {
                // Гэмтсэн файлыг дарж бичихээс өмнө нөөцөлж авна
                File bak = new File(DB.getPath() + "." + System.currentTimeMillis() + ".bak");
                try {
                    Files.copy(DB.toPath(), bak.toPath());
                    loadWarning = "Хэрэглэгчийн файлыг уншиж чадсангүй.\nНөөц хуулбар: " + bak.getName();
                } catch (IOException ex) {
                    throw new IllegalStateException("Өгөгдлийн файлыг уншиж, нөөцөлж чадсангүй", ex);
                }
                FLAG.delete();
            }
        }
        seedDemo();
    }

    static boolean save() {
        File tmp = new File(DB.getPath() + ".tmp");
        try {
            try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(tmp))) { out.writeObject(users); }
            Files.move(tmp.toPath(), DB.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            if (frame != null) info("Алдаа", "Мэдээллийг диск рүү хадгалж чадсангүй.\nФолдерын бичих эрхийг шалгана уу.");
            return false;
        }
    }

    static String hash(String pass, String salt) {
        try {
            byte[] d = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(new PBEKeySpec(pass.toCharArray(), salt.getBytes("UTF-8"), 65000, 256)).getEncoded();
            StringBuilder s = new StringBuilder();
            for (byte b : d) s.append(String.format("%02x", b));
            return s.toString();
        } catch (Exception e) { throw new RuntimeException(e); }
    }
    static String copyPhoto(File src) throws IOException {
        Files.createDirectories(PHOTOS.toPath());
        Path dst = PHOTOS.toPath().resolve(System.currentTimeMillis() + "_" + src.getName());
        Files.copy(src.toPath(), dst);
        return dst.toString();
    }
    static User byPhone(String ph) { for (User u : users) if (u.phone.equals(ph)) return u; return null; }

    static boolean validPhone(String ph) { return ph.matches("\\d{8}"); }
    static boolean validReg(String r) { return r.matches("[А-ЯӨҮЁA-Z]{2}\\d{8}"); }

    static void seedDemo() {
        if (DB.exists() && FLAG.exists()) return;
        String[][] orgs = {
            {"Алтан Булаг Кафе", "Сарнай", "Сүхбаатар дүүрэг, 1-р хороо", "99110001"},
            {"Гоё Дизайн Студио", "Тэмүүлэн", "Хан-Уул дүүрэг, Зайсан", "99110002"},
            {"Монгол Тех ХХК", "Бат-Эрдэнэ", "Сүхбаатар дүүрэг, Төв талбай", "99110003"},
            {"Хөх Тэнгэр Ферм", "Алтанцэцэг", "Төв аймаг, Зуунмод", "99110004"},
            {"Ирээдүй Сургалтын Төв", "Мөнхбат", "Баянзүрх дүүрэг, 13-р хороолол", "99110005"}};
        String[][] people = {
            {"Билгүүн", "УБ90010101", "99220001"}, {"Сарангэрэл", "ЧЭ95020202", "99220002"},
            {"Төгөлдөр", "УВ98030303", "99220003"}, {"Оюунчимэг", "ЖА00040404", "99220004"},
            {"Ганзориг", "ДА02050505", "99220005"}};
        for (String[] o : orgs) if (byPhone(o[3]) == null) {
            User u = new User(); u.role = "org"; u.name = o[0]; u.contact = o[1]; u.location = o[2]; u.phone = o[3];
            u.salt = UUID.randomUUID().toString(); u.hash = hash("123456", u.salt); users.add(u);
        }
        for (String[] s : people) if (byPhone(s[2]) == null) {
            User u = new User(); u.role = "seeker"; u.name = s[0]; u.regno = s[1]; u.phone = s[2];
            u.salt = UUID.randomUUID().toString(); u.hash = hash("123456", u.salt); users.add(u);
        }
        save();
        try { FLAG.createNewFile(); } catch (IOException e) { }
    }

    static final String TERMS =
        "1. " + APP + " нь 1 өдрийн туршилтаар ажил хийж үзэх боломжийг холбогч платформ юм.\n\n"
      + "2. Хэрэглэгч үнэн зөв мэдээлэл оруулна. Хуурамч мэдээлэл оруулбал бүртгэлийг хаана.\n\n"
      + "3. Нэр, утас, регистрийн дугаар, e-Mongolia зургийг зөвхөн хоёр талын найдвартай байдлыг хангах зорилгоор ашиглана.\n\n"
      + "4. Туршилтын ажлыг зөвхөн хоёр тал урьдчилан тохирсон байршил, хугацаанд хийнэ.\n\n"
      + "5. Хүн дагалдан явах үед тухайн хүний мэдээллийг (нэр, утас) байгууллагад харуулна.\n\n"
      + "6. Хэрэглэгч бусдын эрх, аюулгүй байдлыг хүндэтгэнэ. Дарамт, хууран мэхлэлтийг хатуу хориглоно.\n\n"
      + "7. Хувийн мэдээллийг гуравдагч этгээдэд зөвшөөрөлгүй дамжуулахгүй.\n\n"
      + "8. Дүрэм зөрчсөн хэрэглэгчийг хар жагсаалтад оруулж, бүртгэлийг нь хаана. "
      + "Хүнд зөрчлийн үед цагдаа болон эрх бүхий байгууллагад хандана.";

    static Color shade(Color c, float f) { return new Color((int) (c.getRed() * f), (int) (c.getGreen() * f), (int) (c.getBlue() * f)); }
    static void pin(Graphics2D g2, double px, double py, double r) {
        g2.setColor(ACCENT); g2.fill(new Ellipse2D.Double(px - r, py - r, 2 * r, 2 * r));
        Path2D tip = new Path2D.Float();
        tip.moveTo(px - r * 0.85, py + r * 0.5); tip.lineTo(px, py + r * 2.2); tip.lineTo(px + r * 0.85, py + r * 0.5); tip.closePath();
        g2.fill(tip); g2.setColor(Color.WHITE); g2.fill(new Ellipse2D.Double(px - r * 0.4, py - r * 0.4, r * 0.8, r * 0.8));
    }

    static class Scene {
        static void paint(Graphics2D g, int i, int w, int h, double t) {
            if (w < 2 || h < 40) return; // хэт жижиг хэмжээнд градиент, Random алдаа өгдөг
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            switch (i % 4) { case 0: steppe(g, w, h, t); break; case 1: city(g, w, h, t); break; case 2: trail(g, w, h, t); break; default: summit(g, w, h, t); }
        }
        static void ridge(Graphics2D g, int w, int h, double base, double amp, double freq, double ph, Color c) {
            Path2D p = new Path2D.Double(); p.moveTo(0, h);
            for (int x = 0; x <= w; x += 6) p.lineTo(x, base - amp * (0.55 + 0.45 * Math.sin(x * freq + ph)) - amp * 0.35 * Math.sin(x * freq * 2.7 + ph * 1.9));
            p.lineTo(w, h); p.closePath(); g.setColor(c); g.fill(p);
        }
        static void cloud(Graphics2D g, double x, double y, double s, int a) {
            g.setColor(new Color(255, 255, 255, a));
            g.fill(new Ellipse2D.Double(x, y, s, s * 0.45)); g.fill(new Ellipse2D.Double(x + s * 0.25, y - s * 0.2, s * 0.5, s * 0.5)); g.fill(new Ellipse2D.Double(x + s * 0.5, y, s * 0.7, s * 0.4));
        }
        static void glow(Graphics2D g, double x, double y, double r, Color c) {
            g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) r, new float[]{0f, 1f}, new Color[]{c, new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}));
            g.fill(new Rectangle2D.Double(x - r, y - r, 2 * r, 2 * r));
        }
        static void bird(Graphics2D g, double x, double y, double s, double ph) {
            g.setColor(new Color(30, 27, 75, 190)); g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            double f = Math.sin(ph) * s * 0.5;
            g.draw(new Path2D.Double() {{ moveTo(x - s, y - f); quadTo(x - s * 0.4, y - s * 0.5, x, y); quadTo(x + s * 0.4, y - s * 0.5, x + s, y - f); }});
        }
        static void tree(Graphics2D g, double x, double y, double s) {
            g.setColor(new Color(0x7C4A21)); g.fill(new Rectangle2D.Double(x - s * 0.05, y - s * 0.3, s * 0.1, s * 0.3));
            g.setColor(new Color(0x2F7D4F)); g.fill(new Ellipse2D.Double(x - s * 0.22, y - s * 0.75, s * 0.44, s * 0.55));
            g.setColor(new Color(0x3E9A63)); g.fill(new Ellipse2D.Double(x - s * 0.16, y - s * 0.95, s * 0.32, s * 0.4));
        }
        static void walker(Graphics2D g, double x, double y, double s, double ph, Color c) {
            double bob = Math.abs(Math.sin(ph)) * 3 * s;
            g.setColor(c); g.fill(new Ellipse2D.Double(x - 6 * s, y - 56 * s - bob, 12 * s, 12 * s));
            g.fill(new RoundRectangle2D.Double(x - 7 * s, y - 42 * s - bob, 14 * s, 28 * s, 8 * s, 8 * s));
            g.setStroke(new BasicStroke((float) (4 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            double sw = 8 * s * Math.sin(ph);
            g.draw(new Line2D.Double(x, y - 16 * s - bob, x + sw, y)); g.draw(new Line2D.Double(x, y - 16 * s - bob, x - sw, y));
        }

        static void steppe(Graphics2D g, int w, int h, double t) {
            g.setPaint(new GradientPaint(0, 0, new Color(0x312E81), 0, (float) (h * 0.72), new Color(0xFDBA74))); g.fillRect(0, 0, w, h);
            double sx = w * 0.76, sy = h * 0.64 - h * 0.10 * (0.5 + 0.5 * Math.sin(t * 0.3));
            glow(g, sx, sy, h * 0.6, new Color(255, 236, 170, 215));
            g.setColor(new Color(0xFFE9A8)); g.fill(new Ellipse2D.Double(sx - h * 0.08, sy - h * 0.08, h * 0.16, h * 0.16));
            for (int i = 0; i < 4; i++) cloud(g, ((i * 0.31 + t * 0.012 * (i + 1)) % 1.4 - 0.2) * w, h * (0.10 + 0.07 * (i % 3)), h * (0.30 + 0.05 * i), 150);
            ridge(g, w, h, h * 0.68, h * 0.16, 0.011, 1.0, new Color(0x8A78C4)); ridge(g, w, h, h * 0.74, h * 0.12, 0.016, 3.0, new Color(0x5B4B9E));
            ridge(g, w, h, h * 0.80, h * 0.08, 0.02, 5.0, new Color(0x3D3480));
            Path2D gr = new Path2D.Double(); gr.moveTo(0, h);
            for (int x = 0; x <= w; x += 8) gr.lineTo(x, h * 0.84 + Math.sin(x * 0.02 + t * 0.6) * 2.5);
            gr.lineTo(w, h); gr.closePath();
            g.setPaint(new GradientPaint(0, (float) (h * 0.82), new Color(0x58A56B), 0, h, new Color(0x1F5233))); g.fill(gr);
            double gx = w * 0.60, gy = h * 0.93, gw = h * 0.36, gh = h * 0.14;
            g.setColor(new Color(0xFAFAFA)); g.fill(new RoundRectangle2D.Double(gx - gw / 2, gy - gh, gw, gh, 8, 8));
            Path2D roof = new Path2D.Double(); roof.moveTo(gx - gw * 0.58, gy - gh); roof.quadTo(gx - gw * 0.3, gy - gh * 1.6, gx, gy - gh * 1.75);
            roof.quadTo(gx + gw * 0.3, gy - gh * 1.6, gx + gw * 0.58, gy - gh); roof.closePath();
            g.setColor(new Color(0xF1F5F9)); g.fill(roof); g.setColor(new Color(0x2563EB)); g.setStroke(new BasicStroke(2.5f)); g.draw(roof);
            g.setColor(new Color(0x2563EB)); g.fill(new Rectangle2D.Double(gx - gw / 2, gy - gh * 1.02, gw, gh * 0.12));
            g.setColor(new Color(0xD97706)); g.fill(new RoundRectangle2D.Double(gx - gw * 0.11, gy - gh * 0.78, gw * 0.22, gh * 0.78, 4, 4));
            g.setColor(new Color(0xDC2626)); g.fill(new Rectangle2D.Double(gx - gw * 0.03, gy - gh * 1.95, gw * 0.06, gh * 0.25));
            for (int i = 0; i < 3; i++) bird(g, ((t * 0.05 + i * 0.22) % 1.3 - 0.15) * w, h * (0.22 + 0.06 * i) + Math.sin(t + i) * 4, h * 0.035, t * 6 + i);
        }

        static void city(Graphics2D g, int w, int h, double t) {
            g.setPaint(new LinearGradientPaint(new Point2D.Float(0, 0), new Point2D.Float(0, h), new float[]{0f, 0.6f, 1f},
                    new Color[]{new Color(0x0B1026), new Color(0x6D28D9), new Color(0xF472B6)}));
            g.fillRect(0, 0, w, h);
            for (int i = 0; i < 36; i++) {
                int a = (int) (110 + 110 * Math.sin(t * 2 + i));
                g.setColor(new Color(255, 255, 255, Math.max(30, Math.min(255, a))));
                g.fill(new Ellipse2D.Double((i * 97) % Math.max(1, w), (i * 53) % Math.max(1, (int) (h * 0.5)), 2.2, 2.2));
            }
            glow(g, w * 0.78, h * 0.2, h * 0.3, new Color(255, 240, 200, 160));
            g.setColor(new Color(0xFEF3C7)); g.fill(new Ellipse2D.Double(w * 0.78 - h * 0.07, h * 0.2 - h * 0.07, h * 0.14, h * 0.14));
            for (int layer = 0; layer < 2; layer++) {
                Random r = new Random(11 + layer * 5); int x = -10;
                while (x < w) {
                    int bw = 30 + r.nextInt(30); double bh = h * (layer == 0 ? 0.26 : 0.34) + r.nextInt((int) (h * (layer == 0 ? 0.20 : 0.26)));
                    g.setColor(layer == 0 ? new Color(0x2B2A6E) : new Color(0x14123B)); g.fill(new Rectangle2D.Double(x, h - bh, bw, bh));
                    for (int wy = (int) (h - bh) + 8; wy < h - 8; wy += 12)
                        for (int wx = x + 6; wx < x + bw - 8; wx += 10) {
                            boolean lit = ((wx * 31 + wy * 17 + layer * 7 + (int) (t * 0.8)) % 7) < 3;
                            g.setColor(lit ? new Color(253, 230, 138, layer == 0 ? 150 : 235) : new Color(255, 255, 255, 14));
                            g.fill(new Rectangle2D.Double(wx, wy, 5, 6));
                        }
                    x += bw + 2 + r.nextInt(6);
                }
            }
            double cx = ((t * 0.12) % 1.2 - 0.1) * w;
            g.setColor(new Color(0xFDE68A)); g.fill(new RoundRectangle2D.Double(cx, h - 9, 22, 6, 4, 4));
            glow(g, cx + 22, h - 6, 14, new Color(255, 240, 160, 150));
        }

        static void trail(Graphics2D g, int w, int h, double t) {
            g.setPaint(new GradientPaint(0, 0, new Color(0x60A5FA), 0, (float) (h * 0.7), new Color(0xFDE7C4))); g.fillRect(0, 0, w, h);
            glow(g, w * 0.22, h * 0.28, h * 0.55, new Color(255, 244, 200, 190));
            for (int i = 0; i < 3; i++) cloud(g, ((i * 0.4 + t * 0.01 * (i + 1)) % 1.4 - 0.2) * w, h * (0.12 + 0.08 * i), h * 0.3, 190);
            ridge(g, w, h, h * 0.60, h * 0.14, 0.012, 2.0, new Color(0x86C79A)); ridge(g, w, h, h * 0.68, h * 0.12, 0.018, 0.5, new Color(0x4FA571));
            g.setPaint(new GradientPaint(0, (float) (h * 0.7), new Color(0x3E8E5A), 0, h, new Color(0x23603D))); g.fillRect(0, (int) (h * 0.72), w, h);
            Path2D road = new Path2D.Double(); road.moveTo(w * 0.53, h * 0.64); road.quadTo(w * 0.62, h * 0.78, w * 0.80, h);
            road.lineTo(w * 0.20, h); road.quadTo(w * 0.50, h * 0.80, w * 0.51, h * 0.64); road.closePath();
            g.setColor(new Color(0xE6CF9B)); g.fill(road);
            g.setColor(new Color(255, 255, 255, 200)); g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]{6, 10}, (float) (160 - (t * 25) % 160)));
            g.draw(new Path2D.Double() {{ moveTo(w * 0.52, h * 0.65); quadTo(w * 0.55, h * 0.8, w * 0.50, h); }});
            tree(g, w * 0.92, h * 0.84, h * 0.34); tree(g, w * 0.07, h * 0.90, h * 0.30); tree(g, w * 0.84, h * 0.72, h * 0.20);
            double s = h / 230.0, x = w * 0.30 + w * 0.34 * ((t * 0.06) % 1.0), ph = t * 6;
            walker(g, x, h * 0.93, s, ph, new Color(0x1E1B4B)); walker(g, x + 30 * s, h * 0.93, s, ph + 1.3, new Color(0x9D174D));
            g.setColor(new Color(0x7C4A21)); g.fill(new Rectangle2D.Double(w * 0.62, h * 0.66, 3, h * 0.17));
            g.setColor(new Color(0xFDE68A)); g.fill(new Path2D.Double() {{ moveTo(w * 0.62 - 26, h * 0.67); lineTo(w * 0.62 + 18, h * 0.67); lineTo(w * 0.62 + 28, h * 0.70); lineTo(w * 0.62 + 18, h * 0.73); lineTo(w * 0.62 - 26, h * 0.73); closePath(); }});
            for (int i = 0; i < 3; i++) bird(g, ((t * 0.04 + i * 0.25) % 1.3 - 0.15) * w, h * (0.2 + 0.05 * i), h * 0.03, t * 6 + i);
        }

        static void summit(Graphics2D g, int w, int h, double t) {
            g.setPaint(new LinearGradientPaint(new Point2D.Float(0, 0), new Point2D.Float(0, h), new float[]{0f, 0.65f, 1f},
                    new Color[]{new Color(0x2563EB), new Color(0x67E8F9), new Color(0xFEF3C7)}));
            g.fillRect(0, 0, w, h);
            double rx = w * 0.80, ry = h * 0.22; Graphics2D r = (Graphics2D) g.create(); r.translate(rx, ry);
            for (int i = 0; i < 12; i++) {
                double a1 = t * 0.12 + i * Math.PI / 6, a2 = a1 + Math.PI / 18, R = w;
                r.setColor(new Color(255, 255, 255, 38)); r.fill(new Path2D.Double() {{ moveTo(0, 0); lineTo(R * Math.cos(a1), R * Math.sin(a1)); lineTo(R * Math.cos(a2), R * Math.sin(a2)); closePath(); }});
            }
            r.dispose();
            glow(g, rx, ry, h * 0.35, new Color(255, 250, 200, 220));
            g.setColor(new Color(0xFFF7C2)); g.fill(new Ellipse2D.Double(rx - h * 0.06, ry - h * 0.06, h * 0.12, h * 0.12));
            double px = w * 0.60, py = h * 0.26;
            Path2D m = new Path2D.Double(); m.moveTo(w * 0.05, h); m.lineTo(w * 0.30, h * 0.58); m.lineTo(px - w * 0.04, py + h * 0.10); m.lineTo(px, py);
            m.lineTo(px + w * 0.05, py + h * 0.12); m.lineTo(w * 0.86, h * 0.60); m.lineTo(w * 1.05, h); m.closePath();
            g.setPaint(new GradientPaint(0, (float) py, new Color(0x6366F1), 0, h, new Color(0x312E81))); g.fill(m);
            g.setColor(Color.WHITE); g.fill(new Path2D.Double() {{ moveTo(px, py); lineTo(px - w * 0.04, py + h * 0.10); lineTo(px - w * 0.015, py + h * 0.08); lineTo(px, py + h * 0.13); lineTo(px + w * 0.02, py + h * 0.08); lineTo(px + w * 0.05, py + h * 0.12); closePath(); }});
            double fh = h * 0.2;
            g.setColor(new Color(0x1E1B4B)); g.setStroke(new BasicStroke(2.5f)); g.draw(new Line2D.Double(px, py, px, py - fh));
            Path2D flag = new Path2D.Double(); flag.moveTo(px, py - fh);
            for (int k = 0; k <= 16; k++) flag.lineTo(px + k * h * 0.011, py - fh + Math.sin(t * 4 + k * 0.5) * 3);
            for (int k = 16; k >= 0; k--) flag.lineTo(px + k * h * 0.011, py - fh + h * 0.075 + Math.sin(t * 4 + k * 0.5) * 3);
            flag.closePath(); g.setColor(new Color(0xEC4899)); g.fill(flag);
            ridge(g, w, h, h * 0.86, h * 0.10, 0.015, 2.0, new Color(0x2E8B57)); ridge(g, w, h, h * 0.94, h * 0.06, 0.02, 4.0, new Color(0x1F5233));
            Color[] conf = {new Color(0xF59E0B), new Color(0xEC4899), Color.WHITE, new Color(0xA7F3D0)};
            for (int k = 0; k < 24; k++) {
                double x = w * 0.45 + ((k * 53) % Math.max(1, (int) (w * 0.5))), y = ((t * 55 + k * 37) % (h + 20)) - 10;
                g.setColor(conf[k % 4]); g.fill(new RoundRectangle2D.Double(x, y, 7, 7, 3, 3));
            }
        }
    }


    /* ───────────── Туслах зүйлс ───────────── */
    static Graphics2D smooth(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    /** Emoji нь Windows дээрх Java-д дөрвөлжин болж харагддаг тул дүрсийг өөрсдөө зурна. */
    static class Ico implements Icon {
        final String kind; final int s; Color color;
        Ico(String kind, int s, Color color) { this.kind = kind; this.s = s; this.color = color; }
        @Override public int getIconWidth() { return s; }
        @Override public int getIconHeight() { return s; }
        @Override public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = smooth(g0); g.translate(x, y); g.scale(s / 24.0, s / 24.0);
            g.setColor(color); g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D p = new Path2D.Double();
            switch (kind) {
                case "home":
                    p.moveTo(3, 11); p.lineTo(12, 3); p.lineTo(21, 11);
                    p.moveTo(5.5, 10); p.lineTo(5.5, 21); p.lineTo(18.5, 21); p.lineTo(18.5, 10);
                    p.moveTo(10, 21); p.lineTo(10, 15); p.lineTo(14, 15); p.lineTo(14, 21); g.draw(p); break;
                case "user":
                    g.draw(new Ellipse2D.Double(8, 3, 8, 8)); p.moveTo(4, 21); p.curveTo(4, 12, 20, 12, 20, 21); g.draw(p); break;
                case "gear":
                    g.draw(new Ellipse2D.Double(9, 9, 6, 6)); g.draw(new Ellipse2D.Double(5.5, 5.5, 13, 13));
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4;
                        g.draw(new Line2D.Double(12 + 7 * Math.cos(a), 12 + 7 * Math.sin(a), 12 + 9.5 * Math.cos(a), 12 + 9.5 * Math.sin(a)));
                    }
                    break;
                case "search":
                    g.draw(new Ellipse2D.Double(4, 4, 12, 12)); g.draw(new Line2D.Double(15, 15, 20, 20)); break;
                case "eye": case "eyeoff":
                    p.moveTo(2, 12); p.quadTo(12, 1, 22, 12); p.quadTo(12, 23, 2, 12); g.draw(p); g.draw(new Ellipse2D.Double(9, 9, 6, 6));
                    if (kind.equals("eyeoff")) g.draw(new Line2D.Double(4, 20, 20, 4));
                    break;
                case "pin":
                    p.moveTo(12, 21); p.curveTo(2, 11, 6, 3, 12, 3); p.curveTo(18, 3, 22, 11, 12, 21); g.draw(p); g.draw(new Ellipse2D.Double(9.5, 7.5, 5, 5)); break;
                case "phone":
                    g.draw(new RoundRectangle2D.Double(7, 2, 10, 20, 4, 4)); g.draw(new Line2D.Double(11, 18, 13, 18)); break;
                case "back":
                    p.moveTo(15, 5); p.lineTo(8, 12); p.lineTo(15, 19); g.draw(p); break;
                case "next":
                    p.moveTo(9, 5); p.lineTo(16, 12); p.lineTo(9, 19); g.draw(p); break;
                case "exit":
                    p.moveTo(10, 4); p.lineTo(4, 4); p.lineTo(4, 20); p.lineTo(10, 20);
                    p.moveTo(10, 12); p.lineTo(21, 12); p.moveTo(17, 8); p.lineTo(21, 12); p.lineTo(17, 16); g.draw(p); break;
                default: break;
            }
            g.dispose();
        }
    }

    /* ───────────── Хөдөлгөөнт дэвсгэрүүд ───────────── */
    static class Gradient extends JPanel {
        boolean animated; javax.swing.Timer timer; final long t0 = System.nanoTime();
        Gradient() { setOpaque(true); }
        Gradient animated() { animated = true; return this; }
        @Override public void addNotify() {
            super.addNotify();
            if (animated) { timer = new javax.swing.Timer(40, e -> { if (isShowing()) repaint(); }); timer.start(); }
        }
        @Override public void removeNotify() { if (timer != null) timer.stop(); super.removeNotify(); }
        @Override protected void paintComponent(Graphics g) {
            int w = getWidth(), h = getHeight();
            if (w < 1 || h < 1) return;
            Graphics2D g2 = smooth(g);
            g2.setPaint(new GradientPaint(0, 0, GRAD1, w, h, GRAD2)); g2.fillRect(0, 0, w, h);
            g2.setColor(new Color(255, 255, 255, 18));
            g2.fillOval(w - 140, -60, 220, 220); g2.fillOval(-60, h - 80, 160, 160);
            if (animated) {
                double t = (System.nanoTime() - t0) / 1e9;
                for (int i = 0; i < 7; i++) {
                    double x = w * ((i * 0.23 + 0.015 * t * (i + 1)) % 1.0), y = h * (0.5 + 0.38 * Math.sin(t * 0.5 + i * 1.7)), r = 10 + i * 4;
                    g2.setColor(new Color(255, 255, 255, 18)); g2.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
                }
                g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]{2, 9}, 0));
                g2.setColor(new Color(255, 255, 255, 140));
                Path2D path = new Path2D.Double();
                for (int i = 0; i <= 80; i++) {
                    double u = i / 80.0, y = h - 20 + Math.sin(u * Math.PI * 3) * 7;
                    if (i == 0) path.moveTo(u * w, y); else path.lineTo(u * w, y);
                }
                g2.draw(path);
                double u = (t * 0.1) % 1.0;
                pin(g2, u * w, h - 20 + Math.sin(u * Math.PI * 3) * 7 - 18, 7);
            }
            g2.dispose();
        }
    }

    static class Logo extends JComponent {
        final int s;
        Logo(int size) {
            s = size; Dimension d = new Dimension(size, size);
            setPreferredSize(d); setMinimumSize(d); setMaximumSize(d);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            g2.setColor(Color.WHITE); g2.fillOval(0, 0, s, s);
            g2.setColor(PRIMARY);
            g2.setStroke(new BasicStroke(s / 18f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]{s / 14f, s / 14f}, 0));
            Path2D path = new Path2D.Float();
            path.moveTo(s * 0.22, s * 0.80); path.curveTo(s * 0.20, s * 0.52, s * 0.62, s * 0.74, s * 0.60, s * 0.50);
            g2.draw(path);
            pin(g2, s * 0.62, s * 0.30, s * 0.15);
            g2.dispose();
        }
    }


    static class Slides extends JComponent {
        static final String[] T = {"Замаа ол", "Ажлаа хайж ол", "Хамт явж\nтуршиж үз", "Шийд,\nажилдаа ор!"},
                              S = {"Шинэ ажил,\nшинэ эхлэл", "Байгууллагуудыг\nнэг дороос үз", "Дагалдан явж\nбодитоор мэдэр", "Тохирвол\nбаг болно"};
        final transient BufferedImage[] imgs = new BufferedImage[4];
        int cur = 0, next = 1; boolean moving; long lastSwitch = System.currentTimeMillis(), moveStart;
        final long t0 = System.nanoTime(); javax.swing.Timer timer;

        Slides() {
            for (int i = 0; i < 4; i++)
                for (String ext : new String[]{".jpg", ".png"}) {
                    File f = new File("images/slide" + (i + 1) + ext);
                    if (f.exists()) try { imgs[i] = ImageIO.read(f); } catch (IOException e) { e.printStackTrace(); }
                }
            setPreferredSize(new Dimension(100, 200)); setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));
            setAlignmentX(Component.LEFT_ALIGNMENT); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Дарж дараагийн зургийг үзнэ");
            addMouseListener(new MouseAdapter() { @Override public void mousePressed(MouseEvent e) {
                if (!moving) { next = (cur + 1) % 4; moving = true; moveStart = System.currentTimeMillis(); }
            } });
        }
        @Override public void addNotify() {
            super.addNotify();
            timer = new javax.swing.Timer(33, e -> {
                long now = System.currentTimeMillis();
                if (!moving && now - lastSwitch > 4500) { moving = true; moveStart = now; }
                if (moving && now - moveStart >= 700) { cur = next; next = (cur + 1) % 4; moving = false; lastSwitch = now; }
                if (isShowing()) repaint();
            });
            timer.start();
        }
        @Override public void removeNotify() { if (timer != null) timer.stop(); super.removeNotify(); }
        static double ease(double p) { return p < 0.5 ? 2 * p * p : 1 - 2 * (1 - p) * (1 - p); }

        @Override protected void paintComponent(Graphics g0) {
            int w = getWidth(), h = getHeight();
            if (w < 2 || h < 40) return;
            Graphics2D g = smooth(g0);
            g.clip(new RoundRectangle2D.Double(0, 0, w, h, 24, 24));
            double e = moving ? ease(Math.min(1, (System.currentTimeMillis() - moveStart) / 700.0)) : 0;
            slide(g, cur, (int) (-e * w), w, h);
            if (moving) slide(g, next, (int) (w - e * w), w, h);
            int act = e > 0.5 ? next : cur;
            for (int i = 0; i < 4; i++) {
                g.setColor(i == act ? Color.WHITE : new Color(255, 255, 255, 120));
                g.fillRoundRect(w / 2 - 34 + i * 16 + (i > act ? 10 : 0), h - 18, i == act ? 18 : 8, 8, 8, 8);
            }
            g.dispose();
        }
        void slide(Graphics2D g0, int i, int ox, int w, int h) {
            Graphics2D g = (Graphics2D) g0.create(); g.translate(ox, 0); g.clipRect(0, 0, w, h);
            double t = (System.nanoTime() - t0) / 1e9;
            if (imgs[i] != null) {
                BufferedImage im = imgs[i]; double sc = Math.max((double) w / im.getWidth(), (double) h / im.getHeight());
                g.drawImage(im, (int) ((w - im.getWidth() * sc) / 2), (int) ((h - im.getHeight() * sc) / 2), (int) (im.getWidth() * sc), (int) (im.getHeight() * sc), null);
            } else {
                Graphics2D sg = (Graphics2D) g.create(); Scene.paint(sg, i, w, h, t); sg.dispose();
            }
            g.setPaint(new GradientPaint(0, 0, new Color(10, 8, 40, 160), w * 0.65f, 0, new Color(10, 8, 40, 0))); g.fillRect(0, 0, w, h);
            g.setColor(Color.WHITE); g.setFont(font(Font.BOLD, 22f));
            int y = 52; for (String l : T[i].split("\n")) { g.drawString(l, 22, y); y += 27; }
            g.setFont(font(Font.PLAIN, 13f)); g.setColor(new Color(255, 255, 255, 230)); y += 4;
            for (String l : S[i].split("\n")) { g.drawString(l, 22, y); y += 18; }
            g.dispose();
        }
    }

    static class SceneBg extends JPanel {
        javax.swing.Timer timer; final long t0 = System.nanoTime();
        SceneBg() { setOpaque(true); }
        @Override public void addNotify() { super.addNotify(); timer = new javax.swing.Timer(40, e -> { if (isShowing()) repaint(); }); timer.start(); }
        @Override public void removeNotify() { if (timer != null) timer.stop(); super.removeNotify(); }
        @Override protected void paintComponent(Graphics g) {
            if (getWidth() < 2 || getHeight() < 40) return;
            Graphics2D g2 = smooth(g);
            int sh = Math.min(getHeight(), 440);
            g2.setColor(new Color(0x312E81)); g2.fillRect(0, 0, getWidth(), getHeight());
            Graphics2D sg = (Graphics2D) g2.create(); sg.translate(0, getHeight() - sh); sg.clipRect(0, 0, getWidth(), sh);
            Scene.paint(sg, 0, getWidth(), sh, (System.nanoTime() - t0) / 1e9); sg.dispose();
            g2.setPaint(new GradientPaint(0, 0, new Color(20, 10, 70, 60), 0, getHeight(), new Color(20, 10, 70, 20))); g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
        }
    }

    /* ───────────── Үндсэн компонентууд ───────────── */
    static class Bar extends JComponent {
        final String name; final int pct; double shown = 1; javax.swing.Timer timer;
        Bar(String n, int p) { name = n; pct = p; setPreferredSize(new Dimension(100, 38)); setMaximumSize(new Dimension(Integer.MAX_VALUE, 38)); setAlignmentX(Component.LEFT_ALIGNMENT); }
        @Override public void addNotify() {
            super.addNotify(); shown = 0;
            timer = new javax.swing.Timer(25, e -> { shown += 0.035; if (shown >= 1) { shown = 1; timer.stop(); } repaint(); });
            timer.start();
        }
        @Override public void removeNotify() { if (timer != null) timer.stop(); super.removeNotify(); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            g2.setFont(font(Font.PLAIN, 13f)); g2.setColor(TEXT); g2.drawString(name, 0, 14);
            String ps = pct + "%"; g2.setColor(MUTED); g2.drawString(ps, getWidth() - g2.getFontMetrics().stringWidth(ps), 14);
            g2.setColor(LINE); g2.fill(new RoundRectangle2D.Double(0, 22, getWidth(), 8, 8, 8));
            double ez = 1 - Math.pow(1 - shown, 3);
            g2.setPaint(new GradientPaint(0, 0, pct == 100 ? GREEN : ACCENT, Math.max(1, getWidth()), 0, pct == 100 ? new Color(0x34D399) : PINK));
            g2.fill(new RoundRectangle2D.Double(0, 22, getWidth() * pct / 100.0 * ez, 8, 8, 8));
            g2.dispose();
        }
    }

    static class Switch extends JToggleButton {
        Switch(boolean on) {
            super("", on); Dimension d = new Dimension(48, 28);
            setPreferredSize(d); setMinimumSize(d); setMaximumSize(d);
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            g2.setColor(isSelected() ? GREEN : dark ? new Color(0x4A4F7C) : new Color(0xC9CCE0)); g2.fillRoundRect(1, 2, 46, 24, 24, 24);
            g2.setColor(Color.WHITE); g2.fillOval(isSelected() ? 25 : 3, 4, 20, 20);
            if (isFocusOwner()) { g2.setColor(ACCENT); g2.drawRoundRect(0, 1, 47, 25, 25, 25); }
            g2.dispose();
        }
    }

    static class RoundButton extends JButton {
        Color bg, fg = Color.WHITE, outline;
        RoundButton(String t, Color bg, Runnable r) {
            super(t); this.bg = bg;
            putClientProperty("html.disable", Boolean.TRUE);
            setFont(font(Font.BOLD, 14f));
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(12, 18, 12, 18));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            if (r != null) addActionListener(e -> r.run());
        }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        RoundButton style(Color bg, Color fg) { this.bg = bg; this.fg = fg; repaint(); return this; }
        RoundButton ghost() { outline = LINE; return style(SURFACE, TEXT); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            Color c = getModel().isPressed() ? shade(bg, 0.84f) : getModel().isRollover() ? shade(bg, 0.93f) : bg;
            g2.setColor(c); g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
            if (outline != null) { g2.setColor(outline); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18); }
            if (isFocusOwner()) {
                g2.setColor(bg.equals(SURFACE) ? PRIMARY : new Color(255, 255, 255, 200)); g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(3, 3, getWidth() - 7, getHeight() - 7, 13, 13);
            }
            g2.dispose();
            if (!fg.equals(getForeground())) setForeground(fg);
            super.paintComponent(g);
        }
    }

    static class Card extends JPanel {
        Color fill;
        Card() { setOpaque(false); setBorder(new EmptyBorder(14, 16, 16, 18)); setAlignmentX(Component.LEFT_ALIGNMENT); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            g2.setColor(new Color(30, 20, 90, dark ? 60 : 18)); g2.fillRoundRect(1, 3, getWidth() - 2, getHeight() - 3, 22, 22);
            g2.setColor(fill != null ? fill : SURFACE); g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 3, 22, 22);
            g2.setColor(LINE); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 3, 22, 22);
            g2.dispose();
        }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
    }

    static class Avatar extends JComponent {
        transient BufferedImage img; final String init; final int s; final Color color;
        Avatar(String photo, String name, int size, Color color) {
            s = size; this.color = color;
            init = name == null || name.isEmpty() ? "?" : name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase();
            try { if (photo != null) img = ImageIO.read(new File(photo)); } catch (IOException e) { img = null; }
            Dimension d = new Dimension(size, size); setPreferredSize(d); setMinimumSize(d); setMaximumSize(d);
            setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.translate(0, (getHeight() - s) / 2);
            Ellipse2D circle = new Ellipse2D.Double(0, 0, s, s);
            g2.setPaint(new GradientPaint(0, 0, color, s, s, shade(color, 0.75f))); g2.fill(circle);
            if (img != null) {
                g2.clip(circle);
                int side = Math.min(img.getWidth(), img.getHeight());
                g2.drawImage(img, 0, 0, s, s, (img.getWidth() - side) / 2, (img.getHeight() - side) / 2, (img.getWidth() + side) / 2, (img.getHeight() + side) / 2, null);
            } else {
                g2.setColor(Color.WHITE); g2.setFont(font(Font.BOLD, s * 0.45f));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(init, (s - fm.stringWidth(init)) / 2, (s + fm.getAscent() - fm.getDescent()) / 2);
            }
            g2.dispose();
        }
    }

    /** Өргөнд тааруулан мөр шилждэг текст. */
    static class Wrap extends JTextArea {
        private int lastWidth = -1;
        Wrap(String text, float size, int style, Color c) {
            super();
            // Курсор хуудсыг өөрөө доош гүйлгэхээс сэргийлнэ
            ((javax.swing.text.DefaultCaret) getCaret()).setUpdatePolicy(javax.swing.text.DefaultCaret.NEVER_UPDATE);
            setText(text); setLineWrap(true); setWrapStyleWord(true); setEditable(false); setFocusable(false); setOpaque(false);
            setFont(font(style, size)); setForeground(c); setBorder(null); setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        @Override public Dimension getPreferredSize() { return new Dimension(10, super.getPreferredSize().height); }
        @Override public Dimension getMinimumSize() { return getPreferredSize(); }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        @Override @SuppressWarnings("deprecation") public void reshape(int x, int y, int w, int h) {
            super.reshape(x, y, w, h);
            if (w != lastWidth) { lastWidth = w; SwingUtilities.invokeLater(this::revalidate); }
        }
    }

    /** Гүйлгэх хэсэг: агуулга цонхны өргөнөөс хэзээ ч хэтрэхгүй (тасрахгүй). */
    static class Page extends JPanel implements Scrollable {
        boolean fillHeight;
        Page() { setOpaque(false); }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 18; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return Math.max(18, r.height - 40); }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() {
            return fillHeight && getParent() != null && getParent().getHeight() > getPreferredSize().height;
        }
    }

    static class SlimBar extends BasicScrollBarUI {
        @Override protected JButton createDecreaseButton(int o) { return none(); }
        @Override protected JButton createIncreaseButton(int o) { return none(); }
        static JButton none() { JButton b = new JButton(); b.setPreferredSize(new Dimension(0, 0)); return b; }
        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) { g.setColor(BG); g.fillRect(r.x, r.y, r.width, r.height); }
        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            Graphics2D g2 = smooth(g); g2.setColor(dark ? new Color(0x454A78) : new Color(0xC4C6E0));
            g2.fillRoundRect(r.x + 1, r.y + 2, r.width - 2, r.height - 4, 8, 8); g2.dispose();
        }
    }

    /* ───────────── Оролтын талбар ───────────── */
    static class TField extends JPasswordField {
        final String hint;
        TField(String hint, boolean secret) {
            this.hint = hint; if (!secret) setEchoChar((char) 0);
            putClientProperty("JPasswordField.cutCopyAllowed", !secret);
            setFont(font(Font.PLAIN, 15f)); setOpaque(false); setBorder(null);
            setForeground(TEXT); setCaretColor(TEXT); setSelectionColor(PRIMARY); setSelectedTextColor(Color.WHITE);
        }
        String value() { return new String(getPassword()); }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getDocument().getLength() == 0) {
                Graphics2D g2 = smooth(g); g2.setFont(getFont()); g2.setColor(new Color(MUTED.getRed(), MUTED.getGreen(), MUTED.getBlue(), 165));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(hint, getInsets().left + 1, (getHeight() + fm.getAscent() - fm.getDescent()) / 2); g2.dispose();
            }
        }
    }

    /** Гарчиг + дугуй хүрээтэй талбар + алдааны тайлбар. */
    static class Field extends JPanel {
        final TField in; final JPanel box; final JLabel err;
        boolean bad;
        Field(String title, String hint, String value, boolean secret, String icon) {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS)); setOpaque(false); setAlignmentX(Component.LEFT_ALIGNMENT);
            in = new TField(hint, secret); in.setText(value == null ? "" : value);
            box = new JPanel(new BorderLayout(8, 0)) {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = smooth(g); boolean f = in.isFocusOwner();
                    g2.setColor(FIELD); g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                    g2.setColor(bad ? RED : f ? PRIMARY : LINE); g2.setStroke(new BasicStroke(bad || f ? 1.8f : 1f));
                    g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 16, 16); g2.dispose();
                }
            };
            box.setOpaque(false); box.setBorder(new EmptyBorder(0, 13, 0, 8)); box.setAlignmentX(Component.LEFT_ALIGNMENT);
            box.setPreferredSize(new Dimension(100, 44)); box.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            if (icon != null) box.add(new JLabel(new Ico(icon, 18, MUTED)), BorderLayout.WEST);
            box.add(in, BorderLayout.CENTER);
            if (secret) {
                final char echo = in.getEchoChar();
                JButton eye = new JButton(new Ico("eye", 20, MUTED));
                eye.setToolTipText("Нууц үгийг харах / нуух"); eye.setFocusable(false);
                eye.setContentAreaFilled(false); eye.setBorder(new EmptyBorder(4, 4, 4, 4)); eye.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                eye.addActionListener(e -> {
                    boolean hidden = in.getEchoChar() != 0;
                    in.setEchoChar(hidden ? (char) 0 : echo); eye.setIcon(new Ico(hidden ? "eyeoff" : "eye", 20, MUTED));
                });
                box.add(eye, BorderLayout.EAST);
            }
            in.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { box.repaint(); }
                @Override public void focusLost(FocusEvent e) { box.repaint(); }
            });
            onChange(in, this::clearError);
            err = label(" ", 12f, Font.PLAIN, RED); err.setVisible(false);
            JLabel t = label(title, 12.5f, Font.BOLD, MUTED); t.setLabelFor(in);
            add(t); add(gap(5)); add(box); add(gap(2)); add(err); add(gap(10));
        }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        String text() { return in.value().trim(); }
        boolean error(String m) {
            bad = true; err.setText(m); err.setVisible(true); revalidate(); repaint();
            in.requestFocusInWindow();
            SwingUtilities.invokeLater(() -> scrollRectToVisible(new Rectangle(0, 0, getWidth(), getHeight())));
            return false;
        }
        void clearError() { if (bad) { bad = false; err.setVisible(false); revalidate(); repaint(); } }
        /** Зөвхөн тоо, дээд тал нь max орон бичүүлнэ. */
        Field digits(int max) {
            ((AbstractDocument) in.getDocument()).setDocumentFilter(new DocumentFilter() {
                @Override public void insertString(FilterBypass fb, int off, String s, AttributeSet a) throws BadLocationException { replace(fb, off, 0, s, a); }
                @Override public void replace(FilterBypass fb, int off, int len, String s, AttributeSet a) throws BadLocationException {
                    String d = s == null ? "" : s.replaceAll("[^0-9]", "");
                    int room = max - (fb.getDocument().getLength() - len);
                    if (d.length() > room) d = d.substring(0, Math.max(0, room));
                    if (!d.isEmpty() || (s != null && s.isEmpty()) || s == null) super.replace(fb, off, len, d, a);
                }
            });
            return this;
        }
    }

    static void onChange(JTextField f, Runnable r) {
        f.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { r.run(); }
            @Override public void removeUpdate(DocumentEvent e) { r.run(); }
            @Override public void changedUpdate(DocumentEvent e) { r.run(); }
        });
    }
    static void onEnter(Runnable r, Field... fs) {
        for (int i = 0; i < fs.length; i++) {
            final int k = i;
            fs[i].in.addActionListener(e -> {
                for (int j = k + 1; j < fs.length; j++) if (fs[j].in.isShowing()) { fs[j].in.requestFocusInWindow(); return; }
                r.run();
            });
        }
    }

    /* ───────────── UI туслах функцууд ───────────── */
    static JFrame frame;
    static final JPanel root = new JPanel(new BorderLayout());
    static final Color[] PALETTE = {PRIMARY, ACCENT, GREEN, PINK, GRAD2};

    static JLabel label(String t, float size, int style, Color c) {
        JLabel l = new JLabel();
        l.putClientProperty("html.disable", Boolean.TRUE); // хэрэглэгчийн оруулсан <html> текст биелэхгүй
        l.setText(t); l.setFont(font(style, size)); l.setForeground(c);
        l.setAlignmentX(Component.LEFT_ALIGNMENT); return l;
    }
    static JPanel vbox() {
        JPanel p = new JPanel(); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT); return p;
    }
    static Card column() { Card c = new Card(); c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS)); return c; }
    static Component gap(int h) { return Box.createRigidArea(new Dimension(0, h)); }
    static JPanel line() {
        JPanel p = new JPanel(); p.setBackground(LINE); p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setPreferredSize(new Dimension(10, 1)); p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1)); return p;
    }
    static JPanel centered(JComponent c) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0)) {
            @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        p.setOpaque(false); p.setAlignmentX(Component.LEFT_ALIGNMENT); p.add(c); return p;
    }
    static JPanel grid(int cols, JComponent... cs) {
        JPanel p = new JPanel(new GridLayout(1, cols, 8, 0)) {
            @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        p.setOpaque(false); p.setAlignmentX(Component.LEFT_ALIGNMENT); for (JComponent c : cs) p.add(c); return p;
    }
    static RoundButton button(String t, Color bg, Runnable r) { return new RoundButton(t, bg, r); }
    static RoundButton small(String t, Color bg, Runnable r) {
        RoundButton b = button(t, bg, r); b.setFont(font(Font.BOLD, 12f)); b.setBorder(new EmptyBorder(8, 10, 8, 10)); return b;
    }
    static JScrollPane scroll(Page c) {
        JScrollPane s = new JScrollPane(c); s.setBorder(null);
        s.setOpaque(false); s.getViewport().setOpaque(true); s.getViewport().setBackground(BG);
        s.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        JScrollBar v = s.getVerticalScrollBar(); v.setUI(new SlimBar()); v.setUnitIncrement(18); v.setPreferredSize(new Dimension(8, 0));
        return s;
    }
    /** Дээрээс доош байрласан, гүйлгэдэг хуудас. */
    static JScrollPane page(JComponent content, int top, int side) {
        Page p = new Page(); p.setLayout(new BorderLayout()); p.setBorder(new EmptyBorder(top, side, top, side));
        p.add(content, BorderLayout.NORTH); return scroll(p);
    }
    static JPanel screen(Component top, Component center, Component bottom) {
        JPanel s = new JPanel(new BorderLayout()); s.setBackground(BG);
        if (top != null) s.add(top, BorderLayout.NORTH);
        s.add(center, BorderLayout.CENTER);
        if (bottom != null) s.add(bottom, BorderLayout.SOUTH);
        return s;
    }
    static JPanel header(String title, Runnable back) {
        Gradient h = new Gradient(); h.setLayout(new BoxLayout(h, BoxLayout.X_AXIS));
        h.setBorder(new EmptyBorder(16, 20, 16, 20));
        if (back != null) {
            JButton b = new JButton(new Ico("back", 24, Color.WHITE)); b.setToolTipText("Буцах");
            b.setContentAreaFilled(false); b.setBorder(new EmptyBorder(6, 0, 6, 8)); b.setFocusPainted(false);
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); b.addActionListener(e -> back.run()); h.add(b);
        }
        h.add(new Logo(36)); h.add(Box.createHorizontalStrut(12));
        h.add(label(title, 20f, Font.BOLD, Color.WHITE));
        h.add(Box.createHorizontalGlue());
        if (DEV_MODE) h.add(chip("BETA", ACCENT, Color.WHITE));
        return h;
    }
    static JLabel chip(String t, Color bg, Color fg) {
        JLabel l = new JLabel(t) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = smooth(g); g2.setColor(bg); g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight()); g2.dispose();
                super.paintComponent(g);
            }
        };
        l.setFont(font(Font.BOLD, 11f)); l.setForeground(fg); l.setBorder(new EmptyBorder(4, 10, 4, 10));
        l.setAlignmentX(Component.LEFT_ALIGNMENT); return l;
    }

    /* ───────────── Харилцах цонх, мэдэгдэл ───────────── */
    /** Өөрийн загвартай цонх. ok дарвал true. cancel == null бол ганц товчтой. */
    static boolean dialog(String title, JComponent body, String ok, Color okColor, String cancel) {
        JDialog d = new JDialog(frame, title, true);
        boolean[] result = {false};
        JPanel p = vbox(); p.setOpaque(true); p.setBackground(SURFACE); p.setBorder(new EmptyBorder(20, 22, 18, 22));
        p.add(body); p.add(gap(18));
        RoundButton yes = button(ok, okColor, () -> { result[0] = true; d.dispose(); });
        RoundButton no = null;
        if (cancel != null) { no = button(cancel, SURFACE, d::dispose).ghost(); p.add(grid(2, no, yes)); }
        else p.add(grid(1, yes));
        d.setContentPane(p);
        // Аюултай үйлдэл дээр Enter санамсаргүй батлахаас сэргийлнэ
        RoundButton def = no != null && okColor.equals(RED) ? no : yes;
        d.getRootPane().setDefaultButton(def);
        d.getRootPane().registerKeyboardAction(e -> d.dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        d.addWindowListener(new WindowAdapter() { @Override public void windowOpened(WindowEvent e) { def.requestFocusInWindow(); } });
        d.pack();
        int w = 370;
        p.setSize(w, 1000); layoutTree(p); layoutTree(p);
        d.pack();
        d.setSize(w + d.getInsets().left + d.getInsets().right, p.getPreferredSize().height + d.getInsets().top + d.getInsets().bottom);
        d.setResizable(false); d.setLocationRelativeTo(frame); d.setVisible(true);
        return result[0];
    }
    static void layoutTree(Component c) {
        if (c instanceof Container) { ((Container) c).doLayout(); for (Component k : ((Container) c).getComponents()) layoutTree(k); }
    }
    static JPanel message(String title, String text) {
        JPanel p = vbox(); p.add(label(title, 17f, Font.BOLD, TEXT)); p.add(gap(8)); p.add(new Wrap(text, 14f, Font.PLAIN, MUTED)); return p;
    }
    static void info(String title, String text) { dialog(APP, message(title, text), "Ойлголоо", PRIMARY, null); }
    static boolean confirm(String title, String text, String ok, Color c) { return dialog(APP, message(title, text), ok, c, "Болих"); }

    static JComponent toastView;
    static javax.swing.Timer toastTimer;
    static void toast(String text) {
        JLayeredPane layer = frame.getLayeredPane();
        if (toastView != null) layer.remove(toastView);
        if (toastTimer != null) toastTimer.stop();
        JLabel l = chip(text, new Color(0x111033), Color.WHITE); l.setFont(font(Font.BOLD, 13f));
        l.setBorder(new EmptyBorder(11, 20, 11, 20)); l.setHorizontalAlignment(SwingConstants.CENTER);
        Dimension d = l.getPreferredSize(); int w = Math.min(d.width, layer.getWidth() - 20);
        l.setBounds((layer.getWidth() - w) / 2, Math.max(10, layer.getHeight() - 130), w, d.height);
        layer.add(l, JLayeredPane.POPUP_LAYER); toastView = l; layer.repaint();
        toastTimer = new javax.swing.Timer(2600, e -> { layer.remove(l); layer.repaint(); });
        toastTimer.setRepeats(false); toastTimer.start();
    }

    /** Зураг сонгоно (Windows-ийн өөрийн файл сонгох цонх). Зураг биш бол null. */
    static File pickPhoto() {
        FileDialog fd = new FileDialog(frame, "Зураг сонгох", FileDialog.LOAD);
        if (System.getProperty("os.name").startsWith("Windows")) fd.setFile("*.jpg;*.jpeg;*.png;*.gif;*.bmp");
        fd.setVisible(true);
        if (fd.getFile() == null) return null;
        File f = new File(fd.getDirectory(), fd.getFile());
        try { if (ImageIO.read(f) != null) return f; } catch (IOException e) { e.printStackTrace(); }
        info("Зураг уншигдсангүй", "JPG, PNG, GIF эсвэл BMP форматтай зураг сонгоно уу.");
        return null;
    }

    /* ───────────── Эхлэл, дэлгэц солих ───────────── */
    static void setupLook() {
        try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); }
        catch (Exception e) { e.printStackTrace(); }
        if (!new Font("Segoe UI", Font.PLAIN, 14).getFamily(Locale.ROOT).equals("Segoe UI")) F = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
        UIManager.put("ToolTip.font", font(Font.PLAIN, 12f));
    }

    public static void main(String[] a) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(() -> {
            setupLook();
            loadSettings();
            try { load(); }
            catch (RuntimeException e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, e.getMessage(), APP, JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
            frame = new JFrame(APP);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            // Жижиг дэлгэц, 125-150% масштаб дээр цонх дэлгэцээс гарахгүй
            Rectangle scr = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            frame.setSize(Math.min(480, scr.width), Math.min(820, scr.height));
            frame.setMinimumSize(new Dimension(Math.min(420, scr.width), Math.min(560, scr.height)));
            frame.setLocationRelativeTo(null);
            frame.setIconImage(appIcon());
            frame.add(root);
            show("login");
            frame.setVisible(true);
            if (loadWarning != null) info("Анхааруулга", loadWarning);
        });
    }

    static Image appIcon() {
        BufferedImage im = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = im.createGraphics(); Logo l = new Logo(64); l.setSize(64, 64); l.paint(g); g.dispose();
        return im;
    }

    static void show(String name) {
        JPanel p;
        switch (name) {
            case "signup": p = signupPanel(); break;
            case "terms":  p = termsPanel(); break;
            case "main":   p = mainPanel(); break;
            case "edit":   p = editPanel(); break;
            case "admin":  p = adminPanel(); break;
            default:       p = loginPanel();
        }
        root.removeAll(); // хуучин дэлгэцийн хөдөлгөөнт таймерууд зогсоно
        root.add(p, BorderLayout.CENTER);
        root.revalidate(); root.repaint();
    }

    static void enter(User u) {
        isAdmin = false; me = u; startTab = "home"; show(u.termsOk ? "main" : "terms");
    }
    static void logout() { isAdmin = false; adminName = ""; me = null; startTab = "home"; show("login"); }
    static void askLogout() { if (confirm("Гарах уу?", "Та бүртгэлээсээ гарах гэж байна.", "Гарах", RED)) logout(); }

    static final String BANNED_MSG = "Таны бүртгэл дүрэм зөрчсөн тул хар жагсаалтад орсон байна. Админтай холбогдоно уу.";

    static void demoLogin(String ph) {
        User u = byPhone(ph);
        if (u == null) { info("Олдсонгүй", "Жишээ хэрэглэгч олдсонгүй (админ устгасан байж магадгүй)."); return; }
        if (u.banned) { info("Нэвтрэх боломжгүй", "Энэ хэрэглэгч хар жагсаалтад байна."); return; }
        enter(u);
    }

    /* ───────────── Нэвтрэх ───────────── */
    static JPanel loginPanel() {
        JPanel box = vbox();
        box.add(centered(new Logo(76))); box.add(gap(8));
        box.add(centered(label(APP, 30f, Font.BOLD, Color.WHITE)));
        box.add(centered(label(DEV_MODE ? "Ажлаа 1 өдөр туршаад үз · BETA" : "Ажлаа 1 өдөр туршаад үз", 14f, Font.PLAIN, new Color(255, 255, 255, 230))));
        box.add(gap(18));

        Card card = column(); card.setBorder(new EmptyBorder(20, 22, 22, 22));
        Field phone = new Field("Утасны дугаар", "8 оронтой дугаар", "", false, "phone").digits(8);
        Field pass = new Field("Нууц үг", "Нууц үгээ оруулна уу", "", true, null);
        Runnable doLogin = () -> {
            String ph = phone.text(), pw = pass.in.value();
            if (!validPhone(ph)) { phone.error("8 оронтой утасны дугаар оруулна уу"); return; }
            if (pw.isEmpty()) { pass.error("Нууц үгээ оруулна уу"); return; }
            for (String[] ad : ADMINS)
                if (ad[0].equals(ph) && ad[1].equals(pw)) { isAdmin = true; adminName = ad[2]; me = null; show("admin"); return; }
            User u = byPhone(ph);
            if (u != null && hash(pw, u.salt).equals(u.hash)) {
                if (u.banned) info("Нэвтрэх боломжгүй", BANNED_MSG); else enter(u);
                return;
            }
            pass.error("Утас эсвэл нууц үг буруу байна");
        };
        onEnter(doLogin, phone, pass);
        card.add(phone); card.add(pass);
        card.add(button("Нэвтрэх", PRIMARY, doLogin));
        card.add(gap(8));
        card.add(button("Шинээр бүртгүүлэх", SURFACE, () -> show("signup")).ghost());
        if (DEV_MODE) {
            card.add(gap(14)); card.add(line()); card.add(gap(10));
            card.add(label("Жишээ хэрэглэгчээр орж үзэх:", 12f, Font.PLAIN, MUTED)); card.add(gap(8));
            card.add(grid(2, small("Ажил хайгч", GREEN, () -> demoLogin("99220001")),
                             small("Байгууллага", PINK, () -> demoLogin("99110001"))));
        }
        box.add(card);

        Page holder = new Page(); holder.fillHeight = true; holder.setLayout(new GridBagLayout()); holder.setBorder(new EmptyBorder(20, 36, 20, 36));
        GridBagConstraints gc = new GridBagConstraints(); gc.fill = GridBagConstraints.HORIZONTAL; gc.weightx = 1;
        holder.add(box, gc);
        JScrollPane sp = scroll(holder); sp.getViewport().setOpaque(false);
        sp.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        SceneBg bg = new SceneBg(); bg.setLayout(new BorderLayout()); bg.add(sp);
        return bg;
    }

    /* ───────────── Бүртгүүлэх ───────────── */
    static class Choice extends JToggleButton {
        final String title, sub;
        Choice(String title, String sub, boolean on) {
            super("", on); this.title = title; this.sub = sub;
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); setPreferredSize(new Dimension(100, 68));
            getAccessibleContext().setAccessibleName(title);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g); boolean s = isSelected();
            g2.setColor(s ? SOFT : SURFACE); g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g2.setColor(s || isFocusOwner() ? PRIMARY : LINE); g2.setStroke(new BasicStroke(s ? 2f : 1f));
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 18, 18);
            g2.setColor(TEXT); g2.setFont(font(Font.BOLD, 14f)); g2.drawString(title, 14, 29);
            g2.setColor(MUTED); g2.setFont(font(Font.PLAIN, 12f)); g2.drawString(sub, 14, 50);
            g2.dispose();
        }
    }

    static JPanel photoRow(String initialText, String buttonText, Consumer<File> picked) {
        JPanel box = vbox();
        Wrap status = new Wrap(initialText, 13f, Font.PLAIN, MUTED);
        box.add(status); box.add(gap(6));
        box.add(button(buttonText, SURFACE, () -> {
            File f = pickPhoto();
            if (f != null) { picked.accept(f); status.setText("Сонгосон: " + f.getName()); status.setForeground(GREEN); }
        }).ghost());
        box.add(gap(14));
        return box;
    }

    static JPanel signupPanel() {
        File[] photo = {null};
        JPanel p = vbox();
        Choice seeker = new Choice("Ажил хайгч", "Туршиж үзэх", true), org = new Choice("Байгууллага", "Хүн авах", false);
        ButtonGroup g = new ButtonGroup(); g.add(seeker); g.add(org);
        p.add(label("Та хэн бэ?", 17f, Font.BOLD, TEXT)); p.add(gap(8)); p.add(grid(2, seeker, org)); p.add(gap(16));

        JPanel sBox = vbox();
        Field name = new Field("Нэр", "Таны нэр", "", false, null);
        Field reg = new Field("Регистрийн дугаар", "Жишээ: УБ12345678", "", false, null);
        sBox.add(name); sBox.add(reg);
        sBox.add(photoRow("e-Mongolia зураг (заавал биш)", "Зураг сонгох", f -> photo[0] = f));

        JPanel oBox = vbox();
        Field orgName = new Field("Байгууллагын нэр", "Жишээ: Монгол Тех ХХК", "", false, null);
        Field contact = new Field("Холбоо барих хүн", "Нэр", "", false, null);
        Field loc = new Field("Байршил (хаяг)", "Дүүрэг, хороо", "", false, "pin");
        oBox.add(orgName); oBox.add(contact); oBox.add(loc);
        oBox.setVisible(false);
        seeker.addActionListener(e -> { sBox.setVisible(true); oBox.setVisible(false); p.revalidate(); });
        org.addActionListener(e -> { sBox.setVisible(false); oBox.setVisible(true); p.revalidate(); });
        p.add(sBox); p.add(oBox);

        Field phone = new Field("Утасны дугаар", "8 оронтой дугаар", "", false, "phone").digits(8);
        Field pass = new Field("Нууц үг", "6-аас доошгүй тэмдэгт", "", true, null);
        Field pass2 = new Field("Нууц үг давтах", "Нууц үгээ дахин оруулна уу", "", true, null);
        p.add(phone); p.add(pass); p.add(pass2);

        Runnable submit = () -> {
            boolean isSeeker = seeker.isSelected();
            String ph = phone.text(), pw = pass.in.value(), rg = reg.text().toUpperCase(Locale.ROOT);
            if (isSeeker) {
                if (name.text().isEmpty()) { name.error("Нэрээ бөглөнө үү"); return; }
                if (!validReg(rg)) { reg.error("2 үсэг + 8 тоо. Жишээ: УБ12345678"); return; }
            } else {
                for (Field f : new Field[]{orgName, contact, loc}) if (f.text().isEmpty()) { f.error("Энэ талбарыг бөглөнө үү"); return; }
            }
            if (!validPhone(ph)) { phone.error("Утасны дугаар 8 оронтой тоо байх ёстой"); return; }
            if (isAdminPhone(ph) || byPhone(ph) != null) { phone.error("Энэ утасны дугаар бүртгэлтэй байна"); return; }
            if (pw.length() < 6) { pass.error("Нууц үг 6-аас доошгүй тэмдэгттэй байх ёстой"); return; }
            if (!pw.equals(pass2.in.value())) { pass2.error("Нууц үг таарахгүй байна"); return; }

            User u = new User(); u.phone = ph;
            if (isSeeker) {
                u.role = "seeker"; u.name = name.text(); u.regno = rg;
                if (photo[0] != null) {
                    try { u.photo = copyPhoto(photo[0]); }
                    catch (IOException e) { info("Алдаа", "Зураг хуулж чадсангүй. Өөр зураг сонгоно уу."); return; }
                }
            } else {
                u.role = "org"; u.name = orgName.text(); u.contact = contact.text(); u.location = loc.text();
            }
            u.salt = UUID.randomUUID().toString(); u.hash = hash(pw, u.salt);
            users.add(u);
            if (!save()) { users.remove(u); return; }
            me = u; isAdmin = false; startTab = "home";
            show("terms");
        };
        onEnter(submit, name, reg, orgName, contact, loc, phone, pass, pass2);
        p.add(gap(4)); p.add(button("Бүртгүүлэх", PRIMARY, submit));

        return screen(header("Бүртгүүлэх", () -> show("login")), page(p, 20, 26), null);
    }

    /* ───────────── Журам ───────────── */
    static Card termsCard(String text) {
        Card c = column(); c.add(new Wrap(text, 14f, Font.PLAIN, TEXT)); return c;
    }
    static JPanel termsPanel() {
        JPanel s = vbox(); s.setOpaque(true); s.setBackground(SURFACE);
        s.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(1, 0, 0, 0, LINE), new EmptyBorder(12, 22, 16, 22)));
        JCheckBox cb = new JCheckBox("Журмыг уншиж, зөвшөөрч байна"); cb.setOpaque(false); cb.setFont(font(Font.BOLD, 14f));
        cb.setForeground(TEXT); cb.setAlignmentX(Component.LEFT_ALIGNMENT); cb.setFocusPainted(false); cb.setIconTextGap(10);
        s.add(cb); s.add(gap(10));
        RoundButton go = button("Үргэлжлүүлэх", PRIMARY, () -> {
            me.termsOk = true;
            if (!save()) { me.termsOk = false; return; }
            startTab = "home"; show("main"); toast("Тавтай морил, " + me.name + "!");
        });
        go.setEnabled(false); go.style(SLATE, Color.WHITE);
        cb.addActionListener(e -> { go.setEnabled(cb.isSelected()); go.style(cb.isSelected() ? PRIMARY : SLATE, Color.WHITE); });
        s.add(go);
        JPanel body = vbox(); body.add(termsCard(TERMS));
        return screen(header("Аппын журам", CareerExplorer::logout), page(body, 16, 20), s);
    }

    /* ───────────── Үндсэн дэлгэц ───────────── */
    static class NavButton extends JToggleButton {
        final String kind;
        NavButton(String text, String kind) {
            super(text); this.kind = kind;
            setFont(font(Font.BOLD, 12f)); setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); setBorder(new EmptyBorder(7, 4, 7, 4));
            setVerticalTextPosition(SwingConstants.BOTTOM); setHorizontalTextPosition(SwingConstants.CENTER); setIconTextGap(3);
            setRolloverEnabled(true);
        }
        @Override protected void paintComponent(Graphics g) {
            Color c = isSelected() ? (dark ? new Color(0xB4ABFF) : PRIMARY) : MUTED;
            if (isSelected() || getModel().isRollover() || isFocusOwner()) {
                Graphics2D g2 = smooth(g); g2.setColor(isSelected() ? SOFT : FIELD); g2.fillRoundRect(8, 0, getWidth() - 16, getHeight(), 18, 18); g2.dispose();
            }
            if (!c.equals(getForeground())) setForeground(c);
            if (!(getIcon() instanceof Ico) || !((Ico) getIcon()).color.equals(c)) setIcon(new Ico(kind, 22, c));
            super.paintComponent(g);
        }
    }

    static JPanel mainPanel() {
        CardLayout cl = new CardLayout();
        JPanel content = new JPanel(cl);
        content.add(homeTab(), "home"); content.add(profileTab(), "profile"); content.add(settingsTab(), "settings");

        String[] keys = {"home", "profile", "settings"}, names = {"Нүүр", "Профайл", "Тохиргоо"}, icons = {"home", "user", "gear"};
        JPanel nav = new JPanel(new GridLayout(1, 3, 6, 0)); nav.setBackground(SURFACE);
        nav.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(1, 0, 0, 0, LINE), new EmptyBorder(6, 8, 8, 8)));
        ButtonGroup group = new ButtonGroup();
        for (int i = 0; i < 3; i++) {
            final String key = keys[i];
            NavButton b = new NavButton(names[i], icons[i]);
            b.setIcon(new Ico(icons[i], 22, MUTED));
            b.setToolTipText(names[i] + " (Alt+" + (i + 1) + ")"); b.setMnemonic(KeyEvent.VK_1 + i);
            b.addActionListener(e -> cl.show(content, key));
            group.add(b); nav.add(b);
            if (key.equals(startTab)) { b.setSelected(true); cl.show(content, key); }
        }
        return screen(null, content, nav);
    }

    static void fillList(JPanel list, JLabel count, boolean seeker, String q) {
        list.removeAll();
        int n = 0;
        for (User u : users) {
            if (u.role.equals(me.role) || u.banned) continue;
            String hay = (u.name + " " + (seeker ? u.location : u.phone)).toLowerCase(Locale.ROOT);
            if (!q.isEmpty() && !hay.contains(q)) continue;
            Card c = new Card(); c.setLayout(new BorderLayout(12, 0));
            c.add(new Avatar(seeker ? null : u.photo, u.name, 46, PALETTE[n % PALETTE.length]), BorderLayout.WEST);
            JPanel tx = vbox();
            tx.add(label(u.name, 15f, Font.BOLD, TEXT)); tx.add(gap(3));
            JLabel sub = label(seeker ? u.location : u.phone, 12.5f, Font.PLAIN, MUTED);
            sub.setIcon(new Ico(seeker ? "pin" : "phone", 14, MUTED));
            tx.add(sub);
            c.add(tx, BorderLayout.CENTER);
            c.add(new JLabel(new Ico("next", 18, MUTED)), BorderLayout.EAST);
            clickable(c, () -> details(u, seeker));
            list.add(c); list.add(gap(8)); n++;
        }
        if (n == 0) {
            Card c = column();
            c.add(new Wrap(q.isEmpty() ? "Одоогоор бүртгэл алга." : "Хайлтад тохирох үр дүн олдсонгүй. Өөр үгээр хайж үзнэ үү.", 13.5f, Font.PLAIN, MUTED));
            list.add(c);
        }
        count.setText(n + " үр дүн");
        list.revalidate(); list.repaint();
    }

    /** Хулгана болон гараар (Tab, Enter/Space) нээж болдог карт. */
    static void clickable(Card c, Runnable r) {
        c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); c.setFocusable(true);
        c.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { c.fill = SOFT; c.repaint(); }
            @Override public void mouseExited(MouseEvent e) { c.fill = null; c.repaint(); }
            @Override public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e) && c.contains(e.getPoint())) { c.fill = null; r.run(); }
            }
        });
        c.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { c.fill = SOFT; c.repaint(); c.scrollRectToVisible(new Rectangle(0, 0, c.getWidth(), c.getHeight())); }
            @Override public void focusLost(FocusEvent e) { c.fill = null; c.repaint(); }
        });
        c.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) { if (e.getKeyCode() == KeyEvent.VK_ENTER || e.getKeyCode() == KeyEvent.VK_SPACE) r.run(); }
        });
    }

    static JPanel homeTab() {
        boolean seeker = "seeker".equals(me.role);
        JPanel p = vbox();

        Gradient hero = new Gradient().animated(); hero.setLayout(new BoxLayout(hero, BoxLayout.Y_AXIS));
        hero.setBorder(new EmptyBorder(22, 22, 52, 22)); hero.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel brand = new JPanel(); brand.setLayout(new BoxLayout(brand, BoxLayout.X_AXIS)); brand.setOpaque(false); brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.add(new Logo(40)); brand.add(Box.createHorizontalStrut(10)); brand.add(label(APP, 18f, Font.BOLD, Color.WHITE)); brand.add(Box.createHorizontalGlue());
        if (DEV_MODE) brand.add(chip("BETA", ACCENT, Color.WHITE));
        hero.add(brand); hero.add(gap(18));
        hero.add(new Wrap("Сайн байна уу, " + me.name + "!", 24f, Font.BOLD, Color.WHITE)); hero.add(gap(6));
        hero.add(new Wrap("Ажил хайгч 1 өдрийн туршилтаар жинхэнэ ажлыг хийж үзэж, байгууллага тохирох хүнээ олно.", 14f, Font.PLAIN, new Color(255, 255, 255, 228)));
        p.add(hero);

        JPanel body = vbox(); body.setBorder(new EmptyBorder(16, 18, 18, 18));

        // Хамгийн их хэрэгтэй хайлт, жагсаалт дээр байрлана
        body.add(label(seeker ? "Ажлын санал (байгууллагууд)" : "Туршилтад хамрагдах хүмүүс", 17f, Font.BOLD, TEXT)); body.add(gap(10));
        Field search = new Field(seeker ? "Нэр эсвэл байршлаар хайх" : "Нэр эсвэл утсаар хайх", "Хайх үгээ бичнэ үү…", "", false, "search");
        search.in.registerKeyboardAction(e -> search.in.setText(""), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_FOCUSED);
        search.in.setToolTipText("Esc дарж цэвэрлэнэ");
        body.add(search);
        JLabel count = label("", 12f, Font.PLAIN, MUTED); body.add(count); body.add(gap(6));
        JPanel list = vbox(); body.add(list);
        fillList(list, count, seeker, "");
        onChange(search.in, () -> fillList(list, count, seeker, search.text().toLowerCase(Locale.ROOT)));

        body.add(gap(14)); body.add(new Slides()); body.add(gap(18));
        body.add(label("Хэрхэн ажилладаг вэ?", 17f, Font.BOLD, TEXT)); body.add(gap(8));
        String[][] steps = {{"1", "Бүртгүүлнэ", "Мэдээллээ оруулж, журмыг зөвшөөрнө"},
                            {"2", "Холбогдоно", seeker ? "Байгууллагыг сонгож холбогдоно" : "Ажил хайгчтай холбогдоно"},
                            {"3", "1 өдөр туршина", "Дагалдан явж ажлыг бодитоор хийж үзнэ"}};
        for (String[] s : steps) {
            Card c = new Card(); c.setLayout(new BorderLayout(12, 0));
            c.add(new Avatar(null, s[0], 34, ACCENT), BorderLayout.WEST);
            JPanel tx = vbox(); tx.add(label(s[1], 14f, Font.BOLD, TEXT)); tx.add(new Wrap(s[2], 12.5f, Font.PLAIN, MUTED));
            c.add(tx, BorderLayout.CENTER);
            body.add(c); body.add(gap(8));
        }
        if (DEV_MODE) {
            body.add(gap(6));
            body.add(new Wrap("Апп хөгжүүлэлтийн шатанд байна. Зарим боломж хараахан бэлэн болоогүй.", 12f, Font.PLAIN, MUTED));
        }
        p.add(body);
        return screen(null, page(p, 0, 0), null);
    }

    static void details(User u, boolean org) {
        JPanel b = vbox();
        b.add(centered(new Avatar(org ? null : u.photo, u.name, 72, PRIMARY))); b.add(gap(8));
        b.add(centered(label(u.name, 18f, Font.BOLD, TEXT))); b.add(gap(14));
        if (org) { row(b, "Холбоо барих хүн", u.contact); row(b, "Байршил", u.location); }
        row(b, "Утас", u.phone);
        if (dialog("Дэлгэрэнгүй", b, "Утас хуулах", PRIMARY, "Хаах")) {
            try {
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(u.phone), null);
                toast("Утасны дугаар хуулагдлаа: " + u.phone);
            } catch (IllegalStateException e) { toast("Хуулж чадсангүй, дахин оролдоно уу"); }
        }
    }

    static JPanel profileTab() {
        boolean seeker = "seeker".equals(me.role);
        JPanel p = vbox();

        Gradient h = new Gradient(); h.setLayout(new BoxLayout(h, BoxLayout.Y_AXIS));
        h.setBorder(new EmptyBorder(26, 24, 24, 24)); h.setAlignmentX(Component.LEFT_ALIGNMENT);
        h.add(centered(new Avatar(me.photo, me.name, 104, ACCENT))); h.add(gap(10));
        h.add(centered(label(me.name, 22f, Font.BOLD, Color.WHITE))); h.add(gap(4));
        h.add(centered(chip(seeker ? "Ажил хайгч" : "Байгууллага", new Color(255, 255, 255, 50), Color.WHITE)));
        p.add(h);

        JPanel body = vbox(); body.setBorder(new EmptyBorder(16, 18, 18, 18));
        Card c = column();
        if (seeker) {
            row(c, "Нэр", me.name); row(c, "Утас", me.phone);
            String r = me.regno == null ? "" : me.regno;
            row(c, "Регистр", r.length() == 10 ? r.substring(0, 2) + "******" + r.substring(8) : "—");
        } else {
            row(c, "Байгууллага", me.name); row(c, "Холбоо барих", me.contact);
            row(c, "Байршил", me.location); row(c, "Утас", me.phone);
        }
        body.add(c); body.add(gap(14));
        body.add(button("Профайл засах", PRIMARY, () -> show("edit")));
        p.add(body);
        return screen(null, page(p, 0, 0), null);
    }
    static void row(JPanel c, String k, String v) {
        c.add(label(k, 12f, Font.PLAIN, MUTED)); c.add(new Wrap(v == null || v.isEmpty() ? "—" : v, 15f, Font.BOLD, TEXT)); c.add(gap(10));
    }

    static JPanel editPanel() {
        boolean seeker = "seeker".equals(me.role);
        File[] photo = {null};
        JPanel p = vbox();
        Field name = new Field(seeker ? "Нэр" : "Байгууллагын нэр", "", me.name, false, null);
        p.add(name);
        Field reg = null, contact = null, loc = null;
        if (seeker) {
            reg = new Field("Регистрийн дугаар", "Жишээ: УБ12345678", me.regno, false, null);
            p.add(reg);
            p.add(photoRow("e-Mongolia зураг: одоогийнх хэвээр", "Зураг солих", f -> photo[0] = f));
        } else {
            contact = new Field("Холбоо барих хүн", "", me.contact, false, null);
            loc = new Field("Байршил (хаяг)", "", me.location, false, "pin");
            p.add(contact); p.add(loc);
        }
        Field phone = new Field("Утасны дугаар", "8 оронтой дугаар", me.phone, false, "phone").digits(8);
        Field pass = new Field("Шинэ нууц үг", "Солихгүй бол хоосон үлдээнэ", "", true, null);
        p.add(phone); p.add(pass);

        final Field fReg = reg, fContact = contact, fLoc = loc;
        Runnable leave = () -> { startTab = "profile"; show("main"); };
        Runnable submit = () -> {
            String ph = phone.text(), pw = pass.in.value();
            String rg = seeker ? fReg.text().toUpperCase(Locale.ROOT) : null;
            if (name.text().isEmpty()) { name.error("Нэрээ бөглөнө үү"); return; }
            if (seeker) {
                if (!validReg(rg)) { fReg.error("2 үсэг + 8 тоо. Жишээ: УБ12345678"); return; }
            } else {
                for (Field f : new Field[]{fContact, fLoc}) if (f.text().isEmpty()) { f.error("Энэ талбарыг бөглөнө үү"); return; }
            }
            if (!validPhone(ph)) { phone.error("Утасны дугаар 8 оронтой тоо байх ёстой"); return; }
            User other = byPhone(ph);
            if (isAdminPhone(ph) || (other != null && other != me)) { phone.error("Энэ утасны дугаар бүртгэлтэй байна"); return; }
            if (!pw.isEmpty() && pw.length() < 6) { pass.error("Нууц үг 6-аас доошгүй тэмдэгттэй байх ёстой"); return; }

            String newPhoto = null;
            if (photo[0] != null) {
                try { newPhoto = copyPhoto(photo[0]); }
                catch (IOException e) { info("Алдаа", "Зураг хуулж чадсангүй. Өөр зураг сонгоно уу."); return; }
            }
            if (seeker) { me.regno = rg; if (newPhoto != null) me.photo = newPhoto; }
            else { me.contact = fContact.text(); me.location = fLoc.text(); }
            me.name = name.text(); me.phone = ph;
            if (!pw.isEmpty()) { me.salt = UUID.randomUUID().toString(); me.hash = hash(pw, me.salt); }
            if (!save()) return;
            leave.run(); toast("Мэдээлэл амжилттай хадгалагдлаа");
        };
        onEnter(submit, seeker ? new Field[]{name, reg, phone, pass} : new Field[]{name, contact, loc, phone, pass});
        p.add(gap(4)); p.add(button("Хадгалах", PRIMARY, submit));
        p.add(gap(8)); p.add(button("Болих", SURFACE, leave).ghost());

        return screen(header("Профайл засах", leave), page(p, 20, 26), null);
    }

    /* ───────────── Тохиргоо ───────────── */
    static void switchRow(JPanel c, String text, String sub, Switch sw) {
        JPanel r = new JPanel(new BorderLayout(10, 0)) {
            @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        r.setOpaque(false); r.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel tx = vbox(); tx.add(label(text, 14f, Font.BOLD, TEXT)); tx.add(label(sub, 12f, Font.PLAIN, MUTED));
        JPanel right = new JPanel(new GridBagLayout()); right.setOpaque(false); right.add(sw);
        sw.getAccessibleContext().setAccessibleName(text);
        r.add(tx, BorderLayout.CENTER); r.add(right, BorderLayout.EAST);
        c.add(r); c.add(gap(10));
    }
    static JPanel settingsTab() {
        JPanel p = vbox();
        p.add(label("Харагдац", 17f, Font.BOLD, TEXT)); p.add(gap(8));
        Card s = column();
        Switch darkSwitch = new Switch(dark);
        darkSwitch.addActionListener(e -> {
            applyTheme(darkSwitch.isSelected()); saveSettings();
            startTab = "settings"; show("main");
        });
        switchRow(s, "Харанхуй горим", "Сонголт автоматаар хадгалагдана", darkSwitch);
        Switch notify = new Switch(false), sound = new Switch(false);
        notify.setEnabled(false); sound.setEnabled(false);
        switchRow(s, "Мэдэгдэл", "Тун удахгүй", notify);
        switchRow(s, "Дуу чимээ", "Тун удахгүй", sound);
        p.add(s); p.add(gap(18));

        if (DEV_MODE) {
            p.add(label("Хөгжүүлэлтийн явц", 17f, Font.BOLD, TEXT)); p.add(gap(8));
            Card r = column();
            String[] n = {"Нэвтрэх", "Бүртгүүлэх", "Аппын журам", "Админ самбар", "Профайл", "Нүүр хуудас", "Тохиргоо"};
            int[] v = {100, 100, 100, 100, 100, 80, 40};
            for (int i = 0; i < n.length; i++) r.add(new Bar(n[i], v[i]));
            p.add(r); p.add(gap(18));
        }
        p.add(label("Аппын журам", 17f, Font.BOLD, TEXT)); p.add(gap(8));
        p.add(termsCard(TERMS + "\n\n" + APP + " v1.1 beta")); p.add(gap(18));
        RoundButton out = button("Бүртгэлээс гарах", RED, CareerExplorer::askLogout);
        out.setIcon(new Ico("exit", 18, Color.WHITE)); out.setIconTextGap(8);
        p.add(out);
        return screen(header("Тохиргоо", null), page(p, 16, 18), null);
    }

    /* ───────────── Админ ───────────── */
    static JPanel adminPanel() {
        JPanel p = vbox();
        Card ac = new Card(); ac.setLayout(new BorderLayout(12, 0));
        ac.add(new Avatar(null, adminName, 52, PRIMARY), BorderLayout.WEST);
        JPanel at = vbox();
        at.add(label("Сайн байна уу, " + adminName + "!", 17f, Font.BOLD, TEXT));
        at.add(label("Админ эрхээр нэвтэрсэн", 12f, Font.PLAIN, MUTED));
        StringBuilder an = new StringBuilder(); for (String[] a : ADMINS) an.append(an.length() == 0 ? "" : ", ").append(a[2]);
        at.add(label("Админууд: " + an, 12f, Font.PLAIN, MUTED));
        ac.add(at, BorderLayout.CENTER);
        p.add(ac); p.add(gap(12));
        int seekers = 0, orgs = 0, banned = 0;
        for (User u : users) { if (u.role.equals("seeker")) seekers++; else orgs++; if (u.banned) banned++; }
        String[][] st = {{"" + seekers, "Ажил хайгч"}, {"" + orgs, "Байгууллага"}, {"" + banned, "Хар жагсаалт"}};
        Card[] stats = new Card[3];
        for (int i = 0; i < 3; i++) {
            stats[i] = column();
            stats[i].add(label(st[i][0], 26f, Font.BOLD, i == 2 ? RED : dark ? new Color(0xB4ABFF) : PRIMARY));
            stats[i].add(label(st[i][1], 12f, Font.PLAIN, MUTED));
        }
        p.add(grid(3, stats)); p.add(gap(16));

        Field search = new Field("Хэрэглэгч хайх", "Нэр эсвэл утас…", adminQuery, false, "search");
        p.add(search);
        String[] filterNames = {"Бүгд", "Хайгч", "Байгууллага", "Хориотой"};
        RoundButton[] filters = new RoundButton[4];
        JPanel list = vbox();
        Runnable refresh = () -> {
            adminQuery = search.text();
            for (int i = 0; i < 4; i++) {
                if (i == adminFilter) filters[i].style(PRIMARY, Color.WHITE).outline = null;
                else filters[i].ghost();
            }
            fillAdmin(list);
        };
        for (int i = 0; i < 4; i++) {
            final int k = i;
            filters[i] = small(filterNames[i], SURFACE, () -> { adminFilter = k; refresh.run(); });
        }
        p.add(grid(4, filters)); p.add(gap(12)); p.add(list);
        onChange(search.in, refresh);
        refresh.run();

        RoundButton out = button("Гарах", SURFACE, () -> { adminQuery = ""; adminFilter = 0; askLogout(); }).ghost();
        JPanel bottom = new JPanel(new BorderLayout()); bottom.setBackground(SURFACE);
        bottom.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(1, 0, 0, 0, LINE), new EmptyBorder(10, 18, 12, 18)));
        bottom.add(out);
        return screen(header("Админ самбар", null), page(p, 16, 18), bottom);
    }

    static String adminQuery = "";
    static int adminFilter = 0;

    static void fillAdmin(JPanel list) {
        list.removeAll();
        int n = 0;
        String q = adminQuery.toLowerCase(Locale.ROOT);
        for (User u : users) {
            boolean org = u.role.equals("org");
            if ((adminFilter == 1 && org) || (adminFilter == 2 && !org) || (adminFilter == 3 && !u.banned)) continue;
            if (!(u.name + " " + u.phone).toLowerCase(Locale.ROOT).contains(q)) continue;
            Card c = new Card(); c.setLayout(new BorderLayout(12, 10));
            c.add(new Avatar(u.photo, u.name, 44, PALETTE[n++ % PALETTE.length]), BorderLayout.WEST);
            JPanel tx = vbox();
            tx.add(label(u.name, 14f, Font.BOLD, TEXT));
            tx.add(label((org ? "Байгууллага" : "Ажил хайгч") + " · " + u.phone, 12f, Font.PLAIN, MUTED));
            if (u.banned) tx.add(label("Хар жагсаалтад байна", 12f, Font.BOLD, RED));
            c.add(tx, BorderLayout.CENTER);
            RoundButton ban = small(u.banned ? "Хоригоос гаргах" : "Хориглох", u.banned ? GREEN : SURFACE, () -> {
                if (!u.banned && !confirm("Хориглох уу?", "\"" + u.name + "\" нэвтрэх боломжгүй болно.", "Хориглох", RED)) return;
                u.banned = !u.banned;
                if (!save()) u.banned = !u.banned;
                show("admin");
            });
            if (!u.banned) ban.ghost();
            RoundButton del = small("Устгах", SURFACE, () -> {
                if (confirm("Устгах уу?", "\"" + u.name + "\"-г бүр мөсөн устгана. Буцаах боломжгүй.", "Устгах", RED)) {
                    int at = users.indexOf(u);
                    users.remove(u);
                    if (!save()) users.add(at, u);
                    show("admin");
                }
            }).ghost();
            del.style(SURFACE, RED);
            c.add(grid(2, ban, del), BorderLayout.SOUTH);
            list.add(c); list.add(gap(8));
        }
        if (n == 0) list.add(label("Тохирох хэрэглэгч алга.", 13f, Font.PLAIN, MUTED));
        list.revalidate(); list.repaint();
    }
}