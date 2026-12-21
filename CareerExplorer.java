import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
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
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.imageio.ImageIO;
import javax.swing.*;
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

    static final String APP = "CareerExplorer", VERSION = "v3.0 (MySQL)";
    static final String SLOGAN = "Таамаглах биш — туршиж мэд";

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
    static final Color INK = new Color(0x232220), LIME = new Color(0xFFC6A3), CORAL = new Color(0xE5583F),
            RED = new Color(0xE0533D), GREEN = new Color(0x3E9E5F), AMBER = new Color(0xE5A12E),
            BLUE = new Color(0x4F7FD9), VIOLET = new Color(0x8A6FD6), SLATE = new Color(0x8A94A6);
    /** Хэрэглэгч сонгох үндсэн өнгөнүүд: түлхүүр, нэр, өнгө. */
    /** Дулаан, шүүслэг өнгөнүүд (цайвар цөцгий дэвсгэр дээр). */
    static final String[][] ACCENTS = {{"orange", "Улбар шар", "F28C5B"}, {"green", "Ногоон", "5FA56E"},
                                       {"honey", "Зөгийн бал", "E2A93B"}, {"berry", "Жимсний ягаан", "DD6E86"}};
    static String accent = "orange";
    static Color PRIMARY, BG, SURFACE, FIELD, TEXT, MUTED, LINE, SOFT, ON_SOFT, INK_BG;
    static boolean dark;

    static Color accentColor(String key) {
        for (String[] a : ACCENTS) if (a[0].equals(key)) return new Color(Integer.parseInt(a[2], 16));
        return new Color(0xF28C5B);
    }
    static String accentName(String key) { for (String[] a : ACCENTS) if (a[0].equals(key)) return a[1]; return ACCENTS[0][1]; }
    static void applyTheme(boolean d, String acc) {
        dark = d; accent = acc; PRIMARY = accentColor(acc);
        // Цөцгий: цайвар бежевэн дэвсгэр, цагаан карт, улбар шар тодотгол, нүүрс хар цэс
        BG      = new Color(d ? 0x151413 : 0xF2EEE9);
        SURFACE = new Color(d ? 0x1F1E1C : 0xFFFFFF);
        FIELD   = new Color(d ? 0x282624 : 0xFBF9F6);
        TEXT    = new Color(d ? 0xF5F2EE : 0x1F1E1D);
        MUTED   = new Color(d ? 0x9C958D : 0x8A847D);
        LINE    = new Color(d ? 0x2F2D2A : 0xE7DFD6);
        SOFT    = mix(SURFACE, PRIMARY, d ? 0.20f : 0.14f);
        ON_SOFT = d ? mix(PRIMARY, Color.WHITE, 0.35f) : shade(PRIMARY, 0.78f);
        INK_BG  = new Color(0x232220);
    }
    static int clamp255(double v) { return (int) Math.max(0, Math.min(255, Math.round(v))); }
    static Color mix(Color a, Color b, float t) {
        return new Color(clamp255(a.getRed() + (b.getRed() - a.getRed()) * t), clamp255(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                         clamp255(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }
    static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), a); }
    static Color shade(Color c, float f) { return new Color(clamp255(c.getRed() * f), clamp255(c.getGreen() * f), clamp255(c.getBlue() * f)); }
    static Color pal(int i) {
        Color[] p = {PRIMARY, new Color(0x5FA56E), new Color(0xE2A93B), new Color(0xDD6E86), new Color(0x7C8FD6), new Color(0xA0785A)};
        return p[Math.floorMod(i, p.length)];
    }
    static final Color W(int a) { return new Color(255, 255, 255, a); }

    /* ───────────── Тохиргоо (сэдэв + цонхны хэмжээ) ───────────── */
    static final File SETTINGS = appFile("careerexplorer_settings.properties");
    static final Properties settings = new Properties();
    static void loadSettings() {
        if (SETTINGS.exists()) try (InputStream in = new FileInputStream(SETTINGS)) { settings.load(in); }
        catch (IOException | IllegalArgumentException e) { e.printStackTrace(); }
        // v3.0: шинэ неон дизайныг нэг удаа анхдагч болгоно (дараа нь тохиргооноос сольж болно)
        // v3.4: "Цөцгий" (цайвар, улбар шар) дизайныг нэг удаа анхдагч болгоно
        if (!"5".equals(settings.getProperty("design"))) {
            settings.setProperty("dark", "false"); settings.setProperty("accent", "orange"); settings.setProperty("design", "5");
        }
        applyTheme(Boolean.parseBoolean(settings.getProperty("dark", "false")), settings.getProperty("accent", "orange"));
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
    /** Гарчгийн тод геометр фонт (fonts/Montserrat-SemiBold.ttf, байхгүй бол үндсэн фонтын тод хувилбар). */
    static Font DISPLAY = null;
    static Font display(float size) { return DISPLAY != null ? DISPLAY.deriveFont(Font.PLAIN, size) : font(Font.BOLD, size); }
    static void loadDisplayFont() {
        for (String fn : new String[]{"fonts/Montserrat-SemiBold.ttf"}) {
            File f = appFile(fn);
            if (!f.exists()) continue;
            try {
                Font ft = Font.createFont(Font.TRUETYPE_FONT, f);
                GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(ft);
                DISPLAY = ft.deriveFont(Font.PLAIN, 14f); return;
            } catch (Exception e) { e.printStackTrace(); }
        }
    }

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
        transient String email, address, school, about, website, banReason;
        transient LocalDateTime bannedUntil;   // null бол хугацаагүй (админ хаасан)
        transient String workDays = "12345"; // байгууллагын ажлын өдрүүд (1 = Даваа … 7 = Ням)
        transient int workStart = 14, workEnd = 18; // туршилтын ерөнхий цаг (бүх хүн хамт)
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
          + " trial_date DATE NULL,"
          + " status ENUM('requested','accepted','completed','cancelled','rejected','no_show') NOT NULL DEFAULT 'requested',"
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
          + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",

            "CREATE TABLE IF NOT EXISTS complaints ("
          + " complaint_id INT AUTO_INCREMENT PRIMARY KEY,"
          + " user_id INT NOT NULL,"
          + " message TEXT NOT NULL,"
          + " status ENUM('open','accepted','rejected') NOT NULL DEFAULT 'open',"
          + " admin_reply VARCHAR(500) NULL,"
          + " admin_id INT NULL,"
          + " created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,"
          + " resolved_at DATETIME NULL,"
          + " FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,"
          + " FOREIGN KEY (admin_id) REFERENCES admins (admin_id) ON DELETE SET NULL"
          + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",

            "CREATE TABLE IF NOT EXISTS notifications ("
          + " notification_id INT AUTO_INCREMENT PRIMARY KEY,"
          + " user_id INT NOT NULL,"
          + " type VARCHAR(30) NOT NULL,"
          + " title VARCHAR(150) NOT NULL,"
          + " body VARCHAR(500) NOT NULL DEFAULT '',"
          + " trial_id INT NULL,"
          + " is_read BOOLEAN NOT NULL DEFAULT FALSE,"
          + " created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,"
          + " INDEX idx_notif_user (user_id, is_read),"
          + " FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,"
          + " FOREIGN KEY (trial_id) REFERENCES trials (trial_id) ON DELETE CASCADE"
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
                // v3.0: бүрэн мэдээлэл, ажлын цаг, бан, туршилтын цаг
                addColumn(st, "users", "ban_reason", "ban_reason VARCHAR(255) NULL", null);
                addColumn(st, "seekers", "email", "email VARCHAR(120) NULL", null);
                addColumn(st, "seekers", "address", "address VARCHAR(255) NULL", null);
                addColumn(st, "seekers", "school", "school VARCHAR(150) NULL", null);
                addColumn(st, "seekers", "about", "about TEXT NULL", null);
                addColumn(st, "organizations", "email", "email VARCHAR(120) NULL", null);
                addColumn(st, "organizations", "website", "website VARCHAR(255) NULL", null);
                addColumn(st, "organizations", "about", "about TEXT NULL", null);
                addColumn(st, "organizations", "work_days", "work_days VARCHAR(7) NOT NULL DEFAULT '12345'", null);
                addColumn(st, "organizations", "work_start", "work_start TINYINT NOT NULL DEFAULT 9", null);
                addColumn(st, "organizations", "work_end", "work_end TINYINT NOT NULL DEFAULT 18", null);
                addColumn(st, "trials", "trial_time", "trial_time CHAR(5) NULL", null);
                addColumn(st, "trials", "review", "review TEXT NULL", null);
                addColumn(st, "users", "banned_until", "banned_until DATETIME NULL", null);
                // v3.2: "бүртгэл хаагдлаа" мэдэгдлийг жагсаалтаас хасна (оронд нь тусдаа дэлгэц)
                st.executeUpdate("DELETE FROM notifications WHERE type = 'no_show'");
                // v3.1: туршилтын ерөнхий цаг үдээс хойш (эхлэх 13–15, дуусах 17–19)
                // Хоригоос гарсан хэрэглэгчдэд үлдсэн "бүртгэл хаагдлаа" мэдэгдлийг цэвэрлэнэ
                st.executeUpdate("DELETE n FROM notifications n JOIN users u ON u.user_id = n.user_id WHERE n.type = 'no_show' AND u.is_banned = FALSE");
                // Цаг сонголт хасагдсан тул хуучин мэдэгдлийн бичгийг шинэчилнэ
                st.executeUpdate("UPDATE notifications SET body = 'Туршилтад ирэх өдрөө сонгоно уу. Энд дарж календарь руу орно.'"
                        + " WHERE type = 'accepted' AND body LIKE '%цагаа%'");
                st.executeUpdate("UPDATE organizations SET work_start = 14, work_end = 18"
                        + " WHERE work_start NOT BETWEEN 13 AND 15 OR work_end NOT BETWEEN 17 AND 19");
                try (ResultSet r = st.executeQuery("SELECT COLUMN_TYPE, IS_NULLABLE FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE()"
                        + " AND TABLE_NAME = 'trials' AND COLUMN_NAME IN ('status', 'trial_date') ORDER BY COLUMN_NAME")) {
                    r.next(); String statusType = r.getString(1); r.next(); String dateNull = r.getString(2);
                    if (!statusType.contains("no_show"))
                        st.execute("ALTER TABLE trials MODIFY status ENUM('requested','accepted','completed','cancelled','rejected','no_show') NOT NULL DEFAULT 'requested'");
                    if ("NO".equals(dateNull)) st.execute("ALTER TABLE trials MODIFY trial_date DATE NULL");
                }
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
                         + " u.terms_accepted, u.is_banned, s.regno, o.contact_person, o.location, s.interest_id, o.profession_id, o.slots,"
                         + " u.ban_reason, COALESCE(s.email, o.email), s.address, s.school, COALESCE(s.about, o.about), o.website,"
                         + " o.work_days, o.work_start, o.work_end, u.banned_until"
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
                    u.banReason = r.getString(16); u.email = r.getString(17); u.address = r.getString(18); u.school = r.getString(19);
                    u.about = r.getString(20); u.website = r.getString(21);
                    String wd = r.getString(22); if (wd != null && !wd.isEmpty()) u.workDays = wd;
                    v = r.getInt(23); if (!r.wasNull()) u.workStart = v;
                    v = r.getInt(24); if (!r.wasNull()) u.workEnd = v;
                    java.sql.Timestamp bu = r.getTimestamp(25); u.bannedUntil = bu == null ? null : bu.toLocalDateTime();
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
                        "INSERT INTO seekers (user_id, regno, interest_id, email, address, school, about) VALUES (?, ?, ?, ?, ?, ?, ?)"
                      + " ON DUPLICATE KEY UPDATE regno = VALUES(regno), interest_id = VALUES(interest_id), email = VALUES(email),"
                      + " address = VALUES(address), school = VALUES(school), about = VALUES(about)")) {
                    bind(ps, u.id, u.regno == null ? "" : u.regno, u.interestId, blank(u.email), blank(u.address), blank(u.school), blank(u.about));
                    ps.executeUpdate();
                }
            } else {
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO organizations (user_id, contact_person, location, profession_id, slots, email, website, about, work_days, work_start, work_end)"
                      + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
                      + " ON DUPLICATE KEY UPDATE contact_person = VALUES(contact_person), location = VALUES(location),"
                      + " profession_id = VALUES(profession_id), slots = VALUES(slots), email = VALUES(email), website = VALUES(website),"
                      + " about = VALUES(about), work_days = VALUES(work_days), work_start = VALUES(work_start), work_end = VALUES(work_end)")) {
                    bind(ps, u.id, u.contact == null ? "" : u.contact, u.location == null ? "" : u.location, u.professionId, Math.max(1, u.slots),
                         blank(u.email), blank(u.website), blank(u.about), u.workDays == null || u.workDays.isEmpty() ? "12345" : u.workDays,
                         u.workStart, u.workEnd);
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
        static void setBanned(int id, boolean b) throws SQLException {
            if (b) exec("UPDATE users SET is_banned = TRUE, ban_reason = COALESCE(ban_reason, 'Админ хориглосон'), banned_until = NULL WHERE user_id = ?", id);
            else {
                exec("UPDATE users SET is_banned = FALSE, ban_reason = NULL, banned_until = NULL WHERE user_id = ?", id);
                // Хоригоос гарсан хэрэглэгчийн "бүртгэл хаагдлаа" мэдэгдлийг устгана
                exec("DELETE FROM notifications WHERE user_id = ? AND type = 'no_show'", id);
            }
        }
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
            String sql = "SELECT t.trial_id, t.seeker_id, t.org_id, t.profession_id, us.name, uo.name, p.name, t.status, t.trial_date, t.rating, t.hired,"
                    + " t.trial_time, t.created_at"
                    + " FROM trials t JOIN users us ON us.user_id = t.seeker_id JOIN users uo ON uo.user_id = t.org_id"
                    + " LEFT JOIN professions p ON p.profession_id = t.profession_id"
                    + " WHERE " + where + " ORDER BY t.trial_date IS NULL DESC, t.trial_date DESC, t.trial_id DESC";
            try (PreparedStatement ps = c().prepareStatement(sql)) {
                bind(ps, args);
                try (ResultSet r = ps.executeQuery()) {
                    while (r.next()) {
                        Trial t = new Trial();
                        t.id = r.getInt(1); t.seekerId = r.getInt(2); t.orgId = r.getInt(3);
                        int pv = r.getInt(4); t.profId = r.wasNull() ? null : pv;
                        t.seekerName = r.getString(5); t.orgName = r.getString(6); t.profName = r.getString(7);
                        t.status = r.getString(8); java.sql.Date dd = r.getDate(9); t.date = dd == null ? null : dd.toLocalDate();
                        int rv = r.getInt(10); t.rating = r.wasNull() ? null : rv;
                        t.hired = r.getBoolean(11); t.time = r.getString(12);
                        java.sql.Timestamp ts = r.getTimestamp(13); t.created = ts == null ? LocalDateTime.now() : ts.toLocalDateTime();
                        list.add(t);
                    }
                }
            }
            return list;
        }
        static Trial trial(int id) throws SQLException { List<Trial> l = loadTrials("t.trial_id = ?", id); return l.isEmpty() ? null : l.get(0); }

        /* ── Туршилтын урсгал: хүсэлт → зөвшөөрөх/татгалзах → өдөр, цаг сонгох → дууссан / ирээгүй ── */
        static void requestTrial(User seeker, User org) throws SQLException {
            tx(c -> {
                int id;
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO trials (seeker_id, org_id, profession_id) VALUES (?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
                    bind(ps, seeker.id, org.id, org.professionId); ps.executeUpdate();
                    try (ResultSet k = ps.getGeneratedKeys()) { k.next(); id = k.getInt(1); }
                }
                String pn = profName(org.professionId);
                pushNotif(org.id, "request", "Шинэ туршилтын хүсэлт", seeker.name + (pn != null ? " · " + pn : "") + " 1 өдрийн туршилтад хамрагдах хүсэлт илгээлээ.", id);
            });
        }
        static void acceptTrial(Trial t) throws SQLException {
            tx(c -> {
                exec("UPDATE trials SET status = 'accepted', trial_date = NULL, trial_time = NULL WHERE trial_id = ? AND status = 'requested'", t.id);
                pushNotif(t.seekerId, "accepted", t.orgName + " таны хүсэлтийг зөвшөөрлөө", "Туршилтад ирэх өдрөө сонгоно уу. Энд дарж календарь руу орно.", t.id);
            });
        }
        static void rejectTrial(Trial t) throws SQLException {
            tx(c -> {
                exec("UPDATE trials SET status = 'rejected' WHERE trial_id = ?", t.id);
                pushNotif(t.seekerId, "rejected", t.orgName + " хүсэлтийг цуцаллаа", "Уучлаарай, байгууллага энэ удаад таны хүсэлтийг хүлээж авсангүй. Өөр байгууллагад хүсэлт илгээж үзээрэй.", t.id);
            });
        }
        /** Өдөр, цаг товлоно. Тэр өдөр байгууллагын суудал дүүрсэн бол false. */
        static boolean scheduleTrial(Trial t, LocalDate d, String time, int slots) throws SQLException {
            boolean[] ok = {false};
            tx(c -> {
                int used = num(rows("SELECT COUNT(*) FROM trials WHERE org_id = ? AND trial_date = ? AND status IN ('accepted','completed') AND trial_id <> ? FOR UPDATE",
                        t.orgId, d, t.id).get(0)[0]);
                if (used >= slots) return;
                exec("UPDATE trials SET trial_date = ?, trial_time = ? WHERE trial_id = ? AND status = 'accepted'", d, time, t.id);
                pushNotif(t.orgId, "scheduled", "Туршилтын цаг товлогдлоо", t.seekerName + " " + fmtDate(d) + " " + time + "-д ирнэ.", t.id);
                ok[0] = true;
            });
            return ok[0];
        }
        static void cancelTrial(Trial t, boolean byOrg) throws SQLException {
            tx(c -> {
                exec("UPDATE trials SET status = 'cancelled' WHERE trial_id = ?", t.id);
                if (byOrg) pushNotif(t.seekerId, "cancelled", t.orgName + " туршилтыг цуцаллаа", t.date != null ? fmtDate(t.date) + "-ний туршилт цуцлагдлаа." : "Туршилт цуцлагдлаа.", t.id);
                else pushNotif(t.orgId, "cancelled", t.seekerName + " туршилтаа цуцаллаа", t.date != null ? fmtDate(t.date) + " " + (t.time == null ? "" : t.time) + "-ний туршилт цуцлагдлаа." : "Хүсэлтээ буцаан татлаа.", t.id);
            });
        }
        static void completeTrial(Trial t, boolean hired) throws SQLException {
            tx(c -> {
                exec("UPDATE trials SET status = 'completed', hired = ? WHERE trial_id = ?", hired, t.id);
                pushNotif(t.seekerId, "completed", hired ? "Баяр хүргэе! Та ажилд тэнцлээ" : "Туршилт амжилттай дууслаа",
                        t.orgName + (hired ? " таныг ажилд авахаар шийдлээ. Тантай удахгүй холбогдоно." : "-д 1 өдрийн туршилтаа амжилттай хийлээ. Баярлалаа!"), t.id);
            });
        }
        /** Тохирсон өдрөө ирээгүй: туршилт "ирээгүй", ажил хайгчийн бүртгэл хаагдана, бусад идэвхтэй хүсэлт цуцлагдана. */
        static void noShow(Trial t) throws SQLException {
            tx(c -> {
                // Анх удаа 30 хоног, давтан бол 90 хоног түр хаана
                int before = num(rows("SELECT COUNT(*) FROM trials WHERE seeker_id = ? AND status = 'no_show'", t.seekerId).get(0)[0]);
                int days = before == 0 ? BAN_DAYS : BAN_DAYS_REPEAT;
                exec("UPDATE trials SET status = 'no_show' WHERE trial_id = ?", t.id);
                exec("UPDATE users SET is_banned = TRUE, ban_reason = ?, banned_until = NOW() + INTERVAL ? DAY WHERE user_id = ?",
                        fmtDate(t.date) + "-нд " + t.orgName + "-д тохирсон туршилтдаа ирээгүй" + (before > 0 ? " (давтан)" : ""), days, t.seekerId);
                for (Object[] r : rows("SELECT org_id, trial_id FROM trials WHERE seeker_id = ? AND status IN ('requested','accepted') AND trial_id <> ?", t.seekerId, t.id))
                    pushNotif(num(r[0]), "cancelled", t.seekerName + "-ийн туршилт цуцлагдлаа", "Хэрэглэгчийн бүртгэл хаагдсан тул туршилт автоматаар цуцлагдлаа.", num(r[1]));
                exec("UPDATE trials SET status = 'cancelled' WHERE seeker_id = ? AND status IN ('requested','accepted')", t.seekerId);
            });
        }
        static Map<Integer, Map<LocalDate, Integer>> busyAll(LocalDate from, LocalDate to) throws SQLException {
            Map<Integer, Map<LocalDate, Integer>> m = new HashMap<>();
            for (Object[] r : rows("SELECT org_id, trial_date, COUNT(*) FROM trials WHERE trial_date BETWEEN ? AND ?"
                    + " AND status IN ('accepted','completed') GROUP BY org_id, trial_date", from, to))
                m.computeIfAbsent(num(r[0]), k -> new HashMap<>()).put(toDate(r[1]), num(r[2]));
            return m;
        }
        static Map<Integer, double[]> orgRatings() throws SQLException {
            Map<Integer, double[]> m = new HashMap<>();
            for (Object[] r : rows("SELECT org_id, AVG(rating), COUNT(rating) FROM trials WHERE status = 'completed' AND rating IS NOT NULL GROUP BY org_id"))
                m.put(num(r[0]), new double[]{((Number) r[1]).doubleValue(), num(r[2])});
            return m;
        }
        static Map<Integer, Integer> completedCounts() throws SQLException {
            Map<Integer, Integer> m = new HashMap<>();
            for (Object[] r : rows("SELECT seeker_id, COUNT(*) FROM trials WHERE status = 'completed' GROUP BY seeker_id")) m.put(num(r[0]), num(r[1]));
            return m;
        }
        /** Сүүлийн сэтгэгдлүүд: {нэр, үнэлгээ, текст}. */
        static List<Object[]> reviews(int org, int limit) throws SQLException {
            return rows("SELECT u.name, t.rating, t.review FROM trials t JOIN users u ON u.user_id = t.seeker_id"
                    + " WHERE t.org_id = ? AND t.review IS NOT NULL AND t.review <> '' ORDER BY t.trial_date DESC LIMIT ?", org, limit);
        }
        static void rateTrial(Trial t, int rating, String review) throws SQLException {
            tx(c -> {
                exec("UPDATE trials SET rating = ?, review = ? WHERE trial_id = ? AND status = 'completed'", rating, review, t.id);
                pushNotif(t.orgId, "review", t.seekerName + " таныг " + rating + " одоор үнэллээ",
                        review == null ? "Туршилтын дараах үнэлгээ." : "«" + (review.length() > 200 ? review.substring(0, 197) + "…" : review) + "»", t.id);
            });
        }
        /** Өнөөдөр/маргааш болох туршилтын сануулга (давхардахгүй). */
        static void ensureReminders(int seeker) throws SQLException {
            for (Object[] r : rows("SELECT t.trial_id, t.trial_date, uo.name, o.work_start, o.location FROM trials t"
                    + " JOIN users uo ON uo.user_id = t.org_id JOIN organizations o ON o.user_id = t.org_id"
                    + " WHERE t.seeker_id = ? AND t.status = 'accepted' AND t.trial_date BETWEEN CURDATE() AND CURDATE() + INTERVAL 1 DAY"
                    + " AND NOT EXISTS (SELECT 1 FROM notifications n WHERE n.trial_id = t.trial_id AND n.type = 'reminder')", seeker)) {
                LocalDate d = toDate(r[1]); boolean today = d.equals(LocalDate.now());
                pushNotif(seeker, "reminder", (today ? "Өнөөдөр" : "Маргааш") + " " + String.format("%02d:00", num(r[3])) + " цагт туршилттай!",
                        r[2] + (r[4] != null ? " · " + r[4] : "") + ". Цагтаа ирээрэй — ирээгүй тохиолдолд бүртгэл " + BAN_DAYS + " хоног хаагдана.", num(r[0]));
            }
        }
        /** Хугацаа нь дууссан түр хаалтуудыг нээнэ. */
        static void liftExpiredBans() throws SQLException {
            exec("UPDATE users SET is_banned = FALSE, ban_reason = NULL, banned_until = NULL"
                    + " WHERE user_id > 0 AND is_banned = TRUE AND banned_until IS NOT NULL AND banned_until <= NOW()");
        }
        static void insertComplaint(int user, String msg) throws SQLException {
            exec("INSERT INTO complaints (user_id, message) VALUES (?, ?)", user, msg);
        }
        static Complaint complaintRow(Object[] r) {
            Complaint c = new Complaint();
            c.id = num(r[0]); c.userId = num(r[1]); c.message = (String) r[2]; c.status = (String) r[3]; c.reply = (String) r[4];
            c.created = r[5] instanceof LocalDateTime ? (LocalDateTime) r[5] : ((java.sql.Timestamp) r[5]).toLocalDateTime();
            c.userName = (String) r[6]; c.userPhone = (String) r[7]; c.banReason = (String) r[8];
            return c;
        }
        static final String COMPLAINT_SQL = "SELECT c.complaint_id, c.user_id, c.message, c.status, c.admin_reply, c.created_at, u.name, u.phone, u.ban_reason"
                + " FROM complaints c JOIN users u ON u.user_id = c.user_id";
        static Complaint lastComplaint(int user) throws SQLException {
            List<Object[]> r = rows(COMPLAINT_SQL + " WHERE c.user_id = ? ORDER BY c.created_at DESC, c.complaint_id DESC LIMIT 1", user);
            return r.isEmpty() ? null : complaintRow(r.get(0));
        }
        static List<Complaint> loadComplaints() throws SQLException {
            List<Complaint> l = new ArrayList<>();
            for (Object[] r : rows(COMPLAINT_SQL + " ORDER BY c.status = 'open' DESC, c.created_at DESC LIMIT 100")) l.add(complaintRow(r));
            return l;
        }
        static int openComplaints() throws SQLException { return num(rows("SELECT COUNT(*) FROM complaints WHERE status = 'open'").get(0)[0]); }
        static void resolveComplaint(Complaint c, boolean accept, String reply, int admin) throws SQLException {
            tx(x -> {
                exec("UPDATE complaints SET status = ?, admin_reply = ?, admin_id = ?, resolved_at = NOW() WHERE complaint_id = ?",
                        accept ? "accepted" : "rejected", reply, admin > 0 ? admin : null, c.id);
                if (accept) {
                    exec("UPDATE users SET is_banned = FALSE, ban_reason = NULL, banned_until = NULL WHERE user_id = ?", c.userId);
                    pushNotif(c.userId, "accepted", "Таны бүртгэл дахин нээгдлээ", reply == null ? "Админ таны гомдлыг хүлээн авлаа." : "Админ: " + reply, null);
                }
            });
        }
        /** Тухайн байгууллагын өдөр бүрийн товлогдсон туршилтын тоо. */
        static Map<LocalDate, Integer> busyDays(int org, LocalDate from, LocalDate to) throws SQLException {
            Map<LocalDate, Integer> m = new HashMap<>();
            for (Object[] r : rows("SELECT trial_date, COUNT(*) FROM trials WHERE org_id = ? AND trial_date BETWEEN ? AND ?"
                    + " AND status IN ('accepted','completed') GROUP BY trial_date", org, from, to))
                m.put(toDate(r[0]), num(r[1]));
            return m;
        }

        /* ── Мэдэгдэл ── */
        static void pushNotif(int user, String type, String title, String body, Integer trial) throws SQLException {
            exec("INSERT INTO notifications (user_id, type, title, body, trial_id) VALUES (?, ?, ?, ?, ?)",
                    user, type, title.length() > 150 ? title.substring(0, 150) : title, body.length() > 500 ? body.substring(0, 500) : body, trial);
        }
        static int unread(int user) throws SQLException {
            return num(rows("SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = FALSE AND type <> 'no_show'", user).get(0)[0]);
        }
        static List<Notif> loadNotifs(int user) throws SQLException {
            List<Notif> list = new ArrayList<>();
            for (Object[] r : rows("SELECT notification_id, type, title, body, trial_id, is_read, created_at FROM notifications"
                    + " WHERE user_id = ? AND type <> 'no_show' ORDER BY created_at DESC, notification_id DESC LIMIT 100", user)) {
                Notif n = new Notif(); n.id = num(r[0]); n.type = (String) r[1]; n.title = (String) r[2]; n.body = (String) r[3];
                n.trialId = r[4] == null ? null : num(r[4]); n.read = r[5] instanceof Boolean ? (Boolean) r[5] : num(r[5]) != 0;
                n.created = r[6] instanceof LocalDateTime ? (LocalDateTime) r[6] : ((java.sql.Timestamp) r[6]).toLocalDateTime();
                list.add(n);
            }
            return list;
        }
        static void markRead(int id) throws SQLException { exec("UPDATE notifications SET is_read = TRUE WHERE notification_id = ?", id); }
        static void markAllRead(int user) throws SQLException { exec("UPDATE notifications SET is_read = TRUE WHERE user_id = ?", user); }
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
            tx(c -> {
                exec("INSERT INTO news (title, body, audience, admin_id) VALUES (?, ?, ?, ?)", title, body, audience, adminId > 0 ? adminId : null);
                // Мэдээг холбогдох хэрэглэгчдэд мэдэгдэл болгон илгээнэ
                exec("INSERT INTO notifications (user_id, type, title, body) SELECT user_id, 'news', ?, ? FROM users WHERE is_banned = FALSE"
                        + ("all".equals(audience) ? "" : " AND role = '" + ("org".equals(audience) ? "org" : "seeker") + "'"),
                        title.length() > 150 ? title.substring(0, 150) : title, body.length() > 500 ? body.substring(0, 497) + "…" : body);
            });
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
        /** Жишээ байгууллага, ажил хайгчдын дутуу мэдээллийг (и-мэйл, вэб, тайлбар, ажлын цаг…) нэг удаа бөглөнө. */
        static void seedProfiles() throws SQLException {
            String[][] orgs = {
                {"99110001", "altanbulag.cafe@gmail.com", "facebook.com/altanbulagcafe", "Хотын төвд байрлах гэр бүлийн кофе шоп. Бариста, үйлчилгээний ажлыг 1 өдөр туршиж үзэх боломжтой.", "123456", "14", "18"},
                {"99110002", "hello@goyodesign.mn", "goyodesign.mn", "Брэнд, вэб, хэвлэлийн дизайн хийдэг бүтээлч студи. Дизайнерын өдөр тутмын ажлыг хамт хийнэ.", "12345", "15", "19"},
                {"99110003", "career@mongoltech.mn", "mongoltech.mn", "Програм хангамж хөгжүүлэлт, үүлэн үйлчилгээний компани. Хөгжүүлэгчийн багтай 1 өдөр ажиллана.", "12345", "14", "18"},
                {"99110004", "khokhtenger.farm@gmail.com", "facebook.com/khokhtengerfarm", "Төв аймагт байрлах мал аж ахуй, хүнсний ногооны ферм.", "123456", "13", "17"},
                {"99110005", "info@ireedui.edu.mn", "ireedui.edu.mn", "Хүүхэд, залуучуудад зориулсан сургалтын төв. Багшийн туслахаар ажиллаж үзнэ.", "123456", "14", "18"},
                {"99110006", "hr@nomin-health.mn", "nomin-health.mn", "Эрүүл мэндийн төв. Сувилагчийн ажлыг ахлах сувилагчтай хамт туршина.", "12345", "13", "17"},
                {"99110007", "jobs@khunnufinance.mn", "khunnufinance.mn", "Санхүү, нягтлан бодох бүртгэлийн үйлчилгээ.", "12345", "14", "18"},
                {"99110008", "team@tenger-marketing.mn", "instagram.com/tengermarketing", "Сошиал медиа, дижитал маркетингийн агентлаг.", "12345", "15", "19"},
                {"99110009", "khaan.restaurant@gmail.com", "facebook.com/khaanrestaurant", "Монгол, европ хоолны ресторан. Тогоочийн гал тогоонд 1 өдөр ажиллана.", "23456", "15", "19"},
                {"99110010", "sales@shunkhlai.mn", "shunkhlai.mn", "Худалдаа, түгээлтийн компани. Борлуулалтын менежертэй хамт харилцагч дээр явна.", "12345", "14", "18"}};
            for (String[] o : orgs)
                exec("UPDATE organizations o JOIN users u ON u.user_id = o.user_id SET o.email = ?, o.website = ?, o.about = ?, o.work_days = ?,"
                        + " o.work_start = ?, o.work_end = ? WHERE u.phone = ? AND o.email IS NULL", o[1], o[2], o[3], o[4], Integer.parseInt(o[5]), Integer.parseInt(o[6]), o[0]);
            String[] schools = {"МУИС", "ШУТИС", "СЭЗИС", "АШУҮИС", "МУБИС", "Шинэ Монгол ахлах сургууль", "1-р сургууль", "Хүмүүнлэгийн ИС"};
            String[] districts = {"Баянзүрх дүүрэг", "Сүхбаатар дүүрэг", "Хан-Уул дүүрэг", "Чингэлтэй дүүрэг", "Баянгол дүүрэг", "Сонгинохайрхан дүүрэг"};
            int i = 0;
            for (Object[] r : rows("SELECT u.user_id, u.phone FROM users u JOIN seekers s ON s.user_id = u.user_id"
                    + " WHERE s.email IS NULL AND (u.phone LIKE '992200__' OR u.phone LIKE '993300__') ORDER BY u.user_id")) {
                String ph = (String) r[1];
                exec("UPDATE seekers SET email = ?, address = ?, school = ?, about = ? WHERE user_id = ?",
                        "user" + ph.substring(4) + "@gmail.com", districts[i % districts.length] + ", " + (1 + i % 20) + "-р хороо",
                        schools[i % schools.length], "Шинэ зүйл сурах дуртай, хариуцлагатай. 1 өдрийн туршилтаар мэргэжлээ сонгохыг хүсч байна.", num(r[0]));
                i++;
            }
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
        try { Db.liftExpiredBans(); List<User> u = Db.loadUsers(); List<Admin> a = Db.loadAdmins(); List<Prof> pr = Db.loadProfs(); users = u; admins = a; profs = pr; loadCaches(); return null; }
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
            Db.seedProfiles();
            // Багшид үзүүлэх 2 жишээ бүртгэлийн нууц үгийг нэг удаа 123456 болгоно (хуучин файлаас шилжсэн хэш таардаггүй байсан).
            if (!"1".equals(settings.getProperty("demoPw"))) {
                for (String ph : new String[]{"99220002", "99110001"}) {
                    String salt = newSalt();
                    Db.exec("UPDATE users SET password_salt = ?, password_hash = ? WHERE phone = ?", salt, hash("123456", salt), ph);
                }
                settings.setProperty("demoPw", "1"); saveSettings();
            }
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
    /** Үндсэн арын зураг: нүүрс хар дэвсгэр, зөөлөн улбар шар туяа, цэгэн хээ, хөвөх тойргууд. */
    static void topo(Graphics2D g, int w, int h, double t, boolean route) {
        if (w < 2 || h < 2) return;
        g.setPaint(new GradientPaint(0, 0, new Color(0x34312E), w, h, new Color(0x1E1D1B))); g.fillRect(0, 0, w, h);
        double m = Math.max(w, h), a = Math.sin(t * 0.3), b = Math.cos(t * 0.26);
        glow(g, w * (0.92 + 0.03 * a), h * (0.04 + 0.04 * b), m * 0.50, alpha(PRIMARY, 115));
        glow(g, w * (0.02 + 0.02 * b), h * 1.02, m * 0.30, alpha(LIME, 40));
        // Цэгэн хээ
        g.setColor(W(14));
        for (int y = 14; y < h; y += 22) for (int x = 14 + ((y / 22) % 2) * 11; x < w; x += 22) g.fill(new Ellipse2D.Double(x - 1.1, y - 1.1, 2.2, 2.2));
        // Нимгэн цагиргууд
        double r1 = Math.min(w, h) * 0.30, cx = w * 0.86 + 6 * a, cy = h * 0.16 + 5 * b;
        g.setStroke(new BasicStroke(1.2f));
        for (int k = 0; k < 3; k++) { double r = r1 * (0.6 + k * 0.32); g.setColor(alpha(LIME, 46 - k * 12)); g.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2)); }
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
                case "dot": g.fill(new Ellipse2D.Double(5, 5, 14, 14)); break;
                case "clock":
                    g.draw(new Ellipse2D.Double(3, 3, 18, 18)); p.moveTo(12, 7); p.lineTo(12, 12); p.lineTo(15.5, 14); g.draw(p); break;
                case "mail":
                    g.draw(new RoundRectangle2D.Double(3, 5.5, 18, 13, 3, 3)); p.moveTo(3.5, 7); p.lineTo(12, 13); p.lineTo(20.5, 7); g.draw(p); break;
                case "globe":
                    g.draw(new Ellipse2D.Double(3, 3, 18, 18)); g.draw(new Ellipse2D.Double(8, 3, 8, 18));
                    g.draw(new Line2D.Double(3, 12, 21, 12)); break;
                case "chart":
                    g.draw(new Line2D.Double(4, 20, 20, 20));
                    g.draw(new RoundRectangle2D.Double(5.5, 12, 3.5, 6, 1.5, 1.5)); g.draw(new RoundRectangle2D.Double(10.5, 7, 3.5, 11, 1.5, 1.5));
                    g.draw(new RoundRectangle2D.Double(15.5, 4, 3.5, 14, 1.5, 1.5)); break;
                case "calendar":
                    g.draw(new RoundRectangle2D.Double(3, 5, 18, 16, 4, 4)); g.draw(new Line2D.Double(3, 10, 21, 10));
                    g.draw(new Line2D.Double(8, 3, 8, 7)); g.draw(new Line2D.Double(16, 3, 16, 7)); break;
                case "starfill":
                    for (int i = 0; i < 10; i++) {
                        double a = -Math.PI / 2 + i * Math.PI / 5, r = i % 2 == 0 ? 10 : 4.4;
                        if (i == 0) p.moveTo(12 + r * Math.cos(a), 12.5 + r * Math.sin(a)); else p.lineTo(12 + r * Math.cos(a), 12.5 + r * Math.sin(a));
                    }
                    p.closePath(); g.fill(p); break;
                case "spark":
                    p.moveTo(12, 2); p.curveTo(12.9, 8.4, 15.6, 11.1, 22, 12); p.curveTo(15.6, 12.9, 12.9, 15.6, 12, 22);
                    p.curveTo(11.1, 15.6, 8.4, 12.9, 2, 12); p.curveTo(8.4, 11.1, 11.1, 8.4, 12, 2); p.closePath(); g.fill(p); break;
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
            g.setPaint(new GradientPaint(0, 0, mix(PRIMARY, Color.WHITE, 0.18f), s, s, shade(PRIMARY, 0.86f)));
            g.fill(new RoundRectangle2D.Double(0, 0, s, s, s * 0.34, s * 0.34));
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
            g.setColor(Color.WHITE); g.setFont(display(27f));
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
            Color track = isSelected() ? PRIMARY : dark ? new Color(0x3A3733) : new Color(0xDCD4CA);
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
            int arc = Math.min(getHeight(), 18);
            g2.setColor(c);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            if (outline != null) { g2.setColor(outline); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc); }
            if (isFocusOwner()) {
                g2.setColor(light ? PRIMARY : W(210)); g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(3, 3, getWidth() - 7, getHeight() - 7, arc - 6, arc - 6);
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
            if (!dark) { g2.setColor(new Color(90, 60, 30, 12)); g2.fillRoundRect(0, 3, w, h - 3, 26, 26); g2.setColor(new Color(90, 60, 30, 8)); g2.fillRoundRect(1, 5, w - 2, h - 5, 26, 26); }
            g2.setColor(fill != null ? fill : SURFACE); g2.fillRoundRect(0, 0, w - 1, h - 3, 26, 26);
            if (dark || fill != null) { g2.setColor(LINE); g2.drawRoundRect(0, 0, w - 1, h - 3, 26, 26); }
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
            setFont(size >= 22f ? display(size * 0.94f) : font(style, size)); setForeground(c); setBorder(null); setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        @Override public Dimension getPreferredSize() { return new Dimension(10, super.getPreferredSize().height); }
        @Override public Dimension getMinimumSize() { return getPreferredSize(); }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        /** Зөвхөн уншигдах текст: хулганы даралт эх карт руу шууд очно. */
        @Override public boolean contains(int x, int y) { return false; }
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
            Graphics2D g2 = smooth(g); g2.setColor(dark ? new Color(0x3A3733) : new Color(0xD8D0C6));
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
                    g2.setColor(f ? SURFACE : FIELD); g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                    if (f && !bad) { g2.setColor(alpha(PRIMARY, 50)); g2.setStroke(new BasicStroke(4f)); g2.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 20, 20); }
                    g2.setColor(bad ? RED : f ? PRIMARY : LINE); g2.setStroke(new BasicStroke(bad || f ? 1.6f : 1f));
                    g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 20, 20); g2.dispose();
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
        // Том гарчиг, тоонууд serif фонтоор (манан дизайн)
        l.setText(t); l.setFont(size >= 19f ? display(size * 0.97f) : font(style, size)); l.setForeground(c);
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
    /** Зураг дээрх хүрээтэй, том үсэгтэй жижиг шошго. */
    static JLabel tagPill(String t, Color c) {
        JLabel l = new JLabel(t.toUpperCase(Locale.ROOT)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = smooth(g); int h = getHeight() - 1;
                g2.setColor(alpha(c, 22)); g2.fillRoundRect(0, 0, getWidth() - 1, h, h, h);
                g2.setColor(alpha(c, 150)); g2.drawRoundRect(0, 0, getWidth() - 1, h, h, h); g2.dispose();
                super.paintComponent(g);
            }
            @Override public Dimension getMaximumSize() { return getPreferredSize(); }
        };
        l.putClientProperty("html.disable", Boolean.TRUE);
        l.setFont(font(Font.PLAIN, 10.5f)); l.setForeground(c); l.setBorder(new EmptyBorder(5, 11, 5, 12));
        l.setAlignmentX(Component.LEFT_ALIGNMENT); return l;
    }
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
    static boolean dialog(String title, JComponent body, String ok, Color okColor, String cancel) { return dialog(title, body, ok, okColor, cancel, null); }
    /** validate != null бол ok дарахад шалгаж, false бол цонх хаагдахгүй. */
    static boolean dialog(String title, JComponent body, String ok, Color okColor, String cancel, java.util.function.BooleanSupplier validate) {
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
        RoundButton yes = button(ok, okColor, () -> { if (validate != null && !validate.getAsBoolean()) return; result[0] = true; d.dispose(); });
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
        int maxH = Math.max(320, GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().height - 40);
        int ph = fitHeight(d, p, w);
        if (ph > maxH) {
            // Урт агуулга: гүйлгэдэг болгоно (товчнууд доор тогтмол)
            int other = ph - body.getPreferredSize().height;
            p.remove(body);
            Page pg = new Page(); pg.setLayout(new BorderLayout()); pg.add(body);
            JScrollPane sp = scroll(pg); sp.getViewport().setOpaque(false); sp.setOpaque(false);
            sp.setPreferredSize(new Dimension(w - 48, maxH - other)); sp.setMaximumSize(new Dimension(Integer.MAX_VALUE, maxH - other)); sp.setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(sp, 0);
            ph = fitHeight(d, p, w);
        }
        d.setSize(w, Math.min(maxH, ph));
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
    /** Цонхны агуулгыг өгсөн өргөнөөр бодитоор байрлуулж, шаардлагатай өндрийг хэмжинэ. */
    static int fitHeight(JDialog d, JPanel p, int w) {
        d.setSize(w, 2000);
        if (!d.isDisplayable()) d.addNotify();
        int h = 0;
        for (int i = 0; i < 4; i++) {
            invalidateAll(p); d.validate();
            int nh = p.getPreferredSize().height;
            if (nh == h) break; h = nh;
        }
        return h;
    }
    static void invalidateAll(Component c) { c.invalidate(); if (c instanceof Container) for (Component k : ((Container) c).getComponents()) invalidateAll(k); }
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
        loadDisplayFont();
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
            int w = Math.min(PHONE_W, scr.width), h = Math.min(PHONE_H, scr.height);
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

    /** Хэрэглэгчийн тал нь гар утасны апп: цонх утасны хэмжээтэй. Админ самбар том цонхонд. */
    static final int PHONE_W = 430, PHONE_H = 880;
    static boolean wideMode;
    static void fitWindow(boolean wide) {
        if (frame == null || wide == wideMode) return;
        wideMode = wide;
        Rectangle scr = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        frame.setExtendedState(Frame.NORMAL);
        if (wide) frame.setSize(Math.min(1320, scr.width), Math.min(840, scr.height));
        else frame.setSize(Math.min(PHONE_W, scr.width), Math.min(PHONE_H, scr.height));
        frame.setLocationRelativeTo(null);
    }
    static javax.swing.Timer poller;
    static String current = "login";
    static void show(String name) {
        if (poller != null) { poller.stop(); poller = null; }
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
                            if (fresh == null) { name = "login"; SwingUtilities.invokeLater(() -> info("Бүртгэл", "Таны бүртгэл устгагдсан байна.")); }
                            else { bannedUser = fresh; name = "banned"; }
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
        if (!name.equals("dbsetup")) fitWindow(name.equals("admin"));
        savedListeners.clear(); badgeViews.clear();
        notifRefresh = trialsRefresh = scheduleRefresh = homeRefresh = null;
        JPanel p;
        switch (name) {
            case "signup": p = signupPanel(); break;
            case "terms":  p = termsPanel(); break;
            case "main":   p = mainPanel(); break;
            case "edit":   p = editPanel(); break;
            case "admin":  p = adminPanel(); break;
            case "dbsetup": p = dbsetupPanel(); break;
            case "banned": p = bannedPanel(); break;
            default:       p = loginPanel();
        }
        root.removeAll(); // хуучин дэлгэцийн хөдөлгөөнт таймерууд зогсоно
        root.add(p, BorderLayout.CENTER);
        root.revalidate(); root.repaint();
        if (name.equals("main") && me != null) { ensureReminders(); lastUnread = -1; updateUnread(); startPoller(); }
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
                hero.setBounds(72, Math.max(48, h - hh - 86), hw, hh);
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
            Graphics2D sg = (Graphics2D) g2.create(); sg.clipRect(0, 0, lw, h); topo(sg, lw, h, t, !wide);
            if (wide) orbitArt(sg, lw * 0.70, h * 0.32, Math.min(lw * 0.24, h * 0.25), t);
            sg.dispose();
            if (wide) { g2.setColor(SURFACE); g2.fillRect(lw, 0, w - lw, h); }
            g2.dispose();
        }
    }

    /** Нэвтрэх дэлгэцийн том гарчиг: "Ажлаа / 1 өдөр / туршаад үз" (дунд мөр лайм). */
    static class Headline extends JComponent {
        static final String[] L = {"Ажлаа", "1 өдөр", "туршаад үз"};
        Headline() { setAlignmentX(Component.LEFT_ALIGNMENT); }
        float fsize() { return getWidth() > 0 && getWidth() < 480 ? 56f : 74f; }
        @Override public Dimension getPreferredSize() { float z = fsize(); return new Dimension(300, (int) (z * 0.98f * 3 + z * 0.25f)); }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = smooth(g0); float z = fsize(); g.setFont(display(z * 0.9f)); FontMetrics fm = g.getFontMetrics();
            for (int i = 0; i < 3; i++) {
                int y = (int) (z * 0.98f * (i + 1) - z * 0.08f);
                if (i == 1) {
                    int w = fm.stringWidth(L[i]);
                    g.setColor(LIME); g.drawString(L[i], 0, y);
                    g.setColor(PRIMARY); g.fillRoundRect(0, y + (int) (z * 0.12f), (int) (w * 0.42), 6, 6, 6);
                } else { g.setColor(Color.WHITE); g.drawString(L[i], 0, y); }
            }
            g.dispose();
        }
    }
    /** "Нэг өдөр"-ийг илэрхийлсэн тойрог зураг: нар шиг цагираг, эргэлдэх цэгүүд, төвд "1". */
    static void orbitArt(Graphics2D g, double cx, double cy, double r, double t) {
        if (r < 40) return;
        glow(g, cx, cy, r * 1.5, alpha(PRIMARY, 70));
        glow(g, cx, cy, r * 0.75, alpha(LIME, 50));
        for (int k = 0; k < 4; k++) {
            double rr = r * (0.55 + k * 0.17);
            g.setColor(W(k == 1 ? 48 : 22)); g.setStroke(new BasicStroke(k == 1 ? 1.6f : 1.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1,
                    k % 2 == 0 ? null : new float[]{2f, 8f}, (float) (t * 6 % 10)));
            g.draw(new Ellipse2D.Double(cx - rr, cy - rr, rr * 2, rr * 2));
        }
        // 24 цагийн зураасууд
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12, r1 = r * 0.47, r2 = r * (i % 6 == 0 ? 0.40 : 0.43);
            g.setColor(i >= 14 && i <= 18 ? LIME : W(60));
            g.draw(new Line2D.Double(cx + r1 * Math.sin(a), cy - r1 * Math.cos(a), cx + r2 * Math.sin(a), cy - r2 * Math.cos(a)));
        }
        // Туршилтын цаг (14–18) нумаар
        g.setColor(alpha(LIME, 200)); g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double rr = r * 0.55;
        g.draw(new Arc2D.Double(cx - rr, cy - rr, rr * 2, rr * 2, 90 - 14 * 15, -4 * 15, Arc2D.OPEN));
        // Эргэлдэх цэгүүд
        Color[] cs = {LIME, Color.WHITE, mix(PRIMARY, Color.WHITE, 0.4f)};
        for (int i = 0; i < 3; i++) {
            double orb = r * (0.72 + i * 0.17), a = t * (0.35 - i * 0.08) + i * 2.1;
            double x = cx + orb * Math.cos(a), y = cy + orb * Math.sin(a);
            glow(g, x, y, 16, alpha(cs[i], 110)); g.setColor(cs[i]); g.fill(new Ellipse2D.Double(x - 4.5, y - 4.5, 9, 9));
        }
        g.setFont(display((float) (r * 0.66))); FontMetrics fm = g.getFontMetrics();
        g.setColor(W(235)); g.drawString("1", (float) (cx - fm.stringWidth("1") / 2.0), (float) (cy + fm.getAscent() * 0.36));
        g.setFont(font(Font.BOLD, (float) Math.max(11, r * 0.075))); fm = g.getFontMetrics();
        g.setColor(LIME); String d = "ӨДӨР"; g.drawString(d, (float) (cx - fm.stringWidth(d) / 2.0), (float) (cy + r * 0.30));
    }
    /** BETA-гийн оронд гарах уриа. */
    static JLabel sloganChip() {
        JLabel l = tagPill(SLOGAN, Color.WHITE); l.setIcon(new Ico("spark", 13, Color.WHITE)); l.setIconTextGap(6); return l;
    }
    static JPanel glassFeature(String icon, String title, String sub) {
        Glass g = new Glass(new BorderLayout(14, 0)); g.setBorder(new EmptyBorder(14, 14, 14, 16));
        g.add(new IconTile(icon, 44, LIME, INK, false), BorderLayout.WEST);
        JPanel tx = vbox(); tx.add(label(title, 15.5f, Font.BOLD, Color.WHITE)); tx.add(gap(2)); tx.add(label(sub, 13f, Font.PLAIN, W(200)));
        g.add(vmid(tx), BorderLayout.CENTER);
        return g;
    }

    static JPanel loginPanel() {
        // Том дэлгэцийн танилцуулга: зөвхөн гол гарчиг + уриа
        JPanel hero = vbox();
        hero.add(sloganChip()); hero.add(gap(22));
        hero.add(new Headline()); hero.add(gap(26));
        JPanel bar = new JPanel(new BorderLayout(14, 0)) { @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); } };
        bar.setOpaque(false); bar.setAlignmentX(Component.LEFT_ALIGNMENT);
        JComponent tick = new JComponent() { @Override protected void paintComponent(Graphics g) { Graphics2D g2 = smooth(g); g2.setColor(LIME); g2.fillRoundRect(0, 4, 4, getHeight() - 8, 4, 4); g2.dispose(); } };
        tick.setPreferredSize(new Dimension(4, 10));
        bar.add(tick, BorderLayout.WEST);
        bar.add(new Wrap("Мэргэжлээ сонгохоосоо өмнө жинхэнэ ажлын нэг өдрийг өөрөө мэдэр.", 17f, Font.PLAIN, W(205)), BorderLayout.CENTER);
        hero.add(bar);

        // Лого, нэр
        JPanel brand = vbox();
        JLabel title = label(APP, 30f, Font.BOLD, Color.WHITE);
        JLabel tagline = label(SLOGAN, 14f, Font.PLAIN, W(215));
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
                if (u.banned) { bannedUser = u; show("banned"); } else enter(u);
                return;
            }
            pass.error("Утас эсвэл нууц үг буруу байна");
        };
        onEnter(doLogin, phone, pass);
        form.add(phone); form.add(pass); form.add(gap(2));
        form.add(button("Нэвтрэх", PRIMARY, doLogin));
        form.add(gap(10));
        form.add(button("Шинээр бүртгүүлэх", SURFACE, () -> show("signup")).ghost());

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
                Graphics2D g2 = smooth(g); g2.setColor(BG); g2.fillRoundRect(0, 0, getWidth(), getHeight() + 40, 40, 40);
                g2.setColor(dark ? new Color(0x3A3733) : new Color(0xDDD5CC)); g2.fillRoundRect(getWidth() / 2 - 20, 11, 40, 4, 4, 4); g2.dispose();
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
        Field sEmail = new Field("И-мэйл (заавал биш)", "name@gmail.com", "", false, "mail");
        Field sAddr = new Field("Гэрийн хаяг", "Дүүрэг, хороо", "", false, "pin");
        Field sSchool = new Field("Сургууль / ажил (заавал биш)", "Жишээ: МУИС, 2-р курс", "", false, "doc");
        TArea sAbout = new TArea("Өөрийн тухай (заавал биш)", "Товч танилцуулга, ур чадвар…");
        sBox.add(name); sBox.add(reg); sBox.add(sEmail); sBox.add(sAddr); sBox.add(sSchool); sBox.add(sAbout);
        ProfPicker interest = new ProfPicker("Сонирхож буй мэргэжил", "Сонгосон мэргэжлээр тохирох байгууллага танд илүү харагдана (заавал биш).", null);
        sBox.add(interest);
        sBox.add(photoRow("e-Mongolia зураг (заавал биш)", "Зураг сонгох", f -> photo[0] = f));

        JPanel oBox = vbox();
        Field orgName = new Field("Байгууллагын нэр", "Жишээ: Монгол Тех ХХК", "", false, "building");
        Field contact = new Field("Холбоо барих хүн", "Нэр", "", false, "user");
        Field loc = new Field("Байршил (хаяг)", "Дүүрэг, хороо", "", false, "pin");
        Field slots = new Field("Туршилтын суудал (хэдэн хүн авах)", "1", "1", false, "users").digits(2);
        ProfPicker orgProf = new ProfPicker("Туршилт явуулах мэргэжил", null, null);
        Field oEmail = new Field("И-мэйл", "info@company.mn", "", false, "mail");
        Field oWeb = new Field("Вэб сайт / Facebook пэйж (заавал биш)", "facebook.com/таны-пэйж", "", false, "globe");
        TArea oAbout = new TArea("Байгууллагын тухай", "Юу хийдэг, туршилтаар юу хийлгэх вэ…");
        WorkHours oHours = new WorkHours(null);
        oBox.add(orgName); oBox.add(contact); oBox.add(loc); oBox.add(oEmail); oBox.add(oWeb); oBox.add(oAbout);
        oBox.add(oHours.panel); oBox.add(orgProf); oBox.add(slots);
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
                if (ageOf(rg) == null) { reg.error("Регистрийн дугаар дахь төрсөн огноо буруу байна"); return; }
                if (!sEmail.text().isEmpty() && !validEmail(sEmail.text())) { sEmail.error("И-мэйл хаяг буруу байна"); return; }
                if (sAddr.text().isEmpty()) { sAddr.error("Хаягаа бөглөнө үү"); return; }
            } else {
                for (Field f : new Field[]{orgName, contact, loc}) if (f.text().isEmpty()) { f.error("Энэ талбарыг бөглөнө үү"); return; }
                if (!validEmail(oEmail.text())) { oEmail.error("И-мэйл хаягаа зөв бөглөнө үү"); return; }
                if (oAbout.ta.getText().trim().isEmpty()) { oAbout.ta.requestFocusInWindow(); toast("Байгууллагын тухай товч бичнэ үү"); return; }
            }
            if (!validPhone(ph)) { phone.error("Утасны дугаар 8 оронтой тоо байх ёстой"); return; }
            if (isAdminPhone(ph) || byPhone(ph) != null) { phone.error("Энэ утасны дугаар бүртгэлтэй байна"); return; }
            if (pw.length() < 6) { pass.error("Нууц үг 6-аас доошгүй тэмдэгттэй байх ёстой"); return; }
            if (!pw.equals(pass2.in.value())) { pass2.error("Нууц үг таарахгүй байна"); return; }

            User u = new User(); u.phone = ph;
            if (isSeeker) {
                u.role = "seeker"; u.name = name.text(); u.regno = rg; u.interestId = interest.selected;
                u.email = blank(sEmail.text()); u.address = blank(sAddr.text()); u.school = blank(sSchool.text()); u.about = blank(sAbout.ta.getText());
                if (photo[0] != null) {
                    try { u.photo = copyPhoto(photo[0]); }
                    catch (IOException e) { info("Алдаа", "Зураг хуулж чадсангүй. Өөр зураг сонгоно уу."); return; }
                }
            } else {
                u.role = "org"; u.name = orgName.text(); u.contact = contact.text(); u.location = loc.text();
                u.professionId = orgProf.selected; u.slots = slots.text().isEmpty() ? 1 : Math.max(1, Integer.parseInt(slots.text()));
                u.email = blank(oEmail.text()); u.website = blank(oWeb.text()); u.about = blank(oAbout.ta.getText());
                if (!oHours.apply(u)) return;
            }
            u.salt = newSalt(); u.hash = hash(pw, u.salt);
            if (!db(() -> Db.insertUser(u))) return;
            me = u; isAdmin = false; startTab = "home";
            show("terms");
        };
        onEnter(submit, name, reg, sEmail, sAddr, sSchool, orgName, contact, loc, oEmail, oWeb, phone, pass, pass2);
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
    /** Цэсний товч дээрх уншаагүй тоо (жишээ нь мэдэгдэл). */
    static final Map<String, Integer> badges = new HashMap<>();
    static final List<Component> badgeViews = new ArrayList<>();
    static void setBadge(String key, int n) {
        Integer old = badges.put(key, n);
        if (old == null || old != n) for (Component c : badgeViews) c.repaint();
    }
    static void paintBadge(Graphics g0, String key, int cx, int cy) {
        Integer n = badges.get(key); if (n == null || n <= 0) return;
        Graphics2D g = smooth(g0); String t = n > 99 ? "99+" : String.valueOf(n);
        g.setFont(font(Font.BOLD, 10.5f)); FontMetrics fm = g.getFontMetrics();
        int w = Math.max(18, fm.stringWidth(t) + 10), h = 18;
        g.setColor(BG); g.fillRoundRect(cx - w / 2 - 2, cy - h / 2 - 2, w + 4, h + 4, h + 4, h + 4);
        g.setColor(CORAL); g.fillRoundRect(cx - w / 2, cy - h / 2, w, h, h, h);
        g.setColor(Color.WHITE); g.drawString(t, cx - fm.stringWidth(t) / 2, cy + fm.getAscent() / 2 - 2);
        g.dispose();
    }
    static final Color NAV_BG = new Color(0x262523);
    /** Доод цэсний товч: зөвхөн дүрс; идэвхтэй бол улбар шар дугуй булантай дөрвөлжин. */
    static class NavButton extends JToggleButton {
        String key; final String label;
        NavButton(String text, String kind) {
            super(text); label = text;
            setFont(font(Font.BOLD, 12f)); setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); setBorder(new EmptyBorder(0, 0, 0, 0));
            setRolloverEnabled(true); setIcon(new Ico(kind, 22, W(200)));
        }
        @Override public Dimension getPreferredSize() { return new Dimension(56, 52); }
        @Override public Dimension getMinimumSize() { return new Dimension(44, 52); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = smooth(g0); int w = getWidth(), h = getHeight(), bs = 48, x0 = (w - bs) / 2, y0 = (h - bs) / 2;
            boolean on = isSelected(), hov = getModel().isRollover() || isFocusOwner();
            if (on) { g.setColor(PRIMARY); g.fillRoundRect(x0, y0, bs, bs, 18, 18); }
            else if (hov) { g.setColor(W(16)); g.fillRoundRect(x0, y0, bs, bs, 18, 18); }
            Color c = on ? Color.WHITE : hov ? W(240) : W(185);
            Ico ic = (Ico) getIcon(); ic.color = c;
            int ix = (w - 22) / 2, iy = (h - 22) / 2;
            ic.paintIcon(this, g, ix, iy);
            g.dispose();
            if (key != null) paintBadge(g0, key, ix + 22, iy);
        }
    }
    /** Доод цэсний байрлал: товч бүр өөрийн өргөнтэй, үлдэх зайг тэнцүү хуваана. */
    static class NavLayout implements LayoutManager {
        @Override public void addLayoutComponent(String n, Component c) { }
        @Override public void removeLayoutComponent(Component c) { }
        @Override public Dimension preferredLayoutSize(Container p) {
            Insets in = p.getInsets(); int w = 0, h = 0;
            for (Component c : p.getComponents()) { Dimension d = c.getPreferredSize(); w += d.width; h = Math.max(h, d.height); }
            return new Dimension(w + in.left + in.right, h + in.top + in.bottom);
        }
        @Override public Dimension minimumLayoutSize(Container p) { return preferredLayoutSize(p); }
        @Override public void layoutContainer(Container p) {
            Insets in = p.getInsets(); int n = p.getComponentCount(); if (n == 0) return;
            int w = p.getWidth() - in.left - in.right, h = p.getHeight() - in.top - in.bottom, tot = 0;
            for (Component c : p.getComponents()) tot += c.getPreferredSize().width;
            int extra = w - tot, x = in.left;
            for (int i = 0; i < n; i++) {
                Component c = p.getComponent(i);
                int cw = c.getPreferredSize().width + extra / n + (i < Math.floorMod(extra, n) ? 1 : 0);
                c.setBounds(x, in.top, cw, h); x += cw;
            }
        }
    }

    /** Харанхуй хажуугийн цэсний товч (том цонх). */
    static class SideButton extends JToggleButton {
        String key;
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
                Graphics2D g2 = smooth(g); g2.setColor(on ? PRIMARY : W(10)); g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.dispose();
            }
            if (!c.equals(getForeground())) setForeground(c);
            ((Ico) getIcon()).color = c;
            super.paintComponent(g);
            if (key != null) paintBadge(g, key, getWidth() - 26, getHeight() / 2);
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
        ButtonGroup bg1 = new ButtonGroup(), bg2 = new ButtonGroup();
        Consumer<String> select = key -> {
            if (!byKey.containsKey(key)) key = keys[0];
            cl.show(content, key); onSelect.accept(key);
            for (AbstractButton b : byKey.get(key)) b.setSelected(true);
            if (byKey.get(key).isEmpty()) { bg1.clearSelection(); bg2.clearSelection(); }
        };
        navigate = select;

        // Хөвөгч доод цэс
        JPanel nav = new JPanel(new NavLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = smooth(g); int w = getWidth(), h = getHeight();
                g2.setColor(NAV_BG); g2.fillRoundRect(0, 0, w, h + 40, 34, 34); g2.dispose();
            }
        };
        nav.setOpaque(false); nav.setBorder(new EmptyBorder(12, 16, 16, 16));
        JPanel navWrap = new JPanel(new BorderLayout()); navWrap.setBackground(BG); navWrap.setBorder(new EmptyBorder(6, 0, 0, 0));
        navWrap.add(nav);

        // Харанхуй хажуугийн цэс
        JPanel side = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = smooth(g); int w = getWidth(), h = getHeight();
                g2.setColor(INK_BG); g2.fillRect(0, 0, w, h);
                glow(g2, w * 0.1, h * 1.02, w * 1.1, alpha(PRIMARY, 70));
                g2.dispose();
            }
        };
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS)); side.setBorder(new EmptyBorder(22, 16, 16, 16));
        JPanel brand = hbox();
        brand.add(new Logo(38)); brand.add(hgap(10));
        JLabel bn = label(APP, 16f, Font.BOLD, Color.WHITE); bn.setFont(display(19f));
        brand.add(bn); brand.add(Box.createHorizontalGlue()); brand.add(hgap(8));

        side.add(brand); side.add(gap(34));
        side.add(label("ЦЭС", 11f, Font.BOLD, W(110))); side.add(gap(10));

        int vis = 0; for (String nm : names) if (nm != null) vis++;
        // (тоо нь NavLayout-д хамаагүй)
        for (int i = 0; i < n; i++) {
            final String key = keys[i];
            if (names[i] == null) continue;   // цэсэнд харагдахгүй хуудас (жишээ нь Хадгалсан)
            NavButton b = new NavButton(names[i], icons[i]); b.key = key; badgeViews.add(b);
            b.setToolTipText(names[i] + " (Alt+" + (i + 1) + ")");
            b.addActionListener(e -> select.accept(key));
            bg1.add(b); nav.add(b); byKey.get(key).add(b);

            SideButton s = new SideButton(names[i], icons[i]); s.key = key; badgeViews.add(s);
            s.setToolTipText(names[i] + " (Alt+" + (i + 1) + ")");
            s.addActionListener(e -> select.accept(key));
            bg2.add(s); side.add(s); side.add(gap(4)); byKey.get(key).add(s);
        }
        side.add(Box.createVerticalGlue());

        JPanel userCard = new JPanel(new BorderLayout(10, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = smooth(g); g2.setColor(W(12)); g2.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                g2.setColor(W(18)); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 24, 24); g2.dispose();
            }
            @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        userCard.setOpaque(false); userCard.setAlignmentX(Component.LEFT_ALIGNMENT); userCard.setBorder(new EmptyBorder(10, 10, 10, 6));
        userCard.add(new Avatar(uPhoto, uName, 40, PRIMARY), BorderLayout.WEST);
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
            if (names[i] == null) continue;
            shell.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_1 + i, InputEvent.ALT_DOWN_MASK), "tab" + key);
            shell.getActionMap().put("tab" + key, new AbstractAction() { @Override public void actionPerformed(ActionEvent e) { select.accept(key); } });
        }
        select.accept(start);
        return shell;
    }

    static JPanel mainPanel() {
        boolean seeker = "seeker".equals(me.role);
        // Хадгалсан хуудас цэсэнд харагдахгүй (Профайл, Тохиргооноос нээгдэнэ)
        return shell(new String[]{"home", seeker ? "trials" : "schedule", "notify", "profile", "settings", "saved"},
                     new String[]{"Нүүр", seeker ? "Туршилт" : "Хуваарь", "Мэдэгдэл", "Профайл", "Тохиргоо", null},
                     new String[]{"home", "calendar", "bell", "user", "gear", "heart"},
                     new JComponent[]{homeTab(), seeker ? trialsTab() : scheduleTab(), notifyTab(), profileTab(), settingsTab(false), savedTab()},
                     startTab, k -> {
                         startTab = k;
                         Runnable r = k.equals("notify") ? notifRefresh : k.equals("trials") ? trialsRefresh : k.equals("schedule") ? scheduleRefresh : k.equals("home") ? homeRefresh : null;
                         if (r != null) r.run();
                     },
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
        tx.add(gap(6));
        JPanel tags = hbox();
        if (seeker) {
            int fw = freeWeek(u);
            tags.add(fw > 0 ? chip(fw + " сул суудал · 7 хоног", alpha(GREEN, dark ? 60 : 30), dark ? mix(GREEN, Color.WHITE, 0.4f) : shade(GREEN, 0.75f))
                            : chip("7 хоногт дүүрсэн", alpha(RED, dark ? 55 : 26), dark ? mix(RED, Color.WHITE, 0.4f) : RED));
            String rt = ratingText(u.id);
            if (rt != null) { tags.add(hgap(6)); Color sc = dark ? mix(AMBER, Color.WHITE, 0.4f) : shade(AMBER, 0.7f); JLabel r = chip(rt, alpha(AMBER, dark ? 60 : 30), sc); r.setIcon(new Ico("starfill", 12, sc)); tags.add(r); }
        } else {
            int dn = doneCache.getOrDefault(u.id, 0); Integer age = ageOf(u.regno);
            if (age != null) { tags.add(chip(age + " настай", FIELD, MUTED)); tags.add(hgap(6)); }
            tags.add(chip(dn > 0 ? dn + " туршилт дууссан" : "Анхны туршилт", SOFT, ON_SOFT));
        }
        tx.add(tags);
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
            if (!onlySaved && filterProf != null && !filterProf.equals(seeker ? u.professionId : u.interestId)) continue;
            if (!onlySaved && seeker && filterFree && freeWeek(u) == 0) continue;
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

        JLabel savedPill = new JLabel();
        p.add(homeHero()); p.add(gap(28));
        p.add(newsSection(me.role));

        // Хайлт, жагсаалт
        JLabel count = chip("", SOFT, ON_SOFT); count.setFont(font(Font.BOLD, 12f));
        p.add(split(heading(seeker ? "Ажлын санал (байгууллагууд)" : "Туршилтад хамрагдах хүмүүс"), count)); p.add(gap(12));
        Field search = new Field(seeker ? "Нэр, байршил, мэргэжлээр хайх" : "Нэр, утас, мэргэжлээр хайх", "Хайх үгээ бичнэ үү…", "", false, "search");
        search.in.registerKeyboardAction(e -> search.in.setText(""), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_FOCUSED);
        search.in.setToolTipText("Esc дарж цэвэрлэнэ");
        p.add(search);
        JPanel list = vbox();
        Runnable refill = () -> fillList(list, count, seeker, search.text().toLowerCase(Locale.ROOT), false);
        p.add(filterBar(seeker, refill));
        p.add(list);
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
        p.add(gap(22)); p.add(centered(label(SLOGAN, 12.5f, Font.BOLD, MUTED)));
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
        b.add(centered(chip(org ? (profName(u.professionId) != null ? profName(u.professionId) : "Байгууллага") : "Ажил хайгч", SOFT, ON_SOFT))); b.add(gap(18));
        if (org) {
            infoRow(b, "user", "Холбоо барих хүн", u.contact); infoRow(b, "phone", "Утас", u.phone);
            infoRow(b, "mail", "И-мэйл", u.email); infoRow(b, "pin", "Байршил", u.location);
            infoRow(b, "globe", "Вэб / пэйж", u.website); infoRow(b, "clock", "Туршилтын өдөр, цаг", workHoursText(u));
            infoRow(b, "users", "Туршилтын суудал", u.slots + " хүн / өдөр");
            StringBuilder fd = new StringBuilder(); int shown = 0;
            for (int i = 1; i <= 30 && shown < 4; i++) {
                LocalDate d = LocalDate.now().plusDays(i); int f = freeSeats(u, d);
                if (f > 0) { if (shown++ > 0) fd.append("\n"); fd.append(fmtDate(d)).append(" — ").append(f).append(" сул суудал"); }
            }
            infoRow(b, "calendar", "Ойрын сул өдрүүд", shown == 0 ? "Ойрын 30 хоногт сул суудал алга" : fd.toString());
            String rt = ratingText(u.id);
            infoRow(b, "star", "Үнэлгээ", rt == null ? "Одоогоор үнэлгээгүй" : rt.replace(" (", " / 5 · ").replace(")", " үнэлгээ"));
            if (u.about != null) infoRow(b, "info", "Бидний тухай", u.about);
            try {
                List<Object[]> rv = Db.reviews(u.id, 3);
                if (!rv.isEmpty()) {
                    b.add(caption("Сэтгэгдлүүд")); b.add(gap(8));
                    for (Object[] r : rv) {
                        Card rc = column(); rc.setBorder(new EmptyBorder(12, 14, 14, 14)); rc.fill = FIELD;
                        JLabel rl = label(num(r[1]) + "/5 · " + r[0], 12.5f, Font.BOLD, TEXT); rl.setIcon(new Ico("starfill", 13, AMBER)); rl.setIconTextGap(5); rc.add(rl); rc.add(gap(4));
                        rc.add(new Wrap((String) r[2], 13f, Font.PLAIN, MUTED));
                        b.add(rc); b.add(gap(8));
                    }
                }
            } catch (SQLException e) { e.printStackTrace(); }
            // Ажил хайгч байгууллагыг харж байна → туршилтад хүсэлт илгээх
            if (dialog("Дэлгэрэнгүй", b, "Хүсэлт илгээх", PRIMARY, "Хаах")) requestTrial(u);
            return;
        }
        Integer age = ageOf(u.regno);
        infoRow(b, "phone", "Утас", u.phone); infoRow(b, "id", "Регистрийн дугаар", u.regno);
        infoRow(b, "user", "Нас", age == null ? null : age + " настай");
        infoRow(b, "mail", "И-мэйл", u.email); infoRow(b, "pin", "Хаяг", u.address);
        infoRow(b, "doc", "Сургууль / ажил", u.school); infoRow(b, "briefcase", "Сонирхож буй мэргэжил", profName(u.interestId));
        int dn = doneCache.getOrDefault(u.id, 0);
        infoRow(b, "star", "Туршлага", dn > 0 ? dn + " туршилт амжилттай дууссан" : "Анхны туршилт");
        if (u.about != null) infoRow(b, "info", "Өөрийн тухай", u.about);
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
        String[] vals = seeker ? new String[]{me.name, me.phone, me.regno, me.photo, me.email, me.address, me.school, me.about, profName(me.interestId)}
                               : new String[]{me.name, me.contact, me.location, me.phone, me.email, me.website, me.about, profName(me.professionId)};
        int filled = 0; for (String v : vals) if (v != null && !v.isEmpty()) filled++;
        int pct = filled * 100 / vals.length;
        Card done = column(); done.setBorder(new EmptyBorder(18, 20, 16, 20));
        done.add(new Bar("Профайлын бүрдэл", pct));
        if (pct < 100) { done.add(gap(4)); done.add(new Wrap(seeker && me.photo == null ? "e-Mongolia зургаа нэмбэл байгууллагууд танд илүү итгэнэ." : "Дутуу мэдээллээ «Профайл засах» хэсгээс бөглөнө үү.", 12.5f, Font.PLAIN, MUTED)); }
        p.add(done); p.add(gap(14));

        Card c = column(); c.setBorder(new EmptyBorder(20, 20, 8, 20));
        c.add(label("Хувийн мэдээлэл", 15.5f, Font.BOLD, TEXT)); c.add(gap(16));
        if (seeker) {
            Integer age = ageOf(me.regno);
            infoRow(c, "user", "Нэр", me.name); infoRow(c, "phone", "Утас", me.phone);
            infoRow(c, "id", "Регистрийн дугаар", me.regno); infoRow(c, "user", "Нас", age == null ? null : age + " настай");
            infoRow(c, "mail", "И-мэйл", me.email); infoRow(c, "pin", "Хаяг", me.address);
            infoRow(c, "doc", "Сургууль / ажил", me.school); infoRow(c, "briefcase", "Сонирхож буй мэргэжил", profName(me.interestId));
            infoRow(c, "info", "Өөрийн тухай", me.about);
        } else {
            infoRow(c, "building", "Байгууллага", me.name); infoRow(c, "user", "Холбоо барих хүн", me.contact);
            infoRow(c, "phone", "Утас", me.phone); infoRow(c, "mail", "И-мэйл", me.email);
            infoRow(c, "pin", "Байршил", me.location); infoRow(c, "globe", "Вэб / пэйж", me.website);
            infoRow(c, "clock", "Туршилтын өдөр, цаг", workHoursText(me));
            infoRow(c, "briefcase", "Туршилт явуулах мэргэжил", me.professionId == null ? null : profName(me.professionId) + " · " + me.slots + " суудал");
            infoRow(c, "info", "Бидний тухай", me.about);
        }
        p.add(c); p.add(gap(16));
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
        Field email = new Field(seeker ? "И-мэйл (заавал биш)" : "И-мэйл", seeker ? "name@gmail.com" : "info@company.mn", me.email, false, "mail");
        Field addr = new Field("Гэрийн хаяг", "Дүүрэг, хороо", me.address, false, "pin");
        Field school = new Field("Сургууль / ажил (заавал биш)", "Жишээ: МУИС, 2-р курс", me.school, false, "doc");
        Field web = new Field("Вэб сайт / Facebook пэйж (заавал биш)", "facebook.com/таны-пэйж", me.website, false, "globe");
        TArea about = new TArea(seeker ? "Өөрийн тухай" : "Байгууллагын тухай", seeker ? "Товч танилцуулга, ур чадвар…" : "Юу хийдэг, туршилтаар юу хийлгэх вэ…");
        about.ta.setText(me.about == null ? "" : me.about);
        WorkHours hours = seeker ? null : new WorkHours(me);
        if (seeker) {
            reg = new Field("Регистрийн дугаар", "Жишээ: УБ12345678", me.regno, false, "id");
            form.add(reg); form.add(email); form.add(addr); form.add(school); form.add(about);
            form.add(picker[0] = new ProfPicker("Сонирхож буй мэргэжил", null, me.interestId));
            form.add(photoRow("e-Mongolia зураг: одоогийнх хэвээр", "Зураг солих", f -> photo[0] = f));
        } else {
            contact = new Field("Холбоо барих хүн", "", me.contact, false, "user");
            loc = new Field("Байршил (хаяг)", "", me.location, false, "pin");
            form.add(contact); form.add(loc); form.add(email); form.add(web); form.add(about);
            form.add(hours.panel);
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
                if (!email.text().isEmpty() && !validEmail(email.text())) { email.error("И-мэйл хаяг буруу байна"); return; }
            } else {
                for (Field f : new Field[]{fContact, fLoc}) if (f.text().isEmpty()) { f.error("Энэ талбарыг бөглөнө үү"); return; }
                if (!validEmail(email.text())) { email.error("И-мэйл хаягаа зөв бөглөнө үү"); return; }
                User tmp = new User(); if (!hours.apply(tmp)) return;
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
            me.email = blank(email.text()); me.about = blank(about.ta.getText());
            if (seeker) {
                me.regno = rg; if (newPhoto != null) me.photo = newPhoto; me.interestId = picker[0].selected;
                me.address = blank(addr.text()); me.school = blank(school.text());
            } else {
                hours.apply(me); me.website = blank(web.text());
                me.contact = fContact.text(); me.location = fLoc.text(); me.professionId = picker[0].selected;
                me.slots = slotsF[0].text().isEmpty() ? 1 : Math.max(1, Integer.parseInt(slotsF[0].text()));
            }
            me.name = name.text(); me.phone = ph;
            if (!pw.isEmpty()) { me.salt = newSalt(); me.hash = hash(pw, me.salt); }
            if (!db(() -> Db.updateUser(me))) { show("edit"); return; }
            leave.run(); toast("Мэдээлэл амжилттай хадгалагдлаа");
        };
        onEnter(submit, seeker ? new Field[]{name, reg, email, addr, school, phone, pass} : new Field[]{name, contact, loc, email, web, phone, pass});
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
        Switch notify = new Switch(true), sound = new Switch(false);
        notify.setEnabled(false); sound.setEnabled(false);
        notify.getAccessibleContext().setAccessibleName("Мэдэгдэл"); sound.getAccessibleContext().setAccessibleName("Дуу чимээ");
        nt.add(settingRow("bell", "Апп доторх мэдэгдэл", "Хүсэлт, хуваарь, мэдээ · идэвхтэй", notify)); sep(nt);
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


        p.add(caption("Аппын журам")); p.add(gap(8));
        p.add(termsCard(TERMS + "\n\n" + APP + " " + VERSION)); p.add(gap(24));
        RoundButton out = button(admin ? "Админаас гарах" : "Бүртгэлээс гарах", RED, CareerExplorer::askLogout).icon("exit");
        p.add(out);
        return screen(null, page(p, 28, 22, 720), null);
    }

    /* ───────────── Админ ───────────── */
    static JPanel adminPanel() {
        return shell(new String[]{"dash", "analytics", "news", "users", "complaints", "settings"},
                     new String[]{"Самбар", "Шинжилгээ", "Мэдээ", "Хэрэглэгчид", "Гомдол", "Тохиргоо"},
                     new String[]{"dash", "chart", "megaphone", "users", "flag", "gear"},
                     new JComponent[]{adminDash(), adminAnalytics(), adminNews(), adminUsers(), adminComplaints(), settingsTab(true)},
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
            if (u.banned) {
                tx.add(gap(6)); tx.add(chip(u.bannedUntil != null ? "Түр хаагдсан · " + daysLeft(u.bannedUntil) + " хоног" : "Хар жагсаалтад байна", alpha(RED, dark ? 70 : 28), dark ? new Color(0xFCA5A5) : RED));
                if (u.banReason != null) { tx.add(gap(4)); tx.add(new Wrap(u.banReason, 12f, Font.PLAIN, MUTED)); }
            }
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
        if (u.banned) {
            infoRow(b, "ban", "Хаагдсан шалтгаан", u.banReason == null ? "Админ хориглосон" : u.banReason);
            infoRow(b, "calendar", "Нээгдэх", u.bannedUntil == null ? "Хугацаагүй (админ нээнэ)" : fmtTime(u.bannedUntil) + " · " + daysLeft(u.bannedUntil) + " хоног үлдсэн");
        }
        infoRow(b, "phone", "Утас", u.phone); infoRow(b, "mail", "И-мэйл", u.email);
        if (org) { infoRow(b, "user", "Холбоо барих хүн", u.contact); infoRow(b, "pin", "Байршил", u.location); infoRow(b, "clock", "Туршилтын өдөр, цаг", workHoursText(u)); }
        else { infoRow(b, "id", "Регистр", u.regno); infoRow(b, "pin", "Хаяг", u.address); }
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
    static class Trial {
        int id, seekerId, orgId; Integer profId, rating; String seekerName, orgName, profName, status, time; LocalDate date; boolean hired;
        LocalDateTime created;
        /** Зөвшөөрөгдсөн бөгөөд өдөр, цаг нь товлогдсон. */
        boolean scheduled() { return "accepted".equals(status) && date != null; }
        /** Зөвшөөрөгдсөн ч ажил хайгч өдрөө сонгоогүй. */
        boolean needsDate() { return "accepted".equals(status) && date == null; }
        boolean active() { return "requested".equals(status) || "accepted".equals(status); }
    }
    static class Notif { int id; String type, title, body; Integer trialId; boolean read; LocalDateTime created; }
    static class News { int id; String title, body, audience, author; LocalDateTime created; }
    static List<Prof> profs = new ArrayList<>();
    static String profName(Integer id) { if (id == null) return null; for (Prof p : profs) if (p.id == id) return p.name; return null; }
    static String statusName(String s) {
        switch (s) {
            case "requested": return "Хариу хүлээж буй"; case "accepted": return "Зөвшөөрсөн"; case "completed": return "Дууссан";
            case "cancelled": return "Цуцалсан"; case "rejected": return "Татгалзсан"; case "no_show": return "Ирээгүй"; default: return s;
        }
    }
    static Color statusColor(String s) {
        switch (s) { case "requested": return AMBER; case "accepted": return BLUE; case "completed": return GREEN; case "cancelled": return SLATE; default: return RED; }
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
            int arc = getHeight() - 1;
            Color onBg = dark ? PRIMARY : TEXT;
            if (on || getModel().isRollover()) { g2.setColor(on ? onBg : SOFT); g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc); }
            g2.setColor(on ? onBg : isFocusOwner() ? PRIMARY : dark ? new Color(0x3A3733) : new Color(0xE0D8CF));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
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
    static int num(Object o) { return o == null ? 0 : o instanceof Boolean ? ((Boolean) o ? 1 : 0) : ((Number) o).intValue(); }
    static LocalDate toDate(Object o) { return o == null ? null : o instanceof LocalDate ? (LocalDate) o : ((java.sql.Date) o).toLocalDate(); }
    static String blank(String s) { return s == null || s.trim().isEmpty() ? null : s.trim(); }
    static LinkedHashMap<String, Integer> pairs(List<Object[]> rs) { LinkedHashMap<String, Integer> m = new LinkedHashMap<>(); for (Object[] r : rs) m.put(String.valueOf(r[0]), num(r[1])); return m; }
    static String top(Map<String, Integer> m) { return m.isEmpty() ? null : m.keySet().iterator().next(); }

    static Analytics computeAnalytics(LocalDate from, LocalDate to) throws SQLException {
        Analytics a = new Analytics(); a.from = from; a.to = to;
        String rng = "t.trial_date BETWEEN ? AND ?";
        Object[] k = Db.rows("SELECT COUNT(*), COUNT(DISTINCT CASE WHEN t.status NOT IN ('cancelled','rejected','no_show') THEN t.seeker_id END), SUM(t.status = 'completed'),"
                + " SUM(t.hired), SUM(t.status = 'requested'), SUM(t.status = 'accepted'), SUM(t.status IN ('cancelled','rejected','no_show')),"
                + " AVG(CASE WHEN t.status = 'completed' THEN t.rating END) FROM trials t WHERE " + rng, from, to).get(0);
        a.trials = num(k[0]); a.people = num(k[1]); a.completed = num(k[2]); a.hired = num(k[3]);
        a.requested = num(k[4]); a.accepted = num(k[5]); a.cancelled = num(k[6]); a.rating = k[7] == null ? 0 : ((Number) k[7]).doubleValue();
        // Сар (эсвэл урт хугацаанд он) бүрийн туршилт
        long months = Period.between(from.withDayOfMonth(1), to.withDayOfMonth(1)).toTotalMonths() + 1;
        a.yearly = months > 36;
        LinkedHashMap<String, Integer> per = pairs(Db.rows("SELECT DATE_FORMAT(t.trial_date, '" + (a.yearly ? "%Y" : "%Y-%m") + "') p, COUNT(*) FROM trials t"
                + " WHERE " + rng + " AND t.status NOT IN ('cancelled','rejected','no_show') GROUP BY p ORDER BY p", from, to));
        List<String> labels = new ArrayList<>(); List<Integer> vals = new ArrayList<>();
        if (a.yearly) for (int y = from.getYear(); y <= to.getYear(); y++) { labels.add(String.valueOf(y)); vals.add(per.getOrDefault(String.valueOf(y), 0)); }
        else for (LocalDate m = from.withDayOfMonth(1); !m.isAfter(to); m = m.plusMonths(1)) {
            String key = String.format("%d-%02d", m.getYear(), m.getMonthValue());
            labels.add(String.format("%02d.%02d", m.getYear() % 100, m.getMonthValue())); vals.add(per.getOrDefault(key, 0));
        }
        a.periods = labels.toArray(new String[0]); a.periodVals = vals.stream().mapToInt(Integer::intValue).toArray();
        a.byProf = pairs(Db.rows("SELECT p.name, COUNT(*) c FROM trials t JOIN professions p ON p.profession_id = t.profession_id"
                + " WHERE " + rng + " AND t.status NOT IN ('cancelled','rejected','no_show') GROUP BY p.name ORDER BY c DESC, p.name", from, to));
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
                + " LEFT JOIN professions p ON p.profession_id = t.profession_id WHERE " + rng + " AND t.status NOT IN ('cancelled','rejected','no_show')", from, to)) {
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

    /* ═════════════ v3.0: туршилтын урсгал, календарь, мэдэгдэл, хуваарь ═════════════ */
    static String timeAgo(LocalDateTime t) {
        long m = java.time.Duration.between(t, LocalDateTime.now()).toMinutes();
        if (m < 1) return "Дөнгөж сая";
        if (m < 60) return m + " минутын өмнө";
        if (m < 60 * 24) return (m / 60) + " цагийн өмнө";
        if (m < 60 * 24 * 7) return (m / 60 / 24) + " өдрийн өмнө";
        return fmtTime(t);
    }
    static String monthTitle(java.time.YearMonth ym) { return ym.getYear() + " оны " + ym.getMonthValue() + "-р сар"; }
    static final String[] WD_SHORT = {"Да", "Мя", "Лх", "Пү", "Ба", "Бя", "Ня"};
    static boolean isWorkDay(User org, LocalDate d) { return org.workDays.indexOf((char) ('0' + d.getDayOfWeek().getValue())) >= 0; }
    /** "Да–Ба · 09:00–18:00" гэх мэт. */
    static String workHoursText(User o) {
        StringBuilder sb = new StringBuilder(); String wd = o.workDays == null ? "12345" : o.workDays;
        int i = 1;
        while (i <= 7) {
            if (wd.indexOf((char) ('0' + i)) < 0) { i++; continue; }
            int j = i; while (j < 7 && wd.indexOf((char) ('0' + j + 1)) >= 0) j++;
            if (sb.length() > 0) sb.append(", ");
            sb.append(WD_SHORT[i - 1]); if (j > i) sb.append(j == i + 1 ? ", " : "–").append(WD_SHORT[j - 1]);
            i = j + 1;
        }
        return (sb.length() == 0 ? "—" : sb.toString()) + " · " + String.format("%02d:00–%02d:00", o.workStart, o.workEnd);
    }
    static Integer ageOf(String regno) {
        LocalDate b = birthFromRegno(regno);
        if (b == null || b.isAfter(LocalDate.now())) return null;
        int a = Period.between(b, LocalDate.now()).getYears(); return a > 0 && a < 100 ? a : null;
    }
    static String trialLabel(Trial t) {
        if (t.needsDate()) return "Өдөр сонгоогүй";
        if (t.scheduled()) return "Товлогдсон";
        return statusName(t.status);
    }
    static JLabel trialChip(Trial t) {
        Color c = t.needsDate() ? AMBER : t.scheduled() ? BLUE : statusColor(t.status);
        return chip(trialLabel(t), alpha(c, dark ? 70 : 30), dark ? mix(c, Color.WHITE, 0.45f) : shade(c, 0.8f));
    }

    /** Сарын календарь: долоо хоногийн гараг, өдрүүд. Сонгосон өдөр лайм "pill", цэгүүд нь товлосон туршилт. */
    static class MonthCal extends JComponent {
        java.time.YearMonth ym; LocalDate sel, hover; final int cellH;
        java.util.function.Predicate<LocalDate> enabled = d -> true, full = d -> false;
        java.util.function.ToIntFunction<LocalDate> marks = d -> 0;
        java.util.function.Function<LocalDate, String> sub = d -> null;   // нүдэн доорх жижиг бичиг (жишээ нь "2 сул")
        Consumer<LocalDate> onPick = d -> { };
        MonthCal(java.time.YearMonth ym, int cellH) {
            this.ym = ym; this.cellH = cellH;
            Dimension d = new Dimension(280, 30 + 6 * cellH); setPreferredSize(d); setMinimumSize(d);
            setAlignmentX(Component.LEFT_ALIGNMENT);
            MouseAdapter m = new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) {
                    LocalDate h = at(e.getPoint()); if (h != null && !ok(h)) h = null;
                    if (!Objects.equals(h, hover)) { hover = h; setCursor(Cursor.getPredefinedCursor(h != null ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR)); repaint(); }
                }
                @Override public void mouseExited(MouseEvent e) { hover = null; repaint(); }
                @Override public void mouseReleased(MouseEvent e) { LocalDate d = at(e.getPoint()); if (d != null && ok(d)) { sel = d; repaint(); onPick.accept(d); } }
            };
            addMouseListener(m); addMouseMotionListener(m);
        }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        boolean ok(LocalDate d) { return d.getMonthValue() == ym.getMonthValue() && d.getYear() == ym.getYear() && enabled.test(d); }
        LocalDate first() { LocalDate f = ym.atDay(1); return f.minusDays(f.getDayOfWeek().getValue() - 1); }
        LocalDate at(Point p) {
            if (p.y < 30) return null;
            int cw = getWidth() / 7, col = Math.min(6, p.x / Math.max(1, cw)), row = (p.y - 30) / cellH;
            if (row > 5) return null;
            return first().plusDays(row * 7L + col);
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = smooth(g0); int w = getWidth(), cw = w / 7, ox = (w - cw * 7) / 2;
            g.setFont(font(Font.BOLD, 12f)); FontMetrics fm = g.getFontMetrics();
            for (int i = 0; i < 7; i++) {
                g.setColor(i >= 5 ? alpha(MUTED, 170) : MUTED);
                g.drawString(WD_SHORT[i], ox + i * cw + (cw - fm.stringWidth(WD_SHORT[i])) / 2, 18);
            }
            LocalDate today = LocalDate.now(), d = first();
            for (int i = 0; i < 42; i++, d = d.plusDays(1)) {
                int x = ox + (i % 7) * cw, y = 30 + (i / 7) * cellH;
                boolean in = d.getMonthValue() == ym.getMonthValue(), en = in && enabled.test(d), isSel = d.equals(sel), isFull = in && full.test(d);
                String t = String.valueOf(d.getDayOfMonth());
                int pw = Math.min(cw - 6, 46), ph = Math.min(cellH - 8, 40), px = x + (cw - pw) / 2, py = y + 3;
                if (isSel) { g.setColor(LIME); g.fillRoundRect(px, py, pw, ph, ph, ph); }
                else if (en && d.equals(hover)) { g.setColor(FIELD); g.fillRoundRect(px, py, pw, ph, ph, ph); }
                else if (in && d.equals(today)) { g.setColor(alpha(LIME, 160)); g.setStroke(new BasicStroke(1.4f)); g.drawRoundRect(px, py, pw, ph, ph, ph); }
                g.setFont(font(isSel || d.equals(today) ? Font.BOLD : Font.PLAIN, 14.5f)); fm = g.getFontMetrics();
                Color c = isSel ? INK : !in ? alpha(MUTED, 55) : en ? TEXT : alpha(MUTED, 120);
                boolean hasSub = in && sub.apply(d) != null;
                g.setColor(c); int tx = x + (cw - fm.stringWidth(t)) / 2, ty = py + ph / 2 + fm.getAscent() / 2 - (hasSub && isSel ? 7 : 2);
                g.drawString(t, tx, ty);
                if (isFull && !isSel) { g.setColor(alpha(RED, 200)); g.setStroke(new BasicStroke(1.6f)); g.drawLine(tx - 3, ty - fm.getAscent() / 3, tx + fm.stringWidth(t) + 3, ty - fm.getAscent() / 3); }
                String sb = in ? sub.apply(d) : null;
                if (sb != null) {
                    g.setFont(font(Font.BOLD, 9.5f)); FontMetrics f3 = g.getFontMetrics();
                    g.setColor(isSel ? INK : sb.startsWith("дүүр") ? alpha(RED, 220) : dark ? mix(GREEN, Color.WHITE, 0.35f) : GREEN);
                    g.drawString(sb, x + (cw - f3.stringWidth(sb)) / 2, isSel ? py + ph - 4 : py + ph + 9);
                    if (isSel) { /* дэвсгэр дээр бичигдсэн */ }
                    continue;
                }
                int mk = in ? marks.applyAsInt(d) : 0;
                if (mk > 0) {
                    if (cellH >= 52 && mk > 3) {
                        String n = String.valueOf(mk); g.setFont(font(Font.BOLD, 10.5f)); FontMetrics f2 = g.getFontMetrics();
                        int bw = f2.stringWidth(n) + 10; g.setColor(isSel ? INK : PRIMARY); g.fillRoundRect(x + (cw - bw) / 2, py + ph + 1, bw, 14, 14, 14);
                        g.setColor(isSel ? LIME : Color.WHITE); g.drawString(n, x + (cw - f2.stringWidth(n)) / 2, py + ph + 12);
                    } else {
                        int k = Math.min(3, mk), dx = x + cw / 2 - (k * 7 - 3) / 2, dy = isSel ? py + ph - 8 : py + ph + 2;
                        g.setColor(isSel ? INK : PRIMARY);
                        for (int j = 0; j < k; j++) g.fillOval(dx + j * 7, dy, 4, 4);
                    }
                } else if (in && d.equals(today) && !isSel) { g.setColor(LIME); g.fillOval(x + cw / 2 - 2, py + ph + 2, 4, 4); }
            }
            g.dispose();
        }
    }
    /** Календарийн толгой: сарын нэр + өмнөх / дараах товч. */
    static JPanel calHeader(MonthCal cal, java.time.YearMonth min, java.time.YearMonth max, Runnable changed) {
        JPanel h = new JPanel(new BorderLayout()) { @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); } };
        h.setOpaque(false); h.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel t = label(monthTitle(cal.ym), 16.5f, Font.BOLD, TEXT);
        JPanel arrows = hbox();
        IconBtn prev = new IconBtn("back", 18, TEXT, "Өмнөх сар", () -> { });
        IconBtn next = new IconBtn("next", 18, TEXT, "Дараах сар", () -> { });
        Runnable sync = () -> {
            t.setText(monthTitle(cal.ym));
            prev.setEnabled(min == null || cal.ym.isAfter(min)); next.setEnabled(max == null || cal.ym.isBefore(max));
            cal.repaint(); if (changed != null) changed.run();
        };
        prev.addActionListener(e -> { if (prev.isEnabled()) { cal.ym = cal.ym.minusMonths(1); sync.run(); } });
        next.addActionListener(e -> { if (next.isEnabled()) { cal.ym = cal.ym.plusMonths(1); sync.run(); } });
        prev.setEnabled(min == null || cal.ym.isAfter(min)); next.setEnabled(max == null || cal.ym.isBefore(max));
        arrows.add(prev); arrows.add(next);
        h.add(t, BorderLayout.WEST); h.add(arrows, BorderLayout.EAST);
        return h;
    }
    /** Огнооны жижиг блок: өдрийн тоо том, сар/гараг жижиг. */
    static class DateBlock extends JComponent {
        final LocalDate d; final boolean hot;
        DateBlock(LocalDate d, boolean hot) { this.d = d; this.hot = hot; Dimension s = new Dimension(58, 62); setPreferredSize(s); setMinimumSize(s); setMaximumSize(s); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = smooth(g0); int w = getWidth(), h = getHeight();
            g.setColor(hot ? LIME : FIELD); g.fillRoundRect(0, 0, w, h, 18, 18);
            Color fg = hot ? INK : TEXT;
            if (d == null) { g.setColor(MUTED); g.setFont(font(Font.BOLD, 20f)); g.drawString("?", w / 2 - 5, h / 2 + 7); g.dispose(); return; }
            g.setFont(font(Font.BOLD, 11f)); FontMetrics fm = g.getFontMetrics();
            String top = d.getMonthValue() + "-р сар";
            g.setColor(hot ? alpha(INK, 170) : MUTED); g.drawString(top, (w - fm.stringWidth(top)) / 2, 16);
            g.setFont(font(Font.BOLD, 22f)); fm = g.getFontMetrics(); String n = String.valueOf(d.getDayOfMonth());
            g.setColor(fg); g.drawString(n, (w - fm.stringWidth(n)) / 2, 41);
            g.setFont(font(Font.BOLD, 11f)); fm = g.getFontMetrics(); String wd = WD_SHORT[d.getDayOfWeek().getValue() - 1];
            g.setColor(hot ? alpha(INK, 170) : MUTED); g.drawString(wd, (w - fm.stringWidth(wd)) / 2, 56);
            g.dispose();
        }
    }

    /* ── Шинэчлэл: нээлттэй хуудсуудыг дахин ачаалах ── */
    static Runnable notifRefresh, trialsRefresh, scheduleRefresh, homeRefresh;
    static int lastUnread = -1;
    static void updateUnread() {
        if (me == null) return;
        try { int n = Db.unread(me.id); lastUnread = n; setBadge("notify", n); } catch (SQLException e) { e.printStackTrace(); }
    }
    static void refreshLive() {
        loadCaches();
        for (Runnable r : new Runnable[]{notifRefresh, trialsRefresh, scheduleRefresh, homeRefresh}) if (r != null) r.run();
        updateUnread();
    }
    static void startPoller() {
        poller = new javax.swing.Timer(6000, e -> {
            if (me == null || !"main".equals(current)) { ((javax.swing.Timer) e.getSource()).stop(); return; }
            try {
                int n = Db.unread(me.id);
                if (n != lastUnread) {
                    boolean more = lastUnread >= 0 && n > lastUnread;
                    lastUnread = n; setBadge("notify", n);
                    if (more) { toast("Шинэ мэдэгдэл ирлээ"); for (Runnable r : new Runnable[]{notifRefresh, trialsRefresh, scheduleRefresh, homeRefresh}) if (r != null) r.run(); }
                }
            } catch (SQLException ex) { /* сүлжээ түр тасарсан байж болно */ }
        });
        poller.start();
    }

    /* ── Ажил хайгч: хүсэлт илгээх ── */
    static void requestTrial(User org) {
        try {
            for (Trial t : Db.loadTrials("t.seeker_id = ? AND t.org_id = ? AND t.status IN ('requested','accepted')", me.id, org.id))
                if (t.active() && (t.date == null || !t.date.isBefore(LocalDate.now()))) {
                    info("Хүсэлт илгээгдсэн байна", "Та \"" + org.name + "\"-д аль хэдийн хүсэлт илгээсэн байна. Төлөвийг «Туршилт» хэсгээс харна уу.");
                    return;
                }
        } catch (SQLException e) { info("Өгөгдлийн сан", Db.explain(e)); return; }
        String prof = profName(org.professionId);
        if (!confirm("Хүсэлт илгээх үү?", org.name + (prof != null ? "\nМэргэжил: " + prof : "") + "\nТуршилтын цаг: " + workHoursText(org)
                + "\n\nБайгууллага зөвшөөрмөгц танд мэдэгдэл ирнэ. Дараа нь сул суудалтай өдрөө календараас сонгоно.", "Илгээх", PRIMARY)) return;
        if (!db(() -> Db.requestTrial(me, org))) return;
        toast("Хүсэлт илгээгдлээ");
        refreshLive();
    }

    /* ── Мэдэгдэл ── */
    static String[] notifStyle(String type) {
        switch (type) {
            case "request":   return new String[]{"briefcase", "blue"};
            case "accepted":  return new String[]{"check", "green"};
            case "rejected":  return new String[]{"x", "red"};
            case "scheduled": return new String[]{"calendar", "primary"};
            case "cancelled": return new String[]{"x", "amber"};
            case "completed": return new String[]{"star", "lime"};
            case "no_show":   return new String[]{"ban", "red"};
            case "news":      return new String[]{"megaphone", "violet"};
            case "reminder":  return new String[]{"clock", "lime"};
            case "review":    return new String[]{"star", "amber"};
            default:          return new String[]{"bell", "primary"};
        }
    }
    static Color named(String c) {
        switch (c) { case "blue": return BLUE; case "green": return GREEN; case "red": return RED; case "amber": return AMBER; case "lime": return dark ? LIME : new Color(0x65A30D); case "violet": return VIOLET; default: return PRIMARY; }
    }
    static Card notifCard(Notif n) {
        String[] st = notifStyle(n.type); Color c = named(st[1]);
        Card k = new Card(); k.setLayout(new BorderLayout(12, 0)); k.setBorder(new EmptyBorder(14, 14, 16, 14));
        JPanel ic = new JPanel(new BorderLayout()); ic.setOpaque(false);
        ic.add(new IconTile(st[0], 44, alpha(c, dark ? 60 : 30), c, false), BorderLayout.NORTH);
        k.add(ic, BorderLayout.WEST);
        JPanel tx = vbox();
        tx.add(new Wrap(n.title, 14.5f, Font.BOLD, TEXT)); tx.add(gap(3));
        tx.add(new Wrap(n.body, 13f, Font.PLAIN, MUTED)); tx.add(gap(6));
        tx.add(label(timeAgo(n.created), 11.5f, Font.PLAIN, alpha(MUTED, 200)));
        k.add(tx, BorderLayout.CENTER);
        if (!n.read) {
            JComponent dot = new JComponent() {
                @Override protected void paintComponent(Graphics g) { Graphics2D g2 = smooth(g); g2.setColor(LIME); g2.fillOval(2, 6, 10, 10); g2.dispose(); }
            };
            dot.setPreferredSize(new Dimension(14, 20)); k.add(dot, BorderLayout.EAST);
        }
        clickable(k, () -> openNotif(n));
        return k;
    }
    static void openNotif(Notif n) {
        if (!n.read) db(() -> Db.markRead(n.id));
        boolean seeker = "seeker".equals(me.role);
        try {
            Trial t = n.trialId == null ? null : Db.trial(n.trialId);
            switch (n.type) {
                case "news": case "no_show": info(n.title, n.body); break;
                case "accepted":
                    if (t != null && t.needsDate()) openScheduler(t);
                    else if (t != null && t.scheduled()) info("Таны туршилт товлогдсон", t.orgName + "\n" + fmtDate(t.date) + (t.time != null ? " · " + t.time : ""));
                    else navigate.accept("trials");
                    break;
                default: navigate.accept(seeker ? "trials" : "schedule");
            }
        } catch (SQLException e) { info("Өгөгдлийн сан", Db.explain(e)); }
        refreshLive();
    }
    static JPanel notifyTab() {
        JPanel p = vbox();
        JPanel head = new JPanel(new BorderLayout(10, 0)) { @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); } };
        head.setOpaque(false); head.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(pageTitle("Мэдэгдэл", "Хүсэлт, хуваарь, мэдээний шинэчлэл"), BorderLayout.CENTER);
        RoundButton all = small("Бүгдийг уншсан", SURFACE, () -> { if (db(() -> Db.markAllRead(me.id))) { refreshLive(); toast("Бүгдийг уншсан гэж тэмдэглэлээ"); } }).ghost().icon("check");
        all.compact();
        JPanel aw = new JPanel(new BorderLayout()); aw.setOpaque(false); aw.add(all, BorderLayout.SOUTH);
        head.add(aw, BorderLayout.EAST);
        p.add(head); p.add(gap(20));
        JPanel list = vbox(); p.add(list);
        notifRefresh = () -> {
            list.removeAll();
            List<Notif> ns;
            try { ns = Db.loadNotifs(me.id); } catch (SQLException e) { e.printStackTrace(); ns = new ArrayList<>(); }
            ns.sort(Comparator.comparing((Notif x) -> x.read));   // уншаагүй нь эхэнд (дотроо шинэ нь дээр)
            all.setVisible(ns.stream().anyMatch(x -> !x.read));
            if (ns.isEmpty()) list.add(emptyState("bell", "Одоогоор мэдэгдэл алга. Хүсэлт илгээх, хариу ирэх үед энд харагдана."));
            boolean newHead = false, oldHead = false;
            for (Notif x : ns) {
                if (!x.read && !newHead) { list.add(caption("Шинэ")); list.add(gap(8)); newHead = true; }
                if (x.read && !oldHead) { if (newHead) list.add(gap(10)); list.add(caption("Өмнөх")); list.add(gap(8)); oldHead = true; }
                list.add(notifCard(x)); list.add(gap(10));
            }
            list.revalidate(); list.repaint();
        };
        notifRefresh.run();
        return screen(null, page(p, 28, 22, 720), null);
    }

    /* ── Ажил хайгч: миний туршилтууд ── */
    static Card trialRow(Trial t, boolean forOrg, boolean hot, JComponent... actions) {
        Card c = new Card(); c.setLayout(new BorderLayout(0, 12)); c.setBorder(new EmptyBorder(14, 14, 16, 14));
        JPanel tx = vbox();
        String who = forOrg ? t.seekerName : t.orgName;
        tx.add(label(who, 15f, Font.BOLD, TEXT)); tx.add(gap(3));
        User u = byId(forOrg ? t.seekerId : t.orgId);
        User og = byId(t.orgId);
        String sub = (t.date != null && og != null ? hoursText(og) + " · " : "") + (t.profName != null ? t.profName : "1 өдрийн туршилт");
        JLabel s1 = label(sub, 12.5f, Font.PLAIN, MUTED); s1.setIcon(new Ico(t.date != null ? "clock" : "briefcase", 14, MUTED)); s1.setIconTextGap(5); tx.add(s1);
        if (u != null) {
            tx.add(gap(2));
            JLabel s2 = label(forOrg ? u.phone : (u.location == null ? u.phone : u.location), 12.5f, Font.PLAIN, MUTED);
            s2.setIcon(new Ico(forOrg ? "phone" : "pin", 14, MUTED)); s2.setIconTextGap(5); tx.add(s2);
        }
        JPanel chipW = new JPanel(new BorderLayout()); chipW.setOpaque(false); chipW.add(trialChip(t), BorderLayout.NORTH);
        c.add(row(t.date != null || t.active() ? new DateBlock(t.date, hot) : new Avatar(null, who, 48, pal(t.id)), tx, chipW), BorderLayout.NORTH);
        if (actions.length > 0) c.add(grid(actions.length, actions), BorderLayout.SOUTH);
        if (u != null) clickable(c, () -> details(u, !forOrg));
        return c;
    }
    static JPanel trialsTab() {
        JPanel p = vbox();
        p.add(pageTitle("Миний туршилтууд", "Хүсэлт, товлосон өдөр, түүх")); p.add(gap(20));
        JPanel holder = vbox(); p.add(holder);
        trialsRefresh = () -> fillSeekerTrials(holder);
        trialsRefresh.run();
        return screen(null, page(p, 28, 22, 860), null);
    }
    static void fillSeekerTrials(JPanel h) {
        h.removeAll();
        List<Trial> all;
        try { all = Db.loadTrials("t.seeker_id = ?", me.id); } catch (SQLException e) { e.printStackTrace(); all = new ArrayList<>(); }
        LocalDate today = LocalDate.now();
        List<Trial> need = new ArrayList<>(), up = new ArrayList<>(), wait = new ArrayList<>(), hist = new ArrayList<>();
        for (Trial t : all) {
            if (t.needsDate()) need.add(t);
            else if (t.scheduled() && !t.date.isBefore(today)) up.add(t);
            else if ("requested".equals(t.status)) wait.add(t);
            else hist.add(t);
        }
        up.sort(Comparator.comparing((Trial t) -> t.date).thenComparing(t -> t.time == null ? "" : t.time));
        if (all.isEmpty()) {
            h.add(emptyState("calendar", "Та одоогоор туршилтад хүсэлт илгээгээгүй байна. Нүүр хуудаснаас байгууллага сонгоод «Хүсэлт илгээх» дарна уу."));
            h.add(gap(14)); h.add(button("Байгууллага хайх", PRIMARY, () -> navigate.accept("home")).icon("search"));
        }
        for (Trial t : need) {
            Card c = noticeCard(GREEN, "check", t.orgName + " таны хүсэлтийг зөвшөөрлөө!", "Туршилтад ирэх өдрөө календараас сонгоно уу.");
            JPanel w = vbox(); w.add(c); w.add(gap(8));
            w.add(button("Өдөр, цаг сонгох", PRIMARY, () -> openScheduler(t)).icon("calendar"));
            h.add(w); h.add(gap(16));
        }
        if (!up.isEmpty()) {
            h.add(split(heading("Ирэх туршилтууд"), chip(up.size() + "", SOFT, ON_SOFT))); h.add(gap(12));
            JPanel g = rgrid(330, 12);
            for (Trial t : up) {
                RoundButton cancel = small("Цуцлах", SURFACE, () -> {
                    if (!confirm("Туршилтаа цуцлах уу?", t.orgName + "\n" + fmtDate(t.date) + "\n\nУрьдчилан цуцалбал бүртгэл тань хаагдахгүй, суудал бусдад нээгдэнэ.", "Цуцлах", RED)) return;
                    if (db(() -> Db.cancelTrial(t, false))) { toast("Цуцаллаа"); refreshLive(); }
                }).ghost().icon("x");
                RoundButton change = small("Өдөр солих", SURFACE, () -> openScheduler(t)).ghost().icon("calendar");
                g.add(trialRow(t, false, t.date.equals(today) || t.date.equals(today.plusDays(1)), change, cancel));
            }
            h.add(g); h.add(gap(8));
            h.add(new Wrap("Тохирсон өдөр, цагтаа ирэхгүй бол бүртгэл тань " + BAN_DAYS + " хоног хаагдана. Боломжгүй бол урьдчилан цуцлаарай.", 12.5f, Font.PLAIN, MUTED));
            h.add(gap(24));
        }
        if (!wait.isEmpty()) {
            h.add(split(heading("Хариу хүлээж буй"), chip(wait.size() + "", SOFT, ON_SOFT))); h.add(gap(12));
            JPanel g = rgrid(330, 12);
            for (Trial t : wait) g.add(trialRow(t, false, false, small("Хүсэлт буцаах", SURFACE, () -> {
                if (!confirm("Хүсэлтээ буцаах уу?", t.orgName, "Буцаах", RED)) return;
                if (db(() -> Db.cancelTrial(t, false))) { toast("Хүсэлтээ буцаалаа"); refreshLive(); }
            }).ghost().icon("x")));
            h.add(g); h.add(gap(24));
        }
        if (!hist.isEmpty()) {
            h.add(heading("Түүх")); h.add(gap(12));
            JPanel g = rgrid(330, 12);
            int n = 0;
            for (Trial t : hist) {
                if (n++ == 12) break;
                if ("completed".equals(t.status)) {
                    List<JComponent> a = new ArrayList<>();
                    if (t.rating == null) a.add(small("Үнэлэх", AMBER, () -> rateDialog(t)).style(AMBER, INK).icon("star"));
                    else { Color sc = dark ? mix(AMBER, Color.WHITE, 0.4f) : shade(AMBER, 0.7f); JLabel st = chip("Үнэлсэн: " + t.rating + "/5", alpha(AMBER, dark ? 60 : 30), sc); st.setIcon(new Ico("starfill", 13, sc)); st.setHorizontalAlignment(SwingConstants.CENTER); st.setFont(font(Font.BOLD, 12.5f)); a.add(st); }
                    a.add(small("Гэрчилгээ", SURFACE, () -> certificate(t)).ghost().icon("doc"));
                    g.add(trialRow(t, false, false, a.toArray(new JComponent[0])));
                } else g.add(trialRow(t, false, false));
            }
            h.add(g);
        }
        h.revalidate(); h.repaint();
    }

    /* ── Байгууллага: хуваарь ── */
    static LocalDate schedSel = LocalDate.now();
    static java.time.YearMonth schedMonth = java.time.YearMonth.now();
    static JPanel scheduleTab() {
        JPanel p = vbox();
        p.add(pageTitle("Хуваарь", "Хэзээ, хэнтэй туршилт хийхээ нэг дороос")); p.add(gap(20));
        JPanel holder = vbox(); p.add(holder);
        scheduleRefresh = () -> fillSchedule(holder);
        scheduleRefresh.run();
        return screen(null, page(p, 28, 22, 980), null);
    }
    static void completeFlow(Trial t) {
        boolean hired = confirm("Туршилт дууслаа", t.seekerName + " ирж туршилтаа хийлээ.\nАжилд авах уу?", "Ажилд авна", GREEN);
        if (db(() -> Db.completeTrial(t, hired))) { toast(hired ? "Баяр хүргэе! Ажилд авсан гэж тэмдэглэлээ" : "Дууссан гэж тэмдэглэлээ"); refreshLive(); }
    }
    static void noShowFlow(Trial t) {
        if (!confirm("Ирээгүй гэж тэмдэглэх үү?", t.seekerName + " " + fmtDate(t.date)
                + "-д ирээгүй бол түүний бүртгэл " + BAN_DAYS + " хоног (давтан бол " + BAN_DAYS_REPEAT + " хоног) түр хаагдана.", "Ирээгүй", RED)) return;
        if (db(() -> Db.noShow(t))) { toast(t.seekerName + "-ийн бүртгэл түр хаагдлаа"); refreshLive(); }
    }
    static void fillSchedule(JPanel h) {
        h.removeAll();
        List<Trial> all;
        try { all = Db.loadTrials("t.org_id = ?", me.id); } catch (SQLException e) { e.printStackTrace(); all = new ArrayList<>(); }
        LocalDate today = LocalDate.now();
        List<Trial> req = new ArrayList<>(), need = new ArrayList<>(), mark = new ArrayList<>();
        Map<LocalDate, List<Trial>> byDay = new HashMap<>();
        int month = 0, todayN = 0;
        for (Trial t : all) {
            if ("requested".equals(t.status)) req.add(t);
            if (t.needsDate()) need.add(t);
            if (t.date != null && ("accepted".equals(t.status) || "completed".equals(t.status) || "no_show".equals(t.status))) {
                byDay.computeIfAbsent(t.date, k -> new ArrayList<>()).add(t);
                if (java.time.YearMonth.from(t.date).equals(java.time.YearMonth.from(today))) month++;
                if (t.date.equals(today) && "accepted".equals(t.status)) todayN++;
                if (t.scheduled() && t.date.isBefore(today) && !t.date.isBefore(today.minusDays(30))) mark.add(t);
            }
        }
        req.sort(Comparator.comparing((Trial t) -> t.created));
        JPanel stats = rgrid(150, 12, 3);
        stats.add(statCard("" + req.size(), "Шинэ хүсэлт", AMBER, "briefcase"));
        stats.add(statCard("" + todayN, "Өнөөдөр", dark ? LIME : GREEN, "clock"));
        stats.add(statCard("" + month, "Энэ сард", PRIMARY, "calendar"));
        h.add(stats); h.add(gap(12));
        JLabel wh = label("Туршилт: " + workHoursText(me) + " · " + me.slots + " суудал/өдөр", 12.5f, Font.BOLD, MUTED);
        wh.setIcon(new Ico("clock", 14, MUTED)); wh.setIconTextGap(6);
        JPanel whr = new JPanel(new BorderLayout()) { @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); } };
        whr.setOpaque(false); whr.setAlignmentX(Component.LEFT_ALIGNMENT);
        whr.add(wh, BorderLayout.CENTER);
        RoundButton ed = small("Засах", BG, () -> show("edit")).style(BG, ON_SOFT); ed.setBorder(new EmptyBorder(4, 8, 4, 8)); ed.compact();
        whr.add(ed, BorderLayout.EAST);
        h.add(whr); h.add(gap(24));

        if (!req.isEmpty()) {
            h.add(split(heading("Шинэ хүсэлтүүд"), chip(req.size() + "", alpha(AMBER, dark ? 70 : 34), dark ? mix(AMBER, Color.WHITE, 0.4f) : shade(AMBER, 0.7f)))); h.add(gap(12));
            JPanel g = rgrid(330, 12);
            for (Trial t : req) {
                RoundButton yes = small("Зөвшөөрөх", PRIMARY, () -> { if (db(() -> Db.acceptTrial(t))) { toast("Зөвшөөрлөө. " + t.seekerName + " өдрөө сонгоно."); refreshLive(); } }).icon("check");
                RoundButton no = small("Татгалзах", SURFACE, () -> {
                    if (!confirm("Татгалзах уу?", t.seekerName + "-ийн хүсэлтийг цуцална. Түүнд мэдэгдэл очно.", "Татгалзах", RED)) return;
                    if (db(() -> Db.rejectTrial(t))) { toast("Татгалзлаа"); refreshLive(); }
                }).ghost().icon("x");
                Card c = new Card(); c.setLayout(new BorderLayout(0, 12)); c.setBorder(new EmptyBorder(14, 14, 16, 14));
                JPanel tx = vbox(); tx.add(label(t.seekerName, 15f, Font.BOLD, TEXT)); tx.add(gap(3));
                User su = byId(t.seekerId); Integer age = su == null ? null : ageOf(su.regno);
                int doneN = doneCache.getOrDefault(t.seekerId, 0);
                JLabel s1 = label((age != null ? age + " настай · " : "") + (doneN > 0 ? doneN + " туршилт дууссан" : "Анхны туршилт"), 12.5f, Font.PLAIN, MUTED);
                s1.setIcon(new Ico("briefcase", 14, MUTED)); s1.setIconTextGap(5); tx.add(s1);
                tx.add(gap(2)); tx.add(label(timeAgo(t.created), 11.5f, Font.PLAIN, alpha(MUTED, 200)));
                c.add(row(new Avatar(su == null ? null : su.photo, t.seekerName, 48, pal(t.id)), tx, null), BorderLayout.NORTH);
                c.add(grid(2, no, yes), BorderLayout.SOUTH);
                if (su != null) clickable(c, () -> details(su, false));
                g.add(c);
            }
            h.add(g); h.add(gap(24));
        }
        if (!mark.isEmpty()) {
            h.add(noticeCard(AMBER, "flag", "Ирсэн эсэхийг тэмдэглэнэ үү (" + mark.size() + ")", "Өнгөрсөн туршилтууд дээр «Ирсэн» эсвэл «Ирээгүй» гэж тэмдэглэнэ. Ирээгүй хүний бүртгэл " + BAN_DAYS + " хоног хаагдана."));
            h.add(gap(12));
            JPanel g = rgrid(330, 12);
            for (Trial t : mark) g.add(trialRow(t, true, false,
                    small("Ирсэн", GREEN, () -> completeFlow(t)).icon("check"),
                    small("Ирээгүй", SURFACE, () -> noShowFlow(t)).ghost().style(SURFACE, RED).icon("ban")));
            h.add(g); h.add(gap(24));
        }
        if (!need.isEmpty()) {
            h.add(caption("Өдөр сонгохыг хүлээж буй")); h.add(gap(8));
            JPanel wrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6)) { @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); } };
            wrap.setOpaque(false); wrap.setAlignmentX(Component.LEFT_ALIGNMENT); wrap.setBorder(new EmptyBorder(0, -8, 0, 0));
            for (Trial t : need) { JLabel c = chip(t.seekerName, FIELD, TEXT); c.setFont(font(Font.BOLD, 12.5f)); c.setBorder(new EmptyBorder(6, 12, 6, 12)); wrap.add(c); }
            h.add(wrap); h.add(gap(22));
        }

        // Календарь + сонгосон өдрийн жагсаалт
        Card cc = column(); cc.setBorder(new EmptyBorder(18, 16, 14, 16));
        MonthCal cal = new MonthCal(schedMonth, 50);
        cal.sel = schedSel;
        cal.marks = d -> byDay.getOrDefault(d, Collections.emptyList()).size();
        cal.sub = d -> { int k = 0; for (Trial t : byDay.getOrDefault(d, Collections.emptyList())) if (!"no_show".equals(t.status)) k++; return k == 0 ? null : k + "/" + Math.max(1, me.slots); };
        JPanel dayList = vbox();
        Runnable fillDay = () -> {
            dayList.removeAll();
            List<Trial> ds = new ArrayList<>(byDay.getOrDefault(schedSel, Collections.emptyList()));
            ds.sort(Comparator.comparing(t -> t.seekerName));
            int act = 0; for (Trial t : ds) if (!"no_show".equals(t.status)) act++;
            dayList.add(split(heading(fmtDate(schedSel)), chip(act + "/" + Math.max(1, me.slots) + " суудал", act >= me.slots ? alpha(LIME, 200) : SOFT, act >= me.slots ? INK : ON_SOFT)));
            dayList.add(gap(4));
            JLabel when = label(hoursText(me) + " · бүгд хамт эхэлнэ", 12.5f, Font.PLAIN, MUTED); when.setIcon(new Ico("clock", 14, MUTED)); when.setIconTextGap(6);
            dayList.add(when); dayList.add(gap(12));
            if (ds.isEmpty()) dayList.add(emptyState("calendar", schedSel.isBefore(today) ? "Энэ өдөр туршилт болоогүй." : "Энэ өдөр товлосон туршилт алга."));
            JPanel g = rgrid(330, 12);
            for (Trial t : ds) {
                List<JComponent> acts = new ArrayList<>();
                if (t.scheduled() && !t.date.isAfter(today)) {
                    acts.add(small("Ирсэн", GREEN, () -> completeFlow(t)).icon("check"));
                    acts.add(small("Ирээгүй", SURFACE, () -> noShowFlow(t)).ghost().style(SURFACE, RED).icon("ban"));
                } else if (t.scheduled()) acts.add(small("Цуцлах", SURFACE, () -> {
                    if (!confirm("Туршилтыг цуцлах уу?", t.seekerName + " · " + fmtDate(t.date) + "\nТүүнд мэдэгдэл очно.", "Цуцлах", RED)) return;
                    if (db(() -> Db.cancelTrial(t, true))) { toast("Цуцаллаа"); refreshLive(); }
                }).ghost().icon("x"));
                g.add(trialRow(t, true, t.scheduled() && t.date.equals(today), acts.toArray(new JComponent[0])));
            }
            if (!ds.isEmpty()) dayList.add(g);
            dayList.revalidate(); dayList.repaint();
        };
        cal.onPick = d -> { schedSel = d; fillDay.run(); };
        cc.add(calHeader(cal, null, null, () -> schedMonth = cal.ym)); cc.add(gap(6));
        cc.add(cal); cc.add(gap(4));
        JLabel lg = label("2/3 = 3 суудлаас 2 нь дүүрсэн · Өдөр дээр дарж жагсаалтыг харна", 11.5f, Font.PLAIN, MUTED);
        cc.add(lg);
        h.add(cc); h.add(gap(20));
        h.add(dayList);
        fillDay.run();
        h.revalidate(); h.repaint();
    }

    /** Ажлын өдөр сонгох (Да … Ня). */
    static class WorkDaysPicker extends JPanel {
        final ChipToggle[] t = new ChipToggle[7];
        WorkDaysPicker(String value) {
            setLayout(new GridLayout(1, 7, 5, 0)); setOpaque(false); setAlignmentX(Component.LEFT_ALIGNMENT);
            for (int i = 0; i < 7; i++) {
                t[i] = new ChipToggle(WD_SHORT[i]); t[i].setHorizontalAlignment(SwingConstants.CENTER); t[i].setBorder(new EmptyBorder(9, 0, 9, 0));
                t[i].setSelected(value.indexOf((char) ('1' + i)) >= 0); add(t[i]);
            }
        }
        String value() { StringBuilder s = new StringBuilder(); for (int i = 0; i < 7; i++) if (t[i].isSelected()) s.append((char) ('1' + i)); return s.toString(); }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
    }
    /** Байгууллагын туршилтын өдөр, нэг ерөнхий цаг (үдээс хойш, бүх хүн хамт эхэлнэ). */
    static final int[] START_OPTS = {13, 14, 15}, END_OPTS = {17, 18, 19};
    static class WorkHours {
        final WorkDaysPicker days; final JPanel panel = vbox(); int start = 14, end = 18;
        WorkHours(User u) {
            days = new WorkDaysPicker(u == null ? "12345" : u.workDays);
            if (u != null) { for (int v : START_OPTS) if (v == u.workStart) start = v; for (int v : END_OPTS) if (v == u.workEnd) end = v; }
            panel.add(label("Туршилт хийх өдрүүд", 12.5f, Font.BOLD, MUTED)); panel.add(gap(8));
            panel.add(days); panel.add(gap(14));
            panel.add(label("Туршилтын цаг (бүх хүн хамт эхэлнэ)", 12.5f, Font.BOLD, MUTED)); panel.add(gap(4));
            panel.add(new Wrap("Ихэнх оролцогч өглөө хичээлтэй тул үдээс хойш. Танилцуулга нэг удаа хийгдэнэ.", 12f, Font.PLAIN, MUTED)); panel.add(gap(8));
            panel.add(optRow("Эхлэх", START_OPTS, true)); panel.add(gap(8));
            panel.add(optRow("Дуусах", END_OPTS, false)); panel.add(gap(14));
        }
        JPanel optRow(String title, int[] opts, boolean isStart) {
            JPanel r = new JPanel(new BorderLayout(10, 0)) { @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); } };
            r.setOpaque(false); r.setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel l = label(title, 13f, Font.BOLD, TEXT); l.setPreferredSize(new Dimension(64, 20)); r.add(l, BorderLayout.WEST);
            JPanel g = new JPanel(new GridLayout(1, opts.length, 6, 0)); g.setOpaque(false);
            List<ChipToggle> all = new ArrayList<>();
            for (int v : opts) {
                ChipToggle c = new ChipToggle(String.format("%02d:00", v)); c.setHorizontalAlignment(SwingConstants.CENTER);
                c.setSelected(v == (isStart ? start : end));
                c.addActionListener(e -> { c.setSelected(true); for (ChipToggle o : all) if (o != c) o.setSelected(false); if (isStart) start = v; else end = v; g.repaint(); });
                all.add(c); g.add(c);
            }
            r.add(g, BorderLayout.CENTER);
            return r;
        }
        boolean apply(User u) {
            String d = days.value();
            if (d.isEmpty()) { toast("Дор хаяж нэг өдөр сонгоно уу"); return false; }
            u.workDays = d; u.workStart = start; u.workEnd = end; return true;
        }
    }
    static boolean validEmail(String e) { return e.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"); }
    static String bannedMsg(User u) {
        return u.banReason != null && !u.banReason.isEmpty()
                ? "Таны бүртгэл хаагдсан байна.\nШалтгаан: " + u.banReason + "\n\nАдминтай холбогдоно уу."
                : BANNED_MSG;
    }
    /* ═════════════ v3.1: ерөнхий туршилтын цаг, сул суудал, үнэлгээ, гэрчилгээ, сануулга ═════════════ */
    /** Ойрын 60 хоногийн товлосон туршилт (байгууллага → өдөр → тоо), үнэлгээ, дууссан туршилтын тоо. */
    static Map<Integer, Map<LocalDate, Integer>> busyCache = new HashMap<>();
    static Map<Integer, double[]> ratingCache = new HashMap<>();
    static Map<Integer, Integer> doneCache = new HashMap<>();
    static void loadCaches() {
        try {
            busyCache = Db.busyAll(LocalDate.now(), LocalDate.now().plusDays(60));
            ratingCache = Db.orgRatings(); doneCache = Db.completedCounts();
        } catch (SQLException e) { e.printStackTrace(); }
    }
    static String hoursText(User o) { return String.format("%02d:00–%02d:00", o.workStart, o.workEnd); }
    static int freeSeats(User org, LocalDate d) {
        if (d.isBefore(LocalDate.now().plusDays(1)) || !isWorkDay(org, d)) return 0;
        int used = busyCache.getOrDefault(org.id, Collections.emptyMap()).getOrDefault(d, 0);
        return Math.max(0, Math.max(1, org.slots) - used);
    }
    /** Ойрын 7 хоногийн нийт сул суудал. */
    static int freeWeek(User org) { int n = 0; for (int i = 1; i <= 7; i++) n += freeSeats(org, LocalDate.now().plusDays(i)); return n; }
    static String ratingText(int orgId) {
        double[] r = ratingCache.get(orgId);
        return r == null || r[1] == 0 ? null : String.format(Locale.ROOT, "%.1f", r[0]) + " (" + (int) r[1] + ")";
    }
    static String countdown(LocalDate d, int hour) {
        long min = java.time.Duration.between(LocalDateTime.now(), d.atTime(hour, 0)).toMinutes();
        if (min <= 0) return "Эхэлсэн";
        long days = min / (60 * 24), hrs = (min / 60) % 24, mm = min % 60;
        return days > 0 ? days + " өдөр " + hrs + " цаг үлдлээ" : hrs > 0 ? hrs + " цаг " + mm + " мин үлдлээ" : mm + " минут үлдлээ";
    }
    static String dayWord(LocalDate d) {
        LocalDate t = LocalDate.now();
        return d.equals(t) ? "Өнөөдөр" : d.equals(t.plusDays(1)) ? "Маргааш" : d.getMonthValue() + "/" + d.getDayOfMonth() + " " + WEEKDAYS[d.getDayOfWeek().getValue() - 1];
    }

    /** Өдөр сонгох цонх: цаг байгууллагаас тогтмол, ажил хайгч зөвхөн өдрөө сонгоно. */
    static void openScheduler(Trial t) {
        User org = byId(t.orgId);
        if (org == null) { info("Байгууллага олдсонгүй", "Энэ байгууллагын бүртгэл устгагдсан байна."); return; }
        loadCaches();
        LocalDate first = LocalDate.now().plusDays(1), last = LocalDate.now().plusDays(60);
        int slots = Math.max(1, org.slots);
        // Өөрийнхөө одоогийн өдрийг (өдөр солих үед) сул гэж тооцно
        java.util.function.ToIntFunction<LocalDate> free = d -> freeSeats(org, d) + (d.equals(t.date) && t.scheduled() ? 1 : 0);
        JPanel b = vbox();
        b.add(label("Өдөр сонгох", 20f, Font.BOLD, TEXT)); b.add(gap(4));
        String pn = profName(org.professionId);
        b.add(new Wrap(org.name + (pn != null ? " · " + pn : ""), 13.5f, Font.PLAIN, MUTED)); b.add(gap(14));
        Card tc = new Card(); tc.setLayout(new BorderLayout(12, 0)); tc.setBorder(new EmptyBorder(12, 12, 14, 12)); tc.fill = mix(SURFACE, LIME, dark ? 0.08f : 0.18f);
        tc.add(new IconTile("clock", 40, LIME, INK, false), BorderLayout.WEST);
        JPanel tt = vbox(); tt.add(label("Туршилтын цаг: " + hoursText(org), 15f, Font.BOLD, TEXT)); tt.add(gap(2));
        tt.add(new Wrap("Тухайн өдрийн бүх оролцогч хамт эхэлнэ. Танилцуулга нэг удаа хийгдэнэ.", 12.5f, Font.PLAIN, MUTED));
        tc.add(tt, BorderLayout.CENTER);
        b.add(tc); b.add(gap(14));

        MonthCal cal = new MonthCal(java.time.YearMonth.from(first), 48);
        cal.enabled = d -> !d.isBefore(first) && !d.isAfter(last) && isWorkDay(org, d) && free.applyAsInt(d) > 0;
        cal.full = d -> !d.isBefore(first) && !d.isAfter(last) && isWorkDay(org, d) && free.applyAsInt(d) <= 0;
        cal.sub = d -> {
            if (d.isBefore(first) || d.isAfter(last) || !isWorkDay(org, d)) return null;
            int f = free.applyAsInt(d); return f <= 0 ? "дүүрсэн" : f + " сул";
        };
        if (t.date != null && !t.date.isBefore(first)) { cal.sel = t.date; cal.ym = java.time.YearMonth.from(t.date); }
        b.add(calHeader(cal, java.time.YearMonth.from(first), java.time.YearMonth.from(last), null)); b.add(gap(8));
        b.add(cal); b.add(gap(6));
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0)) { @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); } };
        legend.setOpaque(false); legend.setAlignmentX(Component.LEFT_ALIGNMENT); legend.setBorder(new EmptyBorder(0, -12, 0, 0));
        JLabel l1 = label("Сонгосон", 11.5f, Font.PLAIN, MUTED); l1.setIcon(new Ico("dot", 10, LIME));
        JLabel l2 = label("Сул суудал", 11.5f, Font.PLAIN, MUTED); l2.setIcon(new Ico("dot", 10, GREEN));
        JLabel l3 = label("Дүүрсэн", 11.5f, Font.PLAIN, MUTED); l3.setIcon(new Ico("dot", 10, RED));
        legend.add(l1); legend.add(l2); legend.add(l3);
        b.add(legend); b.add(gap(12));
        JLabel picked = label(" ", 13.5f, Font.BOLD, ON_SOFT);
        Runnable sum = () -> picked.setText(cal.sel == null ? "Календараас өдрөө сонгоно уу"
                : fmtDate(cal.sel) + " · " + hoursText(org) + " · " + free.applyAsInt(cal.sel) + "/" + slots + " суудал сул");
        cal.onPick = d -> sum.run();
        sum.run();
        b.add(picked); b.add(gap(14));
        b.add(noticeCard(RED, "ban", "Анхааруулга",
                "Сонгосон өдрөө " + String.format("%02d:00", org.workStart) + " цагт заавал ирнэ. Ирээгүй тохиолдолд бүртгэл тань " + BAN_DAYS + " хоног түр хаагдаж (давтан бол " + BAN_DAYS_REPEAT + " хоног), тэр хугацаанд туршилтад хамрагдах боломжгүй. Ирж чадахгүй бол урьдчилан цуцална уу."));
        b.add(gap(12));
        JCheckBox agree = checkBox("Ойлголоо, " + String.format("%02d:00", org.workStart) + " цагт заавал ирнэ");
        agree.setFont(font(Font.BOLD, 13f));
        b.add(agree);
        boolean ok = dialog("Өдөр сонгох", b, "Баталгаажуулах", PRIMARY, "Болих", () -> {
            if (cal.sel == null) { toast("Календараас өдрөө сонгоно уу"); return false; }
            if (!agree.isSelected()) { toast("Анхааруулгыг уншаад зөвшөөрнө үү"); return false; }
            return true;
        });
        if (!ok) return;
        boolean[] done = {false};
        LocalDate day = cal.sel;
        if (!db(() -> done[0] = Db.scheduleTrial(t, day, String.format("%02d:00", org.workStart), slots))) return;
        if (!done[0]) { info("Энэ өдөр дүүрчихлээ", "Таны сонгосон өдрийн суудал дөнгөж дүүрсэн байна. Өөр өдөр сонгоно уу."); openScheduler(t); return; }
        toast("Суудал баталгаажлаа: " + fmtDate(day) + " · " + String.format("%02d:00", org.workStart));
        refreshLive();
    }

    /* ── Үнэлгээ ── */
    static class StarPicker extends JComponent {
        int value, hover;
        StarPicker() {
            Dimension d = new Dimension(5 * 44, 44); setPreferredSize(d); setMaximumSize(d); setAlignmentX(Component.LEFT_ALIGNMENT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            MouseAdapter m = new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) { int h = Math.min(5, e.getX() / 44 + 1); if (h != hover) { hover = h; repaint(); } }
                @Override public void mouseExited(MouseEvent e) { hover = 0; repaint(); }
                @Override public void mouseReleased(MouseEvent e) { value = Math.min(5, e.getX() / 44 + 1); repaint(); }
            };
            addMouseListener(m); addMouseMotionListener(m);
        }
        static Path2D star(double cx, double cy, double r) {
            Path2D p = new Path2D.Double();
            for (int i = 0; i < 10; i++) {
                double a = -Math.PI / 2 + i * Math.PI / 5, rr = i % 2 == 0 ? r : r * 0.45;
                if (i == 0) p.moveTo(cx + rr * Math.cos(a), cy + rr * Math.sin(a)); else p.lineTo(cx + rr * Math.cos(a), cy + rr * Math.sin(a));
            }
            p.closePath(); return p;
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = smooth(g0); int v = hover > 0 ? hover : value;
            for (int i = 0; i < 5; i++) {
                Path2D s = star(i * 44 + 22, 23, 17);
                if (i < v) { g.setColor(AMBER); g.fill(s); } else { g.setColor(LINE); g.setStroke(new BasicStroke(1.6f)); g.draw(s); }
            }
            g.dispose();
        }
    }
    static final String[] RATE_WORDS = {"", "Муу", "Дунд зэрэг", "Сайн", "Маш сайн", "Гайхалтай"};
    static void rateDialog(Trial t) {
        JPanel b = vbox();
        b.add(label("Туршилтаа үнэлэх", 20f, Font.BOLD, TEXT)); b.add(gap(4));
        b.add(new Wrap(t.orgName + " · " + (t.date == null ? "" : fmtDate(t.date)), 13.5f, Font.PLAIN, MUTED)); b.add(gap(16));
        StarPicker sp = new StarPicker(); b.add(sp); b.add(gap(6));
        JLabel word = label(" ", 13f, Font.BOLD, MUTED); b.add(word); b.add(gap(14));
        sp.addMouseListener(new MouseAdapter() { @Override public void mouseReleased(MouseEvent e) { word.setText(RATE_WORDS[sp.value]); } });
        TArea txt = new TArea("Сэтгэгдэл (заавал биш)", "Юу сурсан, юу таалагдсан бэ…");
        b.add(txt);
        boolean ok = dialog("Үнэлгээ", b, "Илгээх", PRIMARY, "Болих", () -> { if (sp.value == 0) { toast("Од дээр дарж үнэлнэ үү"); return false; } return true; });
        if (!ok) return;
        String review = blank(txt.ta.getText());
        if (db(() -> Db.rateTrial(t, sp.value, review))) { toast("Баярлалаа! Үнэлгээ илгээгдлээ"); loadCaches(); refreshLive(); }
    }

    /* ── Гэрчилгээ (PNG) ── */
    static void certificate(Trial t) {
        User s = byId(t.seekerId);
        String no = String.format("CE-%d-%06d", t.date == null ? LocalDate.now().getYear() : t.date.getYear(), t.id);
        int W = 1600, H = 1130;
        BufferedImage im = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Color ink = new Color(0x14141A), paper = new Color(0xFBFAF6), violet = new Color(0x8B5CF6);
        g.setColor(paper); g.fillRect(0, 0, W, H);
        g.setPaint(new GradientPaint(0, 0, violet, W, 0, new Color(0x6D28D9))); g.fillRect(0, 0, W, 18);
        g.setColor(LIME); g.fillRect(0, 18, W, 8);
        g.setColor(new Color(0xE7E3DA)); g.setStroke(new BasicStroke(3f)); g.drawRoundRect(48, 70, W - 96, H - 118, 28, 28);
        // Чимэглэл: булангийн цагиргууд
        g.setStroke(new BasicStroke(2f));
        for (int k = 1; k <= 6; k++) { g.setColor(new Color(139, 92, 246, 26)); g.drawOval(W - 330 + k * 8, -170 + k * 8, 520 - k * 16, 520 - k * 16); }
        Graphics2D lg = (Graphics2D) g.create(); lg.translate(110, 120); Logo.draw(lg, 84); lg.dispose();
        g.setColor(ink); g.setFont(font(Font.BOLD, 30f)); g.drawString(APP, 214, 160);
        g.setColor(new Color(0x667085)); g.setFont(font(Font.PLAIN, 20f)); g.drawString(SLOGAN, 214, 192);
        g.setFont(font(Font.BOLD, 20f)); FontMetrics fm = g.getFontMetrics();
        g.drawString("№ " + no, W - 110 - fm.stringWidth("№ " + no), 160);
        java.util.function.BiConsumer<String, Integer> center = (str, y) -> { FontMetrics f = g.getFontMetrics(); g.drawString(str, (W - f.stringWidth(str)) / 2, y); };
        g.setColor(violet); g.setFont(font(Font.BOLD, 26f)); center.accept("ГЭРЧИЛГЭЭ", 330);
        g.setColor(ink); g.setFont(font(Font.PLAIN, 26f)); center.accept("Энэхүү гэрчилгээг", 400);
        g.setFont(font(Font.BOLD, 76f)); center.accept(t.seekerName, 500);
        g.setColor(LIME); g.fillRoundRect(W / 2 - 160, 528, 320, 8, 8, 8);
        g.setColor(ink); g.setFont(font(Font.PLAIN, 28f));
        center.accept(t.orgName + "-д " + (t.profName != null ? "«" + t.profName + "» чиглэлээр " : "") + "1 өдрийн ажлын туршилтад", 610);
        center.accept("амжилттай хамрагдсаныг гэрчилж олгов.", 654);
        g.setColor(new Color(0x667085)); g.setFont(font(Font.PLAIN, 22f));
        center.accept("Туршилтын огноо: " + (t.date == null ? "—" : fmtDate(t.date)) + (s != null && s.regno != null ? "   ·   Регистр: " + s.regno : ""), 720);
        int y = 900;
        g.setColor(new Color(0xD0CCC2)); g.setStroke(new BasicStroke(2f));
        g.drawLine(220, y, 640, y); g.drawLine(W - 640, y, W - 220, y);
        g.setColor(ink); g.setFont(font(Font.BOLD, 22f)); fm = g.getFontMetrics();
        g.drawString(t.orgName, 430 - fm.stringWidth(t.orgName) / 2, y + 40);
        g.drawString(APP, W - 430 - fm.stringWidth(APP) / 2, y + 40);
        g.setColor(new Color(0x667085)); g.setFont(font(Font.PLAIN, 18f)); fm = g.getFontMetrics();
        g.drawString("Туршилт явуулсан байгууллага", 430 - fm.stringWidth("Туршилт явуулсан байгууллага") / 2, y + 70);
        g.drawString("Платформ · " + LocalDate.now(), W - 430 - fm.stringWidth("Платформ · " + LocalDate.now()) / 2, y + 70);
        // Тамга
        g.setColor(new Color(139, 92, 246, 200)); g.setStroke(new BasicStroke(4f)); g.drawOval(W / 2 - 70, y - 70, 140, 140);
        g.setStroke(new BasicStroke(1.5f)); g.drawOval(W / 2 - 58, y - 58, 116, 116);
        g.setFont(font(Font.BOLD, 20f)); fm = g.getFontMetrics(); g.drawString("1 ӨДӨР", W / 2 - fm.stringWidth("1 ӨДӨР") / 2, y + 8);
        g.dispose();
        File dir = appFile("certificates"); dir.mkdirs();
        File f = new File(dir, no + ".png");
        try { ImageIO.write(im, "png", f); }
        catch (IOException e) { e.printStackTrace(); info("Алдаа", "Гэрчилгээ хадгалж чадсангүй."); return; }
        if (dialog(APP, message("Гэрчилгээ бэлэн", "№ " + no + "\n" + f.getAbsolutePath()), "Нээх", PRIMARY, "Хаах")) {
            try { Desktop.getDesktop().open(f); } catch (Exception e) { info("Файл нээгдсэнгүй", f.getAbsolutePath()); }
        }
    }

    /* ── Нүүр: ухаалаг самбар (мэндчилгээний оронд) ── */
    static JPanel heroStat(String big, Color bigColor, String cap, String sub) {
        JPanel r = new JPanel(new BorderLayout(16, 0)) { @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); } };
        r.setOpaque(false); r.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel n = label(big, big.length() > 4 ? 40f : 64f, Font.BOLD, bigColor);
        r.add(n, BorderLayout.WEST);
        JPanel tx = vbox(); tx.add(new Wrap(cap, 17f, Font.BOLD, Color.WHITE)); if (sub != null) { tx.add(gap(4)); tx.add(new Wrap(sub, 13.5f, Font.PLAIN, W(200))); }
        r.add(vmid(tx), BorderLayout.CENTER);
        return r;
    }
    static RoundButton heroButton(String text, String icon, Runnable r) {
        RoundButton b = button(text, PRIMARY, r).icon(icon); return b;
    }
    static JPanel homeHero() {
        boolean seeker = "seeker".equals(me.role);
        TopoPanel hero = new TopoPanel(true, 28, false); hero.setLayout(new BoxLayout(hero, BoxLayout.Y_AXIS));
        hero.setBorder(new EmptyBorder(22, 24, 24, 24));
        JPanel body = vbox();
        homeRefresh = () -> {
            body.removeAll();
            loadCaches();
            List<Trial> ts;
            try { ts = Db.loadTrials(seeker ? "t.seeker_id = ?" : "t.org_id = ?", me.id); } catch (SQLException e) { e.printStackTrace(); ts = new ArrayList<>(); }
            LocalDate today = LocalDate.now();
            JPanel top = hbox();
            top.add(tagPill(seeker ? "Ажил хайгч" : "Байгууллага", Color.WHITE)); top.add(hgap(8));
            JLabel nm = label(me.name, 13f, Font.BOLD, W(190)); top.add(nm); top.add(Box.createHorizontalGlue());
            IconBtn bell = new IconBtn("bell", 20, Color.WHITE, "Мэдэгдэл", () -> navigate.accept("notify")) {
                @Override protected void paintComponent(Graphics g) { super.paintComponent(g); paintBadge(g, "notify", getWidth() - 6, 7); }
            }.hover(W(30));
            badgeViews.add(bell); top.add(bell);
            body.add(top); body.add(gap(18));
            JPanel pills = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6)) { @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); } };
            pills.setOpaque(false); pills.setAlignmentX(Component.LEFT_ALIGNMENT); pills.setBorder(new EmptyBorder(0, -8, 0, 0));
            if (seeker) {
                Trial next = null, need = null; int pending = 0, done = 0;
                for (Trial t : ts) {
                    if (t.scheduled() && !t.date.isBefore(today) && (next == null || t.date.isBefore(next.date))) next = t;
                    if (t.needsDate() && need == null) need = t;
                    if ("requested".equals(t.status)) pending++;
                    if ("completed".equals(t.status)) done++;
                }
                if (next != null) {
                    User o = byId(next.orgId); int st = o == null ? 14 : o.workStart;
                    body.add(label("ДАРААГИЙН ТУРШИЛТ", 11.5f, Font.BOLD, LIME)); body.add(gap(8));
                    body.add(new Wrap(dayWord(next.date) + " · " + String.format("%02d:00", st), 34f, Font.BOLD, Color.WHITE)); body.add(gap(6));
                    body.add(new Wrap(next.orgName + (o != null && o.location != null ? " · " + o.location : ""), 14f, Font.PLAIN, W(210))); body.add(gap(14));
                    pills.add(glassPill("clock", countdown(next.date, st)));
                    final Trial n = next;
                    body.add(pills); body.add(gap(14));
                    body.add(heroButton("Дэлгэрэнгүй", "calendar", () -> navigate.accept("trials")));
                    if (o != null) { body.add(gap(8)); }
                } else if (need != null) {
                    final Trial n = need;
                    body.add(label("ХҮСЭЛТ ЗӨВШӨӨРӨГДЛӨӨ", 11.5f, Font.BOLD, LIME)); body.add(gap(8));
                    body.add(new Wrap(need.orgName, 30f, Font.BOLD, Color.WHITE)); body.add(gap(6));
                    body.add(new Wrap("Ирэх өдрөө сонгоод суудлаа баталгаажуулна уу.", 14f, Font.PLAIN, W(210))); body.add(gap(16));
                    body.add(heroButton("Өдөр сонгох", "calendar", () -> openScheduler(n)));
                } else {
                    int seats = 0, orgs = 0;
                    for (User u : users) if ("org".equals(u.role) && !u.banned) { int f = freeWeek(u); seats += f; if (f > 0) orgs++; }
                    body.add(heroStat(String.valueOf(seats), LIME, "сул суудал ойрын 7 хоногт", orgs + " байгууллага таныг хүлээж байна")); body.add(gap(16));
                    pills.add(glassPill("briefcase", pending + " хүсэлт хүлээгдэж буй"));
                    pills.add(glassPill("star", done + " туршилт дууссан"));
                    body.add(pills);
                }
            } else {
                int todayN = 0, req = 0, week = 0; LocalDate nextDay = null; int nextN = 0;
                Map<LocalDate, Integer> per = new HashMap<>();
                for (Trial t : ts) {
                    if ("requested".equals(t.status)) req++;
                    if (t.scheduled() && !t.date.isBefore(today)) {
                        per.merge(t.date, 1, Integer::sum);
                        if (t.date.equals(today)) todayN++;
                        if (!t.date.isAfter(today.plusDays(7))) week++;
                    }
                }
                for (LocalDate d : per.keySet()) if (d.isAfter(today) && (nextDay == null || d.isBefore(nextDay))) nextDay = d;
                if (nextDay != null) nextN = per.get(nextDay);
                if (todayN > 0) body.add(heroStat(String.valueOf(todayN), LIME, "хүн өнөөдөр " + String.format("%02d:00", me.workStart) + " цагт ирнэ", me.slots + " суудлаас " + todayN + " нь дүүрсэн"));
                else if (nextDay != null) body.add(heroStat(String.valueOf(nextN), LIME, "хүн " + dayWord(nextDay).toLowerCase(Locale.ROOT) + " ирнэ", "Өнөөдөр туршилтгүй · " + hoursText(me)));
                else body.add(heroStat("0", LIME, "товлосон туршилт алга", "Хүсэлтүүдээ зөвшөөрөөд хуваариа дүүргээрэй"));
                body.add(gap(16));
                pills.add(glassPill("briefcase", req + " шинэ хүсэлт"));
                pills.add(glassPill("calendar", week + " туршилт 7 хоногт"));
                pills.add(glassPill("clock", hoursText(me)));
                body.add(pills); body.add(gap(14));
                body.add(heroButton(req > 0 ? "Хүсэлтүүд харах" : "Хуваарь нээх", "calendar", () -> navigate.accept("schedule")));
            }
            body.revalidate(); body.repaint();
        };
        homeRefresh.run();
        hero.add(body);
        return hero;
    }
    static Integer filterProf; static boolean filterFree;
    /** Жагсаалтын шүүлтүүр: мэргэжил + (ажил хайгчид) сул суудалтай. */
    static JPanel filterBar(boolean seeker, Runnable refill) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)) { @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); } };
        bar.setOpaque(false); bar.setAlignmentX(Component.LEFT_ALIGNMENT); bar.setBorder(new EmptyBorder(0, -8, 12, 0));
        RoundButton prof = small("", SURFACE, null).ghost().icon("briefcase"); prof.compact();
        Runnable label = () -> { String n = profName(filterProf); prof.setText("Мэргэжил: " + (n == null ? "Бүгд" : n)); prof.setMaximumSize(null); prof.setMaximumSize(prof.getPreferredSize()); prof.revalidate(); };
        label.run();
        prof.addActionListener(e -> {
            ProfPicker pp = new ProfPicker("Мэргэжлээр шүүх", "Сонголтоо дахин дарвал бүгдийг харуулна.", filterProf);
            if (dialog("Шүүлтүүр", pp, "Шүүх", PRIMARY, "Болих")) { filterProf = pp.selected; label.run(); refill.run(); }
        });
        bar.add(prof);
        if (seeker) {
            ChipToggle fr = new ChipToggle("Сул суудалтай"); fr.setSelected(filterFree);
            fr.addActionListener(e -> { filterFree = fr.isSelected(); refill.run(); });
            bar.add(fr);
        }
        return bar;
    }

    /** Нүүрэнд өнөөдөр/маргаашийн туршилтын сануулга үүсгэнэ (нэг туршилтад нэг удаа). */
    static void ensureReminders() {
        if (me == null || !"seeker".equals(me.role)) return;
        try { Db.ensureReminders(me.id); } catch (SQLException e) { e.printStackTrace(); }
    }
    /* ═════════════ v3.2: түр хаалт, хаагдсан бүртгэлийн дэлгэц, админд гомдол ═════════════ */
    static final int BAN_DAYS = 30, BAN_DAYS_REPEAT = 90;
    static User bannedUser;
    static class Complaint { int id, userId; String userName, userPhone, message, status, reply, banReason; LocalDateTime created, bannedUntil; }
    static String complaintStatus(String s) { return "accepted".equals(s) ? "Зөвшөөрсөн · бүртгэл нээгдсэн" : "rejected".equals(s) ? "Татгалзсан" : "Админ хянаж байна"; }
    static Color complaintColor(String s) { return "accepted".equals(s) ? GREEN : "rejected".equals(s) ? RED : AMBER; }
    static long daysLeft(LocalDateTime until) {
        if (until == null) return -1;
        long h = java.time.Duration.between(LocalDateTime.now(), until).toHours();
        return Math.max(1, (h + 23) / 24);
    }
    /** Бүртгэл хаагдсан хэрэглэгчийн дэлгэц: шалтгаан, нээгдэх огноо, админд гомдол илгээх. */
    static JPanel bannedPanel() {
        User u = bannedUser;
        if (u == null) return loginPanel();
        JPanel p = vbox();
        TopoPanel h = new TopoPanel(false, 28, false); h.setLayout(new BoxLayout(h, BoxLayout.Y_AXIS));
        h.setBorder(new EmptyBorder(26, 24, 26, 24));
        h.add(new IconTile("ban", 56, alpha(RED, 90), Color.WHITE, false)); h.add(gap(16));
        h.add(new Wrap(u.bannedUntil != null ? "Бүртгэл түр хаагдсан" : "Бүртгэл хаагдсан", 28f, Font.BOLD, Color.WHITE)); h.add(gap(6));
        h.add(new Wrap(u.name + " · " + u.phone, 14f, Font.PLAIN, W(200)));
        if (u.bannedUntil != null) {
            h.add(gap(16));
            JLabel left = glassPill("clock", daysLeft(u.bannedUntil) + " хоногийн дараа автоматаар нээгдэнэ");
            h.add(left);
        }
        p.add(h); p.add(gap(18));

        Card info = column(); info.setBorder(new EmptyBorder(20, 20, 8, 20));
        info.add(label("Шалтгаан", 15.5f, Font.BOLD, TEXT)); info.add(gap(14));
        infoRow(info, "flag", "Юу болсон бэ", u.banReason == null ? "Аппын журам зөрчсөн" : u.banReason);
        infoRow(info, "calendar", "Нээгдэх огноо", u.bannedUntil == null ? "Админ шийдвэрлэнэ" : fmtTime(u.bannedUntil));
        infoRow(info, "info", "Энэ хугацаанд", "Нэвтэрч, туршилтад хүсэлт илгээх боломжгүй. Хугацаа дуусмагц бүртгэл тань өөрөө нээгдэнэ.");
        p.add(info); p.add(gap(18));

        // Гомдол
        Complaint last = null;
        try { last = Db.lastComplaint(u.id); } catch (SQLException e) { e.printStackTrace(); }
        p.add(heading("Админд гомдол гаргах")); p.add(gap(6));
        p.add(new Wrap("Буруу тэмдэглэгдсэн гэж үзвэл (жишээ нь та ирсэн байсан, эсвэл хүндэтгэх шалтгаантай байсан) админд тайлбар илгээнэ үү.", 13.5f, Font.PLAIN, MUTED));
        p.add(gap(14));
        if (last != null) {
            Color c = complaintColor(last.status);
            Card k = noticeCard(c, "open".equals(last.status) ? "clock" : "accepted".equals(last.status) ? "check" : "x",
                    complaintStatus(last.status), "«" + last.message + "»\n" + fmtTime(last.created)
                    + (last.reply != null ? "\n\nАдмины хариу: " + last.reply : ""));
            p.add(k); p.add(gap(14));
        }
        if (last == null || !"open".equals(last.status)) {
            Card form = column(); form.setBorder(new EmptyBorder(20, 20, 8, 20));
            TArea msg = new TArea("Тайлбар", "Юу болсныг товч бичнэ үү…");
            form.add(msg);
            p.add(form); p.add(gap(14));
            p.add(button("Гомдол илгээх", PRIMARY, () -> {
                String m = msg.ta.getText().trim();
                if (m.length() < 10) { msg.ta.requestFocusInWindow(); toast("Дор хаяж 10 тэмдэгт бичнэ үү"); return; }
                if (m.length() > 1000) { toast("1000 тэмдэгтээс хэтрэхгүй"); return; }
                if (!db(() -> Db.insertComplaint(u.id, m))) return;
                toast("Гомдол админд илгээгдлээ"); show("banned");
            }).icon("megaphone"));
            p.add(gap(10));
        } else {
            p.add(new Wrap("Таны гомдлыг админ хянаж байна. Шийдвэр гармагц энэ хэсэгт харагдана.", 13f, Font.PLAIN, MUTED)); p.add(gap(14));
        }
        p.add(button("Нэвтрэх хэсэг рүү буцах", SURFACE, () -> { bannedUser = null; show("login"); }).ghost().icon("back"));
        return screen(null, page(p, 24, 20, 560), null);
    }

    /* ── Админ: гомдлууд ── */
    static JPanel adminComplaints() {
        JPanel p = vbox();
        p.add(pageTitle("Гомдол", "Бүртгэл нь хаагдсан хэрэглэгчдийн тайлбар")); p.add(gap(20));
        List<Complaint> list;
        try { list = Db.loadComplaints(); } catch (SQLException e) { e.printStackTrace(); list = new ArrayList<>(); }
        int open = 0; for (Complaint c : list) if ("open".equals(c.status)) open++;
        setBadge("complaints", open);
        if (list.isEmpty()) p.add(emptyState("megaphone", "Одоогоор гомдол ирээгүй байна."));
        JPanel g = rgrid(360, 12);
        for (Complaint c : list) {
            Card k = new Card(); k.setLayout(new BoxLayout(k, BoxLayout.Y_AXIS)); k.setBorder(new EmptyBorder(16, 16, 18, 16));
            JPanel tx = vbox(); tx.add(label(c.userName, 15f, Font.BOLD, TEXT)); tx.add(gap(2));
            tx.add(label(c.userPhone + " · " + timeAgo(c.created), 12.5f, Font.PLAIN, MUTED));
            Color sc = complaintColor(c.status);
            k.add(row(new Avatar(null, c.userName, 44, pal(c.userId)), tx, chip("open".equals(c.status) ? "Шинэ" : complaintStatus(c.status).split(" ·")[0],
                    alpha(sc, dark ? 70 : 30), dark ? mix(sc, Color.WHITE, 0.4f) : shade(sc, 0.75f))));
            k.add(gap(12));
            if (c.banReason != null) { JLabel br = label("Шалтгаан: " + c.banReason, 12.5f, Font.BOLD, MUTED); br.setIcon(new Ico("ban", 14, MUTED)); br.setIconTextGap(6); k.add(br); k.add(gap(8)); }
            Card msg = column(); msg.fill = FIELD; msg.setBorder(new EmptyBorder(12, 14, 14, 14));
            msg.add(new Wrap("«" + c.message + "»", 13.5f, Font.PLAIN, TEXT)); k.add(msg);
            if (c.reply != null) { k.add(gap(8)); k.add(new Wrap("Хариу: " + c.reply, 12.5f, Font.PLAIN, MUTED)); }
            if ("open".equals(c.status)) {
                k.add(gap(12));
                RoundButton yes = small("Бүртгэл нээх", GREEN, () -> resolveFlow(c, true)).icon("check");
                RoundButton no = small("Татгалзах", SURFACE, () -> resolveFlow(c, false)).ghost().style(SURFACE, RED).icon("x");
                k.add(grid(2, no, yes));
            }
            g.add(k);
        }
        if (!list.isEmpty()) p.add(g);
        return screen(null, page(p, 28, 22, 1080), null);
    }
    static void resolveFlow(Complaint c, boolean accept) {
        JPanel b = vbox();
        b.add(label(accept ? "Бүртгэлийг нээх үү?" : "Гомдлоос татгалзах уу?", 19f, Font.BOLD, TEXT)); b.add(gap(6));
        b.add(new Wrap(c.userName + (accept ? " дахин нэвтэрч, туршилтад хамрагдах боломжтой болно." : "-ийн бүртгэл хаалттай хэвээр үлдэнэ."), 13.5f, Font.PLAIN, MUTED));
        b.add(gap(14));
        TArea reply = new TArea("Хариу (хэрэглэгчид харагдана)", accept ? "Жишээ: Байгууллагатай тодрууллаа, уучлаарай." : "Жишээ: Байгууллага ирээгүйг баталсан.");
        b.add(reply);
        if (!dialog("Гомдол", b, accept ? "Нээх" : "Татгалзах", accept ? GREEN : RED, "Болих")) return;
        String r = blank(reply.ta.getText());
        if (db(() -> Db.resolveComplaint(c, accept, r, adminId))) { toast(accept ? "Бүртгэл нээгдлээ" : "Татгалзлаа"); adminTab = "complaints"; show("admin"); }
    }
}
