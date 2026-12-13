package ClassChucNang;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Kết nối SQL Server của dự án KNNN_CK.
 *
 * <p>Toàn bộ thông tin kết nối (server, database, tài khoản, mật khẩu) được đọc từ
 * file <b>{@code .env}</b> đặt tại thư mục gốc dự án — không còn hard-code trong mã nguồn.
 * Nhờ vậy có thể đổi môi trường (máy cá nhân, máy chấm bài...) chỉ bằng sửa {@code .env}.</p>
 *
 * <p><b>Vị trí {@code .env} được tìm theo thứ tự:</b></p>
 * <ol>
 *   <li>Cạnh thư mục {@code bin/} (thư mục gốc dự án) — ổn định nhất, không phụ thuộc working dir</li>
 *   <li>Thư mục làm việc hiện tại</li>
 *   <li>{@code C:\JavaProjectKnnn\.env} (đường dẫn tuyệt đối của dự án)</li>
 * </ol>
 *
 * <p><b>Các khóa bắt buộc trong {@code .env}:</b></p>
 * <pre>
 *   DB_URL=jdbc:sqlserver://&lt;server&gt;:&lt;port&gt;;databaseName=&lt;database&gt;;...
 *   DB_USER=&lt;user&gt;
 *   DB_PASSWORD=&lt;password&gt;
 * </pre>
 * <p>Khóa tùy chọn: {@code DB_URL_INSTANCE} (dự phòng theo instanceName).</p>
 *
 * <p><b>Tự nạp driver:</b> class này tự tìm jar {@code lib/mssql-jdbc-*.jar} nếu driver
 * không có trong classpath (Eclipse chưa refresh Build Path, chạy sai thư mục...), nên
 * chạy bằng Eclipse, {@code run.bat} hay lệnh {@code java -cp ...} đều được.</p>
 *
 * <p><b>Cách dùng (DAO):</b></p>
 * <pre>
 *   try (Connection con = ClassChuoiKetNoi.getConnection()) {
 *       // PreparedStatement / ResultSet ...
 *   }
 * </pre>
 */
public class ClassChuoiKetNoi {

    // ===== Cấu hình file .env =====
    private static final String ENV_FILE_NAME = ".env";

    // ===== Driver JDBC =====
    private static final String DRIVER_CLASS = "com.microsoft.sqlserver.jdbc.SQLServerDriver";
    private static final String JAR_PREFIX   = "mssql-jdbc";

    /** Nội dung .env đã nạp (rỗng nếu không tìm thấy file). */
    private static final Map<String, String> ENV = new HashMap<>();

    /** Đường dẫn .env đã dùng — để log / debug; {@code null} nếu không tìm thấy. */
    private static final String ENV_PATH;

    /** Chuỗi kết nối chính (đọc từ .env). Rỗng nếu chưa cấu hình. */
    private static final String CONNECTION_URL;

    /** Chuỗi kết nối dự phòng theo instanceName (đọc từ .env). */
    private static final String CONNECTION_URL_INSTANCE;

    /** Tài khoản (đọc từ .env). */
    private static final String USER_NAME;
    private static final String PASSWORD;

    /**
     * Driver tự nạp từ thư mục {@code lib/}.
     * {@code null} = driver nằm sẵn trong classpath → dùng {@link DriverManager} bình thường.
     */
    private static Driver customDriver;

