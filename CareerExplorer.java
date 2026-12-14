import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FileDialog;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Frame;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.CubicCurve2D;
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
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Serializable;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.imageio.ImageIO;
import javax.swing.AbstractAction;
import javax.swing.AbstractButton;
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
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;


/**
 * CareerExplorer v2.0 — бүрэн шинэ дизайн.
 *  • Шинэ өнгө: элсэн цайвар дэвсгэр + гүн хөх "бэх" өнгө + сонгож болох үндсэн өнгө (4 сонголт)
 *  • Шинэ арын зураг: хөдөлгөөнт газрын зургийн (топографи) шугамууд, замын цэгүүд
 *  • Том цонх → харанхуй хажуугийн цэс; жижиг цонх → хөвөгч доод цэс
 *  • Админд: Самбар / Хэрэглэгчид / Тохиргоо табууд, CSV гаргах, түр нууц үг үүсгэх
 *  • Хэрэглэгчид: "Хадгалсан" жагсаалт (♥), профайлын бүрдэл
 */
@SuppressWarnings("serial")
public class CareerExplorer {

    static final String APP = "CareerExplorer", VERSION = "v2.2 beta (MySQL)";

    /** Аппын хавтас (CareerExplorer.java байгаа газар). VS Code-ийн Run товч, PowerShell аль алинаас
     *  ажиллуулсан ч тохиргоо, зураг, драйвер нэг хавтаснаас уншигдана. */
    static final File HOME = findHome();
    static File findHome() {
        File cwd = new File(System.getProperty("user.dir")).getAbsoluteFile();
        if (new File(cwd, "CareerExplorer.java").exists()) return cwd;
        File sub = new File(cwd, "Career-explorer");
        if (new File(sub, "CareerExplorer.java").exists()) return sub;
        try {
            File loc = new File(CareerExplorer.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            for (File d = loc; d != null; d = d.getParentFile()) if (new File(d, "CareerExplorer.java").exists()) return d;
        } catch (Exception ignored) { }
        return cwd;
    }
    static File appFile(String name) { File f = new File(name); return f.isAbsolute() ? f : new File(HOME, name); }

    /** Анхны админууд (утас, нууц үг, нэр): admins хүснэгт хоосон үед л нэмэгдэнэ. */
    static final String[][] DEFAULT_ADMINS = {
        {"90028299", "12345678", "Vanya"},
        {"95558748", "10203040", "Chingun"}};
    static class Admin { int id; String name, phone, salt, hash; }
    static List<Admin> admins = new ArrayList<>();
    static boolean isAdmin;
    static String adminName = "";
    static int adminId;
    static boolean isAdminPhone(String ph) { for (Admin a : admins) if (a.phone.equals(ph)) return true; return false; }

    static final boolean DEV_MODE = true;

    /** Энэ өргөнөөс дээш бол хажуугийн цэстэй "компьютерийн" зохион байгуулалт. */
    static final int WIDE = 900, SIDE_W = 256;

    /* ───────────── Өнгөний сэдэв ───────────── */
    static final Color INK = new Color(0x0E1B33), LIME = new Color(0xC6F36B), CORAL = new Color(0xF0643C),
            RED = new Color(0xE5484D), GREEN = new Color(0x12A150), AMBER = new Color(0xF5A524),
            BLUE = new Color(0x3B6FF5), VIOLET = new Color(0x7C5CF0), SLATE = new Color(0x8A94A6);
    /** Хэрэглэгч сонгох үндсэн өнгөнүүд: түлхүүр, нэр, өнгө. */
    static final String[][] ACCENTS = {{"teal", "Ногоон цэнхэр", "0D9488"}, {"blue", "Хөх", "3B6FF5"},
                                       {"violet", "Нил ягаан", "7C5CF0"}, {"coral", "Улбар шар", "EA580C"}};
    static String accent = "teal";
    static Color PRIMARY, BG, SURFACE, FIELD, TEXT, MUTED, LINE, SOFT, ON_SOFT, INK_BG;
    static boolean dark;

    static Color accentColor(String key) {
        for (String[] a : ACCENTS) if (a[0].equals(key)) return new Color(Integer.parseInt(a[2], 16));
        return new Color(0x0D9488);
    }
    static String accentName(String key) { for (String[] a : ACCENTS) if (a[0].equals(key)) return a[1]; return ACCENTS[0][1]; }
    static void applyTheme(boolean d, String acc) {
        dark = d; accent = acc; PRIMARY = accentColor(acc);
        BG      = new Color(d ? 0x0A101C : 0xF4F2EC);
        SURFACE = new Color(d ? 0x121A2B : 0xFFFFFF);
        FIELD   = new Color(d ? 0x182236 : 0xF5F4F0);
        TEXT    = new Color(d ? 0xE9EDF5 : 0x14213D);
        MUTED   = new Color(d ? 0x8E9AB2 : 0x667085);
        LINE    = new Color(d ? 0x223049 : 0xE7E3DA);
        SOFT    = mix(SURFACE, PRIMARY, d ? 0.22f : 0.11f);
        ON_SOFT = d ? mix(PRIMARY, Color.WHITE, 0.42f) : shade(PRIMARY, 0.82f);
        INK_BG  = d ? new Color(0x0C1629) : INK;
    }
    static int clamp255(double v) { return (int) Math.max(0, Math.min(255, Math.round(v))); }
    static Color mix(Color a, Color b, float t) {
        return new Color(clamp255(a.getRed() + (b.getRed() - a.getRed()) * t), clamp255(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                         clamp255(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }
    static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), a); }
    static Color shade(Color c, float f) { return new Color(clamp255(c.getRed() * f), clamp255(c.getGreen() * f), clamp255(c.getBlue() * f)); }
    static Color pal(int i) { Color[] p = {PRIMARY, CORAL, BLUE, VIOLET, AMBER, GREEN}; return p[Math.floorMod(i, p.length)]; }
    static final Color W(int a) { return new Color(255, 255, 255, a); }

    /* ───────────── Тохиргоо (сэдэв + цонхны хэмжээ) ───────────── */
    static final File SETTINGS = appFile("careerexplorer_settings.properties");
    static final Properties settings = new Properties();
    static void loadSettings() {
        if (SETTINGS.exists()) try (InputStream in = new FileInputStream(SETTINGS)) { settings.load(in); }
        catch (IOException | IllegalArgumentException e) { e.printStackTrace(); }
        applyTheme(Boolean.parseBoolean(settings.getProperty("dark", "false")), settings.getProperty("accent", "teal"));
    }
    static void saveSettings() {
        settings.setProperty("dark", String.valueOf(dark)); settings.setProperty("accent", accent);
        try (OutputStream out = new FileOutputStream(SETTINGS)) { settings.store(out, APP); }
        catch (IOException e) { e.printStackTrace(); }
    }
    static int intSetting(String k, int def) {
        try { return Integer.parseInt(settings.getProperty(k, "" + def)); } catch (NumberFormatException e) { return def; }
    }
    static void saveWindow() {
        if (frame == null) return;
        boolean max = (frame.getExtendedState() & Frame.MAXIMIZED_BOTH) != 0;
        settings.setProperty("max", String.valueOf(max));
        if (!max) { settings.setProperty("w", "" + frame.getWidth()); settings.setProperty("h", "" + frame.getHeight()); }
        saveSettings();
    }

    static Font F = new Font("Segoe UI", Font.PLAIN, 14);
    static Font font(int style, float size) { return F.deriveFont(style, size); }

    /* ───────────── Өгөгдөл ─────────────
     * Бүх өгөгдөл MySQL-д хадгалагдана. users жагсаалт нь өгөгдлийн сангаас уншсан санах ой дахь хуулбар
     * бөгөөд дэлгэц солигдох бүрт (show) дахин уншигдана. */
    static class User implements Serializable {
        private static final long serialVersionUID = 3L;   // хуучин .dat файлыг уншихад хэрэгтэй
        String role, name, phone, regno, photo, contact, location, salt, hash;
        boolean banned, termsOk;
        ArrayList<String> saved;            // зөвхөн хуучин .dat файлаас шилжүүлэхэд
        transient int id;                   // users.user_id
        transient Set<Integer> savedIds;    // saved_users
        transient Integer interestId;       // ажил хайгчийн сонирхож буй мэргэжил
        transient Integer professionId;     // байгууллагын туршилт явуулдаг мэргэжил
        transient int slots = 1;            // байгууллагын туршилтын суудал
    }
    static final File LEGACY = appFile("careerexplorer_users.dat"), PHOTOS = appFile("photos");
    static List<User> users = new ArrayList<>();
    static User me;
    static String startTab = "home", adminTab = "dash";

    static String hash(String pass, String salt) {
        try {
            byte[] d = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(new PBEKeySpec(pass.toCharArray(), salt.getBytes("UTF-8"), 65000, 256)).getEncoded();
            StringBuilder s = new StringBuilder();
            for (byte b : d) s.append(String.format("%02x", b));
            return s.toString();
        } catch (Exception e) { throw new RuntimeException(e); }
    }
    static String newSalt() { return UUID.randomUUID().toString(); }
    static String copyPhoto(File src) throws IOException {
        Files.createDirectories(PHOTOS.toPath());
        String name = System.currentTimeMillis() + "_" + src.getName();
        Files.copy(src.toPath(), PHOTOS.toPath().resolve(name));
        return "photos" + File.separator + name;   
    }
    static User byPhone(String ph) { for (User u : users) if (u.phone.equals(ph)) return u; return null; }
    static User byId(int id) { for (User u : users) if (u.id == id) return u; return null; }

    static boolean validPhone(String ph) { return ph.matches("\\d{8}"); }
    static boolean validReg(String r) { return r.matches("[А-ЯӨҮЁA-Z]{2}\\d{8}"); }

    static final String[][] DEMO_ORGS = {
        {"Алтан Булаг Кафе", "Сарнай", "Сүхбаатар дүүрэг, 1-р хороо", "99110001"},
        {"Гоё Дизайн Студио", "Тэмүүлэн", "Хан-Уул дүүрэг, Зайсан", "99110002"},
        {"Монгол Тех ХХК", "Бат-Эрдэнэ", "Сүхбаатар дүүрэг, Төв талбай", "99110003"},
        {"Хөх Тэнгэр Ферм", "Алтанцэцэг", "Төв аймаг, Зуунмод", "99110004"},
        {"Ирээдүй Сургалтын Төв", "Мөнхбат", "Баянзүрх дүүрэг, 13-р хороолол", "99110005"}};
    static final String[][] DEMO_PEOPLE = {
        {"Билгүүн", "УБ90010101", "99220001"}, {"Сарангэрэл", "ЧЭ95020202", "99220002"},
        {"Төгөлдөр", "УВ98030303", "99220003"}, {"Оюунчимэг", "ЖА00040404", "99220004"},
        {"Ганзориг", "ДА02050505", "99220005"}};

    /* ───────────── MySQL өгөгдлийн сан ─────────────
     * Ажиллуулахад MySQL Connector/J (mysql-connector-j-*.jar) хэрэгтэй:
     *   javac -encoding UTF-8 -d build CareerExplorer.java
     *   java -cp "build;lib/*" CareerExplorer          (Windows)
     *   java -cp "build:lib/*" CareerExplorer          (macOS / Linux)
     * Өгөгдлийн сан, хүснэгтүүд байхгүй бол апп өөрөө үүсгэнэ. */
    static class Db {
        static final File CONF = appFile("careerexplorer_db.properties");
        static String host = "localhost", port = "3306", name = "careerexplorer_db", user = "root", pass = "";
        static Connection con;

        static final String[] SCHEMA = {
            "CREATE TABLE IF NOT EXISTS admins ("
          + " admin_id INT AUTO_INCREMENT PRIMARY KEY,"
          + " name VARCHAR(100) NOT NULL,"
          + " phone CHAR(8) NOT NULL UNIQUE,"
          + " password_salt VARCHAR(36) NOT NULL,"
          + " password_hash CHAR(64) NOT NULL,"
          + " created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP"
          + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",

            "CREATE TABLE IF NOT EXISTS users ("
          + " user_id INT AUTO_INCREMENT PRIMARY KEY,"
          + " role ENUM('seeker','org') NOT NULL,"
          + " name VARCHAR(100) NOT NULL,"
          + " phone CHAR(8) NOT NULL UNIQUE,"
          + " password_salt VARCHAR(36) NOT NULL,"
          + " password_hash CHAR(64) NOT NULL,"
          + " photo_path VARCHAR(255) NULL,"
          + " terms_accepted BOOLEAN NOT NULL DEFAULT FALSE,"
          + " is_banned BOOLEAN NOT NULL DEFAULT FALSE,"
          + " created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP"
          + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",

            "CREATE TABLE IF NOT EXISTS seekers ("
          + " user_id INT PRIMARY KEY,"
          + " regno VARCHAR(10) NOT NULL,"
          + " FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE"
          + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",

            "CREATE TABLE IF NOT EXISTS organizations ("
          + " user_id INT PRIMARY KEY,"
          + " contact_person VARCHAR(100) NOT NULL,"
          + " location VARCHAR(255) NOT NULL,"
          + " FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE"
          + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",

            "CREATE TABLE IF NOT EXISTS saved_users ("
          + " user_id INT NOT NULL,"
          + " saved_user_id INT NOT NULL,"
          + " created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,"
          + " PRIMARY KEY (user_id, saved_user_id),"
          + " FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,"
          + " FOREIGN KEY (saved_user_id) REFERENCES users (user_id) ON DELETE CASCADE"
          + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",

            "CREATE TABLE IF NOT EXISTS professions ("
          + " profession_id INT AUTO_INCREMENT PRIMARY KEY,"
          + " name VARCHAR(100) NOT NULL UNIQUE,"
          + " category VARCHAR(60) NOT NULL DEFAULT ''"
          + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",

            "CREATE TABLE IF NOT EXISTS trials ("
          + " trial_id INT AUTO_INCREMENT PRIMARY KEY,"
          + " seeker_id INT NOT NULL,"
          + " org_id INT NOT NULL,"
          + " profession_id INT NULL,"
          + " trial_date DATE NOT NULL,"
          + " status ENUM('requested','accepted','completed','cancelled') NOT NULL DEFAULT 'requested',"
          + " rating TINYINT NULL,"
          + " hired BOOLEAN NOT NULL DEFAULT FALSE,"
          + " created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,"
          + " INDEX idx_trials_date (trial_date),"
          + " FOREIGN KEY (seeker_id) REFERENCES users (user_id) ON DELETE CASCADE,"
          + " FOREIGN KEY (org_id) REFERENCES users (user_id) ON DELETE CASCADE,"
          + " FOREIGN KEY (profession_id) REFERENCES professions (profession_id) ON DELETE SET NULL"
          + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",

            "CREATE TABLE IF NOT EXISTS news ("
          + " news_id INT AUTO_INCREMENT PRIMARY KEY,"
          + " title VARCHAR(150) NOT NULL,"
          + " body TEXT NOT NULL,"
          + " audience ENUM('all','seeker','org') NOT NULL DEFAULT 'all',"
          + " admin_id INT NULL,"
          + " created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,"
          + " FOREIGN KEY (admin_id) REFERENCES admins (admin_id) ON DELETE SET NULL"
          + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"
        };
        /** Хуучин хүснэгтэд шинэ багана нэмнэ (байхгүй бол л). */
        static void addColumn(Statement st, String table, String col, String ddl, String fk) throws SQLException {
            try (ResultSet r = st.executeQuery("SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE()"
                    + " AND TABLE_NAME = '" + table + "' AND COLUMN_NAME = '" + col + "'")) {
                r.next(); if (r.getInt(1) > 0) return;
            }
            st.execute("ALTER TABLE " + table + " ADD COLUMN " + ddl);
            if (fk != null) st.execute("ALTER TABLE " + table + " ADD " + fk);
        }

        static void loadConf() {
            Properties p = new Properties();
            if (CONF.exists()) try (InputStream in = new FileInputStream(CONF)) { p.load(in); }
            catch (IOException | IllegalArgumentException e) { e.printStackTrace(); }
            host = p.getProperty("host", host); port = p.getProperty("port", port); name = p.getProperty("database", name);
            user = p.getProperty("user", user); pass = p.getProperty("password", pass);
        }
        static void saveConf() {
            Properties p = new Properties();
            p.setProperty("host", host); p.setProperty("port", port); p.setProperty("database", name);
            p.setProperty("user", user); p.setProperty("password", pass);
            try (OutputStream out = new FileOutputStream(CONF)) { p.store(out, APP + " - MySQL connection"); }
            catch (IOException e) { e.printStackTrace(); }
        }
        static Boolean driverOk;
        /** MySQL драйвер: classpath-д байвал түүнийг, үгүй бол аппын lib хавтас дахь mysql-connector-j-*.jar-ыг өөрөө ачаална. */
        static boolean driverFound() {
            if (driverOk != null) return driverOk;
            try { Class.forName("com.mysql.cj.jdbc.Driver"); return driverOk = true; } catch (ClassNotFoundException ignored) { }
            File[] jars = appFile("lib").listFiles((d, n) -> n.toLowerCase(Locale.ROOT).startsWith("mysql-connector") && n.toLowerCase(Locale.ROOT).endsWith(".jar"));
            if (jars != null) for (File jar : jars) {
                try {
                    java.net.URLClassLoader cl = new java.net.URLClassLoader(new java.net.URL[]{jar.toURI().toURL()}, CareerExplorer.class.getClassLoader());
                    java.sql.Driver d = (java.sql.Driver) Class.forName("com.mysql.cj.jdbc.Driver", true, cl).getDeclaredConstructor().newInstance();
                    DriverManager.registerDriver(new DriverShim(d));
                    return driverOk = true;
                } catch (Exception | LinkageError e) { e.printStackTrace(); }
            }
            return driverOk = false;
        }
        /** DriverManager нь өөр ClassLoader-ийн драйверийг шууд хүлээж авдаггүй тул ороож бүртгэнэ. */
        static class DriverShim implements java.sql.Driver {
            final java.sql.Driver d;
            DriverShim(java.sql.Driver d) { this.d = d; }
            @Override public Connection connect(String url, Properties info) throws SQLException { return d.connect(url, info); }
            @Override public boolean acceptsURL(String url) throws SQLException { return d.acceptsURL(url); }
            @Override public java.sql.DriverPropertyInfo[] getPropertyInfo(String url, Properties info) throws SQLException { return d.getPropertyInfo(url, info); }
            @Override public int getMajorVersion() { return d.getMajorVersion(); }
            @Override public int getMinorVersion() { return d.getMinorVersion(); }
            @Override public boolean jdbcCompliant() { return d.jdbcCompliant(); }
            @Override public java.util.logging.Logger getParentLogger() throws java.sql.SQLFeatureNotSupportedException { return d.getParentLogger(); }
        }
        static String describe() { return user + "@" + host + ":" + port + "/" + name; }
        static void close() { if (con != null) try { con.close(); } catch (SQLException ignored) { } con = null; }

        /** Холбогдоод өгөгдлийн сан, хүснэгтүүдийг (байхгүй бол) үүсгэнэ. */
        static String url(String db) {
            return "jdbc:mysql://" + host + ":" + port + "/" + db + "?useUnicode=true&characterEncoding=UTF-8"
                 + "&useSSL=false&allowPublicKeyRetrieval=true&connectTimeout=5000";
        }
        static void connect() throws SQLException {
            close();
            // 1) Сервертэй холбогдож өгөгдлийн санг (байхгүй бол) үүсгэнэ
            try (Connection c0 = DriverManager.getConnection(url(""), user, pass); Statement st = c0.createStatement()) {
                st.execute("CREATE DATABASE IF NOT EXISTS `" + name + "` CHARACTER SET utf8mb4");
            }
            // 2) Тухайн өгөгдлийн сан руу шууд холбогдож, хүснэгтүүдийг (байхгүй бол) үүсгэнэ
            Connection c = DriverManager.getConnection(url(name), user, pass);
            try (Statement st = c.createStatement()) {
                st.execute("USE `" + name + "`");
                for (String sql : SCHEMA) st.execute(sql);
                addColumn(st, "seekers", "interest_id", "interest_id INT NULL",
                        "CONSTRAINT fk_seekers_interest FOREIGN KEY (interest_id) REFERENCES professions (profession_id) ON DELETE SET NULL");
                addColumn(st, "organizations", "profession_id", "profession_id INT NULL",
                        "CONSTRAINT fk_org_profession FOREIGN KEY (profession_id) REFERENCES professions (profession_id) ON DELETE SET NULL");
                addColumn(st, "organizations", "slots", "slots INT NOT NULL DEFAULT 1", null);
            } catch (SQLException e) { c.close(); throw e; }
            con = c;
        }
        static Connection c() throws SQLException {
            if (con == null || !con.isValid(2)) connect();
            return con;
        }
        /** MySQL-ийн алдааг ойлгомжтой мессеж болгоно. */
        static String explain(SQLException e) {
            String st = e.getSQLState() == null ? "" : e.getSQLState();
            if (st.startsWith("08")) return "MySQL сервертэй холбогдож чадсангүй (" + host + ":" + port + ").\n"
                    + "MySQL Server ажиллаж байгаа эсэхийг шалгана уу (Windows: Services → MySQL80 → Start).";
            switch (e.getErrorCode()) {
                case 1045: return "MySQL-ийн хэрэглэгчийн нэр эсвэл нууц үг буруу байна.";
                case 1044: case 1142: return "Энэ MySQL хэрэглэгчид өгөгдлийн сан үүсгэх эрх хүрэхгүй байна.";
                case 1062: return "Энэ утасны дугаар бүртгэлтэй байна.";
                default: return e.getMessage();
            }
        }
        static int count(String table) throws SQLException {
            try (Statement st = c().createStatement(); ResultSet r = st.executeQuery("SELECT COUNT(*) FROM " + table)) { r.next(); return r.getInt(1); }
        }

        static List<User> loadUsers() throws SQLException {
            List<User> list = new ArrayList<>(); Map<Integer, User> map = new HashMap<>();
            try (Statement st = c().createStatement();
                 ResultSet r = st.executeQuery("SELECT u.user_id, u.role, u.name, u.phone, u.password_salt, u.password_hash, u.photo_path,"
                         + " u.terms_accepted, u.is_banned, s.regno, o.contact_person, o.location, s.interest_id, o.profession_id, o.slots"
                         + " FROM users u LEFT JOIN seekers s ON s.user_id = u.user_id"
                         + " LEFT JOIN organizations o ON o.user_id = u.user_id ORDER BY u.user_id")) {
                while (r.next()) {
                    User u = new User();
                    u.id = r.getInt(1); u.role = r.getString(2); u.name = r.getString(3); u.phone = r.getString(4);
                    u.salt = r.getString(5); u.hash = r.getString(6); u.photo = r.getString(7);
                    u.termsOk = r.getBoolean(8); u.banned = r.getBoolean(9);
                    u.regno = r.getString(10); u.contact = r.getString(11); u.location = r.getString(12);
                    int v = r.getInt(13); u.interestId = r.wasNull() ? null : v;
                    v = r.getInt(14); u.professionId = r.wasNull() ? null : v;
                    v = r.getInt(15); u.slots = r.wasNull() ? 1 : v;
                    u.savedIds = new LinkedHashSet<>();
                    list.add(u); map.put(u.id, u);
                }
            }
            try (Statement st = c().createStatement();
                 ResultSet r = st.executeQuery("SELECT user_id, saved_user_id FROM saved_users ORDER BY created_at")) {
                while (r.next()) { User u = map.get(r.getInt(1)); if (u != null) u.savedIds.add(r.getInt(2)); }
            }
            return list;
        }
        static List<Admin> loadAdmins() throws SQLException {
            List<Admin> list = new ArrayList<>();
            try (Statement st = c().createStatement();
                 ResultSet r = st.executeQuery("SELECT admin_id, name, phone, password_salt, password_hash FROM admins ORDER BY admin_id")) {
                while (r.next()) {
                    Admin a = new Admin(); a.id = r.getInt(1); a.name = r.getString(2); a.phone = r.getString(3);
                    a.salt = r.getString(4); a.hash = r.getString(5); list.add(a);
                }
            }
            return list;
        }

        /** users мөр + seekers/organizations мөрийг нэмнэ (гүйлгээгүй). u.id-г бөглөнө. */
        static void insertRaw(Connection c, User u) throws SQLException {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO users (role, name, phone, password_salt, password_hash, photo_path, terms_accepted, is_banned) VALUES (?,?,?,?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, u.role); ps.setString(2, u.name); ps.setString(3, u.phone);
                ps.setString(4, u.salt); ps.setString(5, u.hash); ps.setString(6, u.photo);
                ps.setBoolean(7, u.termsOk); ps.setBoolean(8, u.banned);
                ps.executeUpdate();
                try (ResultSet k = ps.getGeneratedKeys()) { k.next(); u.id = k.getInt(1); }
            }
            writeDetails(c, u);
        }
        static void writeDetails(Connection c, User u) throws SQLException {
            if ("seeker".equals(u.role)) {
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO seekers (user_id, regno, interest_id) VALUES (?, ?, ?)"
                      + " ON DUPLICATE KEY UPDATE regno = VALUES(regno), interest_id = VALUES(interest_id)")) {
                    bind(ps, u.id, u.regno == null ? "" : u.regno, u.interestId); ps.executeUpdate();
                }
            } else {
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO organizations (user_id, contact_person, location, profession_id, slots) VALUES (?, ?, ?, ?, ?)"
                      + " ON DUPLICATE KEY UPDATE contact_person = VALUES(contact_person), location = VALUES(location),"
                      + " profession_id = VALUES(profession_id), slots = VALUES(slots)")) {
                    bind(ps, u.id, u.contact == null ? "" : u.contact, u.location == null ? "" : u.location, u.professionId, Math.max(1, u.slots));
                    ps.executeUpdate();
                }
            }
        }
        interface Tx { void run(Connection c) throws SQLException; }
        /** Олон мөрийн өөрчлөлтийг нэг гүйлгээнд хийнэ: бүгд амжилттай эсвэл юу ч өөрчлөгдөхгүй. */
        static void tx(Tx t) throws SQLException {
            Connection c = c(); c.setAutoCommit(false);
            try { t.run(c); c.commit(); }
            catch (SQLException e) { c.rollback(); throw e; }
            finally { c.setAutoCommit(true); }
        }
        static void insertUser(User u) throws SQLException { tx(c -> insertRaw(c, u)); }
        static void updateUser(User u) throws SQLException {
            tx(c -> {
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE users SET name = ?, phone = ?, password_salt = ?, password_hash = ?, photo_path = ? WHERE user_id = ?")) {
                    ps.setString(1, u.name); ps.setString(2, u.phone); ps.setString(3, u.salt); ps.setString(4, u.hash);
                    ps.setString(5, u.photo); ps.setInt(6, u.id); ps.executeUpdate();
                }
                writeDetails(c, u);
            });
        }
        static void bind(PreparedStatement ps, Object... args) throws SQLException {
            for (int i = 0; i < args.length; i++) {
                Object a = args[i];
                if (a == null) ps.setNull(i + 1, java.sql.Types.NULL);
                else if (a instanceof LocalDate) ps.setDate(i + 1, java.sql.Date.valueOf((LocalDate) a));
                else if (a instanceof LocalDateTime) ps.setTimestamp(i + 1, java.sql.Timestamp.valueOf((LocalDateTime) a));
                else ps.setObject(i + 1, a);
            }
        }
        static void exec(String sql, Object... args) throws SQLException {
            try (PreparedStatement ps = c().prepareStatement(sql)) { bind(ps, args); ps.executeUpdate(); }
        }
        /** SELECT-ийн мөрүүдийг Object[] болгон буцаана. */
        static List<Object[]> rows(String sql, Object... args) throws SQLException {
            List<Object[]> out = new ArrayList<>();
            try (PreparedStatement ps = c().prepareStatement(sql)) {
                bind(ps, args);
                try (ResultSet r = ps.executeQuery()) {
                    int n = r.getMetaData().getColumnCount();
                    while (r.next()) { Object[] row = new Object[n]; for (int i = 0; i < n; i++) row[i] = r.getObject(i + 1); out.add(row); }
                }
            }
            return out;
        }
        static void setTerms(int id, boolean ok) throws SQLException { exec("UPDATE users SET terms_accepted = ? WHERE user_id = ?", ok, id); }
        static void setBanned(int id, boolean b) throws SQLException { exec("UPDATE users SET is_banned = ? WHERE user_id = ?", b, id); }
        static void setPassword(int id, String salt, String h) throws SQLException {
            exec("UPDATE users SET password_salt = ?, password_hash = ? WHERE user_id = ?", salt, h, id);
        }
        static void deleteUser(int id) throws SQLException { exec("DELETE FROM users WHERE user_id = ?", id); }
        static void setSaved(int owner, int target, boolean on) throws SQLException {
            if (on) exec("INSERT IGNORE INTO saved_users (user_id, saved_user_id) VALUES (?, ?)", owner, target);
            else exec("DELETE FROM saved_users WHERE user_id = ? AND saved_user_id = ?", owner, target);
        }
        static boolean phoneTaken(String ph) throws SQLException {
            try (PreparedStatement ps = c().prepareStatement(
                    "SELECT (SELECT COUNT(*) FROM users WHERE phone = ?) + (SELECT COUNT(*) FROM admins WHERE phone = ?)")) {
                ps.setString(1, ph); ps.setString(2, ph);
                try (ResultSet r = ps.executeQuery()) { r.next(); return r.getInt(1) > 0; }
            }
        }
        /** Админ байхгүй бол анхны хоёр админыг нэмнэ. */
        static void seedAdmins() throws SQLException {
            if (count("admins") > 0) return;
            for (String[] a : DEFAULT_ADMINS) {
                String salt = newSalt();
                exec("INSERT INTO admins (name, phone, password_salt, password_hash) VALUES (?, ?, ?, ?)", a[2], a[0], salt, hash(a[1], salt));
            }
        }
        /** Байхгүй жишээ хэрэглэгчдийг нэмнэ (нууц үг 123456). Нэмсэн тоог буцаана. */
        static int seedDemo() throws SQLException {
            int[] n = {0};
            tx(c -> {
                for (String[] o : DEMO_ORGS) if (!phoneTaken(o[3])) {
                    User u = new User(); u.role = "org"; u.name = o[0]; u.contact = o[1]; u.location = o[2]; u.phone = o[3];
                    u.salt = newSalt(); u.hash = hash("123456", u.salt); insertRaw(c, u); n[0]++;
                }
                for (String[] s : DEMO_PEOPLE) if (!phoneTaken(s[2])) {
                    User u = new User(); u.role = "seeker"; u.name = s[0]; u.regno = s[1]; u.phone = s[2];
                    u.salt = newSalt(); u.hash = hash("123456", u.salt); insertRaw(c, u); n[0]++;
                }
            });
            return n[0];
        }
        /** Хуучин careerexplorer_users.dat файлыг (users хүснэгт хоосон бол) MySQL руу нэг удаа шилжүүлнэ. */
        @SuppressWarnings("unchecked")
        static int importLegacy() throws SQLException {
            if (!LEGACY.exists() || count("users") > 0) return 0;
            List<User> old;
            try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(LEGACY))) { old = (List<User>) in.readObject(); }
            catch (Exception e) { e.printStackTrace(); return 0; }
            Map<String, Integer> idByPhone = new HashMap<>();
            int[] n = {0};
            tx(c -> {
                for (User u : old) {
                    if (u.phone == null || idByPhone.containsKey(u.phone) || phoneTaken(u.phone)) continue;
                    insertRaw(c, u); idByPhone.put(u.phone, u.id); n[0]++;
                }
                for (User u : old) if (u.saved != null && idByPhone.containsKey(u.phone))
                    for (String ph : u.saved) {
                        Integer t = idByPhone.get(ph);
                        if (t != null && t != u.id) try (PreparedStatement ps = c.prepareStatement("INSERT IGNORE INTO saved_users (user_id, saved_user_id) VALUES (?, ?)")) {
                            ps.setInt(1, u.id); ps.setInt(2, t); ps.executeUpdate();
                        }
                    }
            });
            LEGACY.renameTo(new File(LEGACY.getPath() + ".imported"));
            return n[0];
        }

        /* ── Мэргэжил, туршилт, мэдээ ── */
        static List<Prof> loadProfs() throws SQLException {
            List<Prof> list = new ArrayList<>();
            for (Object[] r : rows("SELECT profession_id, name, category FROM professions ORDER BY name")) {
                Prof p = new Prof(); p.id = ((Number) r[0]).intValue(); p.name = (String) r[1]; p.category = (String) r[2]; list.add(p);
            }
            return list;
        }
        static List<Trial> loadTrials(String where, Object... args) throws SQLException {
            List<Trial> list = new ArrayList<>();
            String sql = "SELECT t.trial_id, t.seeker_id, t.org_id, t.profession_id, us.name, uo.name, p.name, t.status, t.trial_date, t.rating, t.hired"
                    + " FROM trials t JOIN users us ON us.user_id = t.seeker_id JOIN users uo ON uo.user_id = t.org_id"
                    + " LEFT JOIN professions p ON p.profession_id = t.profession_id"
                    + " WHERE " + where + " ORDER BY t.trial_date DESC, t.trial_id DESC";
            try (PreparedStatement ps = c().prepareStatement(sql)) {
                bind(ps, args);
                try (ResultSet r = ps.executeQuery()) {
                    while (r.next()) {
                        Trial t = new Trial();
                        t.id = r.getInt(1); t.seekerId = r.getInt(2); t.orgId = r.getInt(3);
                        int pv = r.getInt(4); t.profId = r.wasNull() ? null : pv;
                        t.seekerName = r.getString(5); t.orgName = r.getString(6); t.profName = r.getString(7);
                        t.status = r.getString(8); t.date = r.getDate(9).toLocalDate();
                        int rv = r.getInt(10); t.rating = r.wasNull() ? null : rv;
                        t.hired = r.getBoolean(11);
                        list.add(t);
                    }
                }
            }
            return list;
        }
        static void insertTrial(int seeker, int org, Integer prof, LocalDate date) throws SQLException {
            exec("INSERT INTO trials (seeker_id, org_id, profession_id, trial_date) VALUES (?, ?, ?, ?)", seeker, org, prof, date);
        }
        static void setTrialStatus(int id, String status) throws SQLException { exec("UPDATE trials SET status = ? WHERE trial_id = ?", status, id); }
        static void completeTrial(int id, boolean hired) throws SQLException {
            exec("UPDATE trials SET status = 'completed', hired = ? WHERE trial_id = ?", hired, id);
        }
        static List<News> loadNews(int limit) throws SQLException {
            List<News> list = new ArrayList<>();
            for (Object[] r : rows("SELECT n.news_id, n.title, n.body, n.audience, n.created_at, a.name FROM news n"
                    + " LEFT JOIN admins a ON a.admin_id = n.admin_id ORDER BY n.created_at DESC, n.news_id DESC LIMIT ?", limit)) {
                News n = new News(); n.id = ((Number) r[0]).intValue(); n.title = (String) r[1]; n.body = (String) r[2]; n.audience = (String) r[3];
                n.created = r[4] instanceof LocalDateTime ? (LocalDateTime) r[4] : ((java.sql.Timestamp) r[4]).toLocalDateTime();
                n.author = (String) r[5]; list.add(n);
            }
            return list;
        }
        static void insertNews(String title, String body, String audience, int adminId) throws SQLException {
            exec("INSERT INTO news (title, body, audience, admin_id) VALUES (?, ?, ?, ?)", title, body, audience, adminId > 0 ? adminId : null);
        }
        static void deleteNews(int id) throws SQLException { exec("DELETE FROM news WHERE news_id = ?", id); }

        /** Шинжилгээнд зориулсан жишээ өгөгдөл: мэргэжил, нэмэлт байгууллага, ажил хайгч, туршилт, мэдээ.
         *  professions хүснэгт хоосон үед л нэг удаа нэмэгдэнэ. Жинхэнэ хэрэглэгчдийн өгөгдөлд хүрэхгүй. */
        static void seedAnalytics() throws SQLException {
            if (count("professions") > 0) return;
            String[][] P = {
                {"Програм хангамж хөгжүүлэгч", "Мэдээллийн технологи"}, {"График дизайнер", "Урлаг, дизайн"},
                {"Бариста, үйлчилгээ", "Үйлчилгээ"}, {"Тогооч", "Үйлчилгээ"}, {"Мал аж ахуй, ферм", "Хөдөө аж ахуй"},
                {"Багш, сургагч", "Боловсрол"}, {"Маркетинг, SMM", "Бизнес"}, {"Нягтлан бодогч", "Санхүү"},
                {"Сувилагч", "Эрүүл мэнд"}, {"Борлуулалтын менежер", "Бизнес"}};
            int[] interestWeight = {18, 14, 10, 8, 4, 6, 14, 7, 9, 10};
            Random rnd = new Random(2026);
            LocalDate today = LocalDate.now();
            tx(c -> {
                Map<String, Integer> pid = new LinkedHashMap<>();
                for (String[] p : P) {
                    try (PreparedStatement ps = c.prepareStatement("INSERT INTO professions (name, category) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS)) {
                        ps.setString(1, p[0]); ps.setString(2, p[1]); ps.executeUpdate();
                        try (ResultSet k = ps.getGeneratedKeys()) { k.next(); pid.put(p[0], k.getInt(1)); }
                    }
                }
                List<String> pnames = new ArrayList<>(pid.keySet());
                // Жишээ байгууллагуудын мэргэжил, суудал
                String[][] orgP = {{"99110001", "Бариста, үйлчилгээ", "3"}, {"99110002", "График дизайнер", "2"},
                        {"99110003", "Програм хангамж хөгжүүлэгч", "4"}, {"99110004", "Мал аж ахуй, ферм", "5"}, {"99110005", "Багш, сургагч", "2"}};
                for (String[] o : orgP) try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE organizations o JOIN users u ON u.user_id = o.user_id SET o.profession_id = ?, o.slots = ? WHERE u.phone = ?")) {
                    bind(ps, pid.get(o[1]), Integer.parseInt(o[2]), o[0]); ps.executeUpdate();
                }
                String[][] extra = {
                    {"Номин Эрүүл Мэнд Төв", "Сувд", "Баянгол дүүрэг, 3-р хороо", "99110006", "Сувилагч", "3"},
                    {"Хүннү Санхүү Групп", "Ганбат", "Сүхбаатар дүүрэг, 8-р хороо", "99110007", "Нягтлан бодогч", "2"},
                    {"Тэнгэр Маркетинг Агентлаг", "Номин", "Чингэлтэй дүүрэг, 4-р хороо", "99110008", "Маркетинг, SMM", "3"},
                    {"Хаан Ресторан", "Болд", "Хан-Уул дүүрэг, 15-р хороо", "99110009", "Тогооч", "4"},
                    {"Шунхлай Трейд", "Энхжин", "Баянзүрх дүүрэг, 26-р хороо", "99110010", "Борлуулалтын менежер", "5"}};
                for (String[] o : extra) if (!phoneTaken(o[3])) {
                    User u = new User(); u.role = "org"; u.name = o[0]; u.contact = o[1]; u.location = o[2]; u.phone = o[3];
                    u.professionId = pid.get(o[4]); u.slots = Integer.parseInt(o[5]); u.termsOk = true;
                    u.salt = newSalt(); u.hash = hash("123456", u.salt); insertRaw(c, u);
                }
                // Жишээ ажил хайгчдын регистрийг 2000 оноос хойш төрсөн хэлбэрт засна (төрсөн огноо зөв гарахын тулд)
                for (String[] f : new String[][]{{"99220004", "ЖА00040404", "ЖА00240404"}, {"99220005", "ДА02050505", "ДА02250505"}})
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE seekers s JOIN users u ON u.user_id = s.user_id SET s.regno = ? WHERE u.phone = ? AND s.regno = ?")) {
                        bind(ps, f[2], f[0], f[1]); ps.executeUpdate();
                    }
                String[][] demoInterest = {{"99220001", "Програм хангамж хөгжүүлэгч"}, {"99220002", "График дизайнер"},
                        {"99220003", "Тогооч"}, {"99220004", "Маркетинг, SMM"}, {"99220005", "Мал аж ахуй, ферм"}};
                for (String[] d : demoInterest) try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE seekers s JOIN users u ON u.user_id = s.user_id SET s.interest_id = ? WHERE u.phone = ?")) {
                    bind(ps, pid.get(d[1]), d[0]); ps.executeUpdate();
                }
                // Жишээ ажил хайгчид (15–32 насны)
                String[] names = {"Анужин", "Тэмүүжин", "Номин", "Бат-Очир", "Мөнхзул", "Эрдэнэбат", "Хулан", "Саруул", "Түвшин", "Ундрам",
                        "Ариунаа", "Билэгт", "Нандин", "Сүхбат", "Маралмаа", "Өлзий", "Энхжин", "Төрболд", "Гэрэл", "Батжаргал",
                        "Солонго", "Хангай", "Мишээл", "Цэлмэг", "Дөлгөөн", "Ирмүүн", "Есүй", "Чингүн"};
                String[] letters = {"УБ", "ЧЭ", "ЖА", "ДА", "УВ", "ТА", "ОР", "ХЭ", "БА", "ГО"};
                int[] ages = {15, 16, 16, 17, 17, 17, 18, 18, 19, 19, 20, 20, 21, 21, 22, 22, 23, 24, 24, 25, 26, 27, 28, 29, 30, 31, 33, 35};
                for (int i = 0; i < names.length; i++) {
                    String ph = String.format("993300%02d", i + 1);
                    if (phoneTaken(ph)) continue;
                    int year = today.getYear() - ages[i] - (rnd.nextInt(3) == 0 ? 1 : 0), mm = 1 + rnd.nextInt(12), dd = 1 + rnd.nextInt(28);
                    String reg = letters[rnd.nextInt(letters.length)] + String.format("%02d%02d%02d%02d", year % 100, year >= 2000 ? mm + 20 : mm, dd, rnd.nextInt(100));
                    User u = new User(); u.role = "seeker"; u.name = names[i]; u.regno = reg; u.phone = ph; u.termsOk = true;
                    u.interestId = pid.get(pnames.get(pick(rnd, interestWeight)));
                    u.salt = newSalt(); u.hash = hash("123456", u.salt); insertRaw(c, u);
                }
                // Туршилтууд: зөвхөн жишээ хэрэглэгчдийн хооронд
                List<int[]> seekers = new ArrayList<>();   // {user_id, interest_id}
                try (Statement st = c.createStatement(); ResultSet r = st.executeQuery(
                        "SELECT u.user_id, COALESCE(s.interest_id, 0) FROM users u JOIN seekers s ON s.user_id = u.user_id"
                      + " WHERE u.phone LIKE '992200__' OR u.phone LIKE '993300__'")) { while (r.next()) seekers.add(new int[]{r.getInt(1), r.getInt(2)}); }
                List<int[]> orgs = new ArrayList<>();      // {user_id, profession_id, slots}
                try (Statement st = c.createStatement(); ResultSet r = st.executeQuery(
                        "SELECT u.user_id, o.profession_id, o.slots FROM users u JOIN organizations o ON o.user_id = u.user_id"
                      + " WHERE o.profession_id IS NOT NULL AND u.phone LIKE '991100__'")) { while (r.next()) orgs.add(new int[]{r.getInt(1), r.getInt(2), r.getInt(3)}); }
                if (seekers.isEmpty() || orgs.isEmpty()) return;
                LocalDate start = LocalDate.of(today.getYear() - 1, 1, 6), end = today.plusDays(40);
                long span = end.toEpochDay() - start.toEpochDay();
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO trials (seeker_id, org_id, profession_id, trial_date, status, rating, hired, created_at)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
                    for (int i = 0; i < 190; i++) {
                        // Сүүлийн жил илүү идэвхтэй: санамсаргүй утгын квадрат язгуураар огноог төгсгөл рүү ойртуулна
                        LocalDate d = start.plusDays((long) (Math.sqrt(rnd.nextDouble()) * span));
                        if (d.getDayOfWeek() == DayOfWeek.SATURDAY) d = d.plusDays(2);
                        if (d.getDayOfWeek() == DayOfWeek.SUNDAY) d = d.plusDays(1);
                        int[] sk = seekers.get(rnd.nextInt(seekers.size()));
                        int[] og = null;
                        if (rnd.nextInt(100) < 60) for (int[] o : orgs) if (o[1] == sk[1]) { og = o; break; }
                        if (og == null) { int tot = 0; for (int[] o : orgs) tot += o[2]; int k = rnd.nextInt(tot); for (int[] o : orgs) { k -= o[2]; if (k < 0) { og = o; break; } } }
                        String status; Integer rating = null; boolean hired = false;
                        if (d.isBefore(today)) {
                            int r = rnd.nextInt(100);
                            status = r < 80 ? "completed" : r < 92 ? "cancelled" : "accepted";
                            if (status.equals("completed")) { rating = 3 + pick(rnd, new int[]{2, 5, 6}); hired = rnd.nextInt(100) < 22; }
                        } else status = rnd.nextBoolean() ? "requested" : "accepted";
                        bind(ps, sk[0], og[0], og[1], d, status, rating, hired, d.minusDays(3 + rnd.nextInt(10)).atTime(9 + rnd.nextInt(9), rnd.nextInt(60)));
                        ps.executeUpdate();
                    }
                }
                String[][] news = {
                    {"Өвлийн туршилтын хөтөлбөр эхэллээ", "12-р сарын 15-аас 2-р сарын 15 хүртэл 10 байгууллага 1 өдрийн туршилтад нийт 33 суудал зарлалаа. Сонирхсон мэргэжлээ профайлдаа сонгоод бүртгүүлээрэй.", "all"},
                    {"Байгууллагуудад: хүсэлтээ 48 цагт шийдвэрлэнэ үү", "Ажил хайгчдын туршилтын хүсэлтийг 48 цагийн дотор зөвшөөрөх эсвэл татгалзана уу. Дууссан туршилтыг \"Дууссан\" гэж тэмдэглэхээ мартуузай.", "org"},
                    {"Аюулгүй байдлын сануулга", "Туршилтын ажлыг зөвхөн тохиролцсон байршил, цагт хийнэ. Насанд хүрээгүй бол эцэг эх эсвэл асран хамгаалагчдаа мэдэгдээрэй.", "seeker"}};
                int adminId = 0;
                try (Statement st = c.createStatement(); ResultSet r = st.executeQuery("SELECT MIN(admin_id) FROM admins")) { if (r.next()) adminId = r.getInt(1); }
                for (int i = 0; i < news.length; i++) try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO news (title, body, audience, admin_id, created_at) VALUES (?, ?, ?, ?, ?)")) {
                    bind(ps, news[i][0], news[i][1], news[i][2], adminId > 0 ? adminId : null, LocalDateTime.now().minusDays(news.length - i));
                    ps.executeUpdate();
                }
            });
        }
        static int pick(Random r, int[] w) { int t = 0; for (int x : w) t += x; int k = r.nextInt(t); for (int i = 0; i < w.length; i++) { k -= w[i]; if (k < 0) return i; } return w.length - 1; }
    }

    /** Өгөгдлийн сангийн үйлдэл. Алдаа гарвал мессеж харуулаад false буцаана. */
    interface SqlJob { void run() throws SQLException; }
    static boolean db(SqlJob j) {
        try { j.run(); return true; }
        catch (SQLException e) {
            e.printStackTrace();
            if (frame != null) info("Өгөгдлийн сан", Db.explain(e));
            return false;
        }
    }
    /** Хэрэглэгч, админуудыг өгөгдлийн сангаас дахин уншина. Амжилттай бол null, үгүй бол алдааны мессеж. */
    static String reload() {
        try { List<User> u = Db.loadUsers(); List<Admin> a = Db.loadAdmins(); List<Prof> pr = Db.loadProfs(); users = u; admins = a; profs = pr; return null; }
        catch (SQLException e) { e.printStackTrace(); return Db.explain(e); }
    }
    static String dbError;
    static int imported;
    /** Холбогдох → хүснэгт үүсгэх → админ → хуучин файл шилжүүлэх → (хоосон бол) жишээ өгөгдөл. */
    static String connectAndPrepare() {
        try {
            Db.connect(); Db.seedAdmins();
            imported = Db.importLegacy();
            if (Db.count("users") == 0) Db.seedDemo();
            Db.seedAnalytics();
            return null;
        } catch (SQLException e) { e.printStackTrace(); Db.close(); return Db.explain(e); }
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

    /* ───────────── Хадгалсан жагсаалт ───────────── */
    static final List<Runnable> savedListeners = new ArrayList<>();
    static boolean isSaved(User u) { return me != null && me.savedIds != null && me.savedIds.contains(u.id); }
    static int savedCount() {
        if (me == null || me.savedIds == null) return 0;
        int n = 0; for (int id : me.savedIds) { User u = byId(id); if (u != null && !u.banned) n++; } return n;
    }
    static void toggleSaved(User u) {
        boolean on = !isSaved(u);
        if (!db(() -> Db.setSaved(me.id, u.id, on))) return;
        if (on) me.savedIds.add(u.id); else me.savedIds.remove(u.id);
        toast(on ? "Хадгаллаа: " + u.name : "Хадгалснаас хаслаа");
        for (Runnable r : new ArrayList<>(savedListeners)) r.run();
    }

    /* ───────────── Зураг зурах туслахууд ───────────── */
    static Graphics2D smooth(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }
    static void glow(Graphics2D g, double x, double y, double r, Color c) {
        if (r < 1) return;
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) r, new float[]{0f, 1f}, new Color[]{c, alpha(c, 0)}));
        g.fill(new Rectangle2D.Double(x - r, y - r, 2 * r, 2 * r));
    }
    /** Газрын зургийн өндрийн шугам шиг давхар цагиргууд. */
    static void hill(Graphics2D g, double cx, double cy, double R, int rings, double t, double seed, int a) {
        g.setStroke(new BasicStroke(1.2f));
        for (int k = 1; k <= rings; k++) {
            double r = R * k / rings; Path2D p = new Path2D.Double();
            for (int i = 0; i <= 90; i++) {
                double an = i * Math.PI * 2 / 90;
                double rr = r * (1 + 0.10 * Math.sin(3 * an + seed + t * 0.15 + k * 0.35) + 0.05 * Math.sin(5 * an - seed * 1.7 - t * 0.1 + k * 0.22));
                double x = cx + rr * Math.cos(an), y = cy + rr * 0.8 * Math.sin(an);
                if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
            }
            p.closePath(); g.setColor(W(k % 4 == 0 ? a * 2 : a)); g.draw(p);
        }
    }
    static Point2D cubic(double u, double x0, double y0, double x1, double y1, double x2, double y2, double x3, double y3) {
        double v = 1 - u;
        return new Point2D.Double(v * v * v * x0 + 3 * v * v * u * x1 + 3 * v * u * u * x2 + u * u * u * x3,
                                  v * v * v * y0 + 3 * v * v * u * y1 + 3 * v * u * u * y2 + u * u * u * y3);
    }
    static void mapPin(Graphics2D g, double x, double y, double r, Color c) {
        Path2D p = new Path2D.Double();
        p.moveTo(x, y); p.curveTo(x - r * 1.6, y - r * 1.6, x - r, y - r * 3.1, x, y - r * 3.1); p.curveTo(x + r, y - r * 3.1, x + r * 1.6, y - r * 1.6, x, y);
        g.setColor(c); g.fill(p); g.setColor(INK); g.fill(new Ellipse2D.Double(x - r * 0.42, y - r * 2.45, r * 0.84, r * 0.84));
    }
    /** Үндсэн арын зураг: бэх өнгийн дэвсгэр, өнгөт туяа, хөдөлгөөнт өндрийн шугам, замын цэгүүд. */
    static void topo(Graphics2D g, int w, int h, double t, boolean route) {
        if (w < 2 || h < 2) return;
        g.setPaint(new GradientPaint(0, 0, INK_BG, w, h, mix(INK_BG, PRIMARY, 0.28f))); g.fillRect(0, 0, w, h);
        double m = Math.max(w, h);
        glow(g, w * 0.86, h * 0.12, m * 0.5, alpha(PRIMARY, 120));
        glow(g, w * 0.05, h * 1.0, m * 0.4, alpha(LIME, 34));
        hill(g, w * 0.80, h * 0.30, Math.min(w, h) * 0.95, 15, t, 0, 15);
        hill(g, w * 0.12, h * 0.92, Math.min(w, h) * 0.75, 11, t, 2, 13);
        if (route) {
            double x0 = w * 0.12, y0 = h * 0.86, x3 = w * 0.80, y3 = h * 0.30;
            Path2D p = new Path2D.Double(); p.moveTo(x0, y0); p.curveTo(w * 0.40, h * 0.95, w * 0.45, h * 0.25, x3, y3);
            g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]{1.5f, 9}, (float) (1000 - (t * 12) % 1000)));
            g.setColor(alpha(LIME, 170)); g.draw(p);
            g.setColor(LIME); g.fill(new Ellipse2D.Double(x0 - 5, y0 - 5, 10, 10));
            mapPin(g, x3, y3, 8, LIME);
            double u = (t * 0.06) % 1.0;
            Point2D q = cubic(u, x0, y0, w * 0.40, h * 0.95, w * 0.45, h * 0.25, x3, y3);
            glow(g, q.getX(), q.getY(), 18, alpha(LIME, 120));
            g.setColor(Color.WHITE); g.fill(new Ellipse2D.Double(q.getX() - 4, q.getY() - 4, 8, 8));
        }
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
                case "users":
                    g.draw(new Ellipse2D.Double(5, 4, 7, 7)); p.moveTo(2, 20); p.curveTo(2, 12, 15, 12, 15, 20);
                    p.moveTo(15, 4.5); p.curveTo(19.5, 4.5, 19.5, 11, 15, 11); p.moveTo(17.5, 13.5); p.curveTo(20.5, 14.5, 22, 17, 22, 20); g.draw(p); break;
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
                case "briefcase":
                    g.draw(new RoundRectangle2D.Double(3, 7, 18, 13, 4, 4)); g.draw(new RoundRectangle2D.Double(9, 3.5, 6, 3.5, 2, 2));
                    g.draw(new Line2D.Double(3, 13, 21, 13)); break;
                case "building":
                    g.draw(new RoundRectangle2D.Double(5, 3, 14, 18, 3, 3));
                    for (int r = 0; r < 3; r++) { g.draw(new Line2D.Double(9, 7 + r * 3.5, 10, 7 + r * 3.5)); g.draw(new Line2D.Double(14, 7 + r * 3.5, 15, 7 + r * 3.5)); }
                    p.moveTo(10.5, 21); p.lineTo(10.5, 18); p.lineTo(13.5, 18); p.lineTo(13.5, 21); g.draw(p); break;
                case "shield":
                    p.moveTo(12, 3); p.lineTo(20, 6); p.lineTo(20, 12); p.curveTo(20, 17, 16, 20, 12, 21); p.curveTo(8, 20, 4, 17, 4, 12); p.lineTo(4, 6); p.closePath();
                    p.moveTo(8.5, 12); p.lineTo(11, 14.5); p.lineTo(15.5, 9.5); g.draw(p); break;
                case "moon": {
                    Area a = new Area(new Ellipse2D.Double(4, 4, 16, 16)); a.subtract(new Area(new Ellipse2D.Double(9, 1, 15, 15))); g.draw(a); break;
                }
                case "bell":
                    p.moveTo(6, 16); p.lineTo(6, 11); p.curveTo(6, 7, 9, 4.5, 12, 4.5); p.curveTo(15, 4.5, 18, 7, 18, 11); p.lineTo(18, 16); p.lineTo(20, 18); p.lineTo(4, 18); p.closePath();
                    p.moveTo(10, 21); p.quadTo(12, 22.5, 14, 21); g.draw(p); break;
                case "sound":
                    p.moveTo(4, 9); p.lineTo(8, 9); p.lineTo(13, 5); p.lineTo(13, 19); p.lineTo(8, 15); p.lineTo(4, 15); p.closePath();
                    p.moveTo(16.5, 9); p.quadTo(18.5, 12, 16.5, 15); p.moveTo(19, 6.5); p.quadTo(23, 12, 19, 17.5); g.draw(p); break;
                case "doc":
                    g.draw(new RoundRectangle2D.Double(5, 3, 14, 18, 4, 4));
                    g.draw(new Line2D.Double(9, 8, 15, 8)); g.draw(new Line2D.Double(9, 12, 15, 12)); g.draw(new Line2D.Double(9, 16, 13, 16)); break;
                case "check":
                    p.moveTo(5, 12.5); p.lineTo(10, 17); p.lineTo(19, 7); g.draw(p); break;
                case "edit":
                    p.moveTo(4, 20); p.lineTo(4, 16); p.lineTo(15, 5); p.lineTo(19, 9); p.lineTo(8, 20); p.closePath(); g.draw(p);
                    g.draw(new Line2D.Double(12.5, 7.5, 16.5, 11.5)); break;
                case "trash":
                    p.moveTo(4, 7); p.lineTo(20, 7); p.moveTo(9, 7); p.lineTo(9, 4); p.lineTo(15, 4); p.lineTo(15, 7);
                    p.moveTo(6, 7); p.lineTo(7, 20); p.lineTo(17, 20); p.lineTo(18, 7); g.draw(p); break;
                case "ban":
                    g.draw(new Ellipse2D.Double(3, 3, 18, 18)); g.draw(new Line2D.Double(6.6, 6.6, 17.4, 17.4)); break;
                case "lock":
                    g.draw(new RoundRectangle2D.Double(5, 11, 14, 10, 4, 4));
                    p.moveTo(8, 11); p.lineTo(8, 8); p.curveTo(8, 3, 16, 3, 16, 8); p.lineTo(16, 11); g.draw(p); break;
                case "key":
                    g.draw(new Ellipse2D.Double(2.5, 8, 8, 8)); p.moveTo(10.5, 12); p.lineTo(21, 12); p.moveTo(17, 12); p.lineTo(17, 15.5); p.moveTo(20, 12); p.lineTo(20, 14.5); g.draw(p); break;
                case "id":
                    g.draw(new RoundRectangle2D.Double(3, 5, 18, 14, 4, 4)); g.draw(new Ellipse2D.Double(6, 8.5, 4.5, 4.5));
                    p.moveTo(5.5, 16.5); p.quadTo(8.25, 13.5, 11, 16.5); g.draw(p);
                    g.draw(new Line2D.Double(14, 10, 18, 10)); g.draw(new Line2D.Double(14, 14, 18, 14)); break;
                case "camera":
                    g.draw(new RoundRectangle2D.Double(3, 7, 18, 13, 4, 4)); g.draw(new Ellipse2D.Double(8.5, 9.5, 7, 7));
                    p.moveTo(8, 7); p.lineTo(9.5, 4.5); p.lineTo(14.5, 4.5); p.lineTo(16, 7); g.draw(p); break;
                case "route":
                    g.draw(new Ellipse2D.Double(3, 15, 5, 5)); g.draw(new Ellipse2D.Double(16, 4, 5, 5));
                    p.moveTo(5.5, 15); p.curveTo(5.5, 8, 18.5, 16, 18.5, 9); g.draw(p); break;
                case "flag":
                    g.draw(new Line2D.Double(5, 21, 5, 4)); p.moveTo(5, 4); p.lineTo(18, 4); p.lineTo(15, 8.5); p.lineTo(18, 13); p.lineTo(5, 13); g.draw(p); break;
                case "heart": case "heartfill":
                    p.moveTo(12, 20.5); p.curveTo(5, 15.5, 2.5, 12, 2.5, 8.5); p.curveTo(2.5, 5.5, 4.8, 3.5, 7.5, 3.5); p.curveTo(9.5, 3.5, 11, 4.6, 12, 6.2);
                    p.curveTo(13, 4.6, 14.5, 3.5, 16.5, 3.5); p.curveTo(19.2, 3.5, 21.5, 5.5, 21.5, 8.5); p.curveTo(21.5, 12, 19, 15.5, 12, 20.5); p.closePath();
                    if (kind.equals("heartfill")) g.fill(p); g.draw(p); break;
                case "dash":
                    g.draw(new RoundRectangle2D.Double(3.5, 3.5, 7, 7, 3, 3)); g.draw(new RoundRectangle2D.Double(13.5, 3.5, 7, 7, 3, 3));
                    g.draw(new RoundRectangle2D.Double(3.5, 13.5, 7, 7, 3, 3)); g.draw(new RoundRectangle2D.Double(13.5, 13.5, 7, 7, 3, 3)); break;
                case "download":
                    p.moveTo(12, 4); p.lineTo(12, 15); p.moveTo(7, 10); p.lineTo(12, 15); p.lineTo(17, 10); p.moveTo(4, 20); p.lineTo(20, 20); g.draw(p); break;
                case "refresh":
                    g.draw(new Arc2D.Double(4, 4, 16, 16, 40, 290, Arc2D.OPEN)); p.moveTo(19.5, 3.5); p.lineTo(19, 8.5); p.lineTo(14, 8); g.draw(p); break;
                case "palette":
                    g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                    for (double[] d : new double[][]{{8, 9}, {12, 6.8}, {16, 9}, {8.5, 14}}) g.fill(new Ellipse2D.Double(d[0] - 1.4, d[1] - 1.4, 2.8, 2.8));
                    break;
                case "info":
                    g.draw(new Ellipse2D.Double(3, 3, 18, 18)); g.draw(new Line2D.Double(12, 11, 12, 16)); g.fill(new Ellipse2D.Double(11, 7, 2, 2)); break;
                case "compass":
                    g.draw(new Ellipse2D.Double(3, 3, 18, 18)); p.moveTo(15.5, 8.5); p.lineTo(13.2, 13.2); p.lineTo(8.5, 15.5); p.lineTo(10.8, 10.8); p.closePath(); g.draw(p); break;
                case "db":
                    g.draw(new Ellipse2D.Double(4, 3, 16, 5.5));
                    p.moveTo(4, 5.75); p.lineTo(4, 18.25); p.curveTo(4, 21.5, 20, 21.5, 20, 18.25); p.lineTo(20, 5.75);
                    p.moveTo(4, 12); p.curveTo(4, 15.25, 20, 15.25, 20, 12); g.draw(p); break;
                case "chart":
                    g.draw(new Line2D.Double(4, 20, 20, 20));
                    g.draw(new RoundRectangle2D.Double(5.5, 12, 3.5, 6, 1.5, 1.5)); g.draw(new RoundRectangle2D.Double(10.5, 7, 3.5, 11, 1.5, 1.5));
                    g.draw(new RoundRectangle2D.Double(15.5, 4, 3.5, 14, 1.5, 1.5)); break;
                case "calendar":
                    g.draw(new RoundRectangle2D.Double(3, 5, 18, 16, 4, 4)); g.draw(new Line2D.Double(3, 10, 21, 10));
                    g.draw(new Line2D.Double(8, 3, 8, 7)); g.draw(new Line2D.Double(16, 3, 16, 7)); break;
                case "star":
                    for (int i = 0; i < 10; i++) {
                        double a = -Math.PI / 2 + i * Math.PI / 5, r = i % 2 == 0 ? 9.5 : 4.2;
                        if (i == 0) p.moveTo(12 + r * Math.cos(a), 12.5 + r * Math.sin(a)); else p.lineTo(12 + r * Math.cos(a), 12.5 + r * Math.sin(a));
                    }
                    p.closePath(); g.draw(p); break;
                case "megaphone":
                    p.moveTo(4, 10); p.lineTo(4, 14); p.lineTo(8, 14); p.lineTo(16, 19); p.lineTo(16, 5); p.lineTo(8, 10); p.closePath();
                    p.moveTo(8, 14); p.lineTo(9.5, 20); p.moveTo(19, 9.5); p.quadTo(21, 12, 19, 14.5); g.draw(p); break;
                case "x":
                    g.draw(new Line2D.Double(6, 6, 18, 18)); g.draw(new Line2D.Double(18, 6, 6, 18)); break;
                default: break;
            }
            g.dispose();
        }
    }

    /* ───────────── Зохион байгуулалт (responsive) ───────────── */

    /** Ганц хүүхдийг дунд нь байрлуулж, өргөнийг нь max-аас хэтрүүлэхгүй. */
    static class Center extends JPanel {
        final int max;
        Center(Component c, int max) { super(null); this.max = max; setOpaque(false); setAlignmentX(Component.LEFT_ALIGNMENT); add(c); }
        @Override public Dimension getPreferredSize() {
            Insets in = getInsets(); Dimension d = getComponent(0).getPreferredSize();
            return new Dimension(Math.min(max, d.width) + in.left + in.right, d.height + in.top + in.bottom);
        }
        @Override public Dimension getMinimumSize() { return new Dimension(0, getPreferredSize().height); }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        @Override public void doLayout() {
            Insets in = getInsets(); int avail = getWidth() - in.left - in.right, w = Math.min(max, Math.max(0, avail));
            getComponent(0).setBounds(in.left + (avail - w) / 2, in.top, w, getHeight() - in.top - in.bottom);
        }
    }

    /** Өргөнөөс хамаарч баганын тоо нь өөрчлөгддөг тор. */
    static class RGrid implements LayoutManager {
        final int min, gap, maxCols; int lastCols = -1;
        RGrid(int min, int gap, int maxCols) { this.min = min; this.gap = gap; this.maxCols = maxCols; }
        int width(Container p) { Insets in = p.getInsets(); return p.getWidth() - in.left - in.right; }
        int cols(Container p) { int w = width(p); return w <= 0 ? 1 : Math.max(1, Math.min(maxCols, (w + gap) / (min + gap))); }
        int[] rowHeights(Container p, int cols) {
            int n = p.getComponentCount(), rows = (n + cols - 1) / cols; int[] hs = new int[rows];
            for (int i = 0; i < n; i++) hs[i / cols] = Math.max(hs[i / cols], p.getComponent(i).getPreferredSize().height);
            return hs;
        }
        @Override public void addLayoutComponent(String n, Component c) { }
        @Override public void removeLayoutComponent(Component c) { }
        @Override public Dimension preferredLayoutSize(Container p) {
            int cols = cols(p); lastCols = cols; Insets in = p.getInsets(); int h = 0;
            int[] hs = rowHeights(p, cols); for (int i = 0; i < hs.length; i++) h += hs[i] + (i > 0 ? gap : 0);
            return new Dimension(min + in.left + in.right, h + in.top + in.bottom);
        }
        @Override public Dimension minimumLayoutSize(Container p) { return preferredLayoutSize(p); }
        @Override public void layoutContainer(Container p) {
            int cols = cols(p); Insets in = p.getInsets(); int w = width(p), cw = (w - gap * (cols - 1)) / cols, y = in.top;
            int[] hs = rowHeights(p, cols);
            for (int i = 0; i < p.getComponentCount(); i++) {
                int r = i / cols, k = i % cols;
                p.getComponent(i).setBounds(in.left + k * (cw + gap), y, cw, hs[r]);
                if (k == cols - 1 || i == p.getComponentCount() - 1) y += hs[r] + gap;
            }
            if (cols != lastCols) { lastCols = cols; SwingUtilities.invokeLater(p::revalidate); }
        }
    }
    static JPanel rgrid(int min, int gap) { return rgrid(min, gap, Integer.MAX_VALUE); }
    static JPanel rgrid(int min, int gap, int maxCols) {
        JPanel p = new JPanel(new RGrid(min, gap, maxCols)) {
            @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        p.setOpaque(false); p.setAlignmentX(Component.LEFT_ALIGNMENT); return p;
    }

    /* ───────────── Хөдөлгөөнт дэвсгэр, лого, слайд ───────────── */
    /** Топографи дэвсгэртэй самбар (нүүрний баннер, профайл, админ). */
    static class TopoPanel extends JPanel {
        final boolean animated; final int radius; final boolean route; javax.swing.Timer timer; final long t0 = System.nanoTime();
        TopoPanel(boolean animated, int radius, boolean route) {
            this.animated = animated; this.radius = radius; this.route = route; setOpaque(radius == 0);
            setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        @Override public void addNotify() {
            super.addNotify();
            if (animated) { timer = new javax.swing.Timer(40, e -> { if (isShowing()) repaint(); }); timer.start(); }
        }
        @Override public void removeNotify() { if (timer != null) timer.stop(); super.removeNotify(); }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            if (radius > 0) g2.clip(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), radius, radius));
            topo(g2, getWidth(), getHeight(), animated ? (System.nanoTime() - t0) / 1e9 : 4, route);
            g2.dispose();
        }
    }

    /** Шинэ лого: үндсэн өнгөтэй дөрвөлжин дотор луужингийн зүү. */
    static class Logo extends JComponent {
        final int s;
        Logo(int size) { s = size; Dimension d = new Dimension(size, size); setPreferredSize(d); setMinimumSize(d); setMaximumSize(d); }
        static void draw(Graphics2D g, int s) {
            double cx = s / 2.0, cy = s / 2.0;
            g.setPaint(new GradientPaint(0, 0, mix(PRIMARY, Color.WHITE, 0.18f), s, s, shade(PRIMARY, 0.72f)));
            g.fill(new RoundRectangle2D.Double(0, 0, s, s, s * 0.36, s * 0.36));
            g.setColor(W(80)); g.setStroke(new BasicStroke(Math.max(1f, s / 24f)));
            g.draw(new Ellipse2D.Double(cx - s * 0.30, cy - s * 0.30, s * 0.60, s * 0.60));
            Graphics2D n = (Graphics2D) g.create(); n.rotate(Math.toRadians(40), cx, cy);
            Path2D north = new Path2D.Double(); north.moveTo(cx, cy - s * 0.30); north.lineTo(cx + s * 0.09, cy); north.lineTo(cx - s * 0.09, cy); north.closePath();
            Path2D south = new Path2D.Double(); south.moveTo(cx, cy + s * 0.30); south.lineTo(cx + s * 0.09, cy); south.lineTo(cx - s * 0.09, cy); south.closePath();
            n.setColor(Color.WHITE); n.fill(north); n.setColor(W(130)); n.fill(south); n.dispose();
            g.setColor(LIME); g.fill(new Ellipse2D.Double(cx - s * 0.055, cy - s * 0.055, s * 0.11, s * 0.11));
        }
        @Override protected void paintComponent(Graphics g) { Graphics2D g2 = smooth(g); draw(g2, s); g2.dispose(); }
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
                    File f = appFile("images/slide" + (i + 1) + ext);
                    if (f.exists()) try { imgs[i] = ImageIO.read(f); } catch (IOException e) { e.printStackTrace(); }
                }
            setPreferredSize(new Dimension(100, 220)); setMaximumSize(new Dimension(Integer.MAX_VALUE, 220));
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
                if (!moving && now - lastSwitch > 5000) { moving = true; moveStart = now; }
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
            g.clip(new RoundRectangle2D.Double(0, 0, w, h, 28, 28));
            double e = moving ? ease(Math.min(1, (System.currentTimeMillis() - moveStart) / 700.0)) : 0;
            slide(g, cur, (int) (-e * w), w, h);
            if (moving) slide(g, next, (int) (w - e * w), w, h);
            int act = e > 0.5 ? next : cur;
            for (int i = 0; i < 4; i++) {
                g.setColor(i == act ? LIME : W(90));
                g.fillRoundRect(26 + i * 14 + (i > act ? 12 : 0), h - 26, i == act ? 20 : 8, 6, 6, 6);
            }
            g.dispose();
        }
        void slide(Graphics2D g0, int i, int ox, int w, int h) {
            Graphics2D g = (Graphics2D) g0.create(); g.translate(ox, 0); g.clipRect(0, 0, w, h);
            double t = (System.nanoTime() - t0) / 1e9;
            if (imgs[i] != null) {
                BufferedImage im = imgs[i]; double sc = Math.max((double) w / im.getWidth(), (double) h / im.getHeight());
                g.drawImage(im, (int) ((w - im.getWidth() * sc) / 2), (int) ((h - im.getHeight() * sc) / 2), (int) (im.getWidth() * sc), (int) (im.getHeight() * sc), null);
                g.setPaint(new GradientPaint(0, 0, alpha(INK, 190), Math.min(w, 520), 0, alpha(INK, 0))); g.fillRect(0, 0, w, h);
            } else {
                Color[] cs = {PRIMARY, BLUE, VIOLET, CORAL};
                g.setPaint(new GradientPaint(0, 0, INK, w, h, mix(INK, cs[i], 0.6f))); g.fillRect(0, 0, w, h);
                double ax = Math.max(w * 0.5, Math.min(w - 300, 280)), aw = w - ax;
                glow(g, ax + aw * 0.5, h * 0.5, h * 0.9, alpha(cs[i], 90));
                hill(g, ax + aw * 0.5, h * 0.5, h * 0.75, 8, t, i * 1.3, 12);
                art(g, i, ax, aw, h, t);
            }
            g.setColor(Color.WHITE); g.setFont(font(Font.BOLD, 25f));
            int y = 58; for (String l : T[i].split("\n")) { g.drawString(l, 26, y); y += 30; }
            g.setFont(font(Font.PLAIN, 14f)); g.setColor(W(215)); y += 4;
            for (String l : S[i].split("\n")) { g.drawString(l, 26, y); y += 20; }
            g.dispose();
        }
        /** Слайд бүрийн шинэ зураг (луужин, газрын зураг, зам, шалгах хуудас). */
        static void art(Graphics2D g, int i, double ax, double aw, int h, double t) {
            double cx = ax + aw * 0.5, cy = h * 0.5, R = Math.min(aw * 0.36, h * 0.34);
            switch (i) {
                case 0: {
                    g.setColor(W(22)); g.fill(new Ellipse2D.Double(cx - R * 1.25, cy - R * 1.25, R * 2.5, R * 2.5));
                    g.setColor(W(170)); g.setStroke(new BasicStroke(2f)); g.draw(new Ellipse2D.Double(cx - R, cy - R, 2 * R, 2 * R));
                    for (int k = 0; k < 36; k++) {
                        double a = k * Math.PI / 18, l = k % 9 == 0 ? 0.80 : 0.90;
                        g.setColor(W(k % 9 == 0 ? 220 : 90));
                        g.draw(new Line2D.Double(cx + R * l * Math.cos(a), cy + R * l * Math.sin(a), cx + R * 0.97 * Math.cos(a), cy + R * 0.97 * Math.sin(a)));
                    }
                    g.setFont(font(Font.BOLD, (float) (R * 0.22))); g.setColor(LIME);
                    FontMetrics fm = g.getFontMetrics(); g.drawString("Х", (float) (cx - fm.stringWidth("Х") / 2.0), (float) (cy - R * 0.52));
                    Graphics2D n = (Graphics2D) g.create(); n.rotate(0.55 + 0.25 * Math.sin(t * 0.9), cx, cy);
                    Path2D no = new Path2D.Double(); no.moveTo(cx, cy - R * 0.72); no.lineTo(cx + R * 0.12, cy); no.lineTo(cx - R * 0.12, cy); no.closePath();
                    Path2D so = new Path2D.Double(); so.moveTo(cx, cy + R * 0.72); so.lineTo(cx + R * 0.12, cy); so.lineTo(cx - R * 0.12, cy); so.closePath();
                    n.setColor(LIME); n.fill(no); n.setColor(W(200)); n.fill(so); n.dispose();
                    g.setColor(INK); g.fill(new Ellipse2D.Double(cx - 5, cy - 5, 10, 10));
                    break;
                }
                case 1: {
                    Graphics2D m = (Graphics2D) g.create(); m.rotate(-0.12, cx, cy);
                    RoundRectangle2D card = new RoundRectangle2D.Double(cx - R * 1.35, cy - R * 0.9, R * 2.7, R * 1.8, 22, 22);
                    m.setColor(W(26)); m.fill(card); m.setColor(W(70)); m.setStroke(new BasicStroke(1.5f)); m.draw(card);
                    m.setClip(card); m.setColor(W(26));
                    for (double x = card.getX(); x < card.getMaxX(); x += R * 0.3) m.draw(new Line2D.Double(x, card.getY(), x, card.getMaxY()));
                    for (double y = card.getY(); y < card.getMaxY(); y += R * 0.3) m.draw(new Line2D.Double(card.getX(), y, card.getMaxX(), y));
                    m.setColor(W(120)); m.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]{2, 8}, 0));
                    m.draw(new CubicCurve2D.Double(cx - R * 1.2, cy + R * 0.5, cx - R * 0.3, cy - R, cx + R * 0.2, cy + R, cx + R * 1.2, cy - R * 0.4));
                    m.setClip(null);
                    mapPin(m, cx - R * 0.65, cy + R * 0.05, R * 0.12, LIME);
                    mapPin(m, cx + R * 0.15, cy - R * 0.2, R * 0.12, CORAL);
                    mapPin(m, cx + R * 0.85, cy + R * 0.35, R * 0.12, Color.WHITE);
                    m.dispose();
                    double lx = cx + R * 0.7 * Math.cos(t * 0.7), ly = cy + R * 0.35 * Math.sin(t * 0.9), lr = R * 0.33;
                    g.setColor(W(45)); g.fill(new Ellipse2D.Double(lx - lr, ly - lr, 2 * lr, 2 * lr));
                    g.setColor(Color.WHITE); g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.draw(new Ellipse2D.Double(lx - lr, ly - lr, 2 * lr, 2 * lr)); g.draw(new Line2D.Double(lx + lr * 0.72, ly + lr * 0.72, lx + lr * 1.45, ly + lr * 1.45));
                    break;
                }
                case 2: {
                    double x0 = ax + aw * 0.08, y0 = h * 0.82, x1 = ax + aw * 0.35, y1 = h * 0.2, x2 = ax + aw * 0.6, y2 = h * 1.0, x3 = ax + aw * 0.86, y3 = h * 0.3;
                    g.setColor(W(150)); g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]{2, 9}, (float) (1000 - (t * 10) % 1000)));
                    g.draw(new CubicCurve2D.Double(x0, y0, x1, y1, x2, y2, x3, y3));
                    g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.setColor(Color.WHITE); g.draw(new Line2D.Double(x3, y3, x3, y3 - h * 0.22));
                    Path2D fl = new Path2D.Double(); fl.moveTo(x3, y3 - h * 0.22); fl.lineTo(x3 + h * 0.15, y3 - h * 0.18); fl.lineTo(x3, y3 - h * 0.13); fl.closePath();
                    g.setColor(LIME); g.fill(fl);
                    double base = (t * 0.07) % 0.9;
                    for (int k = 0; k < 2; k++) {
                        double u = Math.max(0, base - k * 0.07);
                        Point2D p = cubic(u, x0, y0, x1, y1, x2, y2, x3, y3); double s = h * 0.045, bob = Math.abs(Math.sin(t * 6 + k)) * 3;
                        g.setColor(k == 0 ? LIME : Color.WHITE);
                        g.fill(new Ellipse2D.Double(p.getX() - s, p.getY() - s * 4.6 - bob, s * 2, s * 2));
                        g.fill(new RoundRectangle2D.Double(p.getX() - s * 1.1, p.getY() - s * 2.5 - bob, s * 2.2, s * 2.6, s, s));
                    }
                    break;
                }
                default: {
                    RoundRectangle2D card = new RoundRectangle2D.Double(cx - R * 1.1, cy - R * 0.95, R * 2.2, R * 1.9, 20, 20);
                    g.setColor(new Color(255, 255, 255, 236)); g.fill(card);
                    int done = (int) ((t * 0.9) % 5);
                    for (int k = 0; k < 3; k++) {
                        double ry = card.getY() + R * 0.35 + k * R * 0.55, rx = card.getX() + R * 0.3, cr = R * 0.17;
                        g.setColor(k < done ? GREEN : new Color(0xE2E8F0)); g.fill(new Ellipse2D.Double(rx - cr, ry - cr, 2 * cr, 2 * cr));
                        if (k < done) new Ico("check", (int) (cr * 1.4), Color.WHITE).paintIcon(null, g, (int) (rx - cr * 0.7), (int) (ry - cr * 0.7));
                        g.setColor(new Color(0xCBD5E1)); g.fill(new RoundRectangle2D.Double(rx + cr * 1.8, ry - R * 0.05, R * (k == 1 ? 1.0 : 1.3), R * 0.1, 6, 6));
                    }
                    Color[] conf = {LIME, CORAL, Color.WHITE, PRIMARY};
                    for (int k = 0; k < 22; k++) {
                        double x = ax + ((k * 53.0) % Math.max(1, aw)), y = ((t * 50 + k * 37) % (h + 20)) - 10;
                        g.setColor(conf[k % 4]); g.fill(new RoundRectangle2D.Double(x, y, 7, 7, 3, 3));
                    }
                }
            }
        }
    }

    /* ───────────── Үндсэн компонентууд ───────────── */
    static class Bar extends JComponent {
        final String name; final int pct; double shown = 1; javax.swing.Timer timer;
        Bar(String n, int p) { name = n; pct = p; setPreferredSize(new Dimension(100, 40)); setMaximumSize(new Dimension(Integer.MAX_VALUE, 40)); setAlignmentX(Component.LEFT_ALIGNMENT); }
        @Override public void addNotify() {
            super.addNotify(); shown = 0;
            timer = new javax.swing.Timer(25, e -> { shown += 0.035; if (shown >= 1) { shown = 1; timer.stop(); } repaint(); });
            timer.start();
        }
        @Override public void removeNotify() { if (timer != null) timer.stop(); super.removeNotify(); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            g2.setFont(font(Font.PLAIN, 13f)); g2.setColor(TEXT); g2.drawString(name, 0, 14);
            String ps = pct + "%"; g2.setFont(font(Font.BOLD, 12.5f)); g2.setColor(pct == 100 ? GREEN : MUTED);
            g2.drawString(ps, getWidth() - g2.getFontMetrics().stringWidth(ps), 14);
            g2.setColor(LINE); g2.fill(new RoundRectangle2D.Double(0, 23, getWidth(), 8, 8, 8));
            double ez = 1 - Math.pow(1 - shown, 3);
            g2.setPaint(new GradientPaint(0, 0, PRIMARY, Math.max(1, getWidth()), 0, pct == 100 ? GREEN : mix(PRIMARY, LIME, 0.6f)));
            g2.fill(new RoundRectangle2D.Double(0, 23, getWidth() * pct / 100.0 * ez, 8, 8, 8));
            g2.dispose();
        }
    }

    /** Хэвтээ давхар зурвас + тайлбар (админ самбарын харьцаа). */
    static class Ratio extends JComponent {
        final int[] v; final Color[] c; final String[] n;
        Ratio(int[] v, Color[] c, String[] n) { this.v = v; this.c = c; this.n = n; setPreferredSize(new Dimension(100, 58)); setMaximumSize(new Dimension(Integer.MAX_VALUE, 58)); setAlignmentX(Component.LEFT_ALIGNMENT); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g); int w = getWidth(), tot = 0; for (int x : v) tot += x;
            g2.setClip(new RoundRectangle2D.Double(0, 0, w, 14, 14, 14));
            g2.setColor(LINE); g2.fillRect(0, 0, w, 14);
            double x = 0; for (int i = 0; i < v.length; i++) { double ww = tot == 0 ? 0 : w * (double) v[i] / tot; g2.setColor(c[i]); g2.fill(new Rectangle2D.Double(x, 0, ww + 1, 14)); x += ww; }
            g2.setClip(null); g2.setFont(font(Font.PLAIN, 12.5f)); int lx = 0;
            for (int i = 0; i < v.length; i++) {
                String s = n[i] + "  " + v[i] + (tot > 0 ? " (" + Math.round(100.0 * v[i] / tot) + "%)" : "");
                g2.setColor(c[i]); g2.fill(new Ellipse2D.Double(lx, 33, 10, 10));
                g2.setColor(MUTED); g2.drawString(s, lx + 16, 43); lx += 16 + g2.getFontMetrics().stringWidth(s) + 22;
            }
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
            Color track = isSelected() ? PRIMARY : dark ? new Color(0x2C3A55) : new Color(0xD9D5CB);
            if (!isEnabled()) track = alpha(track, 120);
            g2.setColor(track); g2.fillRoundRect(1, 2, 46, 24, 24, 24);
            g2.setColor(isEnabled() ? Color.WHITE : W(170)); g2.fillOval(isSelected() ? 25 : 3, 4, 20, 20);
            if (isFocusOwner()) { g2.setColor(alpha(PRIMARY, 120)); g2.setStroke(new BasicStroke(2f)); g2.drawRoundRect(0, 1, 47, 25, 25, 25); }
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
            setBorder(new EmptyBorder(13, 18, 13, 18)); setIconTextGap(8);
            setAlignmentX(Component.LEFT_ALIGNMENT);
            if (r != null) addActionListener(e -> r.run());
        }
        @Override public Dimension getMaximumSize() { return isMaximumSizeSet() ? super.getMaximumSize() : new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        RoundButton style(Color bg, Color fg) { this.bg = bg; this.fg = fg; repaint(); return this; }
        RoundButton ghost() { outline = LINE; return style(SURFACE, TEXT); }
        RoundButton icon(String kind) { setIcon(new Ico(kind, 18, fg)); return this; }
        RoundButton compact() { setMaximumSize(getPreferredSize()); return this; }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            boolean light = bg.equals(SURFACE) || bg.equals(FIELD) || bg.equals(BG) || bg.getAlpha() < 255;
            Color hover = light ? (bg.equals(SURFACE) ? FIELD : SOFT) : shade(bg, 0.9f);
            Color c = !isEnabled() ? bg : getModel().isPressed() ? (light ? SOFT : shade(bg, 0.82f)) : getModel().isRollover() ? hover : bg;
            g2.setColor(c); g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            if (outline != null) { g2.setColor(outline); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14); }
            if (isFocusOwner()) {
                g2.setColor(light ? PRIMARY : W(210)); g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(3, 3, getWidth() - 7, getHeight() - 7, 10, 10);
            }
            g2.dispose();
            if (getIcon() instanceof Ico) ((Ico) getIcon()).color = fg;
            super.paintComponent(g);
        }
        @Override public Color getForeground() { return fg == null ? super.getForeground() : fg; }
    }

    /** Жижиг дугуй дүрстэй товч. */
    static class IconBtn extends JButton {
        Color hover;
        IconBtn(String kind, int size, Color c, String tip, Runnable r) {
            super(new Ico(kind, size, c)); setToolTipText(tip);
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setRolloverEnabled(true);
            setBorder(new EmptyBorder(8, 8, 8, 8)); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            getAccessibleContext().setAccessibleName(tip);
            addActionListener(e -> r.run());
        }
        IconBtn hover(Color c) { hover = c; return this; }
        @Override public Dimension getMaximumSize() { return getPreferredSize(); }
        @Override protected void paintComponent(Graphics g) {
            if (getModel().isRollover() || isFocusOwner()) {
                Graphics2D g2 = smooth(g); g2.setColor(hover != null ? hover : FIELD); g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1); g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    static class Card extends JPanel {
        Color fill;
        Card() { setOpaque(false); setBorder(new EmptyBorder(18, 18, 20, 18)); setAlignmentX(Component.LEFT_ALIGNMENT); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g); int w = getWidth(), h = getHeight();
            g2.setColor(new Color(14, 27, 51, dark ? 80 : 14)); g2.fillRoundRect(0, 3, w, h - 3, 22, 22);
            g2.setColor(fill != null ? fill : SURFACE); g2.fillRoundRect(0, 0, w - 1, h - 3, 22, 22);
            g2.setColor(LINE); g2.drawRoundRect(0, 0, w - 1, h - 3, 22, 22);
            g2.dispose();
        }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
    }

    /** Шилэн (хагас тунгалаг) самбар — бэх өнгийн дэвсгэр дээр. */
    static class Glass extends JPanel {
        Glass(LayoutManager l) { super(l); setOpaque(false); setAlignmentX(Component.LEFT_ALIGNMENT); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g); g2.setColor(W(18)); g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g2.setColor(W(30)); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18); g2.dispose();
        }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
    }

    /** Булангаа дугуйруулсан дөрвөлжин хөрөг (зураг эсвэл эхний үсэг). */
    static class Avatar extends JComponent {
        transient BufferedImage img; final String init; final int s; final Color color;
        Avatar(String photo, String name, int size, Color color) {
            s = size; this.color = color;
            init = name == null || name.isEmpty() ? "?" : name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase();
            try { if (photo != null) img = ImageIO.read(appFile(photo)); } catch (IOException e) { img = null; }
            Dimension d = new Dimension(size, size); setPreferredSize(d); setMinimumSize(d); setMaximumSize(d);
            setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.translate(0, (getHeight() - s) / 2);
            RoundRectangle2D shape = new RoundRectangle2D.Double(0, 0, s, s, s * 0.42, s * 0.42);
            g2.setPaint(new GradientPaint(0, 0, mix(color, Color.WHITE, 0.12f), s, s, shade(color, 0.78f))); g2.fill(shape);
            if (img != null) {
                g2.clip(shape);
                int side = Math.min(img.getWidth(), img.getHeight());
                g2.drawImage(img, 0, 0, s, s, (img.getWidth() - side) / 2, (img.getHeight() - side) / 2, (img.getWidth() + side) / 2, (img.getHeight() + side) / 2, null);
            } else {
                g2.setColor(Color.WHITE); g2.setFont(font(Font.BOLD, s * 0.42f));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(init, (s - fm.stringWidth(init)) / 2, (s + fm.getAscent() - fm.getDescent()) / 2);
            }
            g2.dispose();
        }
    }

    /** Өнгөт дэвсгэртэй дүрс. */
    static class IconTile extends JComponent {
        final String kind; final int s; final Color bg, fg; final boolean circle;
        IconTile(String kind, int s, Color bg, Color fg, boolean circle) {
            this.kind = kind; this.s = s; this.bg = bg; this.fg = fg; this.circle = circle;
            Dimension d = new Dimension(s, s); setPreferredSize(d); setMinimumSize(d); setMaximumSize(d); setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g); g2.translate(0, (getHeight() - s) / 2);
            g2.setColor(bg);
            if (circle) g2.fillOval(0, 0, s, s); else g2.fillRoundRect(0, 0, s, s, s * 2 / 5, s * 2 / 5);
            int is = (int) (s * 0.52); new Ico(kind, is, fg).paintIcon(this, g2, (s - is) / 2, (s - is) / 2);
            g2.dispose();
        }
    }

    /** Дугуй дотор тоо. top==true бол дээд талдаа тулна. */
    static class Badge extends JComponent {
        final String t; final int s; final Color bg, fg; final boolean top;
        Badge(String t, int s, Color bg, Color fg, boolean top) {
            this.t = t; this.s = s; this.bg = bg; this.fg = fg; this.top = top;
            Dimension d = new Dimension(s, s); setPreferredSize(d); setMinimumSize(d); setMaximumSize(d);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g); g2.translate(0, top ? 0 : (getHeight() - s) / 2);
            g2.setColor(bg); g2.fillRoundRect(0, 0, s, s, s * 2 / 5, s * 2 / 5);
            g2.setColor(fg); g2.setFont(font(Font.BOLD, s * 0.46f)); FontMetrics fm = g2.getFontMetrics();
            g2.drawString(t, (s - fm.stringWidth(t)) / 2, (s + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }

    /** Өргөнд тааруулан мөр шилждэг текст. */
    static class Wrap extends JTextArea {
        private int lastWidth = -1;
        Wrap(String text, float size, int style, Color c) {
            super();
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

    /** Гүйлгэх хэсэг: агуулга цонхны өргөнөөс хэзээ ч хэтрэхгүй. */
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
        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) { }
        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            Graphics2D g2 = smooth(g); g2.setColor(dark ? new Color(0x34425E) : new Color(0xCFCAC0));
            g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8); g2.dispose();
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
                Graphics2D g2 = smooth(g); g2.setFont(getFont()); g2.setColor(alpha(MUTED, 160));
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
            box = new JPanel(new BorderLayout(10, 0)) {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = smooth(g); boolean f = in.isFocusOwner();
                    g2.setColor(f ? SURFACE : FIELD); g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                    if (f && !bad) { g2.setColor(alpha(PRIMARY, 45)); g2.setStroke(new BasicStroke(4f)); g2.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 14, 14); }
                    g2.setColor(bad ? RED : f ? PRIMARY : LINE); g2.setStroke(new BasicStroke(bad || f ? 1.6f : 1f));
                    g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 14, 14); g2.dispose();
                }
            };
            box.setOpaque(false); box.setBorder(new EmptyBorder(0, 14, 0, 8)); box.setAlignmentX(Component.LEFT_ALIGNMENT);
            box.setPreferredSize(new Dimension(100, 48)); box.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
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
            box.setCursor(Cursor.getPredefinedCursor(Cursor.TEXT_CURSOR));
            box.addMouseListener(new MouseAdapter() { @Override public void mousePressed(MouseEvent e) { in.requestFocusInWindow(); } });
            in.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { box.repaint(); }
                @Override public void focusLost(FocusEvent e) { box.repaint(); }
            });
            onChange(in, this::clearError);
            err = label(" ", 12f, Font.PLAIN, RED); err.setVisible(false);
            JLabel t = label(title, 12.5f, Font.BOLD, MUTED); t.setLabelFor(in);
            add(t); add(gap(6)); add(box); add(gap(3)); add(err); add(gap(12));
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
    static JPanel hbox() {
        JPanel p = new JPanel() { @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); } };
        p.setLayout(new BoxLayout(p, BoxLayout.X_AXIS)); p.setOpaque(false); p.setAlignmentX(Component.LEFT_ALIGNMENT); return p;
    }
    static Card column() { Card c = new Card(); c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS)); return c; }
    static Component gap(int h) { return Box.createRigidArea(new Dimension(0, h)); }
    static Component hgap(int w) { return Box.createRigidArea(new Dimension(w, 0)); }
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
        JPanel p = new JPanel(new GridLayout(1, cols, 10, 0)) {
            @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        p.setOpaque(false); p.setAlignmentX(Component.LEFT_ALIGNMENT); for (JComponent c : cs) p.add(c); return p;
    }
    /** Босоо тэнхлэгээр дунд нь байрлуулж, өргөнөөр дүүргэнэ. */
    static JPanel vmid(JComponent c) {
        JPanel w = new JPanel(new GridBagLayout()); w.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints(); gc.weightx = 1; gc.fill = GridBagConstraints.HORIZONTAL; w.add(c, gc); return w;
    }
    /** Зүүн (агуулга) + баруун (жижиг элемент) мөр. */
    static JPanel split(JComponent left, JComponent right) {
        JPanel p = new JPanel(new BorderLayout(12, 0)) {
            @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        p.setOpaque(false); p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(left, BorderLayout.CENTER);
        if (right != null) { JPanel r = new JPanel(new GridBagLayout()); r.setOpaque(false); r.add(right); p.add(r, BorderLayout.EAST); }
        return p;
    }
    /** Дүрс + агуулга + баруун элементтэй мөр. */
    static JPanel row(JComponent lead, JComponent body, JComponent trail) {
        JPanel r = new JPanel(new BorderLayout(14, 0)) {
            @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        r.setOpaque(false); r.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (lead != null) r.add(lead, BorderLayout.WEST);
        r.add(vmid(body), BorderLayout.CENTER);
        if (trail != null) { JPanel t = new JPanel(new GridBagLayout()); t.setOpaque(false); t.add(trail); r.add(t, BorderLayout.EAST); }
        return r;
    }
    static JPanel textPair(String title, String sub) {
        JPanel tx = vbox(); tx.add(label(title, 14.5f, Font.BOLD, TEXT));
        if (sub != null) { tx.add(gap(2)); tx.add(new Wrap(sub, 12.5f, Font.PLAIN, MUTED)); }
        return tx;
    }
    static RoundButton button(String t, Color bg, Runnable r) { return new RoundButton(t, bg, r); }
    static RoundButton small(String t, Color bg, Runnable r) {
        RoundButton b = button(t, bg, r); b.setFont(font(Font.BOLD, 12.5f)); b.setBorder(new EmptyBorder(9, 12, 9, 12)); b.setIconTextGap(6); return b;
    }
    static JScrollPane scroll(Page c) {
        JScrollPane s = new JScrollPane(c); s.setBorder(null);
        s.setOpaque(false); s.getViewport().setOpaque(true); s.getViewport().setBackground(BG);
        s.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        JScrollBar v = s.getVerticalScrollBar(); v.setUI(new SlimBar()); v.setUnitIncrement(18); v.setPreferredSize(new Dimension(10, 0)); v.setOpaque(false);
        return s;
    }
    /** Гүйлгэдэг хуудас. Агуулгын өргөн max-аас хэтрэхгүй, дунд нь байрлана. */
    static JScrollPane page(JComponent content, int top, int side, int max) {
        Page p = new Page() {
            @Override public void doLayout() {
                // Утас шиг нарийн цонхонд хажуугийн зай багасна
                int sd = getWidth() > 0 && getWidth() < 560 ? Math.min(side, 14) : side, tp = getWidth() > 0 && getWidth() < 560 ? Math.min(top, 16) : top;
                Insets in = getInsets(); if (in.left != sd || in.top != tp) setBorder(new EmptyBorder(tp, sd, tp + 8, sd));
                super.doLayout();
            }
        };
        p.setLayout(new BorderLayout()); p.setBorder(new EmptyBorder(top, side, top + 8, side));
        p.add(new Center(content, max), BorderLayout.NORTH); return scroll(p);
    }
    static JPanel screen(Component top, Component center, Component bottom) {
        JPanel s = new JPanel(new BorderLayout()); s.setBackground(BG);
        if (top != null) s.add(top, BorderLayout.NORTH);
        s.add(center, BorderLayout.CENTER);
        if (bottom != null) s.add(bottom, BorderLayout.SOUTH);
        return s;
    }
    /** Дээд мөр: буцах товч, лого, гарчиг, баруун талын нэмэлтүүд. */
    static JPanel appBar(String title, Runnable back, JComponent... right) {
        JPanel h = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(SURFACE); g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(LINE); g.fillRect(0, getHeight() - 1, getWidth(), 1);
            }
        };
        h.setLayout(new BoxLayout(h, BoxLayout.X_AXIS));
        h.setBorder(new EmptyBorder(12, back != null ? 10 : 20, 12, 20));
        if (back != null) { h.add(new IconBtn("back", 22, TEXT, "Буцах", back)); h.add(hgap(4)); }
        h.add(new Logo(34)); h.add(hgap(12));
        h.add(label(title, 17f, Font.BOLD, TEXT));
        h.add(Box.createHorizontalGlue()); h.add(hgap(10));
        if (DEV_MODE) h.add(chip("BETA", INK, LIME));
        for (JComponent c : right) { h.add(hgap(10)); h.add(c); }
        return h;
    }
    static JLabel chip(String t, Color bg, Color fg) {
        JLabel l = new JLabel(t) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = smooth(g); g2.setColor(bg); g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight()); g2.dispose();
                super.paintComponent(g);
            }
            @Override public Dimension getMaximumSize() { return getPreferredSize(); }
        };
        l.putClientProperty("html.disable", Boolean.TRUE);
        l.setFont(font(Font.BOLD, 11f)); l.setForeground(fg); l.setBorder(new EmptyBorder(4, 10, 4, 10)); l.setIconTextGap(5);
        l.setAlignmentX(Component.LEFT_ALIGNMENT); return l;
    }
    static JLabel heading(String t) { return label(t, 19f, Font.BOLD, TEXT); }
    static JLabel caption(String t) { return label(t.toUpperCase(), 11.5f, Font.BOLD, MUTED); }
    static JPanel pageTitle(String title, String sub) {
        JPanel p = vbox(); p.add(label(title, 28f, Font.BOLD, TEXT));
        if (sub != null) { p.add(gap(4)); p.add(new Wrap(sub, 14f, Font.PLAIN, MUTED)); }
        return p;
    }
    /** Дүрс + гарчиг + утга бүхий мэдээллийн мөр. */
    static void infoRow(JPanel c, String icon, String k, String v) {
        JPanel tx = vbox(); tx.add(label(k, 12f, Font.PLAIN, MUTED)); tx.add(gap(2));
        tx.add(new Wrap(v == null || v.isEmpty() ? "—" : v, 15f, Font.BOLD, TEXT));
        c.add(row(new IconTile(icon, 40, SOFT, ON_SOFT, false), tx, null)); c.add(gap(14));
    }
    static JPanel emptyState(String icon, String text) {
        Card c = column(); c.setBorder(new EmptyBorder(30, 20, 32, 20));
        c.add(centered(new IconTile(icon, 56, SOFT, ON_SOFT, false))); c.add(gap(14));
        c.add(new Center(new Wrap(text, 14f, Font.PLAIN, MUTED), 320));
        return c;
    }

    /** Чагтлах нүдний дүрс. */
    static Icon checkIcon(boolean on) {
        return new Icon() {
            @Override public int getIconWidth() { return 22; }
            @Override public int getIconHeight() { return 22; }
            @Override public void paintIcon(Component c, Graphics g0, int x, int y) {
                Graphics2D g = smooth(g0); g.translate(x, y);
                if (on) { g.setColor(PRIMARY); g.fillRoundRect(1, 1, 20, 20, 8, 8); new Ico("check", 16, Color.WHITE).paintIcon(c, g, 3, 3); }
                else { g.setColor(FIELD); g.fillRoundRect(1, 1, 20, 20, 8, 8); g.setColor(MUTED); g.setStroke(new BasicStroke(1.5f)); g.drawRoundRect(1, 1, 20, 20, 8, 8); }
                g.dispose();
            }
        };
    }
    static JCheckBox checkBox(String text) {
        JCheckBox cb = new JCheckBox(text); cb.setOpaque(false); cb.setFont(font(Font.BOLD, 14f));
        cb.setForeground(TEXT); cb.setAlignmentX(Component.LEFT_ALIGNMENT); cb.setFocusPainted(false); cb.setIconTextGap(12);
        cb.setIcon(checkIcon(false)); cb.setSelectedIcon(checkIcon(true)); cb.setRolloverIcon(checkIcon(false)); cb.setRolloverSelectedIcon(checkIcon(true));
        cb.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return cb;
    }

    /* ───────────── Харилцах цонх, мэдэгдэл ───────────── */
    /** Дэлгэцийг бүдгэрүүлж, дугуй булантай цонх нээнэ. ok дарвал true. cancel == null бол ганц товчтой. */
    static boolean dialog(String title, JComponent body, String ok, Color okColor, String cancel) {
        JDialog d = new JDialog(frame, title, true);
        d.setUndecorated(true);
        boolean clear = frame.getGraphicsConfiguration().getDevice().isWindowTranslucencySupported(GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSLUCENT);
        boolean[] result = {false};
        JPanel p = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = smooth(g);
                if (!clear) { g2.setColor(SURFACE); g2.fillRect(0, 0, getWidth(), getHeight()); }
                g2.setColor(SURFACE); g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 24, 24);
                g2.setColor(LINE); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 24, 24); g2.dispose();
            }
        };
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); p.setOpaque(!clear); p.setBorder(new EmptyBorder(24, 24, 22, 24));
        p.add(body); p.add(gap(22));
        RoundButton yes = button(ok, okColor, () -> { result[0] = true; d.dispose(); });
        RoundButton no = null;
        if (cancel != null) { no = button(cancel, SURFACE, d::dispose).ghost(); p.add(grid(2, no, yes)); }
        else p.add(grid(1, yes));
        d.setContentPane(p);
        if (clear) d.setBackground(new Color(0, 0, 0, 0));
        // Аюултай үйлдэл дээр Enter санамсаргүй батлахаас сэргийлнэ
        RoundButton def = no != null && okColor.equals(RED) ? no : yes;
        d.getRootPane().setDefaultButton(def);
        if (clear) d.getRootPane().setOpaque(false); else d.getRootPane().setBackground(SURFACE);
        d.getRootPane().registerKeyboardAction(e -> d.dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        d.addWindowListener(new WindowAdapter() { @Override public void windowOpened(WindowEvent e) { def.requestFocusInWindow(); } });
        int w = 400;
        p.setSize(w, 1000); layoutTree(p); layoutTree(p);
        d.setSize(w, p.getPreferredSize().height);
        d.setLocationRelativeTo(frame);
        JComponent dim = new JComponent() {
            @Override protected void paintComponent(Graphics g) { g.setColor(new Color(6, 10, 22, 130)); g.fillRect(0, 0, getWidth(), getHeight()); }
        };
        dim.addMouseListener(new MouseAdapter() { });
        Component oldGlass = frame.getGlassPane();
        frame.setGlassPane(dim); dim.setVisible(true);
        try { d.setVisible(true); }
        finally { dim.setVisible(false); frame.setGlassPane(oldGlass); }
        return result[0];
    }
    static void layoutTree(Component c) {
        if (c instanceof Container) { ((Container) c).doLayout(); for (Component k : ((Container) c).getComponents()) layoutTree(k); }
    }
    static JPanel message(String title, String text) {
        JPanel p = vbox(); p.add(label(title, 18f, Font.BOLD, TEXT)); p.add(gap(8)); p.add(new Wrap(text, 14f, Font.PLAIN, MUTED)); return p;
    }
    static void info(String title, String text) { dialog(APP, message(title, text), "Ойлголоо", PRIMARY, null); }
    static boolean confirm(String title, String text, String ok, Color c) { return dialog(APP, message(title, text), ok, c, "Болих"); }

    static JComponent toastView;
    static javax.swing.Timer toastTimer;
    static void toast(String text) {
        JLayeredPane layer = frame.getLayeredPane();
        if (toastView != null) layer.remove(toastView);
        if (toastTimer != null) toastTimer.stop();
        JLabel l = chip(text, INK, Color.WHITE); l.setFont(font(Font.BOLD, 13f));
        l.setIcon(new Ico("check", 16, LIME)); l.setIconTextGap(8);
        l.setBorder(new EmptyBorder(12, 18, 12, 22)); l.setHorizontalAlignment(SwingConstants.CENTER);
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
        Set<String> have = new HashSet<>(Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames(Locale.ROOT)));
        F = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
        for (String fam : new String[]{"Segoe UI", "Inter", "Noto Sans", "DejaVu Sans"})
            if (have.contains(fam)) { F = new Font(fam, Font.PLAIN, 14); break; }
        UIManager.put("ToolTip.font", font(Font.PLAIN, 12f));
        UIManager.put("Button.disabledText", new ColorUIResource(0xEEF2F7));
    }

    public static void main(String[] a) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(() -> {
            setupLook();
            loadSettings();
            Db.loadConf();
            frame = new JFrame(APP);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            // Жижиг дэлгэц, 125-150% масштаб дээр цонх дэлгэцээс гарахгүй. Сүүлд ашигласан хэмжээг санана.
            Rectangle scr = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            int w = Math.max(380, Math.min(intSetting("w", 480), scr.width)), h = Math.max(520, Math.min(intSetting("h", 820), scr.height));
            frame.setSize(w, h);
            frame.setMinimumSize(new Dimension(Math.min(380, scr.width), Math.min(560, scr.height)));
            frame.setLocationRelativeTo(null);
            frame.setIconImage(appIcon());
            frame.add(root);
            frame.addWindowListener(new WindowAdapter() { @Override public void windowClosing(WindowEvent e) { saveWindow(); } });
            frame.addWindowListener(new WindowAdapter() { @Override public void windowClosed(WindowEvent e) { Db.close(); } });
            // Драйвер → MySQL холболт → хүснэгтүүд. Болохгүй бол холболтын тохиргооны дэлгэц гарна.
            if (!Db.driverFound()) show("dbsetup");
            else { dbError = connectAndPrepare(); show(dbError == null ? "login" : "dbsetup"); }
            frame.setVisible(true);
            if (Boolean.parseBoolean(settings.getProperty("max", "false"))) frame.setExtendedState(Frame.MAXIMIZED_BOTH);
            if (imported > 0) info("Өгөгдөл шилжүүллээ", imported + " хэрэглэгчийг хуучин careerexplorer_users.dat файлаас MySQL руу шилжүүллээ.");
        });
    }

    static Image appIcon() {
        BufferedImage im = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Logo.draw(g, 64); g.dispose();
        return im;
    }

    static String current = "login";
    static void show(String name) {
        if (!name.equals("dbsetup")) {
            // Дэлгэц бүр өгөгдлийн сангийн хамгийн сүүлийн төлөвийг харуулна (Workbench-ээр өөрчилсөн ч)
            String err = reload();
            if (err != null) { dbError = err; me = null; isAdmin = false; name = "dbsetup"; }
            else {
                if (me != null) {
                    User fresh = byId(me.id);
                    if (fresh == null || fresh.banned) {
                        me = null;
                        if (!name.equals("login") && !name.equals("signup")) {
                            name = "login";
                            String msg = fresh == null ? "Таны бүртгэл устгагдсан байна." : BANNED_MSG;
                            SwingUtilities.invokeLater(() -> info("Бүртгэл", msg));
                        }
                    } else me = fresh;
                }
                if (isAdmin) {
                    boolean still = false; for (Admin a : admins) if (a.id == adminId) still = true;
                    if (!still) { isAdmin = false; if (name.equals("admin")) name = "login"; }
                }
            }
        }
        current = name;
        savedListeners.clear();
        JPanel p;
        switch (name) {
            case "signup": p = signupPanel(); break;
            case "terms":  p = termsPanel(); break;
            case "main":   p = mainPanel(); break;
            case "edit":   p = editPanel(); break;
            case "admin":  p = adminPanel(); break;
            case "dbsetup": p = dbsetupPanel(); break;
            default:       p = loginPanel();
        }
        root.removeAll(); // хуучин дэлгэцийн хөдөлгөөнт таймерууд зогсоно
        root.add(p, BorderLayout.CENTER);
        root.revalidate(); root.repaint();
    }
    /** Сэдэв солигдсоны дараа одоогийн дэлгэцийг шинээр зурна. */
    static void rebuild() { frame.setIconImage(appIcon()); show(current); }

    static void enter(User u) {
        isAdmin = false; me = u; startTab = "home"; show(u.termsOk ? "main" : "terms");
    }
    static void logout() { isAdmin = false; adminName = ""; adminId = 0; me = null; startTab = "home"; adminTab = "dash"; adminQuery = ""; adminFilter = 0; show("login"); }
    static void askLogout() { if (confirm("Гарах уу?", "Та бүртгэлээсээ гарах гэж байна.", "Гарах", RED)) logout(); }

    static final String BANNED_MSG = "Таны бүртгэл дүрэм зөрчсөн тул хар жагсаалтад орсон байна. Админтай холбогдоно уу.";

    /** Жишээ хэрэглэгч сонгоно: эхлээд үндсэн жишээ дугаар, байхгүй бол тухайн төрлийн хориогүй өөр хэрэглэгч. */
    static User pickDemo(String role, String ph) {
        User u = byPhone(ph);
        if (u != null && !u.banned && role.equals(u.role)) return u;
        for (User x : users) if (role.equals(x.role) && !x.banned) return x;
        return null;
    }
    /** Жишээ хэрэглэгчээр нэвтэрнэ. Устгагдсан/хориглогдсон бол өөр хэрэглэгч сонгоно, огт байхгүй бол сэргээхийг санал болгоно. */
    static void demoLogin(String role, String ph) {
        String err0 = reload(); if (err0 != null) { dbError = err0; show("dbsetup"); return; }
        String kind = "org".equals(role) ? "байгууллага" : "ажил хайгч";
        User u = pickDemo(role, ph);
        if (u == null) {
            if (!confirm("Жишээ " + kind + " алга", "Нэвтрэх боломжтой " + kind + " үлдээгүй байна (устгагдсан эсвэл хар жагсаалтад орсон). Жишээ хэрэглэгчдийг сэргээх үү?", "Сэргээх", PRIMARY)) return;
            if (!db(() -> Db.seedDemo())) return;
            String err = reload(); if (err != null) { dbError = err; show("dbsetup"); return; }
            u = pickDemo(role, ph);
            if (u == null) { info("Нэвтрэх боломжгүй", "Жишээ " + kind + "ийн дугаар өөр бүртгэлд ашиглагдаж байна. Админ эрхээр шалгана уу."); return; }
        }
        boolean other = !u.phone.equals(ph);
        enter(u);
        if (other) toast("Жишээ хэрэглэгч: " + u.name);
    }

    /* ───────────── Нэвтрэх ─────────────
     * Жижиг цонх: дээд хэсэгт хөдөлгөөнт топографи, доороос нь цагаан "хуудас" гарч ирнэ.
     * Том цонх: зүүн талд танилцуулга, баруун талд нэвтрэх хэсэг (сунахгүй). */
    static class LoginScreen extends JPanel {
        final long t0 = System.nanoTime(); javax.swing.Timer timer;
        boolean wide; int rightW;
        final JComponent hero, brandWrap, colWrap; final JScrollPane sp; final Page holder; final Sheet sheet; final JPanel col;
        final JLabel title, tagline;
        LoginScreen(JComponent hero, JScrollPane sp, Page holder, Sheet sheet, JPanel col, JComponent colWrap, JComponent brandWrap, JLabel title, JLabel tagline) {
            super(null); setOpaque(true);
            this.hero = hero; this.sp = sp; this.holder = holder; this.sheet = sheet; this.col = col; this.colWrap = colWrap; this.brandWrap = brandWrap;
            this.title = title; this.tagline = tagline;
            add(hero); add(sp); hero.setVisible(false);
        }
        @Override public void addNotify() {
            super.addNotify();
            timer = new javax.swing.Timer(40, e -> {
                if (!isShowing()) return;
                if (wide) repaint(0, 0, getWidth() - rightW, getHeight());
                else repaint(0, 0, getWidth(), Math.min(getHeight(), brandWrap.getHeight() + 40));
            });
            timer.start();
        }
        @Override public void removeNotify() { if (timer != null) timer.stop(); super.removeNotify(); }
        void mode(boolean w) {
            wide = w; hero.setVisible(w);
            GridBagLayout gl = (GridBagLayout) sheet.getLayout(); GridBagConstraints gc = gl.getConstraints(colWrap); sheet.flat = w;
            if (w) {
                holder.remove(brandWrap); col.add(brandWrap, 0);
                brandWrap.setBorder(new EmptyBorder(0, 0, 26, 0));
                sheet.setBorder(new EmptyBorder(40, 56, 40, 56)); gc.anchor = GridBagConstraints.CENTER; gc.weighty = 1;
            } else {
                col.remove(brandWrap); holder.add(brandWrap, BorderLayout.NORTH);
                brandWrap.setBorder(new EmptyBorder(40, 20, 30, 20));
                sheet.setBorder(new EmptyBorder(30, 22, 30, 22)); gc.anchor = GridBagConstraints.NORTH; gc.weighty = 1;
            }
            gl.setConstraints(colWrap, gc);
            title.setForeground(w ? TEXT : Color.WHITE); tagline.setForeground(w ? MUTED : W(215));
            holder.revalidate(); repaint();
        }
        @Override public void doLayout() {
            int w = getWidth(), h = getHeight();
            boolean nw = w >= 980;
            if (nw != wide || (!wide && brandWrap.getParent() != holder)) mode(nw);
            if (wide) {
                rightW = Math.max(460, Math.min(580, (int) (w * 0.40)));
                int lw = w - rightW, hw = Math.min(560, lw - 2 * 72);
                hero.setSize(hw, 10); hero.doLayout();
                int hh = hero.getPreferredSize().height;
                hero.setBounds(72, Math.max(48, (h - hh) / 2), hw, hh);
                sp.setBounds(lw, 0, rightW, h);
            } else {
                rightW = 0; sp.setBounds(0, 0, w, h);
            }
        }
        @Override protected void paintComponent(Graphics g) {
            int w = getWidth(), h = getHeight();
            if (w < 2 || h < 40) return;
            Graphics2D g2 = smooth(g);
            int lw = wide ? w - rightW : w;
            double t = (System.nanoTime() - t0) / 1e9;
            Graphics2D sg = (Graphics2D) g2.create(); sg.clipRect(0, 0, lw, h); topo(sg, lw, h, t, true); sg.dispose();
            if (wide) { g2.setColor(SURFACE); g2.fillRect(lw, 0, w - lw, h); }
            g2.dispose();
        }
    }

    static JPanel glassFeature(String icon, String title, String sub) {
        Glass g = new Glass(new BorderLayout(14, 0)); g.setBorder(new EmptyBorder(14, 14, 14, 16));
        g.add(new IconTile(icon, 44, LIME, INK, false), BorderLayout.WEST);
        JPanel tx = vbox(); tx.add(label(title, 15.5f, Font.BOLD, Color.WHITE)); tx.add(gap(2)); tx.add(label(sub, 13f, Font.PLAIN, W(200)));
        g.add(vmid(tx), BorderLayout.CENTER);
        return g;
    }

    static JPanel loginPanel() {
        // Том дэлгэцийн танилцуулга
        JPanel hero = vbox();
        if (DEV_MODE) { hero.add(chip("BETA", LIME, INK)); hero.add(gap(18)); }
        hero.add(new Wrap("Ажлаа 1 өдөр\nтуршаад үз", 48f, Font.BOLD, Color.WHITE)); hero.add(gap(14));
        hero.add(new Wrap("Ажил хайгч 1 өдрийн туршилтаар жинхэнэ ажлыг хийж үзэж, байгууллага тохирох хүнээ олно.", 16f, Font.PLAIN, W(215)));
        hero.add(gap(28));
        String[] fi = {"search", "route", "flag"};
        for (int i = 1; i < 4; i++) { hero.add(glassFeature(fi[i - 1], Slides.T[i].replace("\n", " "), Slides.S[i].replace("\n", " "))); hero.add(gap(12)); }
        int orgs = 0, seekers = 0; for (User u : users) if (!u.banned) { if ("org".equals(u.role)) orgs++; else seekers++; }
        hero.add(gap(14));

        // Лого, нэр
        JPanel brand = vbox();
        JLabel title = label(APP, 30f, Font.BOLD, Color.WHITE);
        JLabel tagline = label(DEV_MODE ? "Ажлаа 1 өдөр туршаад үз · BETA" : "Ажлаа 1 өдөр туршаад үз", 14f, Font.PLAIN, W(215));
        brand.add(centered(new Logo(68))); brand.add(gap(14));
        brand.add(centered(title)); brand.add(gap(4)); brand.add(centered(tagline));
        Center brandWrap = new Center(brand, 420); brandWrap.setBorder(new EmptyBorder(40, 20, 30, 20));

        // Маягт
        JPanel form = vbox();
        form.add(label("Тавтай морил", 23f, Font.BOLD, TEXT)); form.add(gap(4));
        form.add(new Wrap("Утасны дугаар, нууц үгээ оруулж нэвтэрнэ үү", 13.5f, Font.PLAIN, MUTED)); form.add(gap(20));
        Field phone = new Field("Утасны дугаар", "8 оронтой дугаар", "", false, "phone").digits(8);
        Field pass = new Field("Нууц үг", "Нууц үгээ оруулна уу", "", true, "lock");
        Runnable doLogin = () -> {
            String ph = phone.text(), pw = pass.in.value();
            if (!validPhone(ph)) { phone.error("8 оронтой утасны дугаар оруулна уу"); return; }
            if (pw.isEmpty()) { pass.error("Нууц үгээ оруулна уу"); return; }
            String err = reload(); if (err != null) { dbError = err; show("dbsetup"); return; }
            for (Admin ad : admins)
                if (ad.phone.equals(ph) && hash(pw, ad.salt).equals(ad.hash)) { isAdmin = true; adminName = ad.name; adminId = ad.id; me = null; adminTab = "dash"; show("admin"); return; }
            User u = byPhone(ph);
            if (u != null && hash(pw, u.salt).equals(u.hash)) {
                if (u.banned) info("Нэвтрэх боломжгүй", BANNED_MSG); else enter(u);
                return;
            }
            pass.error("Утас эсвэл нууц үг буруу байна");
        };
        onEnter(doLogin, phone, pass);
        form.add(phone); form.add(pass); form.add(gap(2));
        form.add(button("Нэвтрэх", PRIMARY, doLogin));
        form.add(gap(10));
        form.add(button("Шинээр бүртгүүлэх", SURFACE, () -> show("signup")).ghost());
        if (DEV_MODE) {
            form.add(gap(20));
            form.add(line()); form.add(gap(14));
            form.add(centered(label("Жишээ хэрэглэгчээр орж үзэх", 12.5f, Font.PLAIN, MUTED))); form.add(gap(10));
            form.add(grid(2, small("Ажил хайгч", FIELD, () -> demoLogin("seeker", "99220001")).style(FIELD, TEXT).icon("briefcase"),
                             small("Байгууллага", FIELD, () -> demoLogin("org", "99110001")).style(FIELD, TEXT).icon("building")));
        }

        form.add(gap(18));
        JLabel dbl = label("MySQL · " + Db.describe(), 12f, Font.PLAIN, MUTED); dbl.setIcon(new Ico("db", 14, MUTED)); dbl.setIconTextGap(6);
        form.add(centered(dbl));
        JPanel col = vbox(); col.add(form);
        Sheet sheet = new Sheet();
        sheet.setOpaque(false); sheet.setBorder(new EmptyBorder(30, 22, 30, 22));
        GridBagConstraints gc = new GridBagConstraints(); gc.fill = GridBagConstraints.HORIZONTAL; gc.weightx = 1; gc.weighty = 1; gc.anchor = GridBagConstraints.NORTH;
        Center colWrap = new Center(col, 400);
        sheet.add(colWrap, gc);
        Page holder = new Page(); holder.fillHeight = true; holder.setLayout(new BorderLayout());
        holder.add(brandWrap, BorderLayout.NORTH); holder.add(sheet, BorderLayout.CENTER);
        JScrollPane sp = scroll(holder); sp.getViewport().setOpaque(false);
        sp.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        return new LoginScreen(hero, sp, holder, sheet, col, colWrap, brandWrap, title, tagline);
    }

    /** Нэвтрэх маягтын цагаан "хуудас" (жижиг цонхонд дээд булангууд дугуй). */
    static class Sheet extends JPanel {
        boolean flat;
        Sheet() { super(new GridBagLayout()); }
        @Override protected void paintComponent(Graphics g) {
                if (flat) return;
                Graphics2D g2 = smooth(g); g2.setColor(SURFACE); g2.fillRoundRect(0, 0, getWidth(), getHeight() + 40, 34, 34);
                g2.setColor(LINE); g2.fillRoundRect(getWidth() / 2 - 22, 10, 44, 5, 5, 5); g2.dispose();
        }
    }

    /* ───────────── MySQL холболтын тохиргоо ───────────── */
    static Card noticeCard(Color c, String icon, String title, String text) {
        Card k = new Card(); k.setLayout(new BorderLayout(14, 0)); k.fill = mix(SURFACE, c, dark ? 0.16f : 0.08f);
        k.add(new IconTile(icon, 40, alpha(c, dark ? 70 : 34), c, false), BorderLayout.WEST);
        JPanel tx = vbox(); tx.add(label(title, 15f, Font.BOLD, TEXT)); tx.add(gap(4)); tx.add(new Wrap(text, 13.5f, Font.PLAIN, MUTED));
        k.add(tx, BorderLayout.CENTER);
        return k;
    }
    static JPanel dbsetupPanel() {
        boolean driver = Db.driverFound();
        JPanel p = vbox();
        p.add(row(new IconTile("db", 52, SOFT, ON_SOFT, false),
                  pageTitle("MySQL холболт", "Апп бүх өгөгдлөө таны компьютер дээрх MySQL өгөгдлийн санд хадгална."), null));
        p.add(gap(20));
        if (!driver) {
            Card k = noticeCard(AMBER, "info", "MySQL драйвер олдсонгүй",
                    "1. dev.mysql.com/downloads/connector/j хаягаас \"Platform Independent\" ZIP-ийг татна.\n"
                  + "2. Доторх mysql-connector-j-….jar файлыг энэ хавтсанд хуулна:\n"
                  + "3. Аппыг дахин ажиллуулна.");
            JLabel cmd = label(appFile("lib").getPath(), 13f, Font.BOLD, TEXT);
            cmd.setFont(new Font(Font.MONOSPACED, Font.BOLD, 13));
            ((JPanel) ((BorderLayout) k.getLayout()).getLayoutComponent(BorderLayout.CENTER)).add(gap(8));
            ((JPanel) ((BorderLayout) k.getLayout()).getLayoutComponent(BorderLayout.CENTER)).add(cmd);
            p.add(k); p.add(gap(14));
        } else if (dbError != null) {
            p.add(noticeCard(RED, "x", "Холбогдож чадсангүй", dbError)); p.add(gap(14));
        }
        Card form = column(); form.setBorder(new EmptyBorder(22, 20, 10, 20));
        Field hostF = new Field("Хост", "localhost", Db.host, false, "db");
        Field portF = new Field("Порт", "3306", Db.port, false, null).digits(5);
        Field nameF = new Field("Өгөгдлийн сангийн нэр", "careerexplorer_db", Db.name, false, null);
        Field userF = new Field("MySQL хэрэглэгч", "root", Db.user, false, "user");
        Field passF = new Field("MySQL нууц үг", "MySQL суулгахдаа өгсөн нууц үг", Db.pass, true, "lock");
        form.add(hostF); form.add(portF); form.add(nameF); form.add(userF); form.add(passF);
        p.add(form); p.add(gap(16));
        Runnable go = () -> {
            String h = hostF.text(), pt = portF.text(), dn = nameF.text(), us = userF.text();
            if (h.isEmpty()) { hostF.error("Хост оруулна уу (ихэвчлэн localhost)"); return; }
            if (pt.isEmpty()) { portF.error("Порт оруулна уу (ихэвчлэн 3306)"); return; }
            if (!dn.matches("[A-Za-z0-9_]{1,64}")) { nameF.error("Зөвхөн латин үсэг, тоо, _ ашиглана"); return; }
            if (us.isEmpty()) { userF.error("MySQL хэрэглэгчийн нэр оруулна уу"); return; }
            Db.host = h; Db.port = pt; Db.name = dn; Db.user = us; Db.pass = passF.in.value();
            frame.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
            String err = connectAndPrepare();
            frame.setCursor(Cursor.getDefaultCursor());
            dbError = err;
            if (err != null) { show("dbsetup"); return; }
            Db.saveConf();
            show("login"); toast("MySQL-д холбогдлоо: " + Db.name);
            if (imported > 0) info("Өгөгдөл шилжүүллээ", imported + " хэрэглэгчийг хуучин careerexplorer_users.dat файлаас MySQL руу шилжүүллээ.");
        };
        onEnter(go, hostF, portF, nameF, userF, passF);
        RoundButton btn = button("Холбогдох", PRIMARY, go).icon("db");
        if (!driver) { btn.setEnabled(false); btn.style(SLATE, Color.WHITE); }
        p.add(btn); p.add(gap(14));
        p.add(new Wrap("Өгөгдлийн сан, хүснэгтүүд байхгүй бол апп өөрөө үүсгэнэ. Холболтын тохиргоо careerexplorer_db.properties файлд хадгалагдана.",
                12.5f, Font.PLAIN, MUTED));
        return screen(appBar("Өгөгдлийн сан", null), page(p, 28, 20, 520), null);
    }

    /* ───────────── Бүртгүүлэх ───────────── */
    static class Choice extends JToggleButton {
        final String title, sub, icon;
        Choice(String title, String sub, String icon, boolean on) {
            super("", on); this.title = title; this.sub = sub; this.icon = icon;
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); setPreferredSize(new Dimension(100, 80));
            getAccessibleContext().setAccessibleName(title);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g); boolean s = isSelected(); int w = getWidth(), h = getHeight();
            g2.setColor(s ? SOFT : SURFACE); g2.fillRoundRect(0, 0, w - 1, h - 1, 20, 20);
            g2.setColor(s || isFocusOwner() ? PRIMARY : LINE); g2.setStroke(new BasicStroke(s ? 2f : 1f));
            g2.drawRoundRect(1, 1, w - 3, h - 3, 20, 20);
            int ts = 42, ty = (h - ts) / 2;
            g2.setColor(s ? PRIMARY : FIELD); g2.fillRoundRect(14, ty, ts, ts, 16, 16);
            new Ico(icon, 22, s ? Color.WHITE : MUTED).paintIcon(this, g2, 14 + 10, ty + 10);
            g2.setColor(TEXT); g2.setFont(font(Font.BOLD, 14.5f)); g2.drawString(title, 68, h / 2 - 3);
            g2.setColor(MUTED); g2.setFont(font(Font.PLAIN, 12.5f)); g2.drawString(sub, 68, h / 2 + 15);
            if (s) { g2.setColor(PRIMARY); g2.fillOval(w - 26, 10, 16, 16); new Ico("check", 12, Color.WHITE).paintIcon(this, g2, w - 24, 12); }
            g2.dispose();
        }
    }

    static JPanel photoRow(String initialText, String buttonText, Consumer<File> picked) {
        JPanel box = vbox();
        box.add(label("Зураг", 12.5f, Font.BOLD, MUTED)); box.add(gap(6));
        Wrap status = new Wrap(initialText, 13f, Font.PLAIN, MUTED);
        box.add(status); box.add(gap(8));
        box.add(button(buttonText, SURFACE, () -> {
            File f = pickPhoto();
            if (f != null) { picked.accept(f); status.setText("Сонгосон: " + f.getName()); status.setForeground(GREEN); }
        }).ghost().icon("camera"));
        box.add(gap(14));
        return box;
    }

    static JPanel signupPanel() {
        File[] photo = {null};
        JPanel p = vbox();
        Choice seeker = new Choice("Ажил хайгч", "Туршиж үзэх", "briefcase", true), org = new Choice("Байгууллага", "Хүн авах", "building", false);
        ButtonGroup g = new ButtonGroup(); g.add(seeker); g.add(org);
        p.add(pageTitle("Та хэн бэ?", "Бүртгэлийн төрлөө сонгоно уу")); p.add(gap(16));
        p.add(grid(2, seeker, org)); p.add(gap(18));

        Card form = column(); form.setBorder(new EmptyBorder(22, 20, 10, 20));
        JPanel sBox = vbox();
        Field name = new Field("Нэр", "Таны нэр", "", false, "user");
        Field reg = new Field("Регистрийн дугаар", "Жишээ: УБ12345678", "", false, "id");
        sBox.add(name); sBox.add(reg);
        ProfPicker interest = new ProfPicker("Сонирхож буй мэргэжил", "Сонгосон мэргэжлээр тохирох байгууллага танд илүү харагдана (заавал биш).", null);
        sBox.add(interest);
        sBox.add(photoRow("e-Mongolia зураг (заавал биш)", "Зураг сонгох", f -> photo[0] = f));

        JPanel oBox = vbox();
        Field orgName = new Field("Байгууллагын нэр", "Жишээ: Монгол Тех ХХК", "", false, "building");
        Field contact = new Field("Холбоо барих хүн", "Нэр", "", false, "user");
        Field loc = new Field("Байршил (хаяг)", "Дүүрэг, хороо", "", false, "pin");
        Field slots = new Field("Туршилтын суудал (хэдэн хүн авах)", "1", "1", false, "users").digits(2);
        ProfPicker orgProf = new ProfPicker("Туршилт явуулах мэргэжил", null, null);
        oBox.add(orgName); oBox.add(contact); oBox.add(loc); oBox.add(orgProf); oBox.add(slots);
        oBox.setVisible(false);
        seeker.addActionListener(e -> { sBox.setVisible(true); oBox.setVisible(false); p.revalidate(); p.repaint(); });
        org.addActionListener(e -> { sBox.setVisible(false); oBox.setVisible(true); p.revalidate(); p.repaint(); });
        form.add(sBox); form.add(oBox);

        form.add(line()); form.add(gap(16));
        form.add(label("Нэвтрэх мэдээлэл", 14.5f, Font.BOLD, TEXT)); form.add(gap(12));
        Field phone = new Field("Утасны дугаар", "8 оронтой дугаар", "", false, "phone").digits(8);
        Field pass = new Field("Нууц үг", "6-аас доошгүй тэмдэгт", "", true, "lock");
        Field pass2 = new Field("Нууц үг давтах", "Нууц үгээ дахин оруулна уу", "", true, "lock");
        form.add(phone); form.add(pass); form.add(pass2);
        p.add(form);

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
                u.role = "seeker"; u.name = name.text(); u.regno = rg; u.interestId = interest.selected;
                if (photo[0] != null) {
                    try { u.photo = copyPhoto(photo[0]); }
                    catch (IOException e) { info("Алдаа", "Зураг хуулж чадсангүй. Өөр зураг сонгоно уу."); return; }
                }
            } else {
                u.role = "org"; u.name = orgName.text(); u.contact = contact.text(); u.location = loc.text();
                u.professionId = orgProf.selected; u.slots = slots.text().isEmpty() ? 1 : Math.max(1, Integer.parseInt(slots.text()));
            }
            u.salt = newSalt(); u.hash = hash(pw, u.salt);
            if (!db(() -> Db.insertUser(u))) return;
            me = u; isAdmin = false; startTab = "home";
            show("terms");
        };
        onEnter(submit, name, reg, orgName, contact, loc, phone, pass, pass2);
        p.add(gap(18)); p.add(button("Бүртгүүлэх", PRIMARY, submit));
        p.add(gap(14));
        JPanel already = hbox();
        already.add(Box.createHorizontalGlue());
        already.add(label("Бүртгэлтэй юу?", 13.5f, Font.PLAIN, MUTED)); already.add(hgap(4));
        RoundButton toLogin = small("Нэвтрэх", BG, () -> show("login")).style(BG, ON_SOFT);
        toLogin.setBorder(new EmptyBorder(6, 8, 6, 8)); toLogin.compact();
        already.add(toLogin); already.add(Box.createHorizontalGlue());
        p.add(already);

        return screen(appBar("Бүртгүүлэх", () -> show("login")), page(p, 28, 20, 520), null);
    }

    /* ───────────── Журам ───────────── */
    static final Pattern NUMBERED = Pattern.compile("(?s)(\\d+)\\.\\s*(.*)");
    /** Журмыг дугаартай мөрүүд болгон харуулна. */
    static Card termsCard(String text) {
        Card c = column(); c.setBorder(new EmptyBorder(20, 20, 18, 20));
        String[] parts = text.split("\n\n");
        for (int i = 0; i < parts.length; i++) {
            Matcher m = NUMBERED.matcher(parts[i].trim());
            if (m.matches()) {
                JPanel bw = new JPanel(new BorderLayout()); bw.setOpaque(false);
                bw.add(new Badge(m.group(1), 28, SOFT, ON_SOFT, true), BorderLayout.NORTH);
                JPanel tw = vbox(); tw.add(gap(4)); tw.add(new Wrap(m.group(2), 14f, Font.PLAIN, TEXT));
                JPanel r = new JPanel(new BorderLayout(14, 0)) {
                    @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
                };
                r.setOpaque(false); r.setAlignmentX(Component.LEFT_ALIGNMENT);
                r.add(bw, BorderLayout.WEST); r.add(tw, BorderLayout.CENTER);
                c.add(r);
            } else {
                c.add(gap(4)); c.add(line()); c.add(gap(12));
                c.add(new Wrap(parts[i].trim(), 12.5f, Font.PLAIN, MUTED));
            }
            if (i < parts.length - 1) c.add(gap(14));
        }
        return c;
    }
    static JPanel termsPanel() {
        JPanel s = vbox();
        JCheckBox cb = checkBox("Журмыг уншиж, зөвшөөрч байна");
        s.add(cb); s.add(gap(12));
        RoundButton go = button("Үргэлжлүүлэх", PRIMARY, () -> {
            if (!db(() -> Db.setTerms(me.id, true))) return;
            startTab = "home"; show("main"); toast("Тавтай морил, " + me.name + "!");
        });
        go.setEnabled(false); go.style(SLATE, Color.WHITE);
        cb.addActionListener(e -> { go.setEnabled(cb.isSelected()); go.style(cb.isSelected() ? PRIMARY : SLATE, Color.WHITE); });
        s.add(go);
        JPanel bottom = new JPanel(new BorderLayout()); bottom.setBackground(SURFACE);
        bottom.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(1, 0, 0, 0, LINE), new EmptyBorder(14, 20, 18, 20)));
        bottom.add(new Center(s, 680));

        JPanel body = vbox();
        body.add(row(new IconTile("shield", 52, SOFT, ON_SOFT, false), pageTitle("Аппын журам", "Үргэлжлүүлэхийн өмнө журмыг уншиж танилцана уу."), null));
        body.add(gap(20));
        body.add(termsCard(TERMS));
        return screen(appBar("Аппын журам", CareerExplorer::logout), page(body, 26, 20, 680), bottom);
    }

    /* ───────────── Үндсэн бүрхүүл (цэс + табууд) ───────────── */
    /** Хөвөгч доод цэсний товч (жижиг цонх). */
    static class NavButton extends JToggleButton {
        NavButton(String text, String kind) {
            super(text);
            setFont(font(Font.BOLD, 11.5f)); setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); setBorder(new EmptyBorder(7, 2, 7, 2));
            setVerticalTextPosition(SwingConstants.BOTTOM); setHorizontalTextPosition(SwingConstants.CENTER); setIconTextGap(3);
            setRolloverEnabled(true); setIcon(new Ico(kind, 22, MUTED));
        }
        @Override protected void paintComponent(Graphics g) {
            Color c = isSelected() ? ON_SOFT : getModel().isRollover() ? TEXT : MUTED;
            if (isSelected() || isFocusOwner()) {
                Graphics2D g2 = smooth(g); g2.setColor(isSelected() ? SOFT : FIELD); g2.fillRoundRect(2, 0, getWidth() - 4, getHeight(), 18, 18); g2.dispose();
            }
            if (!c.equals(getForeground())) setForeground(c);
            ((Ico) getIcon()).color = c;
            super.paintComponent(g);
        }
    }

    /** Харанхуй хажуугийн цэсний товч (том цонх). */
    static class SideButton extends JToggleButton {
        SideButton(String text, String kind) {
            super(text);
            putClientProperty("html.disable", Boolean.TRUE);
            setFont(font(Font.BOLD, 14f)); setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false);
            setHorizontalAlignment(SwingConstants.LEFT); setIconTextGap(12); setBorder(new EmptyBorder(12, 16, 12, 14));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); setRolloverEnabled(true); setAlignmentX(Component.LEFT_ALIGNMENT);
            setIcon(new Ico(kind, 20, W(160)));
        }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        @Override protected void paintComponent(Graphics g) {
            boolean on = isSelected(), hover = getModel().isRollover() || isFocusOwner();
            Color c = on ? Color.WHITE : hover ? W(230) : W(160);
            if (on || hover) {
                Graphics2D g2 = smooth(g); g2.setColor(W(on ? 24 : 12)); g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                if (on) { g2.setColor(LIME); g2.fillRoundRect(0, getHeight() / 2 - 10, 4, 20, 4, 4); }
                g2.dispose();
            }
            if (!c.equals(getForeground())) setForeground(c);
            ((Ico) getIcon()).color = on ? LIME : c;
            super.paintComponent(g);
        }
    }

    /** Табуудын хооронд шилжих функц (одоогийн бүрхүүлд). */
    static Consumer<String> navigate = k -> { };

    /**
     * Нийтлэг бүрхүүл: том цонхонд харанхуй хажуугийн цэс, жижиг цонхонд хөвөгч доод цэс.
     * onSelect нь сонгосон табыг санахад хэрэглэгдэнэ.
     */
    static JPanel shell(String[] keys, String[] names, String[] icons, JComponent[] pages, String start, Consumer<String> onSelect,
                        String uName, String uRole, String uPhoto) {
        int n = keys.length;
        CardLayout cl = new CardLayout();
        JPanel content = new JPanel(cl); content.setBackground(BG);
        for (int i = 0; i < n; i++) content.add(pages[i], keys[i]);
        Map<String, List<AbstractButton>> byKey = new HashMap<>();
        for (String k : keys) byKey.put(k, new ArrayList<>());
        Consumer<String> select = key -> {
            if (!byKey.containsKey(key)) key = keys[0];
            cl.show(content, key); onSelect.accept(key);
            for (AbstractButton b : byKey.get(key)) b.setSelected(true);
        };
        navigate = select;

        // Хөвөгч доод цэс
        JPanel nav = new JPanel(new GridLayout(1, n, 4, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = smooth(g); int w = getWidth(), h = getHeight();
                g2.setColor(new Color(14, 27, 51, dark ? 90 : 22)); g2.fillRoundRect(0, 4, w, h - 4, 26, 26);
                g2.setColor(SURFACE); g2.fillRoundRect(0, 0, w - 1, h - 4, 26, 26);
                g2.setColor(LINE); g2.drawRoundRect(0, 0, w - 1, h - 4, 26, 26); g2.dispose();
            }
        };
        nav.setOpaque(false); nav.setBorder(new EmptyBorder(6, 6, 10, 6));
        JPanel navWrap = new JPanel(new BorderLayout()); navWrap.setBackground(BG); navWrap.setBorder(new EmptyBorder(4, 12, 10, 12));
        navWrap.add(nav);
        ButtonGroup bg1 = new ButtonGroup(), bg2 = new ButtonGroup();

        // Харанхуй хажуугийн цэс
        JPanel side = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = smooth(g); int w = getWidth(), h = getHeight();
                g2.setColor(INK_BG); g2.fillRect(0, 0, w, h);
                glow(g2, w * 0.2, h * 1.0, w * 1.2, alpha(PRIMARY, 70));
                hill(g2, w * 0.3, h * 0.95, w * 0.9, 9, 4, 1, 10);
                g2.dispose();
            }
        };
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS)); side.setBorder(new EmptyBorder(22, 16, 16, 16));
        JPanel brand = hbox();
        brand.add(new Logo(38)); brand.add(hgap(10));
        brand.add(label(APP, 16f, Font.BOLD, Color.WHITE)); brand.add(Box.createHorizontalGlue()); brand.add(hgap(8));
        if (DEV_MODE) brand.add(chip("BETA", LIME, INK));
        side.add(brand); side.add(gap(34));
        side.add(label("ЦЭС", 11f, Font.BOLD, W(110))); side.add(gap(10));

        for (int i = 0; i < n; i++) {
            final String key = keys[i];
            NavButton b = new NavButton(names[i], icons[i]);
            b.setToolTipText(names[i] + " (Alt+" + (i + 1) + ")");
            b.addActionListener(e -> select.accept(key));
            bg1.add(b); nav.add(b); byKey.get(key).add(b);

            SideButton s = new SideButton(names[i], icons[i]);
            s.setToolTipText(names[i] + " (Alt+" + (i + 1) + ")");
            s.addActionListener(e -> select.accept(key));
            bg2.add(s); side.add(s); side.add(gap(4)); byKey.get(key).add(s);
        }
        side.add(Box.createVerticalGlue());

        JPanel userCard = new JPanel(new BorderLayout(10, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = smooth(g); g2.setColor(W(16)); g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g2.setColor(W(22)); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18); g2.dispose();
            }
            @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        userCard.setOpaque(false); userCard.setAlignmentX(Component.LEFT_ALIGNMENT); userCard.setBorder(new EmptyBorder(10, 10, 10, 6));
        userCard.add(new Avatar(uPhoto, uName, 40, CORAL), BorderLayout.WEST);
        JPanel ut = vbox(); ut.add(label(uName, 13.5f, Font.BOLD, Color.WHITE)); ut.add(label(uRole, 12f, Font.PLAIN, W(150)));
        userCard.add(vmid(ut), BorderLayout.CENTER);
        userCard.add(new IconBtn("exit", 18, W(190), "Бүртгэлээс гарах", CareerExplorer::askLogout).hover(W(24)), BorderLayout.EAST);
        side.add(userCard);

        JPanel shell = new JPanel(null) {
            @Override public void doLayout() {
                int w = getWidth(), h = getHeight(); boolean wide = w >= WIDE;
                if (side.isVisible() != wide) side.setVisible(wide);
                if (navWrap.isVisible() == wide) navWrap.setVisible(!wide);
                if (wide) { side.setBounds(0, 0, SIDE_W, h); content.setBounds(SIDE_W, 0, w - SIDE_W, h); }
                else { int nh = navWrap.getPreferredSize().height; content.setBounds(0, 0, w, h - nh); navWrap.setBounds(0, h - nh, w, nh); }
            }
        };
        shell.setBackground(BG); shell.add(side); shell.add(content); shell.add(navWrap);
        for (int i = 0; i < n; i++) {
            final String key = keys[i];
            shell.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_1 + i, InputEvent.ALT_DOWN_MASK), "tab" + key);
            shell.getActionMap().put("tab" + key, new AbstractAction() { @Override public void actionPerformed(ActionEvent e) { select.accept(key); } });
        }
        select.accept(start);
        return shell;
    }

    static JPanel mainPanel() {
        boolean seeker = "seeker".equals(me.role);
        return shell(new String[]{"home", "saved", "profile", "settings"},
                     new String[]{"Нүүр", "Хадгалсан", "Профайл", "Тохиргоо"},
                     new String[]{"home", "heart", "user", "gear"},
                     new JComponent[]{homeTab(), savedTab(), profileTab(), settingsTab(false)},
                     startTab, k -> startTab = k,
                     me.name, seeker ? "Ажил хайгч" : "Байгууллага", seeker ? me.photo : null);
    }

    /* ───────────── Нүүр, хадгалсан ───────────── */
    /** Жагсаалтын карт: хөрөг, нэр, байршил/утас, ♥ товч. */
    static Card personCard(User u, boolean seeker, int n) {
        Card c = new Card(); c.setLayout(new BorderLayout(14, 0)); c.setBorder(new EmptyBorder(14, 14, 17, 10));
        c.add(new Avatar(seeker ? null : u.photo, u.name, 52, pal(n)), BorderLayout.WEST);
        JPanel tx = vbox();
        tx.add(label(u.name, 15f, Font.BOLD, TEXT)); tx.add(gap(4));
        JLabel sub = label(seeker ? u.location : u.phone, 12.5f, Font.PLAIN, MUTED);
        sub.setIcon(new Ico(seeker ? "pin" : "phone", 14, MUTED)); sub.setIconTextGap(5);
        tx.add(sub);
        String pn = profName(seeker ? u.professionId : u.interestId);
        if (pn != null) { tx.add(gap(3)); JLabel pl = label(pn, 12.5f, Font.BOLD, ON_SOFT); pl.setIcon(new Ico("briefcase", 14, ON_SOFT)); pl.setIconTextGap(5); tx.add(pl); }
        else if (seeker && u.contact != null) { tx.add(gap(3)); JLabel ct = label(u.contact, 12.5f, Font.PLAIN, MUTED); ct.setIcon(new Ico("user", 14, MUTED)); ct.setIconTextGap(5); tx.add(ct); }
        c.add(vmid(tx), BorderLayout.CENTER);
        boolean on = isSaved(u);
        IconBtn heart = new IconBtn(on ? "heartfill" : "heart", 20, on ? CORAL : MUTED, on ? "Хадгалснаас хасах" : "Хадгалах", () -> toggleSaved(u));
        c.add(vmid(heart), BorderLayout.EAST);
        clickable(c, () -> details(u, seeker));
        return c;
    }

    static void fillList(JPanel list, JLabel count, boolean seeker, String q, boolean onlySaved) {
        list.removeAll();
        JPanel g = rgrid(320, 12);
        int n = 0;
        for (User u : users) {
            if (u.role.equals(me.role) || u.banned) continue;
            if (onlySaved && !isSaved(u)) continue;
            String pn = profName(seeker ? u.professionId : u.interestId);
            String hay = (u.name + " " + (seeker ? u.location : u.phone) + " " + (pn == null ? "" : pn)).toLowerCase(Locale.ROOT);
            if (!q.isEmpty() && !hay.contains(q)) continue;
            g.add(personCard(u, seeker, n)); n++;
        }
        if (n == 0) {
            if (onlySaved) list.add(emptyState("heart", "Та одоогоор юу ч хадгалаагүй байна. Нүүр хуудаснаас ♥ дарж хадгална уу."));
            else list.add(emptyState("search", q.isEmpty() ? "Одоогоор бүртгэл алга." : "Хайлтад тохирох үр дүн олдсонгүй. Өөр үгээр хайж үзнэ үү."));
        } else list.add(g);
        if (count != null) count.setText(n + " үр дүн");
        list.revalidate(); list.repaint();
    }

    /** Хулгана болон гараар (Tab, Enter/Space) нээж болдог карт. */
    static void clickable(Card c, Runnable r) {
        c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); c.setFocusable(true);
        c.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { c.fill = SOFT; c.repaint(); }
            @Override public void mouseExited(MouseEvent e) {
                Point p = SwingUtilities.convertPoint(c, e.getPoint(), c);
                if (!c.contains(p)) { c.fill = null; c.repaint(); }
            }
            @Override public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e) && c.contains(e.getPoint())) { c.fill = null; c.repaint(); r.run(); }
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

    static JLabel glassPill(String icon, String text) {
        JLabel l = chip(text, W(26), Color.WHITE); l.setFont(font(Font.BOLD, 12.5f)); l.setBorder(new EmptyBorder(7, 12, 7, 14));
        l.setIcon(new Ico(icon, 15, LIME)); l.setIconTextGap(7); return l;
    }

    static JPanel homeTab() {
        boolean seeker = "seeker".equals(me.role);
        JPanel p = vbox();

        TopoPanel hero = new TopoPanel(true, 28, false); hero.setLayout(new BoxLayout(hero, BoxLayout.Y_AXIS));
        hero.setBorder(new EmptyBorder(24, 26, 26, 26));
        JPanel top = hbox();
        top.add(chip(seeker ? "Ажил хайгч" : "Байгууллага", LIME, INK)); top.add(Box.createHorizontalGlue());
        if (DEV_MODE) top.add(chip("BETA", W(30), Color.WHITE));
        hero.add(top); hero.add(gap(18));
        hero.add(new Wrap("Сайн байна уу, " + me.name + "!", 28f, Font.BOLD, Color.WHITE)); hero.add(gap(8));
        hero.add(new Wrap("Ажил хайгч 1 өдрийн туршилтаар жинхэнэ ажлыг хийж үзэж, байгууллага тохирох хүнээ олно.", 14.5f, Font.PLAIN, W(215)));
        hero.add(gap(18));
        int others = 0; for (User u : users) if (!u.role.equals(me.role) && !u.banned) others++;
        JPanel pills = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6)) { @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); } };
        pills.setOpaque(false); pills.setAlignmentX(Component.LEFT_ALIGNMENT);
        ((FlowLayout) pills.getLayout()).setHgap(8);
        pills.setBorder(new EmptyBorder(0, -8, 0, 0));
        pills.add(glassPill(seeker ? "building" : "users", others + (seeker ? " байгууллага" : " ажил хайгч")));
        pills.add(glassPill("compass", "1 өдрийн туршилт"));
        JLabel savedPill = glassPill("heart", savedCount() + " хадгалсан");
        pills.add(savedPill);
        hero.add(pills);
        p.add(hero); p.add(gap(28));
        p.add(newsSection(me.role));
        if (!seeker) p.add(trialsSection(true));

        // Хайлт, жагсаалт
        JLabel count = chip("", SOFT, ON_SOFT); count.setFont(font(Font.BOLD, 12f));
        p.add(split(heading(seeker ? "Ажлын санал (байгууллагууд)" : "Туршилтад хамрагдах хүмүүс"), count)); p.add(gap(12));
        Field search = new Field(seeker ? "Нэр, байршил, мэргэжлээр хайх" : "Нэр, утас, мэргэжлээр хайх", "Хайх үгээ бичнэ үү…", "", false, "search");
        search.in.registerKeyboardAction(e -> search.in.setText(""), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_FOCUSED);
        search.in.setToolTipText("Esc дарж цэвэрлэнэ");
        p.add(search);
        JPanel list = vbox(); p.add(list);
        Runnable refill = () -> fillList(list, count, seeker, search.text().toLowerCase(Locale.ROOT), false);
        refill.run();
        onChange(search.in, refill);
        savedListeners.add(refill);
        savedListeners.add(() -> savedPill.setText(savedCount() + " хадгалсан"));

        p.add(gap(30)); p.add(new Slides()); p.add(gap(30));
        p.add(heading("Хэрхэн ажилладаг вэ?")); p.add(gap(12));
        String[][] steps = {{"1", "Бүртгүүлнэ", "Мэдээллээ оруулж, журмыг зөвшөөрнө"},
                            {"2", "Холбогдоно", seeker ? "Байгууллагыг сонгож холбогдоно" : "Ажил хайгчтай холбогдоно"},
                            {"3", "1 өдөр туршина", "Дагалдан явж ажлыг бодитоор хийж үзнэ"}};
        JPanel sg = rgrid(220, 12, 3);
        Color[] sc = {PRIMARY, CORAL, BLUE};
        for (int i = 0; i < 3; i++) {
            String[] s = steps[i];
            Card c = column(); c.setBorder(new EmptyBorder(18, 18, 20, 18));
            c.add(new Badge(s[0], 40, sc[i], Color.WHITE, true)); c.add(gap(14));
            c.add(label(s[1], 15.5f, Font.BOLD, TEXT)); c.add(gap(4)); c.add(new Wrap(s[2], 13f, Font.PLAIN, MUTED));
            sg.add(c);
        }
        p.add(sg);
        if (DEV_MODE) {
            p.add(gap(18));
            p.add(new Wrap("Апп хөгжүүлэлтийн шатанд байна. Зарим боломж хараахан бэлэн болоогүй.", 12f, Font.PLAIN, MUTED));
        }
        return screen(null, page(p, 22, 22, 1060), null);
    }

    static JPanel savedTab() {
        boolean seeker = "seeker".equals(me.role);
        JPanel p = vbox();
        p.add(pageTitle("Хадгалсан", seeker ? "Таны ♥ дарж тэмдэглэсэн байгууллагууд" : "Таны ♥ дарж тэмдэглэсэн ажил хайгчид")); p.add(gap(22));
        JPanel list = vbox(); p.add(list);
        Runnable refill = () -> fillList(list, null, seeker, "", true);
        refill.run();
        savedListeners.add(refill);
        return screen(null, page(p, 28, 22, 1060), null);
    }

    static void details(User u, boolean org) {
        JPanel b = vbox();
        b.add(centered(new Avatar(org ? null : u.photo, u.name, 76, PRIMARY))); b.add(gap(12));
        b.add(centered(label(u.name, 19f, Font.BOLD, TEXT))); b.add(gap(6));
        b.add(centered(chip(org ? "Байгууллага" : "Ажил хайгч", SOFT, ON_SOFT))); b.add(gap(18));
        if (org) {
            infoRow(b, "user", "Холбоо барих хүн", u.contact); infoRow(b, "pin", "Байршил", u.location);
            if (u.professionId != null) infoRow(b, "briefcase", "Туршилт явуулах мэргэжил", profName(u.professionId) + " · " + u.slots + " суудал");
        } else if (u.interestId != null) infoRow(b, "briefcase", "Сонирхож буй мэргэжил", profName(u.interestId));
        infoRow(b, "phone", "Утас", u.phone);
        if (org) {
            // Ажил хайгч байгууллагыг харж байна → туршилтад бүртгүүлэх
            if (dialog("Дэлгэрэнгүй", b, "Бүртгүүлэх", PRIMARY, "Хаах")) requestTrial(u);
            return;
        }
        if (dialog("Дэлгэрэнгүй", b, "Утас хуулах", PRIMARY, "Хаах")) {
            try {
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(u.phone), null);
                toast("Утасны дугаар хуулагдлаа: " + u.phone);
            } catch (IllegalStateException e) { toast("Хуулж чадсангүй, дахин оролдоно уу"); }
        }
    }

    /* ───────────── Профайл ───────────── */
    static JPanel profileTab() {
        boolean seeker = "seeker".equals(me.role);
        JPanel p = vbox();

        TopoPanel h = new TopoPanel(false, 28, false); h.setLayout(new BoxLayout(h, BoxLayout.Y_AXIS));
        h.setBorder(new EmptyBorder(30, 24, 28, 24));
        h.add(centered(new Avatar(me.photo, me.name, 100, CORAL))); h.add(gap(14));
        h.add(centered(label(me.name, 24f, Font.BOLD, Color.WHITE))); h.add(gap(8));
        h.add(centered(chip(seeker ? "Ажил хайгч" : "Байгууллага", LIME, INK)));
        p.add(h); p.add(gap(18));

        // Профайлын бүрдэл
        String[] vals = seeker ? new String[]{me.name, me.phone, me.regno, me.photo} : new String[]{me.name, me.contact, me.location, me.phone};
        int filled = 0; for (String v : vals) if (v != null && !v.isEmpty()) filled++;
        int pct = filled * 100 / vals.length;
        Card done = column(); done.setBorder(new EmptyBorder(18, 20, 16, 20));
        done.add(new Bar("Профайлын бүрдэл", pct));
        if (pct < 100) { done.add(gap(4)); done.add(new Wrap(seeker && me.photo == null ? "e-Mongolia зургаа нэмбэл байгууллагууд танд илүү итгэнэ." : "Дутуу мэдээллээ бөглөнө үү.", 12.5f, Font.PLAIN, MUTED)); }
        p.add(done); p.add(gap(14));

        Card c = column(); c.setBorder(new EmptyBorder(20, 20, 8, 20));
        c.add(label("Хувийн мэдээлэл", 15.5f, Font.BOLD, TEXT)); c.add(gap(16));
        if (seeker) {
            infoRow(c, "user", "Нэр", me.name); infoRow(c, "phone", "Утас", me.phone);
            String r = me.regno == null ? "" : me.regno;
            infoRow(c, "id", "Регистр", r.length() == 10 ? r.substring(0, 2) + "******" + r.substring(8) : "—");
            infoRow(c, "briefcase", "Сонирхож буй мэргэжил", profName(me.interestId));
        } else {
            infoRow(c, "building", "Байгууллага", me.name); infoRow(c, "user", "Холбоо барих", me.contact);
            infoRow(c, "pin", "Байршил", me.location); infoRow(c, "phone", "Утас", me.phone);
            infoRow(c, "briefcase", "Туршилт явуулах мэргэжил", me.professionId == null ? null : profName(me.professionId) + " · " + me.slots + " суудал");
        }
        p.add(c); p.add(gap(16));
        if (seeker) p.add(trialsSection(false));
        p.add(grid(2, button("Хадгалсан", SURFACE, () -> navigate.accept("saved")).ghost().icon("heart"),
                      button("Профайл засах", PRIMARY, () -> show("edit")).icon("edit")));
        return screen(null, page(p, 22, 22, 720), null);
    }

    static JPanel editPanel() {
        boolean seeker = "seeker".equals(me.role);
        File[] photo = {null};
        JPanel p = vbox();
        JPanel ht = vbox(); ht.add(label("Мэдээллээ шинэчлэх", 21f, Font.BOLD, TEXT)); ht.add(gap(2));
        ht.add(new Wrap(seeker ? "Ажил хайгч" : "Байгууллага", 13.5f, Font.PLAIN, MUTED));
        p.add(row(new Avatar(me.photo, me.name, 64, CORAL), ht, null)); p.add(gap(20));

        Card form = column(); form.setBorder(new EmptyBorder(22, 20, 10, 20));
        Field name = new Field(seeker ? "Нэр" : "Байгууллагын нэр", "", me.name, false, seeker ? "user" : "building");
        form.add(name);
        Field reg = null, contact = null, loc = null;
        ProfPicker[] picker = {null}; Field[] slotsF = {null};
        if (seeker) {
            reg = new Field("Регистрийн дугаар", "Жишээ: УБ12345678", me.regno, false, "id");
            form.add(reg);
            form.add(picker[0] = new ProfPicker("Сонирхож буй мэргэжил", null, me.interestId));
            form.add(photoRow("e-Mongolia зураг: одоогийнх хэвээр", "Зураг солих", f -> photo[0] = f));
        } else {
            contact = new Field("Холбоо барих хүн", "", me.contact, false, "user");
            loc = new Field("Байршил (хаяг)", "", me.location, false, "pin");
            form.add(contact); form.add(loc);
            form.add(picker[0] = new ProfPicker("Туршилт явуулах мэргэжил", null, me.professionId));
            slotsF[0] = new Field("Туршилтын суудал (хэдэн хүн авах)", "1", String.valueOf(me.slots), false, "users").digits(2);
            form.add(slotsF[0]);
        }
        Field phone = new Field("Утасны дугаар", "8 оронтой дугаар", me.phone, false, "phone").digits(8);
        Field pass = new Field("Шинэ нууц үг", "Солихгүй бол хоосон үлдээнэ", "", true, "lock");
        form.add(phone); form.add(pass);
        p.add(form);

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
            if (seeker) { me.regno = rg; if (newPhoto != null) me.photo = newPhoto; me.interestId = picker[0].selected; }
            else {
                me.contact = fContact.text(); me.location = fLoc.text(); me.professionId = picker[0].selected;
                me.slots = slotsF[0].text().isEmpty() ? 1 : Math.max(1, Integer.parseInt(slotsF[0].text()));
            }
            me.name = name.text(); me.phone = ph;
            if (!pw.isEmpty()) { me.salt = newSalt(); me.hash = hash(pw, me.salt); }
            if (!db(() -> Db.updateUser(me))) { show("edit"); return; }
            leave.run(); toast("Мэдээлэл амжилттай хадгалагдлаа");
        };
        onEnter(submit, seeker ? new Field[]{name, reg, phone, pass} : new Field[]{name, contact, loc, phone, pass});
        p.add(gap(18));
        p.add(grid(2, button("Болих", SURFACE, leave).ghost(), button("Хадгалах", PRIMARY, submit).icon("check")));

        return screen(appBar("Профайл засах", leave), page(p, 28, 20, 520), null);
    }

    /* ───────────── Тохиргоо (хэрэглэгч ба админ) ───────────── */
    /** Үндсэн өнгө сонгох дугуй. */
    static class Swatch extends JButton {
        final String key; final Color c;
        Swatch(String key, String name) {
            this.key = key; c = accentColor(key); setToolTipText(name); getAccessibleContext().setAccessibleName(name);
            Dimension d = new Dimension(40, 40); setPreferredSize(d); setMinimumSize(d); setMaximumSize(d);
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addActionListener(e -> { if (!key.equals(accent)) { applyTheme(dark, key); saveSettings(); rebuild(); toast("Үндсэн өнгө: " + name); } });
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g); boolean on = key.equals(accent);
            g2.setColor(c); g2.fillOval(5, 5, 30, 30);
            if (on || isFocusOwner() || getModel().isRollover()) { g2.setColor(on ? c : alpha(c, 110)); g2.setStroke(new BasicStroke(2f)); g2.drawOval(1, 1, 37, 37); }
            if (on) new Ico("check", 16, Color.WHITE).paintIcon(this, g2, 12, 12);
            g2.dispose();
        }
    }

    static JPanel settingRow(String icon, String title, String sub, JComponent right) {
        return row(new IconTile(icon, 42, SOFT, ON_SOFT, false), textPair(title, sub), right);
    }
    static void sep(JPanel c) { c.add(gap(14)); c.add(line()); c.add(gap(14)); }

    static JPanel settingsTab(boolean admin) {
        JPanel p = vbox();
        p.add(pageTitle("Тохиргоо", admin ? "Админ самбарын харагдац, өгөгдөл" : "Аппын харагдац, бүртгэл")); p.add(gap(24));

        p.add(caption("Харагдац")); p.add(gap(8));
        Card s = column();
        Switch darkSwitch = new Switch(dark);
        darkSwitch.addActionListener(e -> { applyTheme(darkSwitch.isSelected(), accent); saveSettings(); rebuild(); });
        s.add(settingRow("moon", "Харанхуй горим", "Сонголт автоматаар хадгалагдана", darkSwitch));
        sep(s);
        JPanel sw = hbox();
        for (String[] a : ACCENTS) { sw.add(new Swatch(a[0], a[1])); sw.add(hgap(4)); }
        s.add(settingRow("palette", "Үндсэн өнгө", accentName(accent), null));
        s.add(gap(10));
        JPanel swWrap = hbox(); swWrap.add(hgap(52)); swWrap.add(sw); swWrap.add(Box.createHorizontalGlue());
        s.add(swWrap);
        p.add(s); p.add(gap(24));

        p.add(caption("Мэдэгдэл")); p.add(gap(8));
        Card nt = column();
        Switch notify = new Switch(false), sound = new Switch(false);
        notify.setEnabled(false); sound.setEnabled(false);
        notify.getAccessibleContext().setAccessibleName("Мэдэгдэл"); sound.getAccessibleContext().setAccessibleName("Дуу чимээ");
        nt.add(settingRow("bell", "Мэдэгдэл", "Тун удахгүй", notify)); sep(nt);
        nt.add(settingRow("sound", "Дуу чимээ", "Тун удахгүй", sound));
        p.add(nt); p.add(gap(24));

        if (admin) {
            p.add(caption("Өгөгдөл")); p.add(gap(8));
            Card d = column();
            d.add(settingRow("download", "Хэрэглэгчдийг CSV-ээр гаргах", "Excel, Google Sheets-д нээж болно", small("Гаргах", PRIMARY, CareerExplorer::exportCsv).compact()));
            sep(d);
            d.add(settingRow("refresh", "Жишээ хэрэглэгчдийг сэргээх", "Устгагдсан жишээ хэрэглэгчдийг буцааж нэмнэ", small("Сэргээх", SURFACE, CareerExplorer::restoreDemo).ghost().compact()));
            sep(d);
            d.add(settingRow("db", "MySQL холболт", Db.describe(), small("Солих", SURFACE, () -> {
                if (!confirm("Холболт солих уу?", "Админаас гарч, MySQL холболтын тохиргоо руу шилжинэ.", "Солих", PRIMARY)) return;
                isAdmin = false; adminName = ""; adminId = 0; dbError = null; show("dbsetup");
            }).ghost().compact()));
            p.add(d); p.add(gap(24));

            p.add(caption("Админууд")); p.add(gap(8));
            Card ad = column();
            for (int i = 0; i < admins.size(); i++) {
                Admin x = admins.get(i); boolean meAdmin = x.id == adminId;
                ad.add(row(new Avatar(null, x.name, 42, pal(i + 2)), textPair(x.name, "Админ · " + x.phone), meAdmin ? chip("Та", SOFT, ON_SOFT) : null));
                if (i < admins.size() - 1) sep(ad);
            }
            p.add(ad); p.add(gap(24));
        } else {
            p.add(caption("Бүртгэл")); p.add(gap(8));
            Card ac = column();
            ac.add(settingRow("edit", "Профайл засах", "Нэр, утас, нууц үгээ солих", small("Засах", SURFACE, () -> show("edit")).ghost().compact()));
            sep(ac);
            ac.add(settingRow("heart", "Хадгалсан", savedCount() + " бүртгэл", small("Нээх", SURFACE, () -> navigate.accept("saved")).ghost().compact()));
            p.add(ac); p.add(gap(24));
        }

        if (DEV_MODE) {
            p.add(caption("Хөгжүүлэлтийн явц")); p.add(gap(8));
            Card r = column(); r.setBorder(new EmptyBorder(18, 18, 14, 18));
            String[] n = {"Нэвтрэх", "Бүртгүүлэх", "Аппын журам", "Админ самбар", "Профайл", "Нүүр хуудас", "Тохиргоо"};
            int[] v = {100, 100, 100, 100, 100, 90, 80};
            for (int i = 0; i < n.length; i++) r.add(new Bar(n[i], v[i]));
            p.add(r); p.add(gap(24));
        }
        p.add(caption("Аппын журам")); p.add(gap(8));
        p.add(termsCard(TERMS + "\n\n" + APP + " " + VERSION)); p.add(gap(24));
        RoundButton out = button(admin ? "Админаас гарах" : "Бүртгэлээс гарах", RED, CareerExplorer::askLogout).icon("exit");
        p.add(out);
        return screen(null, page(p, 28, 22, 720), null);
    }

    /* ───────────── Админ ───────────── */
    static JPanel adminPanel() {
        return shell(new String[]{"dash", "analytics", "news", "users", "settings"},
                     new String[]{"Самбар", "Шинжилгээ", "Мэдээ", "Хэрэглэгчид", "Тохиргоо"},
                     new String[]{"dash", "chart", "megaphone", "users", "gear"},
                     new JComponent[]{adminDash(), adminAnalytics(), adminNews(), adminUsers(), settingsTab(true)},
                     adminTab, k -> adminTab = k, adminName, "Админ", null);
    }

    static Card statCard(String num, String name, Color c, String icon) {
        Card s = column(); s.setBorder(new EmptyBorder(16, 16, 18, 14));
        s.add(new IconTile(icon, 38, alpha(c, dark ? 60 : 30), c, false)); s.add(gap(12));
        s.add(label(num, 28f, Font.BOLD, TEXT)); s.add(label(name, 12.5f, Font.PLAIN, MUTED));
        return s;
    }

    static JPanel adminDash() {
        JPanel p = vbox();
        TopoPanel hero = new TopoPanel(true, 28, false); hero.setLayout(new BorderLayout(16, 0));
        hero.setBorder(new EmptyBorder(24, 24, 24, 24));
        JPanel at = vbox();
        at.add(chip("Админ", LIME, INK)); at.add(gap(12));
        at.add(new Wrap("Сайн байна уу, " + adminName + "!", 26f, Font.BOLD, Color.WHITE)); at.add(gap(4));
        at.add(label("Админ эрхээр нэвтэрсэн", 13.5f, Font.PLAIN, W(210)));
        StringBuilder an = new StringBuilder(); for (Admin a : admins) an.append(an.length() == 0 ? "" : ", ").append(a.name);
        at.add(label("Админууд: " + an, 13.5f, Font.PLAIN, W(210)));
        hero.add(at, BorderLayout.CENTER);
        hero.add(new IconTile("shield", 54, W(26), LIME, false), BorderLayout.EAST);
        p.add(hero); p.add(gap(16));

        int seekers = 0, orgs = 0, banned = 0;
        for (User u : users) { if (u.role.equals("seeker")) seekers++; else orgs++; if (u.banned) banned++; }
        JPanel stats = rgrid(170, 12, 4);
        stats.add(statCard("" + users.size(), "Нийт хэрэглэгч", PRIMARY, "users"));
        stats.add(statCard("" + seekers, "Ажил хайгч", BLUE, "briefcase"));
        stats.add(statCard("" + orgs, "Байгууллага", VIOLET, "building"));
        stats.add(statCard("" + banned, "Хар жагсаалт", RED, "ban"));
        p.add(stats); p.add(gap(16));

        JPanel two = rgrid(340, 12, 2);
        Card ratio = column();
        ratio.add(label("Бүртгэлийн харьцаа", 15.5f, Font.BOLD, TEXT)); ratio.add(gap(14));
        ratio.add(new Ratio(new int[]{seekers, orgs}, new Color[]{BLUE, VIOLET}, new String[]{"Ажил хайгч", "Байгууллага"}));
        ratio.add(gap(8));
        ratio.add(new Ratio(new int[]{users.size() - banned, banned}, new Color[]{GREEN, RED}, new String[]{"Идэвхтэй", "Хориотой"}));
        ratio.add(gap(10));
        ratio.add(grid(2, small("Шинжилгээ", PRIMARY, () -> navigate.accept("analytics")).icon("chart"),
                          small("Хэрэглэгчид", SURFACE, () -> navigate.accept("users")).ghost().icon("users")));
        ratio.add(gap(8));
        ratio.add(grid(1, small("Хэрэглэгчдийг CSV-ээр гаргах", SURFACE, CareerExplorer::exportCsv).ghost().icon("download")));
        two.add(ratio);

        Card recent = column();
        recent.add(label("Сүүлд нэмэгдсэн", 15.5f, Font.BOLD, TEXT)); recent.add(gap(12));
        int shown = 0;
        for (int i = users.size() - 1; i >= 0 && shown < 5; i--, shown++) {
            User u = users.get(i); boolean org = "org".equals(u.role);
            JPanel tx = vbox(); tx.add(label(u.name, 14f, Font.BOLD, TEXT)); tx.add(label((org ? "Байгууллага" : "Ажил хайгч") + " · " + u.phone, 12f, Font.PLAIN, MUTED));
            IconBtn open = new IconBtn("next", 18, MUTED, "Дэлгэрэнгүй", () -> adminUserDialog(u));
            recent.add(row(new Avatar(u.photo, u.name, 38, pal(i)), tx, open));
            if (shown < 4 && i > 0) recent.add(gap(10));
        }
        if (users.isEmpty()) recent.add(label("Хэрэглэгч алга.", 13f, Font.PLAIN, MUTED));
        two.add(recent);
        p.add(two);
        return screen(null, page(p, 22, 22, 1080), null);
    }

    static String adminQuery = "";
    static int adminFilter = 0;

    static JPanel adminUsers() {
        JPanel p = vbox();
        p.add(pageTitle("Хэрэглэгчид", "Хайх, хориглох, нууц үг шинэчлэх, устгах")); p.add(gap(20));
        Field search = new Field("Хэрэглэгч хайх", "Нэр эсвэл утас…", adminQuery, false, "search");
        p.add(search);
        String[] filterNames = {"Бүгд", "Хайгч", "Байгууллага", "Хориотой"};
        RoundButton[] filters = new RoundButton[4];
        JPanel list = vbox();
        Runnable refresh = () -> {
            adminQuery = search.text();
            for (int i = 0; i < 4; i++) {
                if (i == adminFilter) filters[i].style(PRIMARY, Color.WHITE).outline = null;
                else filters[i].style(FIELD, MUTED).outline = null;
            }
            fillAdmin(list);
        };
        for (int i = 0; i < 4; i++) {
            final int k = i;
            filters[i] = small(filterNames[i], FIELD, () -> { adminFilter = k; refresh.run(); });
            filters[i].setBorder(new EmptyBorder(9, 4, 9, 4));
        }
        JPanel seg = grid(4, filters);
        ((GridLayout) seg.getLayout()).setHgap(6);
        p.add(seg); p.add(gap(16)); p.add(list);
        onChange(search.in, refresh);
        refresh.run();
        return screen(null, page(p, 28, 22, 1080), null);
    }

    static void fillAdmin(JPanel list) {
        list.removeAll();
        JPanel g = rgrid(330, 12);
        int n = 0;
        String q = adminQuery.toLowerCase(Locale.ROOT);
        for (User u : users) {
            boolean org = u.role.equals("org");
            if ((adminFilter == 1 && org) || (adminFilter == 2 && !org) || (adminFilter == 3 && !u.banned)) continue;
            if (!(u.name + " " + u.phone).toLowerCase(Locale.ROOT).contains(q)) continue;
            Card c = new Card(); c.setLayout(new BorderLayout(0, 14)); c.setBorder(new EmptyBorder(16, 16, 18, 14));
            if (u.banned) c.fill = dark ? new Color(0x2A1820) : new Color(0xFFF4F3);
            JPanel tx = vbox();
            tx.add(label(u.name, 15f, Font.BOLD, TEXT)); tx.add(gap(3));
            JLabel meta = label((org ? "Байгууллага" : "Ажил хайгч") + " · " + u.phone, 12.5f, Font.PLAIN, MUTED);
            meta.setIcon(new Ico(org ? "building" : "briefcase", 14, MUTED)); meta.setIconTextGap(5);
            tx.add(meta);
            if (u.banned) { tx.add(gap(6)); tx.add(chip("Хар жагсаалтад байна", alpha(RED, dark ? 70 : 28), dark ? new Color(0xFCA5A5) : RED)); }
            c.add(row(new Avatar(u.photo, u.name, 46, pal(n++)), tx, new IconTile("next", 30, FIELD, MUTED, true)), BorderLayout.NORTH);
            RoundButton ban = small(u.banned ? "Хоригоос гаргах" : "Хориглох", u.banned ? GREEN : SURFACE, () -> {
                if (!u.banned && !confirm("Хориглох уу?", "\"" + u.name + "\" нэвтрэх боломжгүй болно.", "Хориглох", RED)) return;
                db(() -> Db.setBanned(u.id, !u.banned));
                adminTab = "users"; show("admin");
            });
            if (u.banned) ban.icon("check"); else ban.ghost().icon("ban");
            RoundButton del = small("Устгах", SURFACE, () -> {
                if (confirm("Устгах уу?", "\"" + u.name + "\"-г бүр мөсөн устгана. Буцаах боломжгүй.", "Устгах", RED)) {
                    db(() -> Db.deleteUser(u.id));
                    adminTab = "users"; show("admin");
                }
            }).ghost();
            del.style(SURFACE, RED).icon("trash");
            c.add(grid(2, ban, del), BorderLayout.SOUTH);
            clickable(c, () -> adminUserDialog(u));
            g.add(c);
        }
        if (n == 0) list.add(emptyState("users", "Тохирох хэрэглэгч алга."));
        else list.add(g);
        list.revalidate(); list.repaint();
    }

    /** Админд зориулсан хэрэглэгчийн дэлгэрэнгүй + түр нууц үг үүсгэх. */
    static void adminUserDialog(User u) {
        boolean org = "org".equals(u.role);
        JPanel b = vbox();
        b.add(centered(new Avatar(u.photo, u.name, 72, PRIMARY))); b.add(gap(12));
        b.add(centered(label(u.name, 19f, Font.BOLD, TEXT))); b.add(gap(6));
        JPanel chips = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0)) { @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); } };
        chips.setOpaque(false); chips.setAlignmentX(Component.LEFT_ALIGNMENT);
        chips.add(chip(org ? "Байгууллага" : "Ажил хайгч", SOFT, ON_SOFT));
        if (u.banned) chips.add(chip("Хар жагсаалт", alpha(RED, 30), RED));
        b.add(chips); b.add(gap(18));
        infoRow(b, "phone", "Утас", u.phone);
        if (org) { infoRow(b, "user", "Холбоо барих хүн", u.contact); infoRow(b, "pin", "Байршил", u.location); }
        else infoRow(b, "id", "Регистр", u.regno);
        infoRow(b, "doc", "Журам зөвшөөрсөн", u.termsOk ? "Тийм" : "Үгүй");
        if (!dialog("Хэрэглэгч", b, "Нууц үг шинэчлэх", PRIMARY, "Хаах")) return;
        if (!confirm("Нууц үг шинэчлэх үү?", "\"" + u.name + "\"-д шинэ түр нууц үг үүснэ. Хуучин нууц үг ажиллахаа болино.", "Шинэчлэх", PRIMARY)) return;
        String temp = String.format("%06d", new SecureRandom().nextInt(1_000_000));
        String salt = newSalt(), h = hash(temp, salt);
        if (!db(() -> Db.setPassword(u.id, salt, h))) return;
        try { Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(temp), null); } catch (IllegalStateException ignored) { }
        info("Түр нууц үг: " + temp, "\"" + u.name + "\"-ийн шинэ нууц үг санах ойд хуулагдлаа. Хэрэглэгчид дамжуулж, нэвтэрсний дараа Профайл засах хэсгээс солихыг сануулна уу.");
    }

    static String csv(String s) {
        if (s == null) return "";
        return s.contains(",") || s.contains("\"") || s.contains("\n") ? "\"" + s.replace("\"", "\"\"") + "\"" : s;
    }
    /** Хэрэглэгчдийн жагсаалтыг CSV файл болгон гаргана (нууц үгийн мэдээлэлгүй). */
    static void exportCsv() {
        File f = appFile("careerexplorer_users_export.csv");
        try (Writer w = new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8)) {
            w.write('﻿'); // Excel кирилл үсгийг зөв таних
            w.write("Төрөл,Нэр,Утас,Регистр,Холбоо барих,Байршил,Хориотой,Журам зөвшөөрсөн\r\n");
            for (User u : users)
                w.write(String.join(",", "org".equals(u.role) ? "Байгууллага" : "Ажил хайгч", csv(u.name), csv(u.phone), csv(u.regno),
                        csv(u.contact), csv(u.location), u.banned ? "Тийм" : "Үгүй", u.termsOk ? "Тийм" : "Үгүй") + "\r\n");
        } catch (IOException e) {
            e.printStackTrace(); info("Алдаа", "CSV файл үүсгэж чадсангүй.\nФолдерын бичих эрхийг шалгана уу."); return;
        }
        if (dialog(APP, message("CSV файл бэлэн", users.size() + " хэрэглэгчийг гаргалаа.\n" + f.getAbsolutePath()), "Хавтас нээх", PRIMARY, "Хаах")) {
            try { Desktop.getDesktop().open(f.getAbsoluteFile().getParentFile()); }
            catch (Exception e) { info("Хавтас нээгдсэнгүй", f.getAbsoluteFile().getParent()); }
        }
    }
    static void restoreDemo() {
        if (!confirm("Жишээ хэрэглэгчдийг сэргээх үү?", "Устгагдсан жишээ хэрэглэгчдийг (нууц үг: 123456) буцааж нэмнэ. Бусад хэрэглэгчид өөрчлөгдөхгүй.", "Сэргээх", PRIMARY)) return;
        int[] added = {0};
        if (!db(() -> added[0] = Db.seedDemo())) return;
        toast(added[0] + " жишээ хэрэглэгч нэмэгдлээ");
        adminTab = "settings"; show("admin");
    }

    /* ═════════════ Мэргэжил, туршилт, мэдээ (v2.2) ═════════════ */
    static class Prof { int id; String name, category; }
    static class Trial { int id, seekerId, orgId; Integer profId, rating; String seekerName, orgName, profName, status; LocalDate date; boolean hired; }
    static class News { int id; String title, body, audience, author; LocalDateTime created; }
    static List<Prof> profs = new ArrayList<>();
    static String profName(Integer id) { if (id == null) return null; for (Prof p : profs) if (p.id == id) return p.name; return null; }
    static String statusName(String s) {
        switch (s) { case "requested": return "Хүсэлт"; case "accepted": return "Зөвшөөрсөн"; case "completed": return "Дууссан"; case "cancelled": return "Цуцалсан"; default: return s; }
    }
    static Color statusColor(String s) {
        switch (s) { case "requested": return AMBER; case "accepted": return BLUE; case "completed": return GREEN; default: return RED; }
    }
    static JLabel statusChip(String s) { Color c = statusColor(s); return chip(statusName(s), alpha(c, dark ? 70 : 30), dark ? mix(c, Color.WHITE, 0.45f) : shade(c, 0.8f)); }
    static final String[] WEEKDAYS = {"Даваа", "Мягмар", "Лхагва", "Пүрэв", "Баасан", "Бямба", "Ням"};
    static String fmtDate(LocalDate d) { return d + " (" + WEEKDAYS[d.getDayOfWeek().getValue() - 1] + ")"; }
    static String fmtTime(LocalDateTime t) { return String.format("%d.%02d.%02d %02d:%02d", t.getYear(), t.getMonthValue(), t.getDayOfMonth(), t.getHour(), t.getMinute()); }

    /** Регистрийн дугаараас төрсөн огноо: 2 үсэг + ОО СС ӨӨ + 2 тоо (2000 оноос хойш төрсөн бол сар +20). */
    static LocalDate birthFromRegno(String r) {
        if (r == null || !validReg(r.toUpperCase(Locale.ROOT))) return null;
        try {
            int yy = Integer.parseInt(r.substring(2, 4)), mm = Integer.parseInt(r.substring(4, 6)), dd = Integer.parseInt(r.substring(6, 8));
            int year = mm > 20 ? 2000 + yy : 1900 + yy; if (mm > 20) mm -= 20;
            return LocalDate.of(year, mm, dd);
        } catch (Exception e) { return null; }
    }
    static final String[] AGE_GROUPS = {"17 ба доош", "18–20", "21–24", "25–29", "30+", "Тодорхойгүй"};
    static int ageGroup(String regno, LocalDate at) {
        LocalDate b = birthFromRegno(regno);
        if (b == null || b.isAfter(at)) return 5;
        int age = Period.between(b, at).getYears();
        if (age > 80 || age < 10) return 5;
        return age <= 17 ? 0 : age <= 20 ? 1 : age <= 24 ? 2 : age <= 29 ? 3 : 4;
    }

    /* ── Мэргэжил сонгох чипүүд ── */
    static class ChipToggle extends JToggleButton {
        ChipToggle(String text) {
            super(text); putClientProperty("html.disable", Boolean.TRUE);
            setFont(font(Font.BOLD, 12.5f)); setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false);
            setBorder(new EmptyBorder(9, 12, 9, 12)); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); setRolloverEnabled(true);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g); boolean on = isSelected();
            g2.setColor(on ? PRIMARY : getModel().isRollover() ? SOFT : FIELD); g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            g2.setColor(on ? PRIMARY : isFocusOwner() ? PRIMARY : LINE); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            g2.dispose();
            Color fg = on ? Color.WHITE : TEXT; if (!fg.equals(getForeground())) setForeground(fg);
            super.paintComponent(g);
        }
    }
    /** Нэг мэргэжил сонгох талбар. Сонголтыг дахин дарвал цуцлагдана. */
    static class ProfPicker extends JPanel {
        Integer selected;
        ProfPicker(String title, String hint, Integer sel) {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS)); setOpaque(false); setAlignmentX(Component.LEFT_ALIGNMENT);
            selected = sel;
            add(label(title, 12.5f, Font.BOLD, MUTED)); add(gap(4));
            if (hint != null) { add(new Wrap(hint, 12.5f, Font.PLAIN, MUTED)); add(gap(8)); }
            JPanel g = rgrid(190, 8);
            List<ChipToggle> all = new ArrayList<>();
            for (Prof p : profs) {
                ChipToggle t = new ChipToggle(p.name); t.setSelected(sel != null && sel == p.id); t.setToolTipText(p.category);
                t.addActionListener(e -> {
                    if (t.isSelected()) { selected = p.id; for (ChipToggle o : all) if (o != t) o.setSelected(false); }
                    else selected = null;
                    g.repaint();
                });
                all.add(t); g.add(t);
            }
            if (profs.isEmpty()) add(label("Мэргэжлийн жагсаалт хоосон байна.", 12.5f, Font.PLAIN, MUTED)); else add(g);
            add(gap(14));
        }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
    }

    /* ── Графикууд ── */
    static void noData(Graphics2D g, int w, int h) {
        g.setColor(MUTED); g.setFont(font(Font.PLAIN, 13f)); String t = "Энэ хугацаанд мэдээлэл алга";
        g.drawString(t, (w - g.getFontMetrics().stringWidth(t)) / 2, h / 2 + 4);
    }
    static String ellipsize(String s, FontMetrics fm, int w) {
        if (fm.stringWidth(s) <= w) return s;
        while (s.length() > 1 && fm.stringWidth(s + "…") > w) s = s.substring(0, s.length() - 1);
        return s + "…";
    }
    /** Хэвтээ баганан график. b != null бол хоёр цуваа (жишээ нь хэрэгцээ ба сонирхол). */
    static class HBars extends JComponent {
        final String[] labels; final int[] a, b; final Color ca, cb; final String na, nb;
        HBars(String[] labels, int[] a, Color ca, String na, int[] b, Color cb, String nb) {
            this.labels = labels; this.a = a; this.b = b; this.ca = ca; this.cb = cb; this.na = na; this.nb = nb;
            int rh = b == null ? 30 : 42;
            Dimension d = new Dimension(100, labels.length == 0 ? 80 : labels.length * rh + (b != null ? 30 : 4));
            setPreferredSize(d); setMaximumSize(new Dimension(Integer.MAX_VALUE, d.height)); setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = smooth(g0); int w = getWidth(), h = getHeight();
            if (labels.length == 0) { noData(g, w, h); g.dispose(); return; }
            int max = 1; for (int v : a) max = Math.max(max, v); if (b != null) for (int v : b) max = Math.max(max, v);
            g.setFont(font(Font.PLAIN, 12.5f)); FontMetrics fm = g.getFontMetrics();
            int lw = Math.min((int) (w * 0.42), 190), bx = lw + 8, bw = Math.max(20, w - bx - 34), rh = b == null ? 30 : 42;
            for (int i = 0; i < labels.length; i++) {
                int y = i * rh;
                g.setColor(TEXT); g.drawString(ellipsize(labels[i], fm, lw), 0, y + (b == null ? 19 : 22));
                int bh = b == null ? 12 : 10, y1 = y + (b == null ? 9 : 6);
                g.setColor(LINE); g.fill(new RoundRectangle2D.Double(bx, y1, bw, bh, bh, bh));
                g.setColor(ca); g.fill(new RoundRectangle2D.Double(bx, y1, Math.max(a[i] > 0 ? bh : 0, bw * a[i] / (double) max), bh, bh, bh));
                g.setColor(MUTED); g.setFont(font(Font.BOLD, 12f)); g.drawString(String.valueOf(a[i]), bx + bw + 6, y1 + bh - 1);
                if (b != null) {
                    int y2 = y1 + bh + 5;
                    g.setColor(LINE); g.fill(new RoundRectangle2D.Double(bx, y2, bw, bh, bh, bh));
                    g.setColor(cb); g.fill(new RoundRectangle2D.Double(bx, y2, Math.max(b[i] > 0 ? bh : 0, bw * b[i] / (double) max), bh, bh, bh));
                    g.setColor(MUTED); g.drawString(String.valueOf(b[i]), bx + bw + 6, y2 + bh - 1);
                }
                g.setFont(font(Font.PLAIN, 12.5f));
            }
            if (b != null) {
                // Тайлбар: багтахгүй бол зүүн захаас эхэлнэ
                int need = 15 + fm.stringWidth(na) + 20 + 15 + fm.stringWidth(nb), y = h - 10, x = bx + need > w ? 0 : bx;
                for (Object[] l : new Object[][]{{ca, na}, {cb, nb}}) {
                    g.setColor((Color) l[0]); g.fill(new Ellipse2D.Double(x, y - 9, 10, 10));
                    g.setColor(MUTED); g.drawString((String) l[1], x + 15, y); x += 15 + fm.stringWidth((String) l[1]) + 20;
                }
            }
            g.dispose();
        }
    }
    /** Сар бүрийн шугаман график. */
    static class LineChart extends JComponent {
        final String[] xs; final int[] ys;
        LineChart(String[] xs, int[] ys) { this.xs = xs; this.ys = ys; setPreferredSize(new Dimension(100, 210)); setMaximumSize(new Dimension(Integer.MAX_VALUE, 210)); setAlignmentX(Component.LEFT_ALIGNMENT); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = smooth(g0); int w = getWidth(), h = getHeight();
            int max = 0; for (int v : ys) max = Math.max(max, v);
            if (xs.length == 0 || max == 0) { noData(g, w, h); g.dispose(); return; }
            int step = max <= 4 ? 1 : (int) Math.ceil(max / 4.0); int top = step * 4;
            int l = 30, r = 10, t = 10, bt = 26, cw = w - l - r, ch = h - t - bt;
            g.setFont(font(Font.PLAIN, 11.5f)); FontMetrics fm = g.getFontMetrics();
            for (int k = 0; k <= 4; k++) {
                int y = t + ch - ch * k / 4;
                g.setColor(LINE); g.drawLine(l, y, w - r, y);
                String s = String.valueOf(step * k); g.setColor(MUTED); g.drawString(s, l - 6 - fm.stringWidth(s), y + 4);
            }
            int n = xs.length; double dx = n == 1 ? 0 : cw / (double) (n - 1);
            Path2D line = new Path2D.Double(), area = new Path2D.Double();
            for (int i = 0; i < n; i++) {
                double x = l + (n == 1 ? cw / 2.0 : i * dx), y = t + ch - ch * ys[i] / (double) top;
                if (i == 0) { line.moveTo(x, y); area.moveTo(x, t + ch); area.lineTo(x, y); } else { line.lineTo(x, y); area.lineTo(x, y); }
                if (i == n - 1) { area.lineTo(x, t + ch); area.closePath(); }
            }
            g.setPaint(new GradientPaint(0, t, alpha(PRIMARY, 90), 0, t + ch, alpha(PRIMARY, 0))); g.fill(area);
            g.setColor(PRIMARY); g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(line);
            int every = Math.max(1, (int) Math.ceil(n / 8.0));
            for (int i = 0; i < n; i++) {
                double x = l + (n == 1 ? cw / 2.0 : i * dx), y = t + ch - ch * ys[i] / (double) top;
                g.setColor(SURFACE); g.fill(new Ellipse2D.Double(x - 4, y - 4, 8, 8));
                g.setColor(PRIMARY); g.setStroke(new BasicStroke(2f)); g.draw(new Ellipse2D.Double(x - 4, y - 4, 8, 8));
                if (i % every == 0 || i == n - 1) {
                    int lx = Math.max(0, Math.min(w - fm.stringWidth(xs[i]), (int) x - fm.stringWidth(xs[i]) / 2));
                    g.setColor(MUTED); g.drawString(xs[i], lx, h - 6);
                }
            }
            g.dispose();
        }
    }
    /** Нас × мэргэжлийн хүснэгт (нүд бүрийн өнгө нь тоог илэрхийлнэ). */
    static class HeatTable extends JComponent {
        final String[] rows, cols; final int[][] v;
        HeatTable(String[] rows, String[] cols, int[][] v) {
            this.rows = rows; this.cols = cols; this.v = v;
            int hgt = rows.length == 0 ? 80 : 48 + rows.length * 36;
            setPreferredSize(new Dimension(100, hgt)); setMaximumSize(new Dimension(Integer.MAX_VALUE, hgt)); setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = smooth(g0); int w = getWidth(), h = getHeight();
            if (rows.length == 0) { noData(g, w, h); g.dispose(); return; }
            int max = 1; for (int[] r : v) for (int i = 0; i < r.length - 1; i++) max = Math.max(max, r[i]);
            int fc = Math.min(104, w / 4), tc = 52, cw = Math.max(24, (w - fc - tc) / cols.length), hh = 44, rh = 36;
            g.setFont(font(Font.BOLD, 11.5f)); FontMetrics fm = g.getFontMetrics();
            for (int j = 0; j < cols.length; j++) {
                String[] parts = cols[j].split("[ ,]+", 2);
                g.setColor(MUTED);
                g.drawString(ellipsize(parts[0], fm, cw - 4), fc + j * cw + 2, 18);
                if (parts.length > 1) g.drawString(ellipsize(parts[1], fm, cw - 4), fc + j * cw + 2, 34);
            }
            g.drawString("Нийт", fc + cols.length * cw + 6, 18);
            for (int i = 0; i < rows.length; i++) {
                int y = hh + i * rh;
                g.setFont(font(Font.BOLD, 12.5f)); g.setColor(TEXT); g.drawString(ellipsize(rows[i], g.getFontMetrics(), fc - 6), 0, y + 22);
                for (int j = 0; j <= cols.length; j++) {
                    int val = v[i][j], x = fc + j * cw;
                    boolean total = j == cols.length; int cwj = total ? tc - 4 : cw - 4;
                    float k = total ? 0 : val / (float) max;
                    g.setColor(total ? FIELD : val == 0 ? FIELD : mix(SOFT, PRIMARY, 0.15f + 0.85f * k));
                    g.fillRoundRect(x + (total ? 4 : 0), y + 2, cwj, rh - 6, 10, 10);
                    String s = val == 0 && !total ? "–" : String.valueOf(val);
                    g.setFont(font(Font.BOLD, 12.5f));
                    g.setColor(!total && k > 0.55f ? Color.WHITE : val == 0 ? MUTED : TEXT);
                    g.drawString(s, x + (total ? 4 : 0) + (cwj - g.getFontMetrics().stringWidth(s)) / 2, y + 22);
                }
            }
            g.dispose();
        }
    }
    static Card chartCard(String title, String sub, JComponent chart) {
        Card c = column(); c.setBorder(new EmptyBorder(18, 18, 18, 18));
        c.add(label(title, 15.5f, Font.BOLD, TEXT));
        if (sub != null) { c.add(gap(2)); c.add(new Wrap(sub, 12.5f, Font.PLAIN, MUTED)); }
        c.add(gap(14)); c.add(chart);
        return c;
    }

    /* ── Шинжилгээний тооцоо ── */
    static LocalDate anFrom = LocalDate.now().withDayOfYear(1), anTo = LocalDate.now().withMonth(12).withDayOfMonth(31);
    static class Analytics {
        LocalDate from, to;
        int trials, people, completed, hired, requested, accepted, cancelled; double rating;
        String[] periods = {}; int[] periodVals = {}; boolean yearly;
        LinkedHashMap<String, Integer> byProf = new LinkedHashMap<>(), byOrg = new LinkedHashMap<>(), interest = new LinkedHashMap<>(), demand = new LinkedHashMap<>();
        String[] heatRows = {}, heatCols = {}; int[][] heat = {};
        List<String> insights = new ArrayList<>();
    }
    static int num(Object o) { return o == null ? 0 : ((Number) o).intValue(); }
    static LinkedHashMap<String, Integer> pairs(List<Object[]> rs) { LinkedHashMap<String, Integer> m = new LinkedHashMap<>(); for (Object[] r : rs) m.put(String.valueOf(r[0]), num(r[1])); return m; }
    static String top(Map<String, Integer> m) { return m.isEmpty() ? null : m.keySet().iterator().next(); }

    static Analytics computeAnalytics(LocalDate from, LocalDate to) throws SQLException {
        Analytics a = new Analytics(); a.from = from; a.to = to;
        String rng = "t.trial_date BETWEEN ? AND ?";
        Object[] k = Db.rows("SELECT COUNT(*), COUNT(DISTINCT CASE WHEN t.status <> 'cancelled' THEN t.seeker_id END), SUM(t.status = 'completed'),"
                + " SUM(t.hired), SUM(t.status = 'requested'), SUM(t.status = 'accepted'), SUM(t.status = 'cancelled'),"
                + " AVG(CASE WHEN t.status = 'completed' THEN t.rating END) FROM trials t WHERE " + rng, from, to).get(0);
        a.trials = num(k[0]); a.people = num(k[1]); a.completed = num(k[2]); a.hired = num(k[3]);
        a.requested = num(k[4]); a.accepted = num(k[5]); a.cancelled = num(k[6]); a.rating = k[7] == null ? 0 : ((Number) k[7]).doubleValue();
        // Сар (эсвэл урт хугацаанд он) бүрийн туршилт
        long months = Period.between(from.withDayOfMonth(1), to.withDayOfMonth(1)).toTotalMonths() + 1;
        a.yearly = months > 36;
        LinkedHashMap<String, Integer> per = pairs(Db.rows("SELECT DATE_FORMAT(t.trial_date, '" + (a.yearly ? "%Y" : "%Y-%m") + "') p, COUNT(*) FROM trials t"
                + " WHERE " + rng + " AND t.status <> 'cancelled' GROUP BY p ORDER BY p", from, to));
        List<String> labels = new ArrayList<>(); List<Integer> vals = new ArrayList<>();
        if (a.yearly) for (int y = from.getYear(); y <= to.getYear(); y++) { labels.add(String.valueOf(y)); vals.add(per.getOrDefault(String.valueOf(y), 0)); }
        else for (LocalDate m = from.withDayOfMonth(1); !m.isAfter(to); m = m.plusMonths(1)) {
            String key = String.format("%d-%02d", m.getYear(), m.getMonthValue());
            labels.add(String.format("%02d.%02d", m.getYear() % 100, m.getMonthValue())); vals.add(per.getOrDefault(key, 0));
        }
        a.periods = labels.toArray(new String[0]); a.periodVals = vals.stream().mapToInt(Integer::intValue).toArray();
        a.byProf = pairs(Db.rows("SELECT p.name, COUNT(*) c FROM trials t JOIN professions p ON p.profession_id = t.profession_id"
                + " WHERE " + rng + " AND t.status <> 'cancelled' GROUP BY p.name ORDER BY c DESC, p.name", from, to));
        a.byOrg = pairs(Db.rows("SELECT u.name, COUNT(*) c FROM trials t JOIN users u ON u.user_id = t.org_id"
                + " WHERE " + rng + " AND t.status = 'completed' GROUP BY t.org_id, u.name ORDER BY c DESC, u.name LIMIT 7", from, to));
        a.interest = pairs(Db.rows("SELECT p.name, COUNT(*) c FROM seekers s JOIN users u ON u.user_id = s.user_id AND u.is_banned = FALSE"
                + " JOIN professions p ON p.profession_id = s.interest_id GROUP BY p.name ORDER BY c DESC, p.name"));
        a.demand = pairs(Db.rows("SELECT p.name, SUM(o.slots) c FROM organizations o JOIN users u ON u.user_id = o.user_id AND u.is_banned = FALSE"
                + " JOIN professions p ON p.profession_id = o.profession_id GROUP BY p.name ORDER BY c DESC, p.name"));
        // Нас × мэргэжил
        List<String> cols = new ArrayList<>(); for (String p : a.byProf.keySet()) { if (cols.size() == 5) break; cols.add(p); }
        boolean other = a.byProf.size() > cols.size(); if (other) cols.add("Бусад");
        int[][] m = new int[AGE_GROUPS.length][cols.size() + 1];
        for (Object[] r : Db.rows("SELECT s.regno, t.trial_date, p.name FROM trials t JOIN seekers s ON s.user_id = t.seeker_id"
                + " LEFT JOIN professions p ON p.profession_id = t.profession_id WHERE " + rng + " AND t.status <> 'cancelled'", from, to)) {
            LocalDate d = r[1] instanceof LocalDate ? (LocalDate) r[1] : ((java.sql.Date) r[1]).toLocalDate();
            int gi = ageGroup((String) r[0], d), ci = cols.indexOf(r[2] == null ? "" : (String) r[2]);
            if (ci < 0) { if (!other) continue; ci = cols.size() - 1; }
            m[gi][ci]++; m[gi][cols.size()]++;
        }
        List<String> rws = new ArrayList<>(); List<int[]> rv = new ArrayList<>();
        for (int i = 0; i < AGE_GROUPS.length; i++) if (i < 5 || m[i][cols.size()] > 0) { rws.add(AGE_GROUPS[i]); rv.add(m[i]); }
        a.heatRows = rws.toArray(new String[0]); a.heatCols = cols.toArray(new String[0]); a.heat = rv.toArray(new int[0][]);
        if (a.trials == 0) a.heatRows = new String[0];
        // Дүгнэлт
        if (a.trials > 0) {
            a.insights.add(a.people + " хүн нийт " + (a.trials - a.cancelled) + " удаа 1 өдрийн туршилтад хамрагдсан (цуцалсан " + a.cancelled + ").");
            if (a.completed > 0) a.insights.add("Дууссан туршилтын " + Math.round(100.0 * a.hired / a.completed) + "% нь ажилд орсноор төгссөн.");
        }
        if (top(a.byProf) != null) a.insights.add("Хамгийн их туршсан мэргэжил: " + top(a.byProf) + " (" + a.byProf.get(top(a.byProf)) + ").");
        if (top(a.byOrg) != null) a.insights.add("Хамгийн их дадлагажуулсан байгууллага: " + top(a.byOrg) + " (" + a.byOrg.get(top(a.byOrg)) + " туршилт).");
        if (top(a.interest) != null) a.insights.add("Ажил хайгчид хамгийн их сонирхож буй мэргэжил: " + top(a.interest) + ".");
        String gapName = null; int gap = 0;
        for (Map.Entry<String, Integer> e : a.demand.entrySet()) { int d = e.getValue() - a.interest.getOrDefault(e.getKey(), 0); if (d > gap) { gap = d; gapName = e.getKey(); } }
        if (gapName != null) a.insights.add("Хэрэгцээ сонирхлоос хамгийн их давсан мэргэжил: " + gapName + " (" + gap + " суудал илүү). Энэ чиглэлд ажил хайгчдыг урамшуулах хэрэгтэй.");
        int best = -1, bestV = 0;
        for (int i = 0; i < a.heat.length; i++) if (!a.heatRows[i].equals("Тодорхойгүй") && a.heat[i][a.heatCols.length] > bestV) { bestV = a.heat[i][a.heatCols.length]; best = i; }
        if (best >= 0) a.insights.add("Хамгийн идэвхтэй насны бүлэг: " + a.heatRows[best] + " (" + bestV + " туршилт).");
        return a;
    }
    static String[] keys(Map<String, Integer> m) { return m.keySet().toArray(new String[0]); }
    static int[] vals(Map<String, Integer> m) { return m.values().stream().mapToInt(Integer::intValue).toArray(); }

    /* ── Админ: Шинжилгээ ── */
    static JPanel adminAnalytics() {
        JPanel p = vbox();
        p.add(pageTitle("Шинжилгээ", "Туршилт, сонирхол, хэрэгцээний тоон мэдээ. Зөвхөн админд харагдана.")); p.add(gap(20));
        Card rc = column();
        rc.add(row(new IconTile("calendar", 40, SOFT, ON_SOFT, false), textPair("Хугацааны завсраар хайх", "Эхлэх, дуусах огноогоо оруулах эсвэл бэлэн сонголтоос сонгоно"), null));
        rc.add(gap(14));
        Field fromF = new Field("Эхлэх огноо", "2026-01-01", anFrom.toString(), false, "calendar");
        Field toF = new Field("Дуусах огноо", "2026-12-31", anTo.toString(), false, "calendar");
        JPanel results = vbox();
        Analytics[] last = {null};
        Runnable run = () -> {
            LocalDate f, t;
            try { f = LocalDate.parse(fromF.text()); } catch (Exception e) { fromF.error("Огноог ЖЖЖЖ-СС-ӨӨ хэлбэрээр бичнэ үү"); return; }
            try { t = LocalDate.parse(toF.text()); } catch (Exception e) { toF.error("Огноог ЖЖЖЖ-СС-ӨӨ хэлбэрээр бичнэ үү"); return; }
            if (t.isBefore(f)) { toF.error("Дуусах огноо эхлэхээс хойш байх ёстой"); return; }
            anFrom = f; anTo = t;
            last[0] = fillAnalytics(results);
        };
        LocalDate now = LocalDate.now();
        Object[][] presets = {
            {"Энэ сар", now.withDayOfMonth(1), now.withDayOfMonth(now.lengthOfMonth())},
            {"Сүүлийн 3 сар", now.minusMonths(2).withDayOfMonth(1), now.withDayOfMonth(now.lengthOfMonth())},
            {"Энэ жил", now.withDayOfYear(1), now.withMonth(12).withDayOfMonth(31)},
            {"Өнгөрсөн жил", now.minusYears(1).withDayOfYear(1), now.minusYears(1).withMonth(12).withDayOfMonth(31)},
            {"Бүх хугацаа", null, null}};
        JPanel pg = rgrid(120, 8);
        for (Object[] pr : presets) {
            RoundButton b = small((String) pr[0], FIELD, null).style(FIELD, TEXT);
            b.addActionListener(e -> {
                LocalDate f = (LocalDate) pr[1], t = (LocalDate) pr[2];
                if (f == null) {
                    try {
                        Object[] mm = Db.rows("SELECT MIN(trial_date), MAX(trial_date) FROM trials").get(0);
                        f = mm[0] == null ? now : (mm[0] instanceof LocalDate ? (LocalDate) mm[0] : ((java.sql.Date) mm[0]).toLocalDate());
                        t = mm[1] == null ? now : (mm[1] instanceof LocalDate ? (LocalDate) mm[1] : ((java.sql.Date) mm[1]).toLocalDate());
                    } catch (SQLException ex) { info("Өгөгдлийн сан", Db.explain(ex)); return; }
                }
                fromF.in.setText(f.toString()); toF.in.setText(t.toString()); run.run();
            });
            pg.add(b);
        }
        rc.add(pg); rc.add(gap(14));
        rc.add(grid(2, fromF, toF));
        onEnter(run, fromF, toF);
        rc.add(grid(2, button("Хайх", PRIMARY, run).icon("search"),
                       button("Тайлан татах", SURFACE, () -> { if (last[0] != null) exportReport(last[0]); }).ghost().icon("download")));
        p.add(rc); p.add(gap(18)); p.add(results);
        last[0] = fillAnalytics(results);
        return screen(null, page(p, 28, 22, 1080), null);
    }

    static Analytics fillAnalytics(JPanel results) {
        results.removeAll();
        Analytics a;
        try { a = computeAnalytics(anFrom, anTo); }
        catch (SQLException e) { e.printStackTrace(); results.add(emptyState("x", Db.explain(e))); results.revalidate(); results.repaint(); return null; }
        renderAnalytics(results, a);
        return a;
    }
    static void renderAnalytics(JPanel results, Analytics a) {
        results.add(label(a.from + "  —  " + a.to + " хооронд", 13f, Font.BOLD, MUTED)); results.add(gap(10));
        JPanel kpi = rgrid(150, 12, 5);
        kpi.add(statCard("" + a.trials, "Нийт туршилт", PRIMARY, "compass"));
        kpi.add(statCard("" + a.people, "Хамрагдсан хүн", BLUE, "users"));
        kpi.add(statCard("" + a.completed, "Амжилттай дууссан", GREEN, "check"));
        kpi.add(statCard("" + a.hired, "Ажилд орсон", VIOLET, "briefcase"));
        kpi.add(statCard(a.rating == 0 ? "—" : String.format("%.1f", a.rating), "Дундаж үнэлгээ (5)", AMBER, "star"));
        results.add(kpi); results.add(gap(14));

        if (!a.insights.isEmpty()) {
            Card ins = column();
            ins.add(row(new IconTile("info", 40, alpha(LIME, 120), INK, false), textPair("Дүгнэлт", "Сонгосон хугацааны гол үзүүлэлтүүд"), null));
            ins.add(gap(12));
            for (String s : a.insights) {
                JPanel r = new JPanel(new BorderLayout(10, 0)) { @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); } };
                r.setOpaque(false); r.setAlignmentX(Component.LEFT_ALIGNMENT);
                JPanel dot = new JPanel(new BorderLayout()); dot.setOpaque(false); dot.add(new Badge("•", 18, SOFT, ON_SOFT, true), BorderLayout.NORTH);
                r.add(dot, BorderLayout.WEST); r.add(new Wrap(s, 13.5f, Font.PLAIN, TEXT), BorderLayout.CENTER);
                ins.add(r); ins.add(gap(8));
            }
            results.add(ins); results.add(gap(14));
        }

        JPanel two = rgrid(380, 12, 2);
        two.add(chartCard(a.yearly ? "Он бүрийн туршилт" : "Сар бүрийн туршилт", "Цуцалсныг тооцохгүй", new LineChart(a.periods, a.periodVals)));
        two.add(chartCard("Туршилтын төлөв", "Хүсэлт → зөвшөөрсөн → дууссан",
                new Ratio(new int[]{a.requested, a.accepted, a.completed, a.cancelled}, new Color[]{AMBER, BLUE, GREEN, RED},
                          new String[]{"Хүсэлт", "Зөвшөөрсөн", "Дууссан", "Цуцалсан"}) {
                    { setPreferredSize(new Dimension(100, 84)); setMaximumSize(new Dimension(Integer.MAX_VALUE, 84)); }
                    @Override protected void paintComponent(Graphics g) {
                        // Тайлбар олон мөрт багтахын тулд өөрийнхөөрөө зурна
                        Graphics2D g2 = smooth(g); int w = getWidth(), tot = 0; for (int x : v) tot += x;
                        g2.setClip(new RoundRectangle2D.Double(0, 0, w, 14, 14, 14)); g2.setColor(LINE); g2.fillRect(0, 0, w, 14);
                        double x = 0; for (int i = 0; i < v.length; i++) { double ww = tot == 0 ? 0 : w * (double) v[i] / tot; g2.setColor(c[i]); g2.fill(new Rectangle2D.Double(x, 0, ww + 1, 14)); x += ww; }
                        g2.setClip(null); g2.setFont(font(Font.PLAIN, 12.5f));
                        for (int i = 0; i < v.length; i++) {
                            int cx = (i % 2) * (w / 2), cy = 38 + (i / 2) * 24;
                            g2.setColor(c[i]); g2.fill(new Ellipse2D.Double(cx, cy - 9, 10, 10));
                            g2.setColor(MUTED); g2.drawString(n[i] + "  " + v[i] + (tot > 0 ? " (" + Math.round(100.0 * v[i] / tot) + "%)" : ""), cx + 16, cy);
                        }
                        g2.dispose();
                    }
                }));
        two.add(chartCard("Аль мэргэжлийг илүү туршиж байна", "Туршилтын тоо, мэргэжлээр", new HBars(keys(a.byProf), vals(a.byProf), PRIMARY, "Туршилт", null, null, null)));
        two.add(chartCard("Хамгийн их дадлагажуулсан байгууллага", "Амжилттай дууссан туршилтын тоо", new HBars(keys(a.byOrg), vals(a.byOrg), GREEN, "Дууссан", null, null, null)));
        // Хэрэгцээ ба сонирхол: хоёр жагсаалтын нэгдэл
        LinkedHashSet<String> all = new LinkedHashSet<>(a.demand.keySet()); all.addAll(a.interest.keySet());
        String[] dl = all.toArray(new String[0]); int[] dv = new int[dl.length], iv = new int[dl.length];
        for (int i = 0; i < dl.length; i++) { dv[i] = a.demand.getOrDefault(dl[i], 0); iv[i] = a.interest.getOrDefault(dl[i], 0); }
        two.add(chartCard("Хэрэгцээтэй мэргэжил ба сонирхол", "Байгууллагуудын туршилтын суудал ба ажил хайгчдын сонирхол (одоогийн байдлаар)",
                new HBars(dl, dv, CORAL, "Хэрэгцээ (суудал)", iv, BLUE, "Сонирхол (хүн)")));
        two.add(chartCard("Ажил хайгчдын сонирхол", "Профайлдаа сонгосон мэргэжил", new HBars(keys(a.interest), vals(a.interest), VIOLET, "Хүн", null, null, null)));
        results.add(two); results.add(gap(14));
        results.add(chartCard("Нас ба мэргэжил", "Сонгосон хугацаанд ямар насны хүмүүс ямар ажлыг туршсан (туршилтын тоо). Нас регистрийн дугаараас тооцогдоно.",
                new HeatTable(a.heatRows, a.heatCols, a.heat)));
        results.revalidate(); results.repaint();
    }

    static void exportReport(Analytics a) {
        File f = appFile("careerexplorer_tailan_" + a.from + "_" + a.to + ".csv");
        try (Writer w = new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8)) {
            w.write('﻿');
            w.write(APP + " — тайлан\r\nХугацаа," + a.from + "," + a.to + "\r\nГаргасан," + LocalDateTime.now().withNano(0) + "\r\n\r\n");
            w.write("Үзүүлэлт,Утга\r\nНийт туршилт," + a.trials + "\r\nХамрагдсан хүн," + a.people + "\r\nДууссан," + a.completed
                    + "\r\nАжилд орсон," + a.hired + "\r\nХүсэлт," + a.requested + "\r\nЗөвшөөрсөн," + a.accepted + "\r\nЦуцалсан," + a.cancelled
                    + "\r\nДундаж үнэлгээ," + String.format(Locale.ROOT, "%.2f", a.rating) + "\r\n\r\n");
            w.write("Дүгнэлт\r\n"); for (String s : a.insights) w.write(csv(s) + "\r\n"); w.write("\r\n");
            w.write((a.yearly ? "Он" : "Сар") + ",Туршилт\r\n"); for (int i = 0; i < a.periods.length; i++) w.write(a.periods[i] + "," + a.periodVals[i] + "\r\n");
            w.write("\r\nМэргэжил,Туршилт\r\n"); for (Map.Entry<String, Integer> e : a.byProf.entrySet()) w.write(csv(e.getKey()) + "," + e.getValue() + "\r\n");
            w.write("\r\nБайгууллага,Дууссан туршилт\r\n"); for (Map.Entry<String, Integer> e : a.byOrg.entrySet()) w.write(csv(e.getKey()) + "," + e.getValue() + "\r\n");
            LinkedHashSet<String> all = new LinkedHashSet<>(a.demand.keySet()); all.addAll(a.interest.keySet());
            w.write("\r\nМэргэжил,Хэрэгцээ (суудал),Сонирхол (хүн)\r\n");
            for (String k : all) w.write(csv(k) + "," + a.demand.getOrDefault(k, 0) + "," + a.interest.getOrDefault(k, 0) + "\r\n");
            w.write("\r\nНас"); for (String c : a.heatCols) w.write("," + csv(c)); w.write(",Нийт\r\n");
            for (int i = 0; i < a.heatRows.length; i++) { w.write(a.heatRows[i]); for (int x : a.heat[i]) w.write("," + x); w.write("\r\n"); }
        } catch (IOException e) { e.printStackTrace(); info("Алдаа", "Тайлан үүсгэж чадсангүй.\nФолдерын бичих эрхийг шалгана уу."); return; }
        if (dialog(APP, message("Тайлан бэлэн", "Excel-ээр нээж болно.\n" + f.getAbsolutePath()), "Хавтас нээх", PRIMARY, "Хаах")) {
            try { Desktop.getDesktop().open(f.getAbsoluteFile().getParentFile()); } catch (Exception e) { info("Хавтас нээгдсэнгүй", f.getAbsoluteFile().getParent()); }
        }
    }

    /* ── Мэдээ ── */
    static String audienceName(String a) { return "seeker".equals(a) ? "Ажил хайгчид" : "org".equals(a) ? "Байгууллагууд" : "Бүх хэрэглэгч"; }
    static Card newsCard(News n, Runnable onDelete) {
        Card c = column(); c.setBorder(new EmptyBorder(16, 18, 18, 16));
        JPanel top = hbox();
        top.add(chip(audienceName(n.audience), SOFT, ON_SOFT)); top.add(hgap(8));
        top.add(label(fmtTime(n.created), 12f, Font.PLAIN, MUTED)); top.add(Box.createHorizontalGlue());
        if (onDelete != null) top.add(new IconBtn("trash", 16, RED, "Мэдээ устгах", onDelete));
        c.add(top); c.add(gap(10));
        c.add(new Wrap(n.title, 15.5f, Font.BOLD, TEXT)); c.add(gap(4));
        String body = n.body.length() > 140 && onDelete == null ? n.body.substring(0, 137) + "…" : n.body;
        c.add(new Wrap(body, 13.5f, Font.PLAIN, MUTED));
        if (onDelete == null) clickable(c, () -> {
            JPanel b = vbox(); b.add(chip(audienceName(n.audience), SOFT, ON_SOFT)); b.add(gap(10));
            b.add(new Wrap(n.title, 18f, Font.BOLD, TEXT)); b.add(gap(4));
            b.add(label(fmtTime(n.created) + (n.author != null ? " · " + n.author : ""), 12f, Font.PLAIN, MUTED)); b.add(gap(12));
            b.add(new Wrap(n.body, 14f, Font.PLAIN, TEXT));
            dialog("Мэдээ", b, "Хаах", PRIMARY, null);
        });
        return c;
    }
    /** Хэрэглэгчийн нүүрэнд харагдах мэдээ (тухайн хэрэглэгчид хамаарах сүүлийн 3). */
    static JPanel newsSection(String role) {
        JPanel p = vbox();
        List<News> list;
        try { list = Db.loadNews(20); } catch (SQLException e) { e.printStackTrace(); return p; }
        JPanel g = rgrid(280, 12, 3); int n = 0;
        for (News x : list) if ((x.audience.equals("all") || x.audience.equals(role)) && n < 3) { g.add(newsCard(x, null)); n++; }
        if (n == 0) return p;
        p.add(split(heading("Мэдээ, мэдээлэл"), chip("Шинэ", LIME, INK))); p.add(gap(12)); p.add(g); p.add(gap(28));
        return p;
    }
    /** Олон мөрт текст талбар (мэдээний агуулга). */
    static class TArea extends JPanel {
        final JTextArea ta = new JTextArea(5, 20);
        TArea(String title, String hint) {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS)); setOpaque(false); setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel t = label(title, 12.5f, Font.BOLD, MUTED); add(t); add(gap(6));
            ta.setLineWrap(true); ta.setWrapStyleWord(true); ta.setFont(font(Font.PLAIN, 14.5f)); ta.setOpaque(false);
            ta.setForeground(TEXT); ta.setCaretColor(TEXT); ta.setBorder(null); ta.setSelectionColor(PRIMARY); ta.setSelectedTextColor(Color.WHITE);
            ta.setToolTipText(hint);
            JPanel box = new JPanel(new BorderLayout()) {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = smooth(g); boolean f = ta.isFocusOwner();
                    g2.setColor(f ? SURFACE : FIELD); g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                    g2.setColor(f ? PRIMARY : LINE); g2.setStroke(new BasicStroke(f ? 1.6f : 1f)); g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 14, 14);
                    if (ta.getDocument().getLength() == 0) { g2.setColor(alpha(MUTED, 160)); g2.setFont(ta.getFont()); g2.drawString(hint, 14, 26); }
                    g2.dispose();
                }
                @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
            };
            box.setOpaque(false); box.setBorder(new EmptyBorder(10, 14, 10, 12)); box.setAlignmentX(Component.LEFT_ALIGNMENT);
            box.add(ta);
            ta.addFocusListener(new FocusAdapter() { @Override public void focusGained(FocusEvent e) { box.repaint(); } @Override public void focusLost(FocusEvent e) { box.repaint(); } });
            ta.getDocument().addDocumentListener(new DocumentListener() {
                @Override public void insertUpdate(DocumentEvent e) { box.repaint(); } @Override public void removeUpdate(DocumentEvent e) { box.repaint(); }
                @Override public void changedUpdate(DocumentEvent e) { }
            });
            add(box); add(gap(12));
        }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
    }
    static JPanel adminNews() {
        JPanel p = vbox();
        p.add(pageTitle("Мэдээ, мэдээлэл", "Нийтэлсэн мэдээ хэрэглэгчдийн нүүр хуудсанд харагдана.")); p.add(gap(20));
        Card form = column(); form.setBorder(new EmptyBorder(20, 20, 18, 20));
        form.add(row(new IconTile("megaphone", 40, SOFT, ON_SOFT, false), textPair("Шинэ мэдээ", null), null)); form.add(gap(14));
        Field title = new Field("Гарчиг", "Жишээ: Өвлийн туршилтын хөтөлбөр эхэллээ", "", false, null);
        TArea body = new TArea("Агуулга", "Мэдээний дэлгэрэнгүй текст…");
        form.add(title); form.add(body);
        form.add(label("Хэнд харагдах вэ?", 12.5f, Font.BOLD, MUTED)); form.add(gap(6));
        String[] aud = {"all", "seeker", "org"}; String[] audN = {"Бүх хэрэглэгч", "Ажил хайгчид", "Байгууллагууд"};
        String[] chosen = {"all"}; RoundButton[] ab = new RoundButton[3];
        Runnable paintAud = () -> { for (int i = 0; i < 3; i++) ab[i].style(aud[i].equals(chosen[0]) ? PRIMARY : FIELD, aud[i].equals(chosen[0]) ? Color.WHITE : MUTED); };
        for (int i = 0; i < 3; i++) { final int k = i; ab[i] = small(audN[i], FIELD, () -> { chosen[0] = aud[k]; paintAud.run(); }); ab[i].setBorder(new EmptyBorder(9, 4, 9, 4)); }
        paintAud.run();
        JPanel seg = grid(3, ab); ((GridLayout) seg.getLayout()).setHgap(6);
        form.add(seg); form.add(gap(16));
        form.add(button("Нийтлэх", PRIMARY, () -> {
            String t = title.text(), b = body.ta.getText().trim();
            if (t.isEmpty()) { title.error("Гарчиг бичнэ үү"); return; }
            if (t.length() > 150) { title.error("Гарчиг 150 тэмдэгтээс хэтрэхгүй"); return; }
            if (b.isEmpty()) { body.ta.requestFocusInWindow(); toast("Агуулга бичнэ үү"); return; }
            if (!db(() -> Db.insertNews(t, b, chosen[0], adminId))) return;
            adminTab = "news"; show("admin"); toast("Мэдээ нийтлэгдлээ");
        }).icon("megaphone"));
        p.add(form); p.add(gap(24));
        p.add(heading("Нийтэлсэн мэдээ")); p.add(gap(12));
        List<News> list;
        try { list = Db.loadNews(100); } catch (SQLException e) { e.printStackTrace(); list = new ArrayList<>(); }
        if (list.isEmpty()) p.add(emptyState("megaphone", "Одоогоор мэдээ алга."));
        else {
            JPanel g = rgrid(330, 12);
            for (News n : list) g.add(newsCard(n, () -> {
                if (!confirm("Мэдээ устгах уу?", "\"" + n.title + "\" мэдээг устгана.", "Устгах", RED)) return;
                if (db(() -> Db.deleteNews(n.id))) { adminTab = "news"; show("admin"); toast("Мэдээ устгагдлаа"); }
            }));
            p.add(g);
        }
        return screen(null, page(p, 28, 22, 1080), null);
    }

    /* ── 1 өдрийн туршилт: ажил хайгч хүсэлт илгээх, байгууллага шийдвэрлэх ── */
    static LocalDate nextWorkday() {
        LocalDate d = LocalDate.now().plusDays(1);
        while (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) d = d.plusDays(1);
        return d;
    }
    static void requestTrial(User org) {
        try {
            if (!Db.loadTrials("t.seeker_id = ? AND t.org_id = ? AND t.status IN ('requested','accepted')", me.id, org.id).isEmpty()) {
                info("Хүсэлт илгээгдсэн байна", "Та \"" + org.name + "\"-д туршилтын хүсэлт аль хэдийн илгээсэн байна. Профайл хэсгээс төлөвийг харна уу.");
                return;
            }
        } catch (SQLException e) { info("Өгөгдлийн сан", Db.explain(e)); return; }
        LocalDate d = nextWorkday();
        String prof = profName(org.professionId);
        if (!confirm("Туршилтад бүртгүүлэх үү?", org.name + (prof != null ? "\nМэргэжил: " + prof : "") + "\nОгноо: " + fmtDate(d)
                + "\n\nБайгууллага хүсэлтийг зөвшөөрсний дараа тантай холбогдоно.", "Бүртгүүлэх", PRIMARY)) return;
        if (!db(() -> Db.insertTrial(me.id, org.id, org.professionId, d))) return;
        toast("Туршилтын хүсэлт илгээгдлээ");
        for (Runnable r : new ArrayList<>(savedListeners)) r.run();
    }
    static Card trialCard(Trial t, boolean forOrg, Runnable refresh) {
        Card c = new Card(); c.setLayout(new BorderLayout(0, 12)); c.setBorder(new EmptyBorder(14, 16, 16, 14));
        String who = forOrg ? t.seekerName : t.orgName;
        JPanel tx = vbox();
        tx.add(label(who, 15f, Font.BOLD, TEXT)); tx.add(gap(3));
        JLabel meta = label(fmtDate(t.date) + (t.profName != null ? " · " + t.profName : ""), 12.5f, Font.PLAIN, MUTED);
        meta.setIcon(new Ico("calendar", 14, MUTED)); meta.setIconTextGap(5); tx.add(meta);
        if (forOrg) {
            User s = byId(t.seekerId);
            if (s != null) { tx.add(gap(3)); JLabel ph = label(s.phone, 12.5f, Font.PLAIN, MUTED); ph.setIcon(new Ico("phone", 14, MUTED)); ph.setIconTextGap(5); tx.add(ph); }
        }
        c.add(row(new Avatar(null, who, 44, pal(t.id)), tx, statusChip(t.status)), BorderLayout.NORTH);
        List<JComponent> btns = new ArrayList<>();
        if (forOrg && t.status.equals("requested")) {
            btns.add(small("Зөвшөөрөх", PRIMARY, () -> { if (db(() -> Db.setTrialStatus(t.id, "accepted"))) { toast("Зөвшөөрлөө"); refresh.run(); } }).icon("check"));
            btns.add(small("Татгалзах", SURFACE, () -> { if (db(() -> Db.setTrialStatus(t.id, "cancelled"))) { toast("Татгалзлаа"); refresh.run(); } }).ghost().icon("x"));
        } else if (forOrg && t.status.equals("accepted")) {
            btns.add(small("Дууссан", GREEN, () -> {
                boolean hired = confirm("Туршилт дууслаа", t.seekerName + "-г ажилд авах уу?\n(Шинжилгээнд \"Ажилд орсон\" гэж тооцогдоно)", "Ажилд авсан", GREEN);
                if (db(() -> Db.completeTrial(t.id, hired))) { toast(hired ? "Баяр хүргэе! Ажилд авсан гэж тэмдэглэлээ" : "Дууссан гэж тэмдэглэлээ"); refresh.run(); }
            }).icon("check"));
            btns.add(small("Цуцлах", SURFACE, () -> { if (db(() -> Db.setTrialStatus(t.id, "cancelled"))) refresh.run(); }).ghost().icon("x"));
        } else if (!forOrg && (t.status.equals("requested") || t.status.equals("accepted"))) {
            btns.add(small("Цуцлах", SURFACE, () -> {
                if (!confirm("Хүсэлт цуцлах уу?", t.orgName + " · " + fmtDate(t.date), "Цуцлах", RED)) return;
                if (db(() -> Db.setTrialStatus(t.id, "cancelled"))) { toast("Цуцаллаа"); refresh.run(); }
            }).ghost().icon("x"));
        }
        if (!btns.isEmpty()) c.add(grid(btns.size(), btns.toArray(new JComponent[0])), BorderLayout.SOUTH);
        return c;
    }
    /** Туршилтын жагсаалт (байгууллагад ирсэн хүсэлт / ажил хайгчийн өөрийн туршилт). */
    static JPanel trialsSection(boolean forOrg) {
        JPanel holder = vbox();
        Runnable[] fill = {null};
        fill[0] = () -> {
            holder.removeAll();
            List<Trial> list;
            try {
                list = forOrg ? Db.loadTrials("t.org_id = ? AND t.status IN ('requested','accepted')", me.id)
                              : Db.loadTrials("t.seeker_id = ?", me.id);
            } catch (SQLException e) { e.printStackTrace(); holder.revalidate(); return; }
            if (forOrg) {
                // Шинэ хүсэлтүүд эхэнд, дараа нь өнөөдөртэй хамгийн ойр огноотой нь
                long now = LocalDate.now().toEpochDay();
                list.sort(Comparator.comparingInt((Trial t) -> t.status.equals("requested") ? 0 : 1)
                        .thenComparingLong(t -> Math.abs(t.date.toEpochDay() - now)));
            }
            int total = list.size();
            if (list.size() > 6) list = list.subList(0, 6);
            holder.add(split(heading(forOrg ? "Туршилтын хүсэлтүүд" : "Миний туршилтууд"), chip(total + "", SOFT, ON_SOFT))); holder.add(gap(12));
            if (list.isEmpty()) holder.add(emptyState("calendar", forOrg ? "Одоогоор шийдвэрлэх хүсэлт алга." : "Та одоогоор туршилтад бүртгүүлээгүй байна. Нүүр хуудаснаас байгууллага сонгоод бүртгүүлээрэй."));
            else { JPanel g = rgrid(330, 12); for (Trial t : list) g.add(trialCard(t, forOrg, fill[0])); holder.add(g); }
            if (total > 6) { holder.add(gap(8)); holder.add(label("Эхний 6-г харуулж байна (нийт " + total + ")", 12f, Font.PLAIN, MUTED)); }
            holder.add(gap(28));
            holder.revalidate(); holder.repaint();
        };
        fill[0].run();
        savedListeners.add(fill[0]);
        return holder;
    }
}