    static {
        // 1) Nạp .env trước tiên
        ENV_PATH = loadEnvInto(ENV);

        CONNECTION_URL          = env("DB_URL", "");
        CONNECTION_URL_INSTANCE = env("DB_URL_INSTANCE", CONNECTION_URL);
        USER_NAME               = env("DB_USER", "");
        PASSWORD                = env("DB_PASSWORD", "");

        if (ENV_PATH == null) {
            System.err.println("[ClassChuoiKetNoi] KHÔNG tìm thấy file .env!");
            System.err.println("[ClassChuoiKetNoi] Hãy tạo file .env tại thư mục gốc dự án với nội dung:");
            System.err.println("    DB_URL=jdbc:sqlserver://<server>:<port>;databaseName=<db>;..."
                + ";encrypt=false;trustServerCertificate=true");
            System.err.println("    DB_USER=<user>");
            System.err.println("    DB_PASSWORD=<password>");
        } else if (CONNECTION_URL.isEmpty()) {
            System.err.println("[ClassChuoiKetNoi] File .env thiếu khóa DB_URL: " + ENV_PATH);
        } else {
            System.out.println("[ClassChuoiKetNoi] Đã nạp cấu hình kết nối từ: " + ENV_PATH);
        }

        // 2) Nạp driver JDBC
        if (!initDriver()) {
            System.err.println("[ClassChuoiKetNoi] Không tìm thấy driver JDBC: " + DRIVER_CLASS);
            System.err.println("[ClassChuoiKetNoi] Đảm bảo có file lib/mssql-jdbc-*.jar (đang có: "
                + new File("lib").getAbsolutePath() + ")");
            System.err.println("[ClassChuoiKetNoi] Eclipse: Project > Properties > Java Build Path > "
                + "Libraries > Add JARs > lib/mssql-jdbc-13.6.3.jre11.jar, rồi Refresh (F5).");
        }
    }

    private ClassChuoiKetNoi() {
        // Class tiện ích — không khởi tạo đối tượng
    }

    // ================================================================
    //  Đọc file .env
    // ================================================================

    /**
     * Tìm và nạp file {@code .env} vào map.
     *
     * @return đường dẫn đã nạp, hoặc {@code null} nếu không tìm thấy file nào
     */
    private static String loadEnvInto(Map<String, String> out) {
        for (File candidate : envCandidates()) {
            if (candidate == null || !candidate.isFile()) {
                continue;
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    Files.newInputStream(candidate.toPath()), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    parseEnvLine(line, out);
                }
                return candidate.getAbsolutePath();
            } catch (Exception ignored) {
                // file hỏng / không đọc được → thử ứng viên tiếp theo
            }
        }
        return null;
    }

    /** Các vị trí .env ứng viên, xếp theo độ ưu tiên. */
    private static List<File> envCandidates() {
        List<File> list = new ArrayList<>();

        // 1) bin/.. → thư mục dự án (không phụ thuộc thư mục đang chạy)
        try {
            URL loc = ClassChuoiKetNoi.class.getProtectionDomain().getCodeSource().getLocation();
            if (loc != null && "file".equalsIgnoreCase(loc.getProtocol())) {
                File classDir = new File(loc.toURI());
                File projectDir = classDir.getParentFile();
                if (projectDir != null) {
                    list.add(new File(projectDir, ENV_FILE_NAME));
                }
            }
        } catch (Exception ignored) {
            // không lấy được vị trí class → bỏ qua, thử cách khác
        }

        // 2) .env cạnh working directory hiện tại
        list.add(new File(ENV_FILE_NAME));

        // 3) đường dẫn tuyệt đối của dự án
        list.add(Paths.get("C:\\JavaProjectKnnn", ENV_FILE_NAME).toFile());

        return list;
    }

    /** Phân tích 1 dòng {@code KEY=VALUE}, bỏ qua dòng trống và chú thích {@code #}. */
    private static void parseEnvLine(String rawLine, Map<String, String> out) {
        if (rawLine == null) {
            return;
        }
        String line = rawLine.trim();
        if (line.isEmpty() || line.startsWith("#")) {
            return;
        }
        if (line.startsWith("export ")) {
            line = line.substring("export ".length()).trim();
        }
        int eq = line.indexOf('=');
        if (eq <= 0) {
            return;
        }
        String key = line.substring(0, eq).trim();
        String value = line.substring(eq + 1).trim();

        // Bỏ nháy bao ngoài: "abc" hoặc 'abc'
        if (value.length() >= 2) {
            char first = value.charAt(0);
            char last = value.charAt(value.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                value = value.substring(1, value.length() - 1);
            }
        }
        out.put(key, value);
    }

    /** Lấy giá trị trong .env, trả {@code fallback} nếu thiếu hoặc rỗng. */
    private static String env(String key, String fallback) {
        String value = ENV.get(key);
        return (value == null || value.isEmpty()) ? fallback : value;
    }

    // ================================================================
    //  Nạp driver JDBC
    // ================================================================

    /**
     * Nạp driver JDBC.
     *
     * @return {@code true} nếu đã nạp được (classpath hoặc từ thư mục lib/)
     */
    private static boolean initDriver() {
        // 1) Jar nằm sẵn trong classpath (Eclipse Build Path / run.bat / java -cp)
        try {
            Class.forName(DRIVER_CLASS);
            customDriver = null;
            return true;
        } catch (ClassNotFoundException notInClasspath) {
            // 2) Tự quét thư mục lib/ rồi nạp bằng URLClassLoader
            for (File jar : findDriverJars()) {
                try {
                    URLClassLoader loader = new URLClassLoader(
                        new URL[] { jar.toURI().toURL() }, ClassChuoiKetNoi.class.getClassLoader());
                    Class<?> clazz = Class.forName(DRIVER_CLASS, true, loader);
                    customDriver = (Driver) clazz.getDeclaredConstructor().newInstance();
                    System.out.println("[ClassChuoiKetNoi] Đã tự nạp driver JDBC từ: " + jar.getAbsolutePath());
                    return true;
                } catch (Exception ignored) {
                    // jar hỏng / không phải driver đúng → thử jar tiếp theo
                }
            }
            return false;
        }
    }

    /**
     * Tìm các jar driver trong các thư mục lib/ ứng viên:
     * lib/ cạnh thư mục chứa .class (ổn định nhất, không phụ thuộc working dir),
     * lib/ cạnh thư mục làm việc hiện tại, và đường dẫn tuyệt đối của dự án.
     */
    private static List<File> findDriverJars() {
        List<File> dirs = new ArrayList<>();

        // 1) bin/.. → thư mục dự án (không phụ thuộc thư mục đang chạy)
        try {
            URL loc = ClassChuoiKetNoi.class.getProtectionDomain().getCodeSource().getLocation();
            if (loc != null && "file".equalsIgnoreCase(loc.getProtocol())) {
                File classDir = new File(loc.toURI());
                File projectDir = classDir.getParentFile();
                if (projectDir != null) {
                    dirs.add(new File(projectDir, "lib"));
                }
            }
        } catch (Exception ignored) {
            // không lấy được vị trí class → bỏ qua, thử cách khác
        }

        // 2) lib/ cạnh working directory hiện tại
        dirs.add(new File("lib"));

        // 3) đường dẫn tuyệt đối của dự án (cùng phong cách hardcode ảnh banner)
        dirs.add(new File("C:\\JavaProjectKnnn\\lib"));

        List<File> jars = new ArrayList<>();
        for (File dir : dirs) {
            File[] list = dir.listFiles((d, name) ->
                name.toLowerCase().startsWith(JAR_PREFIX) && name.toLowerCase().endsWith(".jar"));
            if (list != null) {
                for (File jar : list) {
                    if (!jars.contains(jar)) {
                        jars.add(jar);
                    }
                }
            }
        }
        return jars;
    }

    // ================================================================
    //  Kết nối
    // ================================================================

    /**
     * Trả về {@link Connection} mới tới database cấu hình trong {@code .env}.
     *
     * <p>Thử kết nối theo {@code DB_URL} trước; nếu thất bại sẽ tự thử lại theo
     * {@code DB_URL_INSTANCE} (nếu có, cần SQL Browser Service).</p>
     *
     * @throws SQLException nếu cả 2 cách đều không kết nối được (sai server, sai mật khẩu,
     *                      SQL Server chưa bật Mixed Mode, firewall...) hoặc chưa cấu hình .env
     */
    public static Connection getConnection() throws SQLException {
        if (CONNECTION_URL.isEmpty()) {
            throw new SQLException(
                "Chưa cấu hình chuỗi kết nối. Tạo file .env ở thư mục gốc dự án với DB_URL, DB_USER, DB_PASSWORD"
                + (ENV_PATH == null ? " (hiện không tìm thấy .env)" : " (đang dùng: " + ENV_PATH + ")"));
        }

        // Cách 1: driver do class này tự nạp từ lib/ → gọi thẳng Driver.connect()
        if (customDriver != null) {
            Properties props = new Properties();
            props.setProperty("user", USER_NAME);
            props.setProperty("password", PASSWORD);

            Connection con = customDriver.connect(CONNECTION_URL, props);
            if (con != null) {
                return con;
            }
            if (CONNECTION_URL_INSTANCE != null && !CONNECTION_URL_INSTANCE.isEmpty()) {
                con = customDriver.connect(CONNECTION_URL_INSTANCE, props);
                if (con != null) {
                    return con;
                }
            }
            throw new SQLException("Driver không hỗ trợ URL kết nối: " + CONNECTION_URL);
        }

        // Cách 2: driver nằm trong classpath → dùng DriverManager
        SQLException portFailed;
        try {
            return DriverManager.getConnection(CONNECTION_URL, USER_NAME, PASSWORD);
        } catch (SQLException e) {
            portFailed = e;
        }
        if (CONNECTION_URL_INSTANCE != null && !CONNECTION_URL_INSTANCE.isEmpty()) {
            try {
                return DriverManager.getConnection(CONNECTION_URL_INSTANCE, USER_NAME, PASSWORD);
            } catch (SQLException e) {
                // ném lại lỗi của cách kết nối chính (port 1433)
            }
        }
        throw portFailed;
    }

    /** Lấy chuỗi kết nối đang dùng (ghi log / debug). */
    public static String getConnectionString() {
        return CONNECTION_URL;
    }

    /** Đường dẫn file .env đã nạp, {@code null} nếu không tìm thấy. */
    public static String getEnvPath() {
        return ENV_PATH;
    }

    /**
     * Kiểm tra kết nối nhanh: mở connection → {@code SELECT 1} → in trạng thái.
     *
     * @return {@code true} nếu kết nối thành công
     */
    public static boolean testConnection() {
        try (Connection con = getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT 1")) {

            if (rs.next()) {
                System.out.println("[ClassChuoiKetNoi] KẾT NỐI THÀNH CÔNG!");
                System.out.println("  - Database: " + con.getCatalog());
                System.out.println("  - URL     : " + CONNECTION_URL);
                System.out.println("  - .env    : " + ENV_PATH);
                return true;
            }
            return false;

        } catch (SQLException e) {
            System.err.println("[ClassChuoiKetNoi] KẾT NỐI THẤT BẠI: " + e.getMessage());
            return false;
        }
    }

    /**
     * Đóng an toàn nhiều resource JDBC (Connection, Statement, ResultSet...),
     * bỏ qua lỗi đóng để không làm mất lỗi gốc đang xử lý.
     */
    public static void close(AutoCloseable... resources) {
        if (resources == null) return;
        for (AutoCloseable r : resources) {
            if (r != null) {
                try {
                    r.close();
                } catch (Exception ex) {
                    // bỏ qua — lỗi đóng không quan trọng bằng lỗi nghiệp vụ
                }
            }
        }
    }

    /** Chạy thử kết nối: {@code java -cp bin ClassChucNang.ClassChuoiKetNoi} (tự nạp jar từ lib/) */
    public static void main(String[] args) {
        boolean ok = testConnection();
        System.exit(ok ? 0 : 1);
    }
}
