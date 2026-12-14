package Admin;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Frame;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.border.Border;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JToggleButton;
import javax.swing.JTextField;
import javax.swing.JWindow;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;

import ClassChucNang.ClassChuoiKetNoi;

/**
 * FORM QUẢN LÝ NHÂN VIÊN & PHÂN QUYỀN (Admin).
 *
 * <p>Chuyển thể từ mẫu HTML <i>"Bản xem trước Desktop App — Quản Lý Nhân Viên
 * & Phân Quyền"</i>: 4 thẻ thống kê, thanh tab vai trò, tìm kiếm + lọc trạng
 * thái, thanh công cụ, thanh chọn hàng loạt, lộ mật khẩu, hộp thoại chi tiết /
 * thêm–sửa, xác nhận kiểu cảnh báo, toast nhận xét và phím tắt F2/F3/F5.</p>
 *
 * <p><b>CSDL thật:</b> đọc/ghi {@code TaiKhoanNV}; quyền Admin đọc/ghi
 * {@code TaiKhoanAD} (bản ghi tồn tại ⇔ người đó là quản trị viên).</p>
 *
 * <p><b>Bảng màu (Moonlight Design System):</b> thẻ {@code #F7F4EA}, xen kẽ
 * {@code #E5DEC9}, viền {@code #D5CEBC}, rose cho nút Xóa.</p>
 */
public class QuanLyNhanVien extends JPanel {

    // ===== Bảng màu Moonlight =====
    private static final Color MOONLIGHT  = Color.decode("#F0ECDD");
    private static final Color FROST_BLUE = Color.decode("#8BA3C5");
    private static final Color STEEL      = Color.decode("#495B7D");
    private static final Color STORM      = Color.decode("#23354D");
    private static final Color OXFORD     = Color.decode("#02122F");
    private static final Color CARD       = Color.decode("#F7F4EA");   // nền thẻ / dòng lẻ
    private static final Color CARD_ALT   = Color.decode("#E5DEC9");   // dòng chẵn
    private static final Color LINE       = Color.decode("#D5CEBC");   // viền mềm
    private static final Color ROSE       = Color.decode("#C05B57");   // nút Xóa / cảnh báo
    private static final Color ROSE_SOFT  = Color.decode("#F3DEDB");
    private static final Color GOLD       = Color.decode("#D4A75F");   // badge Admin
    private static final Color GREEN      = Color.decode("#5C8A6B");   // badge đang làm
    private static final Color GREEN_SOFT = Color.decode("#DFEAE0");
    private static final Color GREY_SOFT  = Color.decode("#E3E0D6");
    private static final Color WHITE      = Color.decode("#FFFFFF");
    private static final Color ICE        = Color.decode("#E8EEF6");   // nền thẻ "Quyền mở rộng"
    private static final Color ROSE_LINE  = Color.decode("#BE123C");   // viền nút Xóa (rose-700)

    // ===== Cấu hình bảng =====
    private static final int PAGE_SIZE   = 8;      // số dòng / trang
    private static final int ROW_HEIGHT  = 68;
    private static final int AVATAR_SIZE = 36;

    // ===== Chiều rộng cột (dùng chung cho header + dòng) =====
    // Đã tính bằng đo chữ thật: cột Nhân sự chứa sub dài 194px, cột Lương chứa
    // tiêu đề "MỨC LƯƠNG & TRẠNG THÁI ↕" 170px — thiếu là bị cắt chữ.
    private static final int[] COL_W = { 44, 264, 196, 140, 194, 200, 256 };
    /** Vạch trạng thái bên trái dòng (4px) — header có spacer cùng khổ để cột thẳng hàng. */
    private static final int STRIPE_W = 4;
    private static final int COL_SUM = COL_W[0] + COL_W[1] + COL_W[2] + COL_W[3]
                                     + COL_W[4] + COL_W[5] + COL_W[6];
    private static final int ROW_SUM = STRIPE_W + COL_SUM;
    private static final String[] COL_TITLE = {
        "", "NHÂN SỰ", "TÀI KHOẢN & MẬT KHẨU", "LIÊN HỆ & CA TRỰC",
        "MỨC LƯƠNG & TRẠNG THÁI", "VAI TRÒ & QUYỀN MỞ RỘNG", "THAO TÁC"
    };
    /** Cột sắp xếp được: Nhân sự (1), Tài khoản (2), Lương (4). */
    private static final boolean[] COL_SORTABLE = { false, true, true, false, true, false, false };

    // ===== Dữ liệu =====
    private final List<NhanVien> allRows = new ArrayList<>();
    private List<NhanVien> viewRows = new ArrayList<>();
    private final Set<String> selected = new LinkedHashSet<>();

    // ===== Bộ lọc / sắp xếp / phân trang =====
    /** Tab vai trò đang mở: ALL | ADMIN | EXT (quyền mở rộng) | STAFF (nhân viên thường). */
    private String roleFilter   = "ALL";
    private String statusFilter = "ALL";   // ALL | ACTIVE | PAUSE | LEFT
    private String keyword      = "";
    private int sortCol = 1;
    private boolean sortAsc = true;
    private int page = 0;
    private boolean showAllPasswords = false;
    private final Set<String> revealed = new LinkedHashSet<>();
    /** Dòng đang chọn làm "dòng hoạt động" (dùng cho 5 nút toolbar). */
    private String activeRowMaNV;

    // ===== Thành phần giao diện =====
    private JPanel rowsPanel;
    private JPanel bulkBar;
    private JLabel bulkLabel;
    private JLabel statTotalVal, statTotalBarTxt;
    private JLabel statActiveVal, statActiveBarTxt;
    private JLabel statExtVal, statExtBarTxt;
    private JLabel statAdminVal, statAdminBarTxt;
    private JProgressBar barTotal, barActive, barExt, barAdmin;
    private JTextField txtSearch;
    private JComboBox<String> cboStatus;
    private JToggleButton btnShowAllPwd;
    private JButton lblPager;
    private JLabel lblStatus, lblSelectedCount, lblCount, lblTip;
    private final List<JTab> tabs = new ArrayList<>();
    private String lastMessage = "Sẵn sàng";

    /** Người đăng nhập hiện tại (để ghi log / hiển thị ở trạng thái). */
    private final String adminUser;

    /** Gọi khi bấm ✕ / Esc — form lồng trong Trang Chủ Admin nên chỉ cần chuyển view. */
    private Runnable onClose;

    // ===================================================================
    //  MÔ HÌNH DỮ LIỆU
    // ===================================================================

    /** Một nhân viên + cờ có phải Admin hay không. */
    public static final class NhanVien {
        public String maNV, tenDangNhap, matKhau, hoTen, gioiTinh, sdt;
        public String caTruc, tinhTrang, hinhAnh, maAdmin;
        public int quyenNV;
        /** Mã nhà phát hành liên kết (0 = chưa có / không phải Admin). */
        public long luong;
        public double heSoLuong = 1.0;
        public boolean admin;

        public String vaiTro() {
            return admin ? "Quản trị viên" : "Nhân viên";
        }

        /** Quyền chức năng mở rộng = cột {@code QuyenNV} >= 2 (ngoài quyền Admin). */
        public boolean quyenMoRong() {
            return quyenNV >= 2;
        }

        /** Ảnh đại diện: chữ cái đầu của họ tên (viền tròn). */
        public String initials() {
            String name = (hoTen == null || hoTen.trim().isEmpty()) ? tenDangNhap : hoTen.trim();
            String[] parts = name.split("\\s+");
            StringBuilder sb = new StringBuilder();
            for (String p : parts) {
                if (!p.isEmpty()) {
                    sb.append(Character.toUpperCase(p.charAt(0)));
                    if (sb.length() >= 2) break;
                }
            }
            return sb.length() == 0 ? "?" : sb.toString();
        }

        public boolean dangLam() {
            return tinhTrang != null && tinhTrang.toLowerCase(Locale.ROOT).contains("đang");
        }

        public String tinhTrangSafe() {
            return tinhTrang == null ? "" : tinhTrang;
        }
    }

    // ===================================================================
    //  KHỞI TẠO
    // ===================================================================

    public QuanLyNhanVien() {
        this("admin");
    }

    public QuanLyNhanVien(String adminUser) {
        this.adminUser = (adminUser == null || adminUser.trim().isEmpty()) ? "admin" : adminUser.trim();

        setBackground(MOONLIGHT);
        setLayout(new BorderLayout());

        buildUi();
        bindShortcuts();
        reload("Mở form");
    }

    /** Gắn hành động khi người dùng bấm ✕ / Esc (form lồng trong Trang Chủ Admin). */
    public void setOnClose(Runnable onClose) {
        this.onClose = onClose;
    }

    /** Frame chứa form này — dùng làm owner cho hộp thoại con. */
    private Frame ownerFrame() {
        Window w = SwingUtilities.getWindowAncestor(this);
        return (w instanceof Frame) ? (Frame) w : null;
    }

    /** Entry point thật của app là {@link TrangChu.TrangChu} — chạy lớp này cũng mở TrangChu
     *  để không vào thẳng form quản trị khi chưa đăng nhập. */
    public static void main(String[] args) {
        TrangChu.TrangChu.main(new String[0]);
    }

    // ===================================================================
    //  TRUY VẤN CSDL  (TaiKhoanNV + TaiKhoanAD)
    // ===================================================================

    private static final String SQL_LIST =
        "SELECT nv.MaNV, nv.TenDangNhap, nv.MatKhau, nv.HoTenNV, nv.GioiTinhNV, nv.SDTNV, "
      + "nv.QuyenNV, nv.LuongNV, nv.HeSoLuong, nv.CaTrucNV, nv.TinhTrangNV, nv.HinhAnhNV, "
      + "ad.MaAdmin "
      + "FROM dbo.TaiKhoanNV nv "
      + "LEFT JOIN dbo.TaiKhoanAD ad ON ad.MaNV = nv.MaNV "
      + "ORDER BY nv.MaNV";

    /** Nạp toàn bộ danh sách nhân viên (+cờ Admin) từ CSDL. */
    private List<NhanVien> loadAll() {
        List<NhanVien> list = new ArrayList<>();
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_LIST);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                NhanVien nv = new NhanVien();
                nv.maNV      = rs.getString("MaNV");
                nv.tenDangNhap = rs.getString("TenDangNhap");
                nv.matKhau   = rs.getString("MatKhau");
                nv.hoTen     = rs.getString("HoTenNV");
                nv.gioiTinh  = rs.getString("GioiTinhNV");
                nv.sdt       = rs.getString("SDTNV");
                nv.quyenNV   = rs.getInt("QuyenNV");
                nv.luong     = rs.getBigDecimal("LuongNV") == null ? 0L
                             : rs.getBigDecimal("LuongNV").longValue();
                nv.heSoLuong = rs.getBigDecimal("HeSoLuong") == null ? 1.0
                             : rs.getBigDecimal("HeSoLuong").doubleValue();
                nv.caTruc    = rs.getString("CaTrucNV");
                nv.tinhTrang = rs.getString("TinhTrangNV");
                nv.hinhAnh   = rs.getString("HinhAnhNV");
                nv.maAdmin   = rs.getString("MaAdmin");
                nv.admin     = nv.maAdmin != null && !nv.maAdmin.trim().isEmpty();
                list.add(nv);
            }
        } catch (SQLException ex) {
            System.err.println("[QuanLyNhanVien] Lỗi đọc TaiKhoanNV: " + ex.getMessage());
        }
        return list;
    }

    /** Mã nhân viên kế tiếp theo mẫu {@code NVxx}. */
    private String nextMaNV() throws SQLException {
        String sql = "SELECT MAX(CAST(SUBSTRING(MaNV, 3, 10) AS INT)) FROM dbo.TaiKhoanNV "
                   + "WHERE MaNV LIKE 'NV%' AND ISNUMERIC(SUBSTRING(MaNV, 3, 10)) = 1";
        int max = 0;
        try (Connection con = ClassChuoiKetNoi.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) max = rs.getInt(1);
        }
        return String.format("NV%02d", max + 1);
    }

    /** Mã Admin kế tiếp theo mẫu {@code ADxx}. */
    private String nextMaAdmin() throws SQLException {
        String sql = "SELECT MAX(CAST(SUBSTRING(MaAdmin, 3, 10) AS INT)) FROM dbo.TaiKhoanAD "
                   + "WHERE MaAdmin LIKE 'AD%' AND ISNUMERIC(SUBSTRING(MaAdmin, 3, 10)) = 1";
        int max = 0;
        try (Connection con = ClassChuoiKetNoi.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) max = rs.getInt(1);
        }
        return String.format("AD%02d", max + 1);
    }

    /** Mã nhà phát hành mặc định khi cấp quyền Admin (bản ghi đang có, không có thì lấy đầu bảng). */
    private String insertNhanVien(NhanVien nv) throws SQLException {
        String ma = nextMaNV();
        String sql = "INSERT INTO dbo.TaiKhoanNV "
                   + "(MaNV, TenDangNhap, MatKhau, HoTenNV, GioiTinhNV, SDTNV, QuyenNV, LuongNV, HeSoLuong, CaTrucNV, TinhTrangNV, HinhAnhNV) "
                   + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, ma);
            ps.setString(2, nv.tenDangNhap);
            ps.setString(3, nv.matKhau);
            ps.setString(4, nv.hoTen);
            ps.setString(5, nv.gioiTinh);
            ps.setString(6, nv.sdt);
            ps.setInt(7, nv.quyenNV);
            ps.setBigDecimal(8, java.math.BigDecimal.valueOf(nv.luong));
            ps.setBigDecimal(9, java.math.BigDecimal.valueOf(nv.heSoLuong));
            ps.setString(10, nv.caTruc);
            ps.setString(11, nv.tinhTrang);
            ps.setString(12, nv.hinhAnh);
            ps.executeUpdate();
        }
        if (nv.admin) capQuyenAdmin(ma);
        return ma;
    }

    private void updateNhanVien(NhanVien nv) throws SQLException {
        String sql = "UPDATE dbo.TaiKhoanNV SET TenDangNhap=?, HoTenNV=?, GioiTinhNV=?, SDTNV=?, "
                   + "QuyenNV=?, LuongNV=?, HeSoLuong=?, CaTrucNV=?, TinhTrangNV=?, HinhAnhNV=? WHERE MaNV=?";
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, nv.tenDangNhap);
            ps.setString(2, nv.hoTen);
            ps.setString(3, nv.gioiTinh);
            ps.setString(4, nv.sdt);
            ps.setInt(5, nv.quyenNV);
            ps.setBigDecimal(6, java.math.BigDecimal.valueOf(nv.luong));
            ps.setBigDecimal(7, java.math.BigDecimal.valueOf(nv.heSoLuong));
            ps.setString(8, nv.caTruc);
            ps.setString(9, nv.tinhTrang);
            ps.setString(10, nv.hinhAnh);
            ps.setString(11, nv.maNV);
            ps.executeUpdate();
        }
        boolean inAdm = isAdmInDb(nv.maNV);
        if (nv.admin && !inAdm) capQuyenAdmin(nv.maNV);
        if (!nv.admin && inAdm) thuHoiQuyenAdmin(nv.maNV);
    }

    private void updateMatKhau(String maNV, String matKhau) throws SQLException {
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE dbo.TaiKhoanNV SET MatKhau=? WHERE MaNV=?")) {
            ps.setString(1, matKhau);
            ps.setString(2, maNV);
            ps.executeUpdate();
        }
    }

    private void capQuyenAdmin(String maNV) throws SQLException {
        String sql = "INSERT INTO dbo.TaiKhoanAD "
                   + "(MaAdmin, TenDangNhap, MatKhau, HoTen, GioiTinh, "
                   + "SDT, [Quyen], Luong, CaTruc, TinhTrang, HinhAnh, MaNV) "
                   + "SELECT ?, TenDangNhap, MatKhau, HoTenNV, GioiTinhNV, "
                   + "SDTNV, 1, LuongNV, CaTrucNV, TinhTrangNV, HinhAnhNV, MaNV "
                   + "FROM dbo.TaiKhoanNV WHERE MaNV=?";
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, nextMaAdmin());
            ps.setString(2, maNV);
            ps.executeUpdate();
        }
    }

    private void thuHoiQuyenAdmin(String maNV) throws SQLException {
        // Phải gỡ tham chiếu DangKyLichTruc.MaAdminDuyet trước khi xóa TaiKhoanAD,
        // nếu không sẽ vi phạm FK_DangKyLichTruc_TaiKhoanAD.
        try (Connection con = ClassChuoiKetNoi.getConnection()) {
            boolean auto = con.getAutoCommit();
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE dbo.DangKyLichTruc SET MaAdminDuyet=NULL "
                      + "WHERE MaAdminDuyet IN (SELECT MaAdmin FROM dbo.TaiKhoanAD WHERE MaNV=?)")) {
                    ps.setString(1, maNV);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "DELETE FROM dbo.TaiKhoanAD WHERE MaNV=?")) {
                    ps.setString(1, maNV);
                    ps.executeUpdate();
                }
                con.commit();
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(auto);
            }
        }
    }

    private boolean isAdmInDb(String maNV) throws SQLException {
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement(
                 "SELECT 1 FROM dbo.TaiKhoanAD WHERE MaNV=?")) {
            ps.setString(1, maNV);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Xóa nhân viên: gỡ quyền Admin trước rồi mới xóa dòng. Nếu còn khóa ngoại
     * tham chiếu (lịch trực, phiếu điều chuyển…) sẽ ném {@link SQLException}
     * kèm nội dung để form hiển thị cho người dùng.
     */
    private void deleteNhanVien(String maNV) throws SQLException {
        try (Connection con = ClassChuoiKetNoi.getConnection()) {
            try {
                con.setAutoCommit(false);
                try (PreparedStatement ps1 = con.prepareStatement(
                        "DELETE FROM dbo.TaiKhoanAD WHERE MaNV=?")) {
                    ps1.setString(1, maNV);
                    ps1.executeUpdate();
                }
                try (PreparedStatement ps2 = con.prepareStatement(
                        "DELETE FROM dbo.TaiKhoanNV WHERE MaNV=?")) {
                    ps2.setString(1, maNV);
                    int n = ps2.executeUpdate();
                    if (n == 0) {
                        con.rollback();
                        throw new SQLException("Không tìm thấy nhân viên " + maNV + " để xóa.");
                    }
                }
                con.commit();
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    // ===================================================================
    //  XÂY DỰNG GIAO DIỆN
    // ===================================================================

    private void buildUi() {
        setBackground(MOONLIGHT);
        setLayout(new BorderLayout());

        // ---- Khung cửa sổ desktop: title bar + menu bar ----
        JPanel chrome = new JPanel(new BorderLayout());
        chrome.setOpaque(false);

        JPanel bars = new JPanel();
        bars.setOpaque(false);
        bars.setLayout(new BoxLayout(bars, BoxLayout.Y_AXIS));
        bars.add(buildTitleBar());
        bars.add(buildMenuBar());
        chrome.add(bars, BorderLayout.NORTH);

        // ---- Thân chính: nội dung Moonlight ----
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(MOONLIGHT);
        root.setBorder(BorderFactory.createEmptyBorder(14, 20, 10, 20));
        chrome.add(root, BorderLayout.CENTER);

        add(chrome, BorderLayout.CENTER);

        // ---- NORTH của root: tiêu đề + thống kê + bộ lọc + công cụ ----
        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));

        head.add(buildPageHeader());
        head.add(Box.createVerticalStrut(12));
        head.add(buildStatsRow());
        head.add(Box.createVerticalStrut(12));
        head.add(buildFilterBar());
        head.add(Box.createVerticalStrut(16));
        head.add(buildToolbar());
        head.add(Box.createVerticalStrut(14));

        root.add(head, BorderLayout.NORTH);

        // ---- CENTER: bảng (bulk bar + cuộn ngang chung cho header & dòng) ----
        JPanel tableCard = new JPanel(new BorderLayout());
        tableCard.setBackground(CARD);
        tableCard.setBorder(BorderFactory.createLineBorder(LINE, 1));

        JPanel tableTop = new JPanel();
        tableTop.setOpaque(false);
        tableTop.setLayout(new BoxLayout(tableTop, BoxLayout.Y_AXIS));
        bulkBar = buildBulkBar();
        bulkBar.setVisible(false);
        tableTop.add(bulkBar);
        tableCard.add(tableTop, BorderLayout.NORTH);

        // Panel cột: header + các dòng nằm chung 1 khung cuộn → cuộn ngang khớp nhau
        JPanel colPanel = new JPanel();
        colPanel.setOpaque(true);
        colPanel.setBackground(CARD);
        colPanel.setLayout(new BoxLayout(colPanel, BoxLayout.Y_AXIS));
        colPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        colPanel.add(buildTableHeader());

        rowsPanel = new JPanel();
        rowsPanel.setOpaque(true);
        rowsPanel.setBackground(CARD);
        rowsPanel.setLayout(new BoxLayout(rowsPanel, BoxLayout.Y_AXIS));
        rowsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        colPanel.add(rowsPanel);

        JScrollPane scroll = new JScrollPane(colPanel);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getVerticalScrollBar().setBackground(MOONLIGHT);
        scroll.getHorizontalScrollBar().setUnitIncrement(16);
        scroll.setBackground(CARD);
        tableCard.add(scroll, BorderLayout.CENTER);

        tableCard.add(buildPagerRow(), BorderLayout.SOUTH);
        root.add(tableCard, BorderLayout.CENTER);

        // ---- SOUTH: status bar màu Oxford Blue ----
        add(buildStatusBar(), BorderLayout.SOUTH);
    }

    /** Thanh tiêu đề cửa sổ desktop (Oxford Blue): logo + tên app + nút ― □ ✕. */
    private JPanel buildTitleBar() {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(true);
        p.setBackground(OXFORD);
        p.setPreferredSize(new Dimension(0, 34));
        p.setMinimumSize(new Dimension(0, 34));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        p.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, STORM));
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, STORM),
            BorderFactory.createEmptyBorder(0, 20, 0, 20)));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.X_AXIS));

        JLabel logo = new JLabel("TS") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(STORM);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g2.setColor(new Color(139, 163, 197, 140));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 6, 6);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        logo.setOpaque(false);
        logo.setHorizontalAlignment(SwingConstants.CENTER);
        logo.setForeground(FROST_BLUE);
        logo.setFont(new Font("SansSerif", Font.BOLD, 9));
        logo.setPreferredSize(new Dimension(20, 20));
        logo.setMaximumSize(new Dimension(20, 20));

        JLabel app = new JLabel("  TECHSHOP ERP — Quản Lý Nhân Viên & Phân Quyền Hệ Thống");
        app.setForeground(MOONLIGHT);
        app.setFont(new Font("SansSerif", Font.BOLD, 12));

        JLabel chip = new JLabel(" Desktop App Preview ");
        chip.setOpaque(true);
        chip.setBackground(STORM);
        chip.setForeground(FROST_BLUE);
        chip.setFont(new Font("SansSerif", Font.PLAIN, 10));
        chip.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
        chip.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(139, 163, 197, 70), 1),
            BorderFactory.createEmptyBorder(2, 8, 2, 8)));

        left.add(logo);
        left.add(app);
        left.add(Box.createHorizontalStrut(10));
        left.add(chip);
        p.add(left, BorderLayout.WEST);

        JPanel ctrls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 3, 0));
        ctrls.setOpaque(false);
        ctrls.add(winButton("✕", true, e -> closeView()));
        p.add(ctrls, BorderLayout.EAST);
        return p;
    }

    /** Đóng khung nhúng: quay về Trang chủ Admin (nếu có gắn callback). */
    private void closeView() {
        if (onClose != null) onClose.run();
    }

    private JButton winButton(String text, boolean danger, java.awt.event.ActionListener act) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setBackground(OXFORD);
        b.setForeground(FROST_BLUE);
        b.setFont(new Font("SansSerif", Font.PLAIN, 11));
        b.setPreferredSize(new Dimension(30, 24));
        b.setBorder(BorderFactory.createEmptyBorder());
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                b.setBackground(danger ? Color.decode("#8E2F33") : STORM);
                b.setForeground(MOONLIGHT);
            }
            @Override public void mouseExited(MouseEvent e) {
                b.setBackground(OXFORD);
                b.setForeground(FROST_BLUE);
            }
        });
        b.addActionListener(act);
        return b;
    }

    /** Thanh menu (Storm): 3 nút phím tắt + phiên quản trị bên phải. */
    private JPanel buildMenuBar() {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(true);
        p.setBackground(STORM);
        p.setPreferredSize(new Dimension(0, 34));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, OXFORD),
            BorderFactory.createEmptyBorder(3, 20, 3, 20)));

        JPanel items = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        items.setOpaque(false);
        items.add(menuItem("Thêm nhân viên (F2)", e -> openEditor(null)));
        items.add(menuItem("Ẩn/Hiện mật khẩu (F3)", e -> btnShowAllPwd.doClick()));
        items.add(menuItem("Làm mới dữ liệu (F5)", e -> reload("menu")));
        p.add(items, BorderLayout.WEST);

        JPanel who = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        who.setOpaque(false);
        JLabel lbl = new JLabel("Phiên quản trị:");
        lbl.setForeground(FROST_BLUE);
        lbl.setFont(new Font("SansSerif", Font.PLAIN, 11));
        JLabel name = new JLabel(displayAdminName());
        name.setForeground(MOONLIGHT);
        name.setFont(new Font("SansSerif", Font.BOLD, 11));
        who.add(lbl);
        who.add(name);
        p.add(who, BorderLayout.EAST);
        return p;
    }

    private JButton menuItem(String text, java.awt.event.ActionListener act) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setBackground(new Color(16, 33, 62));
        b.setForeground(MOONLIGHT);
        b.setFont(new Font("SansSerif", Font.PLAIN, 11));
        b.setPreferredSize(new Dimension(172, 24));
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(139, 163, 197, 90), 1),
            BorderFactory.createEmptyBorder(2, 6, 2, 6)));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.addActionListener(act);
        return b;
    }

    /** Tên hiển thị của Admin đang dùng (đọc từ CSDL nếu tra được). */
    private String displayAdminName() {
        for (NhanVien nv : allRows) {
            if (nv.admin && nv.tenDangNhap != null && nv.tenDangNhap.equals(adminUser)) {
                return safe(nv.hoTen) + " (" + nv.maAdmin + ")";
            }
        }
        return adminUser;
    }

    /** Tiêu đề trang + 2 nút chính bên phải (Hiện mật khẩu / Thêm nhân viên). */
    private JPanel buildPageHeader() {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBackground(MOONLIGHT);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));

        JLabel h1 = new JLabel("Quản lý nhân viên & phân quyền");
        h1.setFont(new Font("SansSerif", Font.BOLD, 24));
        h1.setForeground(OXFORD);
        titles.add(h1);

        JLabel h2 = new JLabel("Theo dõi nhân sự, phân quyền quản trị và trạng thái tài khoản — dữ liệu đọc trực tiếp từ hệ thống.");
        h2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        h2.setForeground(STEEL);
        titles.add(Box.createVerticalStrut(4));
        titles.add(h2);

        p.add(titles, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        btnShowAllPwd = new JToggleButton(showAllPwdIcon(14, STEEL));
        btnShowAllPwd.setText("Hiện tất cả mật khẩu");
        btnShowAllPwd.setIconTextGap(7);
        btnShowAllPwd.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnShowAllPwd.setForeground(STORM);
        btnShowAllPwd.setBackground(GREY_SOFT);
        btnShowAllPwd.setFocusPainted(false);
        btnShowAllPwd.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnShowAllPwd.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(LINE, 1), BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        btnShowAllPwd.setToolTipText("Bật/tắt hiển thị mật khẩu của toàn bộ dòng (F4)");
        btnShowAllPwd.addActionListener(e -> {
            showAllPasswords = btnShowAllPwd.isSelected();
            revealed.clear();
            renderRows();
            setStatus(showAllPasswords
                ? "Đang hiển thị toàn bộ mật khẩu"
                : "Đã ẩn mật khẩu");
        });

        JButton btnAdd = makePrimaryButton("+ Thêm nhân viên");
        btnAdd.addActionListener(e -> openEditor(null));

        actions.add(btnShowAllPwd);
        actions.add(btnAdd);
        p.add(actions, BorderLayout.EAST);

        return p;
    }

    /** 4 thẻ thống kê — bám sát mẫu: thẻ đậm gradient, 3 thẻ sáng viền nhấn màu. */
    private JPanel buildStatsRow() {
        JPanel row = new JPanel(new GridLayout(1, 4, 14, 0));
        row.setOpaque(false);

        statTotalVal = new JLabel("0");
        statTotalBarTxt = new JLabel("0 đ");
        barTotal = new JProgressBar(0, 100);

        statActiveVal = new JLabel("0");
        statActiveBarTxt = new JLabel("0%");
        barActive = new JProgressBar(0, 100);

        statExtVal = new JLabel("0");
        statExtBarTxt = new JLabel("0%");
        barExt = new JProgressBar(0, 100);

        statAdminVal = new JLabel("0");
        statAdminBarTxt = new JLabel("0%");
        barAdmin = new JProgressBar(0, 100);

        // 1 — Tổng nhân sự: nền gradient Storm → Oxford, badge Frost
        row.add(statCard("Tổng nhân sự", statTotalVal, "Toàn hệ thống",
                FROST_BLUE, OXFORD, OXFORD, true, false,
                FROST_BLUE, MOONLIGHT, statTotalBarTxt, "Tổng quỹ lương:",
                barTotal, STORM, new Color(240, 236, 221, 38), FROST_BLUE, null));

        // 2 — Đang làm việc: nền trắng, viền nhấn Frost Blue, badge xanh nhạt
        row.add(statCard("Đang làm việc", statActiveVal, "Hoạt động",
                ICE, OXFORD, WHITE, false, true,
                STEEL, OXFORD, statActiveBarTxt, "Tỉ trọng hoạt động:",
                barActive, WHITE, GREY_SOFT, STEEL, FROST_BLUE));

        // 3 — Quyền chức năng mở rộng: nền Ice Blue, viền nhấn Steel
        row.add(statCard("Quyền chức năng mở rộng", statExtVal, "Ủy quyền",
                WHITE, STORM, ICE, false, true,
                STORM, OXFORD, statExtBarTxt, "Tỉ trọng ủy quyền:",
                barExt, WHITE, STORM, STORM, STEEL));

        // 4 — Quản trị viên: nền trắng, viền nhấn Oxford Blue, badge tối
        row.add(statCard("Quản trị viên (Admin)", statAdminVal, "Quản trị",
                OXFORD, MOONLIGHT, WHITE, false, true,
                STEEL, OXFORD, statAdminBarTxt, "Tỉ trọng quản trị:",
                barAdmin, WHITE, OXFORD, OXFORD, STEEL));
        return row;
    }

    /**
     * Dựng một thẻ thống kê: {@code head} (tiêu đề + giá trị + badge),
     * chân có dòng chỉ số + vạch tỉ trọng.
     *
     * @param dark true = thẻ nền gradient Storm → Oxford (không có viền nhấn trên)
     */
    private JPanel statCard(String title, JLabel value, String badgeText,
                            Color badgeBg, Color badgeFg, Color cardBg, boolean dark, boolean useAccent,
                            Color labelColor, Color valueColor,
                            JLabel footValue, String footLabel,
                            JProgressBar bar, Color track, Color barFill,
                            Color accentSide, Color accentTop) {

        JPanel c = new JPanel(new BorderLayout(0, 8)) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (dark) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setPaint(new GradientPaint(0, 0, STORM, getWidth(), getHeight(), OXFORD));
                    g2.fillRect(0, 0, getWidth(), getHeight());
                    g2.dispose();
                }
            }
        };
        c.setOpaque(true);
        c.setBackground(dark ? STORM : cardBg);
        c.setBorder(dark
            ? BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(OXFORD, 1),
                BorderFactory.createEmptyBorder(14, 14, 13, 14))
            : accentBorder(useAccent ? accentTop : accentSide, accentSide, useAccent));

        // --- hàng trên: tiêu đề + giá trị (trái) / badge (phải) ---
        JPanel top = new JPanel(new BorderLayout(6, 0));
        top.setOpaque(dark ? false : true);
        if (!dark) top.setBackground(cardBg);

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));

        JLabel lbl = new JLabel(title);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        lbl.setForeground(labelColor);
        value.setFont(new Font("SansSerif", Font.BOLD, 26));
        value.setForeground(valueColor);
        left.add(lbl);
        left.add(Box.createVerticalStrut(2));
        left.add(value);
        top.add(left, BorderLayout.WEST);

        JLabel pill = new JLabel(" " + badgeText + " ", SwingConstants.CENTER);
        pill.setOpaque(true);
        pill.setBackground(badgeBg);
        pill.setForeground(badgeFg);
        pill.setFont(new Font("SansSerif", Font.BOLD, 10));
        pill.setPreferredSize(new Dimension(96, 22));
        pill.setMaximumSize(new Dimension(96, 22));
        pill.setBorder(BorderFactory.createLineBorder(
                badgeFg.equals(MOONLIGHT) ? new Color(139, 163, 197, 120) : FROST_BLUE, 1));
        pill.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                    badgeFg.equals(MOONLIGHT) ? new Color(139, 163, 197, 120) : FROST_BLUE, 1),
                BorderFactory.createEmptyBorder(2, 4, 2, 4)));
        top.add(pill, BorderLayout.EAST);
        c.add(top, BorderLayout.NORTH);

        // --- chân: dòng chỉ số + vạch tỉ trọng ---
        JPanel bottom = new JPanel();
        bottom.setOpaque(dark ? false : true);
        if (!dark) bottom.setBackground(cardBg);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));

        JPanel footRow = new JPanel(new BorderLayout());
        footRow.setOpaque(false);
        JLabel footL = new JLabel(footLabel);
        footL.setFont(new Font("SansSerif", Font.PLAIN, 11));
        footL.setForeground(dark ? FROST_BLUE : STEEL);
        footValue.setFont(new Font("SansSerif", Font.BOLD, 11));
        footValue.setForeground(dark ? MOONLIGHT : (useAccent && accentTop == STEEL ? OXFORD : OXFORD));
        footRow.add(footL, BorderLayout.WEST);
        footRow.add(footValue, BorderLayout.EAST);
        bottom.add(footRow);
        bottom.add(Box.createVerticalStrut(6));

        bar.setPreferredSize(new Dimension(0, 6));
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 6));
        bar.setStringPainted(false);
        bar.setBackground(dark ? new Color(240, 236, 221, 40) : track);
        bar.setForeground(barFill);
        bottom.add(bar);
        c.add(bottom, BorderLayout.SOUTH);
        return c;
    }

    /** Viền thẻ: viền trên màu nhấn cao 4px, các cạnh còn lại 1px màu nhạt. */
    private static Border accentBorder(Color top, Color side, boolean useTop) {
        return new javax.swing.border.AbstractBorder() {
            @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(side);
                g2.drawRect(x, y, w - 1, h - 1);
                if (useTop) {
                    g2.setColor(top);
                    g2.fillRect(x, y, w, 4);
                }
                g2.dispose();
            }
            @Override public Insets getBorderInsets(Component c) { return getBorderInsets(c, new Insets(0, 0, 0, 0)); }
            @Override public Insets getBorderInsets(Component c, Insets i) {
                i.set(15, 14, 13, 14);
                return i;
            }
        };
    }

    /** Thanh bộ lọc: 4 tab vai trò trong khung nền + tìm kiếm + lọc trạng thái. */
    private JPanel buildFilterBar() {
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.setOpaque(false);

        // --- khung tab (nền Moonlight-alt như mẫu) ---
        JPanel tabWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        tabWrap.setBackground(CARD_ALT);
        tabWrap.setBorder(BorderFactory.createLineBorder(LINE, 1));
        String[][] defs = {
            { "ALL",   "Tất cả" },
            { "ADMIN", "Quản trị viên" },
            { "EXT",   "Quyền mở rộng" },
            { "STAFF", "Nhân viên thường" }
        };
        ButtonGroup group = new ButtonGroup();
        for (String[] d : defs) {
            JTab t = new JTab(d[0], d[1]);
            tabs.add(t);
            group.add(t.btn);
            tabWrap.add(t.btn);
        }

        // --- ô tìm kiếm có icon kính lúp ---
        txtSearch = new JTextField() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty()) {
                    g.setColor(new Color(73, 91, 125, 170));
                    g.setFont(getFont());
                    FontMetrics fm = g.getFontMetrics();
                    g.drawString("Tìm mã NV, họ tên, tài khoản...", 9,
                            (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                }
            }
        };
        txtSearch.setPreferredSize(new Dimension(250, 30));
        txtSearch.setFont(new Font("SansSerif", Font.PLAIN, 12));
        txtSearch.setForeground(OXFORD);
        txtSearch.setBackground(WHITE);
        txtSearch.setToolTipText("Tìm mã NV, họ tên, tài khoản... (Ctrl + F)");
        txtSearch.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(73, 91, 125, 150), 1),
            BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        txtSearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { onSearch(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { onSearch(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { onSearch(); }
        });

        JLabel searchIcon = new JLabel(searchIcon(14, STEEL));
        JPanel iconBox = new JPanel(new BorderLayout());
        iconBox.setOpaque(false);
        iconBox.add(searchIcon, BorderLayout.WEST);
        iconBox.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));

        cboStatus = new JComboBox<>(new String[] {
            "Tình trạng: Tất cả", "Đang làm việc", "Tạm nghỉ", "Đã nghỉ việc"
        });
        cboStatus.setPreferredSize(new Dimension(172, 30));
        cboStatus.setFont(new Font("SansSerif", Font.BOLD, 11));
        cboStatus.setBackground(WHITE);
        cboStatus.setForeground(OXFORD);
        cboStatus.setFocusable(false);
        cboStatus.addActionListener(e -> {
            statusFilter = switch (cboStatus.getSelectedIndex()) {
                case 1 -> "ACTIVE";
                case 2 -> "PAUSE";
                case 3 -> "LEFT";
                default -> "ALL";
            };
            applyFilters();
        });

        txtSearch.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(73, 91, 125, 150), 1),
            BorderFactory.createEmptyBorder(4, 26, 4, 10)));

        JPanel right = new JPanel(new BorderLayout(8, 0));
        right.setOpaque(false);
        JPanel searchBox = new JPanel(new BorderLayout());
        searchBox.setOpaque(false);
        searchBox.add(iconBox, BorderLayout.WEST);
        searchBox.add(txtSearch, BorderLayout.CENTER);
        right.add(searchBox, BorderLayout.CENTER);
        right.add(cboStatus, BorderLayout.EAST);

        p.add(tabWrap, BorderLayout.WEST);
        p.add(right, BorderLayout.EAST);
        return p;
    }

    /** Thanh công cụ 5 nút bằng nhau — thao tác nhanh trên dòng đang chọn. */
    private JPanel buildToolbar() {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        // Lề trên tách biệt hẳn khỏi thanh tab/tìm kiếm phía trên
        p.setBorder(BorderFactory.createEmptyBorder(8, 0, 2, 0));

        JLabel hint = new JLabel("Thao tác nhanh trên dòng đang chọn (hoặc nhấp đúp dòng):");
        hint.setFont(new Font("SansSerif", Font.BOLD, 11));
        hint.setForeground(STEEL);
        p.add(hint, BorderLayout.WEST);

        JPanel acts = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acts.setOpaque(false);

        JButton b1 = makeToolButton("Tài khoản & MK", WHITE, OXFORD, STEEL);
        b1.addActionListener(e -> {
            NhanVien nv = activeNv();
            if (nv != null) openDetail(nv);
        });

        JButton b2 = makeToolButton("Sửa hồ sơ", Color.decode("#D6E0EC"), OXFORD, STEEL);
        b2.addActionListener(e -> {
            NhanVien nv = activeNv();
            if (nv != null) openEditor(nv);
        });

        JButton b3 = makeToolButton("Quyền mở rộng", FROST_BLUE, OXFORD, STORM);
        b3.addActionListener(e -> {
            NhanVien nv = activeNv();
            if (nv != null) toggleExtended(nv);
        });

        JButton b4 = makeToolButton("Quyền Admin", STORM, MOONLIGHT, OXFORD);
        b4.addActionListener(e -> {
            NhanVien nv = activeNv();
            if (nv != null) toggleAdmin(nv);
        });

        JButton b5 = makeToolButton("Xóa nhân viên", Color.decode("#E3516A"), Color.WHITE, ROSE_LINE);
        b5.addActionListener(e -> {
            NhanVien nv = activeNv();
            if (nv != null) deleteOne(nv);
        });

        acts.add(b1);
        acts.add(b2);
        acts.add(b3);
        acts.add(b4);
        acts.add(b5);
        p.add(acts, BorderLayout.EAST);
        return p;
    }

    /** Nút toolbar cố định 144×32 theo mẫu HTML, có hiệu ứng rê chuột. */
    private JButton makeToolButton(String text, Color bg, Color fg, Color border) {
        JButton b = new JButton(text);
        b.setPreferredSize(new Dimension(144, 32));
        b.setMinimumSize(new Dimension(144, 32));
        b.setMaximumSize(new Dimension(144, 32));
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setBackground(bg);
        b.setForeground(fg);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setBorder(BorderFactory.createLineBorder(border, 1));
        Color hover = new Color(
                Math.max(0, bg.getRed() - 26),
                Math.max(0, bg.getGreen() - 26),
                Math.max(0, bg.getBlue() - 26));
        b.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { b.setBackground(hover); }
            @Override public void mouseExited(MouseEvent e)  { b.setBackground(bg); }
        });
        return b;
    }

    /** Dòng hoạt động hiện tại — trả null (và nhắc người dùng) nếu chưa chọn. */
    private NhanVien activeNv() {
        if (activeRowMaNV == null) {
            toast("Vui lòng chọn một nhân viên trong danh sách trước.", GOLD);
            return null;
        }
        for (NhanVien nv : allRows) if (nv.maNV.equals(activeRowMaNV)) return nv;
        toast("Dòng đang chọn không còn tồn tại — bấm F5 để làm mới.", GOLD);
        return null;
    }

    /** Bật/tắt quyền chức năng mở rộng ({@code QuyenNV} 2 ⇄ 1) của một nhân viên. */
    private void toggleExtended(NhanVien nv) {
        boolean has = nv.quyenMoRong();
        String title = has ? "Hủy quyền chức năng mở rộng" : "Cấp quyền chức năng mở rộng";
        String msg = has
            ? "Thu hồi quyền chức năng mở rộng của nhân viên " + safe(nv.hoTen) + " (" + nv.maNV
              + ")? Nhân viên sẽ trở về giao diện nghiệp vụ cơ bản."
            : "Cấp quyền chức năng mở rộng cho nhân viên " + safe(nv.hoTen) + " (" + nv.maNV
              + ") để thao tác thêm một số chức năng của Admin?";
        askConfirm(title, msg, has ? "Xác nhận hủy" : "Xác nhận cấp", has, ok -> {
            if (!ok) return;
            try {
                setQuyenMoRong(nv.maNV, !has);
                reload(has ? "hủy quyền mở rộng " + nv.maNV : "cấp quyền mở rộng " + nv.maNV);
                toast((has ? "Đã hủy quyền chức năng mở rộng của " : "Đã cấp quyền chức năng mở rộng cho ")
                        + safe(nv.hoTen), has ? GOLD : FROST_BLUE);
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this,
                    "Không cập nhật được quyền mở rộng:\n" + shortSql(ex),
                    "Lỗi phân quyền", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    /** Bật/tắt quyền Quản trị viên của một nhân viên. */
    private void toggleAdmin(NhanVien nv) {
        boolean isAdmin = nv.admin;
        askConfirm(isAdmin ? "Hủy quyền Quản trị viên (Admin)" : "Cấp quyền nhân viên lên Admin",
            isAdmin
              ? "Hủy quyền Quản trị viên của " + safe(nv.hoTen) + " (" + nv.maNV
                + ") và đưa tài khoản về vai trò Nhân viên thường?"
              : "Thăng cấp nhân viên " + safe(nv.hoTen) + " (" + nv.maNV
                + ") lên vai trò Quản trị viên (Admin)? Tài khoản sẽ có toàn quyền quản trị hệ thống.",
            isAdmin ? "Hủy quyền" : "Lên Admin", isAdmin, ok -> {
                if (!ok) return;
                try {
                    if (isAdmin) thuHoiQuyenAdmin(nv.maNV);
                    else capQuyenAdmin(nv.maNV);
                    reload(isAdmin ? "thu hồi Admin " + nv.maNV : "cấp Admin " + nv.maNV);
                    toast((isAdmin ? "Đã hủy quyền Admin của " : "Đã cấp quyền Quản trị viên cho ")
                            + safe(nv.hoTen), isAdmin ? GOLD : FROST_BLUE);
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this,
                        "Không cập nhật được quyền Admin:\n" + shortSql(ex),
                        "Lỗi phân quyền", JOptionPane.ERROR_MESSAGE);
                }
            });
    }

    /** Cập nhật cột quyền mở rộng: {@code QuyenNV} = 2 (bật) hoặc 1 (tắt). */
    private void setQuyenMoRong(String maNV, boolean on) throws SQLException {
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement(
                 "UPDATE dbo.TaiKhoanNV SET QuyenNV=? WHERE MaNV=?")) {
            ps.setInt(1, on ? 2 : 1);
            ps.setString(2, maNV);
            ps.executeUpdate();
        }
    }

    /** Thanh chọn hàng loạt nền Frost Blue — 4 nút bằng nhau (chỉ hiện khi có dòng tích). */
    private JPanel buildBulkBar() {
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setBackground(new Color(139, 163, 197, 115));
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(FROST_BLUE, 1),
            BorderFactory.createEmptyBorder(8, 16, 8, 16)));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        JLabel dot = new JLabel("●");
        dot.setForeground(STORM);
        bulkLabel = new JLabel("Đã chọn 0 nhân viên");
        bulkLabel.setForeground(OXFORD);
        bulkLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        left.add(dot);
        left.add(bulkLabel);
        p.add(left, BorderLayout.WEST);

        JPanel acts = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acts.setOpaque(false);

        JButton g = makeToolButton("Cấp quyền mở rộng", STORM, MOONLIGHT, OXFORD);
        g.setPreferredSize(new Dimension(144, 28));
        g.setMinimumSize(new Dimension(144, 28));
        g.addActionListener(e -> grantSelected(true));

        JButton r = makeToolButton("Hủy quyền mở rộng", WHITE, OXFORD, STORM);
        r.setPreferredSize(new Dimension(144, 28));
        r.setMinimumSize(new Dimension(144, 28));
        r.addActionListener(e -> grantSelected(false));

        JButton d = makeToolButton("Xóa đã chọn", Color.decode("#E3516A"), Color.WHITE, ROSE_LINE);
        d.setPreferredSize(new Dimension(144, 28));
        d.setMinimumSize(new Dimension(144, 28));
        d.addActionListener(e -> deleteSelected());

        JButton c = makeToolButton("Bỏ chọn", CARD_ALT, OXFORD, STEEL);
        c.setPreferredSize(new Dimension(144, 28));
        c.setMinimumSize(new Dimension(144, 28));
        c.addActionListener(e -> {
            selected.clear();
            refreshBulkBar();
            renderRows();
        });

        acts.add(g);
        acts.add(r);
        acts.add(d);
        acts.add(c);
        p.add(acts, BorderLayout.EAST);
        return p;
    }

    // ===================================================================
    //  BẢNG (HEADER + DÒNG + PHÂN TRANG + THANH TRẠNG THÁI)
    // ===================================================================

    private JCheckBox chkSelectAll;

    private JPanel buildTableHeader() {
        JPanel h = new JPanel(new BorderLayout());
        h.setOpaque(true);
        h.setBackground(STORM);
        h.setAlignmentX(Component.LEFT_ALIGNMENT);
        // KHÔNG cho dải header nở cao: nếu hấp thụ khoảng trống của bảng,
        // header phình lên ~120px, chữ lơ lửng giữa dải Storm rất nặng nề.
        h.setPreferredSize(new Dimension(ROW_SUM, 38));
        h.setMinimumSize(new Dimension(ROW_SUM, 38));
        h.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));

        JPanel line = new JPanel();
        line.setOpaque(true);
        line.setBackground(STORM);
        line.setLayout(new BoxLayout(line, BoxLayout.X_AXIS));
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        line.setMinimumSize(new Dimension(ROW_SUM, 38));
        line.setPreferredSize(new Dimension(ROW_SUM, 38));

        // Spacer 4px — khớp với vạch trạng thái (stripe) bên trái mỗi dòng
        JPanel spacer = new JPanel();
        spacer.setOpaque(true);
        spacer.setBackground(STORM);
        spacer.setPreferredSize(new Dimension(STRIPE_W, 38));
        spacer.setMinimumSize(new Dimension(STRIPE_W, 38));
        spacer.setMaximumSize(new Dimension(STRIPE_W, 38));
        line.add(spacer);

        // Ô "chọn tất cả" — dùng ô cao 38px (không dùng wrapCell 66px của dòng dữ liệu)
        chkSelectAll = new JCheckBox();
        chkSelectAll.setOpaque(false);
        chkSelectAll.setForeground(MOONLIGHT);
        chkSelectAll.setToolTipText("Chọn / bỏ chọn toàn bộ dòng đang lọc");
        chkSelectAll.addActionListener(e -> {
            if (chkSelectAll.isSelected()) for (NhanVien nv : viewRows) selected.add(nv.maNV);
            else for (NhanVien nv : viewRows) selected.remove(nv.maNV);
            renderRows();
        });
        JPanel chkCell = new JPanel(new BorderLayout());
        chkCell.setOpaque(false);
        chkCell.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        chkCell.setPreferredSize(new Dimension(COL_W[0], 38));
        chkCell.setMinimumSize(new Dimension(COL_W[0], 38));
        chkCell.setMaximumSize(new Dimension(COL_W[0], 38));
        chkCell.add(chkSelectAll, BorderLayout.NORTH);
        line.add(chkCell);

        for (int i = 1; i < COL_TITLE.length; i++) {
            final int col = i;
            boolean sortable = COL_SORTABLE[i];
            JLabel lbl = new JLabel(COL_TITLE[i] + (sortable ? "   ↕" : ""),
                    (i == 6) ? SwingConstants.RIGHT : SwingConstants.LEFT);
            lbl.setOpaque(true);
            lbl.setBackground(STORM);
            lbl.setForeground(sortable ? FROST_BLUE : MOONLIGHT);
            lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
            lbl.setPreferredSize(new Dimension(COL_W[i], 38));
            lbl.setMinimumSize(new Dimension(COL_W[i], 38));
            lbl.setMaximumSize(new Dimension(i == COL_TITLE.length - 1
                    ? Integer.MAX_VALUE : COL_W[i], 38));
            if (i == 6) lbl.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 16));
            else lbl.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 6));

            if (sortable) {
                lbl.setCursor(new Cursor(Cursor.HAND_CURSOR));
                lbl.setToolTipText("Nhấn để sắp xếp theo cột " + COL_TITLE[i].trim());
                lbl.addMouseListener(new MouseAdapter() {
                    @Override public void mouseClicked(MouseEvent e) {
                        if (sortCol == col) sortAsc = !sortAsc;
                        else { sortCol = col; sortAsc = true; }
                        sortRows();
                        renderRows();
                        setStatus((sortAsc ? "Tăng dần" : "Giảm dần") + " theo cột " + COL_TITLE[col].trim());
                    }
                });
            }
            line.add(lbl);
        }
        h.add(line, BorderLayout.CENTER);
        return h;
    }

    private JLabel lblDetail;

    /** Dải chi tiết dưới bảng: thông tin nhanh dòng đang chọn + điều khiển trang. */
    private JPanel buildPagerRow() {
        JPanel p = new JPanel(new BorderLayout(14, 0));
        p.setBackground(MOONLIGHT);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, LINE),
            BorderFactory.createEmptyBorder(7, 16, 7, 16)));

        lblDetail = new JLabel("Chọn một dòng để xem nhanh thông tin hồ sơ nhân viên.");
        lblDetail.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblDetail.setForeground(STEEL);
        p.add(lblDetail, BorderLayout.CENTER);

        JPanel nav = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        nav.setOpaque(false);
        JLabel lbl = new JLabel("Trang");
        lbl.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lbl.setForeground(STEEL);
        JButton prev = pageButton("◀");
        prev.addActionListener(e -> { if (page > 0) { page--; renderRows(); } });
        lblPager = pageButton("1");
        lblPager.setToolTipText("Trang hiện tại");
        JButton next = pageButton("▶");
        next.addActionListener(e -> {
            int maxPage = Math.max(0, (viewRows.size() - 1) / PAGE_SIZE);
            if (page < maxPage) { page++; renderRows(); }
        });
        nav.add(lbl);
        nav.add(prev);
        nav.add(lblPager);
        nav.add(next);
        p.add(nav, BorderLayout.EAST);
        return p;
    }

    /** Nút trang vuông nhỏ kiểu mẫu (Storm, chữ Moonlight). */
    private JButton pageButton(String text) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setBackground(STORM);
        b.setForeground(MOONLIGHT);
        b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setPreferredSize(new Dimension(26, 26));
        b.setMinimumSize(new Dimension(26, 26));
        b.setMaximumSize(new Dimension(26, 26));
        b.setBorder(BorderFactory.createLineBorder(STORM, 1));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** Cập nhật nội dung dải chi tiết theo dòng đang chọn. */
    private void updateDetailStrip() {
        NhanVien nv = null;
        if (activeRowMaNV != null) {
            for (NhanVien n : allRows) if (n.maNV.equals(activeRowMaNV)) { nv = n; break; }
        }
        if (nv == null) {
            lblDetail.setText("Chọn một dòng để xem nhanh thông tin hồ sơ nhân viên.");
            return;
        }
        String role = nv.admin
            ? "Quản trị viên (" + nullSafe(nv.maAdmin) + ")"
            : (nv.quyenMoRong() ? "Nhân viên — quyền mở rộng" : "Nhân viên");
        lblDetail.setText(String.format(
            "<html><b style='color:#02122F'>Đang chọn: %s (%s)</b>"
                + " &nbsp;•&nbsp; Vai trò: <b>%s</b> &nbsp;•&nbsp; Lương: <b>%s</b> &nbsp;•&nbsp; Trạng thái: <b>%s</b></html>",
            safe(nv.hoTen), nv.maNV, role,
            formatMoney(nv.luong), nullSafe(nv.tinhTrang)));
    }

    private JPanel buildStatusBar() {
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.setBackground(OXFORD);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, STORM),
            BorderFactory.createEmptyBorder(4, 20, 4, 20)));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        left.setOpaque(false);

        JPanel ready = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        ready.setOpaque(false);
        JLabel dot = new JLabel("●");
        dot.setForeground(FROST_BLUE);
        JLabel rdy = new JLabel("Sẵn sàng");
        rdy.setForeground(FROST_BLUE);
        rdy.setFont(new Font("SansSerif", Font.BOLD, 11));
        ready.add(dot);
        ready.add(rdy);
        left.add(ready);

        lblCount = new JLabel("Hiển thị: 0 bản ghi");
        lblCount.setForeground(new Color(240, 236, 221, 200));
        lblCount.setFont(new Font("SansSerif", Font.PLAIN, 11));
        left.add(lblCount);

        lblStatus = new JLabel(" ");
        lblStatus.setForeground(new Color(240, 236, 221, 170));
        lblStatus.setFont(new Font("SansSerif", Font.PLAIN, 11));
        left.add(lblStatus);

        lblSelectedCount = new JLabel("");
        lblSelectedCount.setForeground(FROST_BLUE);
        lblSelectedCount.setFont(new Font("SansSerif", Font.BOLD, 11));
        left.add(lblSelectedCount);

        p.add(left, BorderLayout.WEST);

        lblTip = new JLabel("Mẹo: Nhấp đúp chuột vào nhân viên bất kỳ để mở hộp thoại xem mật khẩu, ca trực & phân quyền");
        lblTip.setForeground(FROST_BLUE);
        lblTip.setFont(new Font("SansSerif", Font.PLAIN, 11));
        p.add(lblTip, BorderLayout.EAST);
        return p;
    }

    /** Một tab vai trò (JToggleButton hợp nhất ButtonGroup, có số đếm). */
    private final class JTab {
        final String key;
        final String label;
        final JToggleButton btn;
        int count;

        JTab(String key, String label) {
            this.key = key;
            this.label = label;
            btn = new JToggleButton(label);
            btn.setFocusPainted(false);
            btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btn.setPreferredSize(new Dimension(146, 28));
            btn.setMinimumSize(new Dimension(146, 28));
            btn.setMaximumSize(new Dimension(146, 28));
            btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE, 1),
                BorderFactory.createEmptyBorder(3, 8, 3, 8)));
            btn.addActionListener(e -> selectTab(key));
            applyTabStyle(false);
        }

        void setCount(int n) {
            this.count = n;
            btn.setText(label + "   " + n);
            btn.setToolTipText(label + ": " + n + " người");
        }

        void applyTabStyle(boolean on) {
            btn.setBackground(on ? STORM : WHITE);
            btn.setForeground(on ? MOONLIGHT : OXFORD);
            btn.setFont(new Font("SansSerif", on ? Font.BOLD : Font.PLAIN, 11));
            btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(on ? STORM : LINE, 1),
                BorderFactory.createEmptyBorder(3, 8, 3, 8)));
        }
    }

    private void selectTab(String key) {
        roleFilter = key;
        for (JTab t : tabs) t.applyTabStyle(t.key.equals(key));
        applyFilters();
        setStatus("Bộ lọc vai trò: " + labelOf(key));
    }

    private String labelOf(String key) {
        for (JTab t : tabs) if (t.key.equals(key)) return t.label;
        return key;
    }

    // ===================================================================
    //  VẼ DÒNG NHÂN VIÊN (custom row — không dùng JTable)
    // ===================================================================

    private void renderRows() {
        rowsPanel.removeAll();

        int total = viewRows.size();
        int maxPage = Math.max(0, (total - 1) / PAGE_SIZE);
        if (page > maxPage) page = maxPage;
        if (page < 0) page = 0;

        int from = page * PAGE_SIZE;
        int to = Math.min(total, from + PAGE_SIZE);

        if (total == 0) {
            rowsPanel.add(buildEmptyState());
        } else {
            for (int i = from; i < to; i++) {
                JPanel row = buildRow(viewRows.get(i), i);
                rowsPanel.add(row);
            }
        }

        lblPager.setText(String.valueOf(page + 1));
        lblPager.setToolTipText(String.format("Trang %d / %d — %d bản ghi",
                page + 1, maxPage + 1, total));

        // Đồng bộ ô "chọn tất cả" theo trang hiện tại
        if (chkSelectAll != null) {
            int pickedInView = 0;
            for (NhanVien nv : viewRows) if (selected.contains(nv.maNV)) pickedInView++;
            chkSelectAll.setSelected(!viewRows.isEmpty() && pickedInView == viewRows.size());
            chkSelectAll.setToolTipText("Đã chọn " + selected.size() + " / " + total + " dòng");
        }

        updateDetailStrip();
        rowsPanel.revalidate();
        rowsPanel.repaint();
        refreshBulkBar();
    }

    private JPanel buildEmptyState() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(CARD);
        p.setPreferredSize(new Dimension(100, 240));
        p.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        JLabel ic = new JLabel(searchIcon(36, FROST_BLUE));
        ic.setAlignmentX(Component.CENTER_ALIGNMENT);
        center.add(ic);

        JLabel t1 = new JLabel("Không tìm thấy nhân viên phù hợp");
        t1.setFont(new Font("SansSerif", Font.BOLD, 15));
        t1.setForeground(OXFORD);
        t1.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel t2 = new JLabel("Hãy đổi từ khóa, chọn tab vai trò khác hoặc bấm “Làm mới”.");
        t2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        t2.setForeground(STEEL);
        t2.setAlignmentX(Component.CENTER_ALIGNMENT);

        center.add(Box.createVerticalStrut(10));
        center.add(t1);
        center.add(Box.createVerticalStrut(5));
        center.add(t2);

        JPanel wrap = new JPanel(new GridLayout(1, 1));
        wrap.setOpaque(false);
        wrap.add(center);
        p.add(wrap, BorderLayout.CENTER);
        return p;
    }

    /** Dựng một dòng nhân viên đầy đủ theo mẫu: avatar, tài khoản, phân quyền, thao tác. */
    private JPanel buildRow(NhanVien nv, int index) {
        boolean active = nv.maNV.equals(activeRowMaNV);
        boolean alt = (index % 2 == 1);
        Color bg = active ? Color.decode("#E2DFD9") : (alt ? CARD_ALT : CARD);
        boolean picked = selected.contains(nv.maNV);

        JPanel row = new JPanel();
        row.setOpaque(true);
        row.setBackground(bg);
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setPreferredSize(new Dimension(ROW_SUM, ROW_HEIGHT));
        row.setMinimumSize(new Dimension(ROW_SUM, ROW_HEIGHT));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, ROW_HEIGHT));
        // Dòng đang chọn: viền trái Storm 4px như mẫu HTML
        row.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
            BorderFactory.createMatteBorder(0, 0, 0, 4, active ? STORM : bg)));

        // Cột 0 — ô tích (chọn hàng loạt)
        JCheckBox chk = new JCheckBox();
        chk.setOpaque(false);
        chk.setSelected(picked);
        chk.setToolTipText("Chọn dòng này");
        chk.addActionListener(e -> {
            if (chk.isSelected()) selected.add(nv.maNV);
            else selected.remove(nv.maNV);
            refreshBulkBar();
            renderRows();
        });
        row.add(wrapCell(chk, COL_W[0], SwingConstants.CENTER));

        // Cột 1 — Nhân sự: avatar + họ tên + mã • giới tính • tình trạng
        JPanel who = new JPanel(new BorderLayout(10, 0));
        who.setOpaque(false);
        who.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 8));
        who.add(new AvatarPanel(nv.initials(), nv.admin, nv.hinhAnh), BorderLayout.WEST);

        JPanel names = new JPanel();
        names.setOpaque(false);
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS));
        JLabel nm = new JLabel(nv.hoTen == null || nv.hoTen.trim().isEmpty() ? nv.tenDangNhap : nv.hoTen);
        nm.setFont(new Font("SansSerif", Font.BOLD, 13));
        nm.setForeground(OXFORD);
        JLabel sub = new JLabel(nv.maNV + " • " + nullSafe(nv.gioiTinh) + " • " + nullSafe(nv.tinhTrang));
        sub.setFont(new Font("SansSerif", Font.PLAIN, 11));
        sub.setForeground(STEEL);
        names.add(nm);
        names.add(Box.createVerticalStrut(3));
        names.add(sub);
        who.add(names, BorderLayout.CENTER);
        row.add(wrapCell(who, COL_W[1], SwingConstants.LEFT));

        // Cột 2 — Tài khoản & Mật khẩu (nút Copy / Xem — Ẩn)
        boolean show = showAllPasswords || revealed.contains(nv.maNV);
        JPanel acc = new JPanel();
        acc.setOpaque(false);
        acc.setLayout(new BoxLayout(acc, BoxLayout.Y_AXIS));
        acc.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 6));

        JPanel accRow1 = new JPanel(new BorderLayout(6, 0));
        accRow1.setOpaque(false);
        JLabel user = new JLabel(nv.tenDangNhap);
        user.setFont(new Font("Monospaced", Font.BOLD, 12));
        user.setForeground(OXFORD);
        JButton copyBtn = rowButton("Copy", WHITE, OXFORD, STEEL, 52, 20);
        copyBtn.setFont(new Font("SansSerif", Font.BOLD, 10));
        copyBtn.addActionListener(e -> copyToClipboard(nv.tenDangNhap, "tên đăng nhập"));
        accRow1.add(user, BorderLayout.CENTER);
        accRow1.add(copyBtn, BorderLayout.EAST);
        acc.add(accRow1);
        acc.add(Box.createVerticalStrut(3));

        JPanel accRow2 = new JPanel(new BorderLayout(6, 0));
        accRow2.setOpaque(false);
        JLabel pw = new JLabel(show ? nv.matKhau : "••••••••");
        pw.setFont(new Font("Monospaced", show ? Font.PLAIN : Font.BOLD, 12));
        pw.setForeground(show ? ROSE_LINE : STEEL);
        if (show) {
            pw.setOpaque(true);
            pw.setBackground(new Color(139, 163, 197, 80));
            pw.setBorder(BorderFactory.createEmptyBorder(1, 5, 1, 5));
        }
        JButton eyeBtn = rowButton(show ? "Ẩn" : "Xem",
                show ? FROST_BLUE : STORM, show ? OXFORD : MOONLIGHT, show ? STEEL : OXFORD, 52, 20);
        eyeBtn.setFont(new Font("SansSerif", Font.BOLD, 10));
        eyeBtn.setToolTipText(show ? "Ẩn mật khẩu" : "Xem mật khẩu");
        eyeBtn.addActionListener(e -> {
            if (!revealed.remove(nv.maNV)) revealed.add(nv.maNV);
            renderRows();
        });
        accRow2.add(pw, BorderLayout.CENTER);
        accRow2.add(eyeBtn, BorderLayout.EAST);
        acc.add(accRow2);
        row.add(wrapCell(acc, COL_W[2], SwingConstants.LEFT));

        // Cột 3 — Liên hệ & Ca trực
        JPanel contact = new JPanel();
        contact.setOpaque(false);
        contact.setLayout(new BoxLayout(contact, BoxLayout.Y_AXIS));
        contact.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 6));
        JLabel sdt = new JLabel(nv.sdt == null || nv.sdt.trim().isEmpty() ? "Chưa cập nhật" : nv.sdt);
        sdt.setFont(new Font("SansSerif", Font.BOLD, 12));
        sdt.setForeground(OXFORD);
        JLabel ca = new JLabel(nv.caTruc == null ? "—" : nv.caTruc);
        ca.setFont(new Font("SansSerif", Font.PLAIN, 11));
        ca.setForeground(STEEL);
        contact.add(sdt);
        contact.add(Box.createVerticalStrut(4));
        contact.add(ca);
        row.add(wrapCell(contact, COL_W[3], SwingConstants.LEFT));

        // Cột 4 — Mức lương & Trạng thái
        JPanel pay = new JPanel();
        pay.setOpaque(false);
        pay.setLayout(new BoxLayout(pay, BoxLayout.Y_AXIS));
        pay.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 6));
        JLabel luong = new JLabel(formatMoney(nv.luong));
        luong.setFont(new Font("SansSerif", Font.BOLD, 13));
        luong.setForeground(OXFORD);
        pay.add(luong);
        pay.add(Box.createVerticalStrut(5));
        pay.add(statusPill(nv));
        row.add(wrapCell(pay, COL_W[4], SwingConstants.LEFT));

        // Cột 5 — Vai trò & Quyền mở rộng (badge + công tắc)
        JPanel role = new JPanel();
        role.setOpaque(false);
        role.setLayout(new BoxLayout(role, BoxLayout.Y_AXIS));
        role.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 6));
        role.add(rolePill(nv));
        role.add(Box.createVerticalStrut(6));

        JPanel extRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        extRow.setOpaque(false);
        boolean ext = nv.quyenMoRong();
        SwitchBtn extSw = new SwitchBtn(ext);
        extSw.setToolTipText(ext
            ? "Nhấn để hủy quyền chức năng mở rộng"
            : "Nhấn để cấp quyền chức năng mở rộng");
        extSw.addActionListener(e -> {
            boolean want = extSw.isSelected();
            int rc = JOptionPane.showConfirmDialog(this,
                (want ? "Cấp" : "Hủy") + " quyền chức năng mở rộng cho "
                    + safe(nv.hoTen) + " (" + nv.maNV + ")?",
                "Phân quyền", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (rc != JOptionPane.YES_OPTION) {
                extSw.setSelected(!want);
                return;
            }
            try {
                setQuyenMoRong(nv.maNV, want);
                reload(want ? "cấp quyền mở rộng " + nv.maNV : "hủy quyền mở rộng " + nv.maNV);
                toast((want ? "Đã cấp quyền chức năng mở rộng cho " : "Đã hủy quyền chức năng mở rộng của ")
                        + safe(nv.hoTen), want ? FROST_BLUE : GOLD);
            } catch (SQLException ex) {
                extSw.setSelected(!want);
                JOptionPane.showMessageDialog(this,
                    "Không cập nhật được quyền mở rộng:\n" + shortSql(ex),
                    "Lỗi phân quyền", JOptionPane.ERROR_MESSAGE);
            }
        });
        JLabel extLbl = new JLabel(ext ? "Quyền mở rộng: Bật" : "Quyền mở rộng: Tắt");
        extLbl.setFont(new Font("SansSerif", ext ? Font.BOLD : Font.PLAIN, 11));
        extLbl.setForeground(ext ? OXFORD : STEEL);
        extRow.add(extSw);
        extRow.add(extLbl);
        role.add(extRow);
        row.add(wrapCell(role, COL_W[5], SwingConstants.LEFT));

        // Cột 6 — Thao tác (3 nút cùng kích thước, nổi bật); cột này giãn hút chỗ thừa
        JPanel acts = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        acts.setOpaque(false);
        JButton det = rowButton("Chi tiết", WHITE, OXFORD, STEEL, 76, 27);
        det.addActionListener(e -> openDetail(nv));
        JButton ed = rowButton("Sửa", FROST_BLUE, OXFORD, STEEL, 76, 27);
        ed.addActionListener(e -> openEditor(nv));
        JButton del = rowButton("Xóa", Color.decode("#E3516A"), Color.WHITE, ROSE_LINE, 76, 27);
        del.addActionListener(e -> deleteOne(nv));
        acts.add(det);
        acts.add(ed);
        acts.add(del);
        acts.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 16));
        // Cột cuối giãn ra hút chỗ thừa → mép nút thẳng hàng với mép header/bulk bar
        JPanel actsCell = wrapCell(acts, COL_W[6], SwingConstants.RIGHT);
        actsCell.setMaximumSize(new Dimension(Integer.MAX_VALUE, ROW_HEIGHT - 2));
        row.add(actsCell);

        // Nhấp: chọn dòng hoạt động · Nhấp đúp: mở hộp thoại chi tiết
        row.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                if (e.getClickCount() == 2) {
                    openDetail(nv);
                    return;
                }
                if (!nv.maNV.equals(activeRowMaNV)) {
                    activeRowMaNV = nv.maNV;
                    renderRows();
                }
            }
        });

        return row;
    }

    /**
     * Gói component vào ô có chiều rộng cố định.
     * Mọi ô (chữ, checkbox, nút thao tác) đều bắt đầu tại cùng đường kẻ ngang
     * y = 12 → dòng đầu tiên của cột nào cũng thẳng hàng với nhau và với ô
     * "chọn tất cả" ở header (dính vào mép trên trước đây trông rất khó chịu).
     */
    private static JPanel wrapCell(JComponent c, int width, int align) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        p.setPreferredSize(new Dimension(width, ROW_HEIGHT - 2));
        p.setMinimumSize(new Dimension(width, ROW_HEIGHT - 2));
        p.setMaximumSize(new Dimension(width, ROW_HEIGHT - 2));
        // NORTH: ép mọi nội dung xuống cùng một đường thay vì kéo dãn lung tung
        p.add(c, BorderLayout.NORTH);
        return p;
    }

    // ===================================================================
    //  LỌC / SẮP XẾP / THỐNG KÊ / TẢI LẠI
    // ===================================================================

    private void onSearch() {
        keyword = txtSearch.getText().trim();
        applyFilters();
    }

    private void applyFilters() {
        String kw = keyword.toLowerCase(Locale.ROOT);
        viewRows.clear();
        for (NhanVien nv : allRows) {
            if (!matchRole(nv)) continue;
            if (!matchStatus(nv)) continue;
            if (!kw.isEmpty() && !matchKeyword(nv, kw)) continue;
            viewRows.add(nv);
        }
        sortRows();
        page = 0;
        renderRows();
        updateStats();
        setStatus(keyword.isEmpty() ? "Đã lọc danh sách" : "Tìm kiếm: \"" + keyword + "\"");
    }

    private boolean matchRole(NhanVien nv) {
        return switch (roleFilter) {
            case "ADMIN" -> nv.admin;
            case "EXT"   -> nv.quyenMoRong();
            case "STAFF" -> !nv.admin && !nv.quyenMoRong();
            default      -> true;
        };
    }

    private boolean matchStatus(NhanVien nv) {
        String t = nullSafe(nv.tinhTrang);
        return switch (statusFilter) {
            case "ACTIVE" -> t.contains("Đang");
            case "PAUSE"  -> t.contains("Tạm");
            case "LEFT"   -> t.contains("Nghỉ");
            default       -> true;
        };
    }

    private static boolean matchKeyword(NhanVien nv, String kw) {
        String hay = (nv.hoTen + " " + nv.tenDangNhap + " " + nv.maNV + " "
                    + (nv.sdt == null ? "" : nv.sdt) + " " + (nv.caTruc == null ? "" : nv.caTruc)
                    + " " + nv.vaiTro()).toLowerCase(Locale.ROOT);
        return hay.contains(kw);
    }

    private void sortRows() {
        viewRows.sort((a, b) -> {
            int c;
            switch (sortCol) {
                case 2: c = nullSafe(a.tenDangNhap).compareToIgnoreCase(nullSafe(b.tenDangNhap)); break;
                case 3: c = nullSafe(a.sdt).compareToIgnoreCase(nullSafe(b.sdt)); break;
                case 4: c = Long.compare(a.luong, b.luong); break;
                case 5: c = a.vaiTro().compareToIgnoreCase(b.vaiTro()); break;
                case 6: c = a.tinhTrangSafe().compareToIgnoreCase(b.tinhTrangSafe()); break;
                default: c = nullSafe(a.hoTen).compareToIgnoreCase(nullSafe(b.hoTen));
                         if (c == 0) c = a.maNV.compareToIgnoreCase(b.maNV); break;
            }
            return sortAsc ? c : -c;
        });
    }

    private static String nullSafe(String s) { return s == null ? "" : s; }

    /** Cập nhật 4 thẻ thống kê + số đếm trên 4 tab vai trò. */
    private void updateStats() {
        int total = allRows.size();
        int active = 0, ext = 0, admins = 0;
        long payroll = 0;
        for (NhanVien nv : allRows) {
            if ("Đang làm việc".equals(nv.tinhTrang)) active++;
            if (nv.quyenMoRong()) ext++;
            if (nv.admin) admins++;
            payroll += nv.luong;
        }
        int staff = total - ext;   // nhân viên thường = không có quyền mở rộng

        int activePct = total == 0 ? 0 : (int) Math.round(active * 100.0 / total);
        int extPct    = total == 0 ? 0 : (int) Math.round(ext * 100.0 / total);
        int adminPct  = total == 0 ? 0 : (int) Math.round(admins * 100.0 / total);

        statTotalVal.setText(String.valueOf(total));
        statTotalBarTxt.setText(formatMoney(payroll));

        statActiveVal.setText(String.valueOf(active));
        statActiveBarTxt.setText(activePct + "%");
        barActive.setValue(activePct);

        statExtVal.setText(String.valueOf(ext));
        statExtBarTxt.setText(extPct + "%");
        barExt.setValue(extPct);

        statAdminVal.setText(String.valueOf(admins));
        statAdminBarTxt.setText(adminPct + "%");
        barAdmin.setValue(adminPct);

        // Số đếm trên các tab vai trò
        for (JTab t : tabs) {
            int n = switch (t.key) {
                case "ADMIN" -> admins;
                case "EXT"   -> ext;
                case "STAFF" -> staff;
                default      -> total;
            };
            t.setCount(n);
        }

        if (lblCount != null) {
            lblCount.setText("Hiển thị: " + viewRows.size() + " bản ghi");
        }
        if (barTotal != null) {
            barTotal.setValue(100);
            barTotal.setForeground(FROST_BLUE);
        }
    }

    /** Nạp lại toàn bộ dữ liệu từ CSDL. */
    private void reload(String reason) {
        allRows.clear();
        allRows.addAll(loadAll());
        selected.removeIf(ma -> allRows.stream().noneMatch(n -> n.maNV.equals(ma)));

        // Giữ (hoặc chọn lại) dòng hoạt động
        boolean stillThere = false;
        if (activeRowMaNV != null) {
            for (NhanVien nv : allRows) if (nv.maNV.equals(activeRowMaNV)) { stillThere = true; break; }
        }
        if (!stillThere) {
            activeRowMaNV = allRows.isEmpty() ? null : allRows.get(0).maNV;
        }

        applyFilters();
        setStatus("Đã nạp " + allRows.size() + " nhân viên (" + reason + ") · "
                + java.time.LocalTime.now().withNano(0));
    }

    // ===================================================================
    //  CHỌN HÀNG / PHÂN QUYỀN / XÓA
    // ===================================================================

    private void refreshBulkBar() {
        int n = selected.size();
        bulkBar.setVisible(n > 0);
        bulkLabel.setText("Đã chọn " + n + " nhân viên"
                + (n > 0 ? " — dùng thanh công cụ bên phải để phân quyền" : ""));
        lblSelectedCount.setText(n > 0 ? n + " dòng đang được chọn" : "");
    }

    /** Cấp / hủy quyền chức năng mở rộng cho các dòng đã chọn (bulk bar). */
    private void grantSelected(boolean grant) {
        if (selected.isEmpty()) {
            toast("Chưa chọn nhân viên nào!", ROSE_LINE);
            setStatus("Hãy tích chọn ít nhất một dòng trước khi phân quyền.");
            return;
        }
        int ok = 0;
        List<String> errors = new ArrayList<>();
        for (String ma : new ArrayList<>(selected)) {
            for (NhanVien nv : allRows) {
                if (!nv.maNV.equals(ma) || nv.quyenMoRong() == grant) continue;
                try {
                    setQuyenMoRong(ma, grant);
                    ok++;
                } catch (SQLException ex) {
                    errors.add(ma + ": " + shortSql(ex));
                }
            }
        }
        reload(grant ? "cấp quyền mở rộng hàng loạt" : "hủy quyền mở rộng hàng loạt");
        if (errors.isEmpty()) {
            toast((grant ? "Đã cấp quyền chức năng mở rộng cho " : "Đã hủy quyền chức năng mở rộng của ")
                    + selected.size() + " nhân viên.", grant ? FROST_BLUE : GOLD);
        } else {
            JOptionPane.showMessageDialog(this,
                "Thao tác thành công " + ok + " dòng, thất bại " + errors.size() + " dòng:\n\n"
                    + String.join("\n", errors),
                "Phân quyền hàng loạt", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void deleteOne(NhanVien nv) {
        askConfirm("Xóa tài khoản nhân viên",
            "Bạn có chắc chắn muốn xóa vĩnh viễn nhân viên " + safe(nv.hoTen) + " (" + nv.maNV
                + ")? Tài khoản \"" + nv.tenDangNhap + "\" và quyền quản trị (nếu có) sẽ bị xóa, thao tác này không thể hoàn tác.",
            "Xóa nhân viên", true, ok -> {
                if (!ok) return;
                try {
                    deleteNhanVien(nv.maNV);
                    selected.remove(nv.maNV);
                    if (nv.maNV.equals(activeRowMaNV)) activeRowMaNV = null;
                    reload("xóa " + nv.maNV);
                    toast("Đã xóa nhân viên " + safe(nv.hoTen) + " (" + nv.maNV + ").", ROSE_LINE);
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this,
                        "Không thể xóa " + nv.maNV + " — dữ liệu đang được tham chiếu ở bảng khác:\n\n"
                            + shortSql(ex),
                        "Lỗi xóa nhân viên", JOptionPane.ERROR_MESSAGE);
                }
            });
    }

    private void deleteSelected() {
        if (selected.isEmpty()) {
            toast("Chưa chọn nhân viên nào!", ROSE_LINE);
            return;
        }
        int n = selected.size();
        askConfirm("Xóa hàng loạt nhân viên",
            "Bạn có chắc chắn muốn xóa " + n + " nhân viên đang được chọn? "
                + "Mọi quyền quản trị và liên kết của họ sẽ bị gỡ bỏ, thao tác này không thể hoàn tác.",
            "Xóa tất cả", true, ok -> {
                if (!ok) return;
                List<String> errors = new ArrayList<>();
                for (String ma : new ArrayList<>(selected)) {
                    try {
                        deleteNhanVien(ma);
                        if (ma.equals(activeRowMaNV)) activeRowMaNV = null;
                    } catch (SQLException ex) {
                        errors.add(ma + ": " + shortSql(ex));
                    }
                }
                selected.clear();
                reload("xóa hàng loạt");
                if (errors.isEmpty()) {
                    toast("Đã xóa " + n + " tài khoản nhân viên.", ROSE_LINE);
                } else {
                    JOptionPane.showMessageDialog(this,
                        "Xóa thành công một phần, thất bại " + errors.size() + " dòng:\n\n"
                            + String.join("\n", errors),
                        "Xóa hàng loạt", JOptionPane.WARNING_MESSAGE);
                }
            });
    }

    // ===================================================================
    //  TIỆN ÍCH
    // ===================================================================

    private void setStatus(String msg) {
        lastMessage = msg;
        if (lblStatus != null) {
            lblStatus.setText("  •  " + msg);
        }
    }

    static String formatMoney(long v) {
        return NumberFormat.getIntegerInstance(Locale.ROOT).format(v) + " đ";
    }

    static String formatShortMoney(long v) {
        if (v >= 1_000_000_000L) return String.format(Locale.ROOT, "%.1f tỷ", v / 1_000_000_000.0);
        if (v >= 1_000_000L)     return String.format(Locale.ROOT, "%.1f triệu", v / 1_000_000.0);
        if (v >= 1_000L)         return (v / 1_000) + " nghìn";
        return v + " ₫";
    }

    private static String safe(String s) { return s == null || s.trim().isEmpty() ? "(trống)" : s.trim(); }

    /** Rút gọn thông báo SQL lỗi (bỏ đoạn máy chủ dài). */
    private static String shortSql(SQLException ex) {
        String m = ex.getMessage();
        if (m == null) return ex.getClass().getSimpleName();
        int cut = m.indexOf('\n');
        if (cut > 0) m = m.substring(0, cut);
        if (m.length() > 220) m = m.substring(0, 220) + "…";
        return m;
    }

    // ===================================================================
    //  HỘP THOẠI THÊM / SỬA NHÂN VIÊN (3 nhóm trường)
    // ===================================================================

    private void openEditor(NhanVien target) {
        final boolean editing = target != null;
        JDialog dlg = new JDialog(ownerFrame(), editing ? "Sửa nhân viên" : "Thêm nhân viên mới", true);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dlg.setBackground(MOONLIGHT);

        // Hộp lỗi kiểu mẫu (rose) — ẩn cho tới khi xác thực thất bại
        JLabel errorBox = new JLabel(" ", SwingConstants.LEFT);
        errorBox.setOpaque(true);
        errorBox.setBackground(ROSE_SOFT);
        errorBox.setForeground(new Color(122, 24, 34));
        errorBox.setFont(new Font("SansSerif", Font.BOLD, 12));
        errorBox.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.decode("#E8A6A0"), 1),
            BorderFactory.createEmptyBorder(7, 11, 7, 11)));
        errorBox.setVisible(false);
        errorBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        errorBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));

        JTextField txtMa = new JTextField(editing ? target.maNV : "");
        txtMa.setEditable(false);
        txtMa.setForeground(STEEL);

        JTextField txtHoTen = new JTextField(editing ? safe(target.hoTen) : "");
        JComboBox<String> cboGT = new JComboBox<>(new String[] { "Nam", "Nữ" });
        if (editing && target.gioiTinh != null) cboGT.setSelectedItem(target.gioiTinh);
        JTextField txtSDT = new JTextField(editing ? nullSafe(target.sdt) : "");
        SafeCombo cboCa = new SafeCombo();
        for (String s : new String[] { "Ca sáng", "Ca chiều", "Ca tối" }) cboCa.addItem(s);
        if (editing && target.caTruc != null && !cboCa.setSelectedItemSafe(target.caTruc)) {
            cboCa.addItem(target.caTruc);
            cboCa.setSelectedItem(target.caTruc);
        }

        JTextField txtUser = new JTextField(editing ? target.tenDangNhap : "");
        JPasswordField pwd = new JPasswordField(editing ? "" : "");
        pwd.setToolTipText(editing ? "Để trống nếu không muốn đổi mật khẩu"
                                   : "Tùy ý — để trống sẽ dùng mật khẩu 123456");
        JButton btnGen = makeGhostButton("Tạo nhanh");
        btnGen.addActionListener(e -> {
            String pw = randomPassword();
            pwd.setText(pw);
            JOptionPane.showMessageDialog(dlg,
                "Mật khẩu gợi ý: " + pw + "\n(ghi lại để trao cho nhân viên)",
                "Tạo mật khẩu nhanh", JOptionPane.INFORMATION_MESSAGE);
        });

        SafeCombo cboTT = new SafeCombo();
        for (String s : new String[] { "Đang làm việc", "Tạm nghỉ", "Đã nghỉ việc" }) cboTT.addItem(s);
        if (editing && target.tinhTrang != null && !cboTT.setSelectedItemSafe(target.tinhTrang)) {
            cboTT.addItem(target.tinhTrang);
            cboTT.setSelectedItem(target.tinhTrang);
        }
        JSpinner spnLuong = new JSpinner(new SpinnerNumberModel(
            editing ? target.luong : 10_000_000L, 0L, 500_000_000L, 500_000L));
        spnLuong.setEditor(new JSpinner.NumberEditor(spnLuong, "#,##0"));
        JSpinner spnHeSo = new JSpinner(new SpinnerNumberModel(
            editing ? target.heSoLuong : 1.0, 0.1, 20.0, 0.1));
        spnHeSo.setEditor(new JSpinner.NumberEditor(spnHeSo, "0.00"));
        JTextField txtHinhAnh = new JTextField(editing ? nullSafe(target.hinhAnh) : "");
        txtHinhAnh.setToolTipText("Để trống để dùng ảnh mặc định theo chữ cái đầu");
        JButton btnChonAnh = makeGhostButton("Tải ảnh lên…");
        btnChonAnh.setToolTipText("Chọn file ảnh từ máy — ảnh sẽ được chép vào thư mục images/ của dự án");
        btnChonAnh.addActionListener(e -> chonAnhDaiDien(txtHinhAnh));

        // Nhóm 3 — hai thẻ lựa chọn quyền kiểu mẫu
        JCheckBox chkExt = checkboxCard("Cấp quyền chức năng mở rộng",
            "Cho phép nhân viên thao tác thêm một số chức năng của Admin.",
            editing && target.quyenMoRong());
        JCheckBox chkAdmin = checkboxCard("Cấp quyền Quản trị viên (Admin)",
            "Thăng cấp nhân viên lên vai trò Quản trị viên toàn hệ thống.",
            editing && target.admin);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 5, 5, 5);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;

        int r = 0;
        r = section(form, gc, r, "1 · THÔNG TIN NHÂN SỰ");
        field(form, gc, r++, "Mã nhân viên", txtMa, 0.0);
        field(form, gc, r++, "Họ và tên *", txtHoTen, 1.0);
        field(form, gc, r++, "Giới tính / Số điện thoại", wrap2(cboGT, txtSDT), 1.0);
        field(form, gc, r++, "Mức lương (VNĐ) / Ca trực", wrap2(spnLuong, cboCa), 1.0);
        field(form, gc, r++, "Hệ số lương (nhân viên)", spnHeSo, 0.5);
        field(form, gc, r++, "Tình trạng *", cboTT, 1.0);
        field(form, gc, r++, "Ảnh đại diện", wrap2(txtHinhAnh, btnChonAnh), 1.0);

        r = section(form, gc, r, "2 · TÀI KHOẢN & MẬT KHẨU");
        field(form, gc, r++, "Tên đăng nhập *", txtUser, 1.0);
        field(form, gc, r++, (editing ? "Mật khẩu mới (trống = giữ cũ)" : "Mật khẩu"),
                wrap2(pwd, btnGen), 1.0);

        r = section(form, gc, r, "3 · THIẾT LẬP PHÂN QUYỀN");
        gc.gridx = 0; gc.gridy = r; gc.weightx = 0.5;
        form.add(chkExt, gc);
        gc.gridx = 1; gc.weightx = 0.5;
        form.add(chkAdmin, gc);
        r++;

        JScrollPane sp = new JScrollPane(form);
        sp.setBorder(null);
        sp.setPreferredSize(new Dimension(620, 500));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        JButton btnCancel = makeGhostButton("Hủy (Esc)");
        btnCancel.addActionListener(e -> dlg.dispose());
        JButton btnSave = makePrimaryButton(editing ? "Lưu thay đổi" : "Thêm nhân viên");
        btnSave.addActionListener(e -> {
            errorBox.setVisible(false);
            String hoTen = txtHoTen.getText().trim();
            String user = txtUser.getText().trim();
            String pass = new String(pwd.getPassword());

            if (hoTen.isEmpty()) {
                fail(errorBox, "Vui lòng nhập họ và tên nhân viên.", txtHoTen);
                return;
            }
            if (user.isEmpty()) {
                fail(errorBox, "Vui lòng nhập tên đăng nhập.", txtUser);
                return;
            }
            if (!editing && pass.isEmpty()) {
                pass = "123456";   // để trống = dùng mật khẩu mặc định, không bắt buộc gõ
            }
            if (isUsernameTaken(user, editing ? target.maNV : null)) {
                fail(errorBox, "Tên đăng nhập \"" + user + "\" đã được sử dụng.", txtUser);
                return;
            }

            NhanVien nv = editing ? target : new NhanVien();
            nv.hoTen = hoTen;
            nv.gioiTinh = (String) cboGT.getSelectedItem();
            nv.sdt = txtSDT.getText().trim();
            nv.caTruc = (String) cboCa.getSelectedItem();
            nv.tenDangNhap = user;
            nv.tinhTrang = (String) cboTT.getSelectedItem();
            nv.luong = ((Number) spnLuong.getValue()).longValue();
            nv.heSoLuong = ((Number) spnHeSo.getValue()).doubleValue();
            nv.hinhAnh = txtHinhAnh.getText().trim();
            nv.admin = chkAdmin.isSelected();
            nv.quyenNV = (chkExt.isSelected() || nv.admin) ? 2 : 1;

            if (!pass.isEmpty()) nv.matKhau = pass;

            try {
                if (editing) {
                    updateNhanVien(nv);
                    if (!pass.isEmpty()) updateMatKhau(nv.maNV, pass);
                    reload("sửa " + nv.maNV);
                    toast("Đã lưu thay đổi của " + hoTen, GREEN);
                } else {
                    nv.matKhau = pass;
                    nv.tinhTrang = nv.tinhTrang == null ? "Đang làm việc" : nv.tinhTrang;
                    String ma = insertNhanVien(nv);
                    reload("thêm " + ma);
                    toast("Đã thêm nhân viên " + hoTen + " (" + ma + ")", GREEN);
                }
                dlg.dispose();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(dlg,
                    "Không lưu được dữ liệu:\n" + shortSql(ex),
                    "Lỗi CSDL", JOptionPane.ERROR_MESSAGE);
            }
        });
        buttons.add(btnCancel);
        buttons.add(btnSave);

        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.setBorder(BorderFactory.createEmptyBorder(10, 6, 14, 6));
        south.setBackground(CARD_ALT);
        JLabel hint = new JLabel(editing
            ? "Mã nhân viên và tên đăng nhập là khóa — không thay đổi được ở form này."
            : "Chỉ Họ tên và Tên đăng nhập là bắt buộc. Mật khẩu để trống sẽ dùng 123456.");
        hint.setFont(new Font("SansSerif", Font.PLAIN, 11));
        hint.setForeground(STEEL);
        south.add(hint, BorderLayout.WEST);
        south.add(buttons, BorderLayout.EAST);
        south.setOpaque(true);

        // Thân hộp thoại: nhóm lỗi + form + chân nút
        JPanel mid = new JPanel(new BorderLayout(0, 10));
        mid.setOpaque(true);
        mid.setBackground(MOONLIGHT);
        mid.setBorder(BorderFactory.createEmptyBorder(14, 16, 0, 16));
        mid.add(errorBox, BorderLayout.NORTH);
        mid.add(sp, BorderLayout.CENTER);
        mid.add(south, BorderLayout.SOUTH);

        JPanel box = new JPanel(new BorderLayout());
        box.setBackground(MOONLIGHT);
        box.add(dialogHeader(editing
                    ? "Chỉnh Sửa Hồ Sơ — " + safe(target.hoTen) + " (" + target.maNV + ")"
                    : "Thêm Nhân Viên Mới",
                "Nhập thông tin hồ sơ, tài khoản đăng nhập, ảnh đại diện và quyền truy cập", dlg),
                BorderLayout.NORTH);
        box.add(mid, BorderLayout.CENTER);

        dlg.setContentPane(box);
        dlg.pack();
        dlg.setMinimumSize(new Dimension(660, 600));
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
        txtHoTen.requestFocusInWindow();
    }

    /**
     * Tiêu đề hộp thoại theo mẫu: nền Storm, dòng kicker in hoa nhỏ + tiêu đề
     * đậm, nút ✕ đóng bên phải.
     */
    private static JPanel dialogHeader(String title, String subtitle, JDialog dlg) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setOpaque(true);
        p.setBackground(STORM);
        p.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel kick = new JLabel("HỒ SƠ NHÂN SỰ & BẢO MẬT");
        kick.setForeground(FROST_BLUE);
        kick.setFont(new Font("SansSerif", Font.BOLD, 10));
        JLabel t = new JLabel(title);
        t.setForeground(MOONLIGHT);
        t.setFont(new Font("SansSerif", Font.BOLD, 14));
        titles.add(kick);
        titles.add(Box.createVerticalStrut(2));
        titles.add(t);
        if (subtitle != null && !subtitle.isEmpty()) {
            JLabel s = new JLabel(subtitle);
            s.setForeground(FROST_BLUE);
            s.setFont(new Font("SansSerif", Font.PLAIN, 11));
            titles.add(Box.createVerticalStrut(3));
            titles.add(s);
        }
        p.add(titles, BorderLayout.CENTER);

        JButton x = new JButton("✕");
        styleIconButton(x, STORM);
        x.setForeground(FROST_BLUE);
        x.setToolTipText("Đóng (Esc)");
        x.addActionListener(e -> dlg.dispose());
        p.add(x, BorderLayout.EAST);
        return p;
    }

    /** Hiển thị lỗi xác thực trong hộp rose của form. */
    private static void fail(JLabel errorBox, String msg, JComponent focus) {
        errorBox.setText("  " + msg);
        errorBox.setVisible(true);
        errorBox.revalidate();
        errorBox.repaint();
        if (focus != null) focus.requestFocusInWindow();
    }

    /** true nếu tên đăng nhập đã tồn tại ở nhân viên khác (hoặc ở Admin). */
    private boolean isUsernameTaken(String user, String myMaNV) {
        String sql = "SELECT MaNV FROM dbo.TaiKhoanNV WHERE LOWER(TenDangNhap)=LOWER(?) "
                   + "UNION ALL SELECT MaNV FROM dbo.TaiKhoanAD WHERE LOWER(TenDangNhap)=LOWER(?)";
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, user);
            ps.setString(2, user);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String ma = rs.getString(1);
                    if (myMaNV == null || !myMaNV.equalsIgnoreCase(ma)) return true;
                }
            }
        } catch (SQLException ex) {
            System.err.println("[QuanLyNhanVien] Kiểm tra trùng tài khoản lỗi: " + ex.getMessage());
        }
        return false;
    }

    /** Thẻ lựa chọn (checkbox) kiểu mẫu: tiêu đề đậm + mô tả nhỏ, nền CARD. */
    private static JCheckBox checkboxCard(String title, String desc, boolean on) {
        JCheckBox c = new JCheckBox("<html><b>" + title + "</b><br><font size='-1' color='#495B7D'>"
                + desc + "</font></html>", on);
        c.setOpaque(true);
        c.setBackground(CARD);
        c.setForeground(OXFORD);
        c.setFont(new Font("SansSerif", Font.BOLD, 12));
        c.setHorizontalAlignment(SwingConstants.LEFT);
        c.setVerticalAlignment(SwingConstants.CENTER);
        c.setIconTextGap(10);
        c.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(LINE, 1),
            BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        c.setPreferredSize(new Dimension(0, 56));
        c.setMinimumSize(new Dimension(150, 56));
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return c;
    }

    /** Tiêu đề nhóm trong form (đường kẻ + chữ in hoa). */
    private static int section(JPanel form, GridBagConstraints gc, int row, String title) {
        gc.gridx = 0; gc.gridy = row; gc.gridwidth = 2; gc.weightx = 1.0;
        gc.fill = GridBagConstraints.HORIZONTAL;
        JLabel lbl = new JLabel(title);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        lbl.setForeground(STORM);
        lbl.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, LINE),
            BorderFactory.createEmptyBorder(9, 0, 2, 0)));
        form.add(lbl, gc);
        gc.gridwidth = 1;
        return row + 1;
    }

    private static void field(JPanel form, GridBagConstraints gc, int row,
                              String label, JComponent input, double weight) {
        gc.gridx = 0; gc.gridy = row; gc.weightx = 0.0; gc.fill = GridBagConstraints.HORIZONTAL;
        JLabel l = new JLabel(label);
        l.setFont(new Font("SansSerif", Font.BOLD, 12));
        l.setForeground(STEEL);
        form.add(l, gc);

        gc.gridx = 1; gc.weightx = Math.max(0.4, weight); gc.fill = GridBagConstraints.HORIZONTAL;
        input.setMaximumSize(new Dimension(400, 32));
        form.add(input, gc);
    }

    private static JPanel wrap2(JComponent a, JComponent b) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setOpaque(false);
        p.add(a, BorderLayout.CENTER);
        p.add(b, BorderLayout.EAST);
        return p;
    }

    /** JComboBox an toàn: chọn theo chuỗi, trả false nếu không có trong danh sách. */
    private static final class SafeCombo extends JComboBox<String> {
        boolean setSelectedItemSafe(Object item) {
            for (int i = 0; i < getItemCount(); i++) {
                if (getItemAt(i).equals(item)) { setSelectedIndex(i); return true; }
            }
            return false;
        }
    }

    // ===================================================================
    //  HỘP THOẠI CHI TIẾT (kèm nút sao chép)
    // ===================================================================

    private void openDetail(NhanVien nv) {
        JDialog dlg = new JDialog(ownerFrame(), "Chi tiết nhân viên — " + nv.maNV, true);
        dlg.setUndecorated(true);
        dlg.setBackground(MOONLIGHT);

        JPanel content = new JPanel();
        content.setOpaque(true);
        content.setBackground(MOONLIGHT);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(16, 16, 12, 16));

        // --- Khối hồ sơ: avatar + họ tên + badge vai trò ---
        JPanel hero = new JPanel(new BorderLayout(12, 0));
        hero.setAlignmentX(Component.LEFT_ALIGNMENT);
        hero.setBackground(CARD);
        hero.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(LINE, 1),
            BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        hero.add(new AvatarPanel(nv.initials(), nv.admin, nv.hinhAnh), BorderLayout.WEST);

        JPanel names = new JPanel();
        names.setOpaque(false);
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS));
        JLabel nm = new JLabel(safe(nv.hoTen));
        nm.setFont(new Font("SansSerif", Font.BOLD, 18));
        nm.setForeground(OXFORD);
        JLabel sub = new JLabel(nv.maNV + " • " + nullSafe(nv.gioiTinh) + " • " + nullSafe(nv.tinhTrang));
        sub.setFont(new Font("SansSerif", Font.PLAIN, 12));
        sub.setForeground(STEEL);
        names.add(nm);
        names.add(Box.createVerticalStrut(4));
        names.add(sub);
        hero.add(names, BorderLayout.CENTER);
        hero.add(rolePill(nv), BorderLayout.EAST);
        content.add(hero);
        content.add(Box.createVerticalStrut(12));

        // --- Thẻ thông tin đăng nhập (kèm nút Sao chép) ---
        JPanel login = infoCard("THÔNG TIN ĐĂNG NHẬP");
        login.add(credRow("Tên đăng nhập", nv.tenDangNhap, "tên đăng nhập"));
        login.add(Box.createVerticalStrut(7));
        login.add(credRow("Mật khẩu hiện tại", nv.matKhau, "mật khẩu"));
        content.add(login);
        content.add(Box.createVerticalStrut(12));

        // --- Điều phối quyền hạn ---
        JLabel permTitle = sectionLabel("ĐIỀU PHỐI QUYỀN HẠN");
        content.add(permTitle);
        content.add(Box.createVerticalStrut(6));

        boolean ext = nv.quyenMoRong();
        content.add(permissionCard(ext, ext,
            "Quyền chức năng mở rộng",
            ext ? "Đang bật — Được thao tác thêm các chức năng quản trị mở rộng."
                : "Đang tắt — Chỉ thao tác nghiệp vụ nhân viên cơ bản.",
            ext ? "Hủy quyền mở rộng" : "Cấp quyền mở rộng",
            () -> { dlg.dispose(); toggleExtended(nv); reopenDetail(nv); }));
        content.add(Box.createVerticalStrut(8));

        boolean adm = nv.admin;
        content.add(permissionCard(adm, adm,
            adm ? ("Quản trị viên (" + nullSafe(nv.maAdmin) + ")") : "Vai trò Quản trị viên (Admin)",
            adm ? "Đang có toàn quyền quản trị hệ thống."
                : "Thăng cấp tài khoản lên Quản trị viên hệ thống.",
            adm ? "Hủy quyền Admin" : "Cấp quyền Admin",
            () -> { dlg.dispose(); toggleAdmin(nv); reopenDetail(nv); }));
        content.add(Box.createVerticalStrut(12));

        // --- Thông tin chung ---
        JPanel info = infoCard(null);
        info.add(infoRow("Số điện thoại", nv.sdt == null || nv.sdt.trim().isEmpty()
                ? "Chưa cập nhật" : nv.sdt));
        info.add(Box.createVerticalStrut(6));
        info.add(infoRow("Ca làm việc", nullSafe(nv.caTruc)));
        info.add(Box.createVerticalStrut(6));
        info.add(infoRow("Mức lương cơ bản", formatMoney(nv.luong)));
        info.add(infoRow("Hệ số lương", String.format("%.2f", nv.heSoLuong)));
        info.add(Box.createVerticalStrut(6));
        info.add(infoRow("Ảnh đại diện", nullSafe(nv.hinhAnh)));
        content.add(info);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        // --- Chân hộp thoại ---
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setBackground(CARD_ALT);
        footer.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, LINE),
            BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        JButton edit = makeGhostButton("Sửa hồ sơ");
        edit.setPreferredSize(new Dimension(130, 34));
        edit.addActionListener(e -> {
            dlg.dispose();
            openEditor(nv);
        });
        JButton close = makePrimaryButton("Đóng");
        close.setPreferredSize(new Dimension(120, 34));
        close.addActionListener(e -> dlg.dispose());
        footer.add(edit);
        footer.add(close);

        JPanel box = new JPanel(new BorderLayout());
        box.setBackground(MOONLIGHT);
        box.add(dialogHeader("Chi Tiết Tài Khoản — " + safe(nv.hoTen) + " (" + nv.maNV + ")",
                null, dlg), BorderLayout.NORTH);
        box.add(scroll, BorderLayout.CENTER);
        box.add(footer, BorderLayout.SOUTH);

        dlg.setContentPane(box);
        dlg.pack();
        dlg.setMinimumSize(new Dimension(560, 560));
        dlg.setSize(new Dimension(600, 640));
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    /** Mở lại hộp thoại chi tiết với dữ liệu mới nhất (sau khi phân quyền). */
    private void reopenDetail(NhanVien old) {
        for (NhanVien n : allRows) {
            if (n.maNV.equals(old.maNV)) {
                openDetail(n);
                return;
            }
        }
    }

    /** Khung tiêu đề nhóm trong hộp thoại chi tiết. */
    private static JLabel sectionLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", Font.BOLD, 11));
        l.setForeground(STEEL);
        l.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, LINE),
            BorderFactory.createEmptyBorder(9, 0, 0, 0)));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    /** Thẻ nền CARD viền LINE có thể chứa nhiều dòng. */
    private static JPanel infoCard(String title) {
        JPanel p = new JPanel();
        p.setOpaque(true);
        p.setBackground(CARD);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(LINE, 1),
            BorderFactory.createEmptyBorder(title == null ? 12 : 10, 12, 12, 12)));
        if (title != null) {
            JLabel t = new JLabel(title);
            t.setFont(new Font("SansSerif", Font.BOLD, 11));
            t.setForeground(STEEL);
            p.add(t);
            p.add(Box.createVerticalStrut(8));
        }
        return p;
    }

    /** Dòng thông tin: nhãn trái — giá trị đậm phải. */
    private static JPanel infoRow(String label, String value) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        JLabel l = new JLabel(label);
        l.setFont(new Font("SansSerif", Font.PLAIN, 12));
        l.setForeground(STEEL);
        JLabel v = new JLabel(value == null || value.isEmpty() ? "—" : value);
        v.setFont(new Font("SansSerif", Font.BOLD, 12));
        v.setForeground(OXFORD);
        p.add(l, BorderLayout.WEST);
        p.add(v, BorderLayout.EAST);
        return p;
    }

    /** Dòng đăng nhập có nút Sao chép (Storm) theo mẫu. */
    private JPanel credRow(String label, String value, String copyLabel) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setOpaque(true);
        p.setBackground(MOONLIGHT);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(LINE, 1),
            BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));

        JPanel col = new JPanel();
        col.setOpaque(false);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        JLabel l = new JLabel(label);
        l.setFont(new Font("SansSerif", Font.PLAIN, 10));
        l.setForeground(STEEL);
        JLabel v = new JLabel(value == null || value.isEmpty() ? "—" : value);
        v.setFont(new Font("Monospaced", Font.BOLD, 13));
        v.setForeground(OXFORD);
        col.add(l);
        col.add(Box.createVerticalStrut(2));
        col.add(v);
        p.add(col, BorderLayout.CENTER);

        JButton copy = new JButton("Sao chép");
        copy.setPreferredSize(new Dimension(96, 28));
        copy.setMinimumSize(new Dimension(96, 28));
        copy.setMaximumSize(new Dimension(96, 28));
        baseButton(copy, STORM, MOONLIGHT, OXFORD, true);
        copy.setFont(new Font("SansSerif", Font.BOLD, 11));
        copy.addActionListener(e -> copyToClipboard(value == null ? "" : value, copyLabel));
        p.add(copy, BorderLayout.EAST);
        return p;
    }

    /**
     * Thẻ quyền: nền + viền đổi theo trạng thái, nút thao tác bên phải
     * (bấm → xác nhận rồi mở lại chi tiết với dữ liệu mới).
     */
    private JPanel permissionCard(boolean on, boolean dark, String title, String desc,
                                  String btnText, Runnable action) {
        JPanel p = new JPanel(new BorderLayout(10, 8));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setOpaque(true);
        p.setBackground(dark && title.startsWith("Quản trị") ? OXFORD : (on ? ICE : CARD));
        p.setBorder(BorderFactory.createLineBorder(
                dark && title.startsWith("Quản trị") ? OXFORD : (on ? STORM : LINE), 1));
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(
                title.startsWith("Quản trị") && on ? OXFORD : (on ? STORM : LINE), 1),
            BorderFactory.createEmptyBorder(11, 12, 11, 12)));

        boolean darkBg = title.startsWith("Quản trị") && on;
        JPanel col = new JPanel();
        col.setOpaque(false);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title);
        t.setFont(new Font("SansSerif", Font.BOLD, 12));
        t.setForeground(darkBg ? MOONLIGHT : OXFORD);
        JLabel d = new JLabel(desc);
        d.setFont(new Font("SansSerif", Font.PLAIN, 11));
        d.setForeground(darkBg ? FROST_BLUE : STEEL);
        col.add(t);
        col.add(Box.createVerticalStrut(3));
        col.add(d);
        p.add(col, BorderLayout.CENTER);

        JButton b = new JButton(btnText);
        b.setPreferredSize(new Dimension(150, 32));
        b.setMinimumSize(new Dimension(150, 32));
        b.setMaximumSize(new Dimension(150, 32));
        if (darkBg) baseButton(b, STORM, MOONLIGHT, FROST_BLUE, true);
        else if (on) baseButton(b, WHITE, OXFORD, STORM, true);
        else baseButton(b, FROST_BLUE, OXFORD, STORM, true);
        b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.addActionListener(e -> action.run());
        p.add(b, BorderLayout.EAST);
        return p;
    }

    // ===================================================================
    //  TOAST + PHÍM TẮT
    // ===================================================================

    /** Toast tròn góc góc dưới bên phải — tự tắt sau ~2.6 giây. */
    private void toast(String text, Color accent) {
        JWindow w = new JWindow();
        w.setAlwaysOnTop(true);
        JPanel box = new JPanel(new BorderLayout(10, 0));
        box.setBackground(STORM);
        box.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(accent, 1),
            BorderFactory.createEmptyBorder(10, 14, 10, 14)));

        JLabel dot = new JLabel("●");
        dot.setForeground(accent);
        JLabel msg = new JLabel(text);
        msg.setFont(new Font("SansSerif", Font.BOLD, 12));
        msg.setForeground(MOONLIGHT);
        box.add(dot, BorderLayout.WEST);
        box.add(msg, BorderLayout.CENTER);

        w.getContentPane().add(box);
        w.pack();

        Dimension ss = Toolkit.getDefaultToolkit().getScreenSize();
        w.setLocation(ss.width - w.getWidth() - 24, ss.height - w.getHeight() - 60);
        w.setVisible(true);

        Timer t = new Timer(2600, e -> w.dispose());
        t.setRepeats(false);
        t.start();
    }

    /** F2 thêm · F3 ẩn/hiện mật khẩu · F4 sửa dòng đang chọn · F5 làm mới · Ctrl+F tìm. */
    private void bindShortcuts() {
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0), "add", e -> openEditor(null));
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F3, 0), "pwd", e -> btnShowAllPwd.doClick());
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F4, 0), "edit", e -> {
            NhanVien nv = activeNv();
            if (nv != null) openEditor(nv);
        });
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "reload", e -> reload("phím F5"));
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK), "search", e -> {
            txtSearch.requestFocusInWindow();
            txtSearch.selectAll();
        });
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "esc", e -> {
            if (!selected.isEmpty()) {
                selected.clear();
                refreshBulkBar();
                renderRows();
            } else {
                closeView();
            }
        });
    }

    private void bind(KeyStroke ks, String name, java.awt.event.ActionListener act) {
        // Gắn trên chính panel: WHEN_IN_FOCUSED_WINDOW vẫn hoạt động khi lồng trong frame khác
        getActionMap().put(name, new javax.swing.AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                // CardLayout giữ panel trong cây component kể cả khi bị ẩn → chặn phím tắt khi không hiển thị
                if (isShowing()) act.actionPerformed(e);
            }
        });
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(ks, name);
    }

    /** Trả về nhân viên duy nhất đang được chọn (null nếu không đúng 1 dòng). */
    private NhanVien singleSelection() {
        if (selected.size() != 1) return null;
        String ma = selected.iterator().next();
        for (NhanVien nv : allRows) if (nv.maNV.equals(ma)) return nv;
        return null;
    }

    private static String randomPassword() {
        String letters = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789@#%";
        StringBuilder sb = new StringBuilder();
        java.util.Random rnd = new java.util.Random();
        for (int i = 0; i < 10; i++) sb.append(letters.charAt(rnd.nextInt(letters.length())));
        return sb.toString();
    }

    // ===================================================================
    //  NÚT BẤM / BADGE / ICON TỰ VẼ
    // ===================================================================

    private static void baseButton(JButton b, Color bg, Color fg, Color border, boolean bold) {
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFont(new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, 12));
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(border, 1),
            BorderFactory.createEmptyBorder(7, 13, 7, 13)));
    }

    private JButton makePrimaryButton(String text) {
        JButton b = new JButton(text);
        baseButton(b, STORM, MOONLIGHT, STORM, true);
        return b;
    }

    private JButton makeGhostButton(String text) {
        JButton b = new JButton(text);
        baseButton(b, CARD, STEEL, LINE, false);
        return b;
    }

    private JButton makeGhostButton(String text, java.awt.event.ActionListener act) {
        JButton b = makeGhostButton(text);
        b.addActionListener(act);
        return b;
    }

    // ===================================================================
    //  ẢNH ĐẠI DIỆN — chọn file, chép vào images/ và lưu đường dẫn
    // ===================================================================

    /** Mở hộp chọn file ảnh, chép vào {@code <dự án>/images/} rồi điền đường dẫn tương đối. */
    private void chonAnhDaiDien(JTextField target) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Chọn ảnh đại diện");
        fc.setAcceptAllFileFilterUsed(false);
        fc.setFileFilter(new FileNameExtensionFilter(
            "Ảnh (*.jpg, *.jpeg, *.png, *.gif, *.bmp, *.webp)",
            "jpg", "jpeg", "png", "gif", "bmp", "webp"));
        File current = resolveAvatarFile(target.getText());
        if (current != null) {
            fc.setSelectedFile(current);
        } else {
            File dir = new File(projectRoot(), "images");
            if (dir.isDirectory()) fc.setCurrentDirectory(dir);
        }
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File src = fc.getSelectedFile();
        if (src == null || !src.isFile()) return;
        try {
            if (ImageIO.read(src) == null) {
                JOptionPane.showMessageDialog(this,
                    "File này không đọc được như ảnh. Chọn file .jpg / .png / .gif nhé.",
                    "Không phải ảnh", JOptionPane.WARNING_MESSAGE);
                return;
            }
            File dir = new File(projectRoot(), "images");
            if (!dir.isDirectory() && !dir.mkdirs()) {
                throw new IOException("Không tạo được thư mục " + dir);
            }
            String ext = "";
            String name = src.getName();
            int dot = name.lastIndexOf('.');
            if (dot >= 0) ext = name.substring(dot + 1).toLowerCase(Locale.ROOT);
            String fileName = "nv_" + System.currentTimeMillis() + (ext.isEmpty() ? "" : "." + ext);
            File dst = new File(dir, fileName);
            Files.copy(src.toPath(), dst.toPath(), StandardCopyOption.REPLACE_EXISTING);
            target.setText("images/" + fileName);
            target.setCaretPosition(target.getText().length());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                "Không chép được ảnh:\n" + ex.getMessage(),
                "Lỗi ảnh", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Thư mục gốc dự án: nơi chứa `.env`, dự phòng là working directory. */
    private static File projectRoot() {
        try {
            String env = ClassChuoiKetNoi.getEnvPath();
            if (env != null) {
                File parent = new File(env).getParentFile();
                if (parent != null) return parent;
            }
        } catch (Throwable ignored) {
            // .env chưa có → dùng working directory
        }
        return new File(System.getProperty("user.dir", "."));
    }

    /** Tìm file ảnh từ chuỗi trong CSDL: đường dẫn tuyệt đối hoặc tương đối theo gốc dự án. */
    private static File resolveAvatarFile(String path) {
        if (path == null || path.trim().isEmpty()) return null;
        String s = path.trim().replace('\\', '/');
        File abs = new File(s);
        if (abs.isAbsolute()) return abs.isFile() ? abs : null;
        String rel = s.startsWith("/") ? s.substring(1) : s;
        File f = new File(projectRoot(), rel);
        if (f.isFile()) return f;
        f = new File(System.getProperty("user.dir", "."), rel);
        return f.isFile() ? f : null;
    }

    private JButton makeAccentButton(String text, Color accent) {
        JButton b = new JButton(text);
        baseButton(b, CARD, accent, accent, true);
        return b;
    }

    private JButton makeDangerButton(String text) {
        JButton b = new JButton(text);
        baseButton(b, ROSE, Color.WHITE, ROSE, true);
        return b;
    }

    private JButton makeMiniGhostButton(String text) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBackground(CARD);
        b.setForeground(STEEL);
        b.setFont(new Font("SansSerif", Font.PLAIN, 11));
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(LINE, 1),
            BorderFactory.createEmptyBorder(3, 7, 3, 7)));
        return b;
    }

    private JButton makeMiniAccentButton(String text) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBackground(Color.decode("#E6ECF6"));
        b.setForeground(STORM);
        b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(FROST_BLUE, 1),
            BorderFactory.createEmptyBorder(3, 8, 3, 8)));
        return b;
    }

    private JButton makeMiniDangerButton(String text) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBackground(ROSE_SOFT);
        b.setForeground(ROSE);
        b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(ROSE, 1),
            BorderFactory.createEmptyBorder(3, 8, 3, 8)));
        return b;
    }

    private static void styleMiniButton(JButton b, Color fg) {
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setOpaque(false);
        b.setForeground(fg);
        b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(fg, 1),
            BorderFactory.createEmptyBorder(4, 10, 4, 10)));
    }

    private static void styleIconButton(JButton b, Color bg) {
        b.setFocusPainted(false);
        b.setOpaque(false);
        b.setBackground(bg);
        b.setBorder(BorderFactory.createEmptyBorder(3, 5, 3, 5));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(26, 24));
        b.setMinimumSize(new Dimension(26, 24));
        b.setMaximumSize(new Dimension(26, 24));
    }

    /** Badge viên thuốc bo tròn. */
    private static JLabel badge(String text, Color fg, Color bg) {
        JLabel l = new JLabel(" " + text + " ", SwingConstants.CENTER);
        l.setOpaque(true);
        l.setBackground(bg);
        l.setForeground(fg);
        l.setFont(new Font("SansSerif", Font.BOLD, 11));
        l.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(fg.brighter().darker(), 1),
            BorderFactory.createEmptyBorder(4, 9, 4, 9)));
        l.setPreferredSize(new Dimension(120, 26));
        l.setMaximumSize(new Dimension(130, 28));
        return l;
    }

    /** Công tắc quyền Admin ở từng dòng — bấm để cấp/thu hồi ngay. */
    private JToggleButton adminSwitch(NhanVien nv) {
        JToggleButton sw = new JToggleButton(nv.admin ? "BẬT" : "TẮT");
        sw.setSelected(nv.admin);
        sw.setFocusPainted(false);
        sw.setCursor(new Cursor(Cursor.HAND_CURSOR));
        sw.setFont(new Font("SansSerif", Font.BOLD, 10));
        sw.setPreferredSize(new Dimension(58, 24));
        sw.setMinimumSize(new Dimension(58, 24));
        sw.setMaximumSize(new Dimension(58, 24));
        paintSwitch(sw, nv.admin);
        sw.setToolTipText(nv.admin
            ? "Đang là Quản trị viên — bấm để thu hồi quyền"
            : "Chưa có quyền quản trị — bấm để cấp quyền Admin");
        sw.addActionListener(e -> {
            boolean want = sw.isSelected();
            int rc = JOptionPane.showConfirmDialog(this,
                (want ? "Cấp quyền Quản trị viên cho " : "Thu hồi quyền của ")
                    + safe(nv.hoTen) + " (" + nv.maNV + ")?",
                "Phân quyền", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (rc != JOptionPane.YES_OPTION) {
                sw.setSelected(!want);
                paintSwitch(sw, !want);
                return;
            }
            try {
                if (want) capQuyenAdmin(nv.maNV);
                else thuHoiQuyenAdmin(nv.maNV);
                paintSwitch(sw, want);
                reload(want ? "cấp quyền " + nv.maNV : "thu hồi " + nv.maNV);
                toast((want ? "Đã cấp quyền Admin cho " : "Đã thu hồi quyền của ") + safe(nv.hoTen),
                      want ? GOLD : FROST_BLUE);
            } catch (SQLException ex) {
                sw.setSelected(!want);
                paintSwitch(sw, !want);
                JOptionPane.showMessageDialog(this,
                    "Không cập nhật được quyền:\n" + shortSql(ex),
                    "Lỗi phân quyền", JOptionPane.ERROR_MESSAGE);
            }
        });
        return sw;
    }

    private static void paintSwitch(JToggleButton sw, boolean on) {
        sw.setBackground(on ? Color.decode("#FBF1DE") : GREY_SOFT);
        sw.setForeground(on ? Color.decode("#8A6B21") : STEEL);
        sw.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(on ? GOLD : LINE, 1),
            BorderFactory.createEmptyBorder(2, 6, 2, 6)));
    }

    // ===================================================================
    //  ICON VECTOR TỰ VẼ (không cần file ảnh)
    // ===================================================================

    @FunctionalInterface
    private interface Painter { void paint(Graphics2D g, int s); }

    private static Icon2D icon(int size, Color color, Painter p) { return new Icon2D(size, color, p); }

    private static final class Icon2D implements javax.swing.Icon {
        final int size; final Color color; final Painter painter;
        Icon2D(int size, Color color, Painter painter) {
            this.size = size; this.color = color; this.painter = painter;
        }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.translate(x, y);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(Math.max(1.3f, size / 9f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            painter.paint(g2, size);
            g2.dispose();
        }
        @Override public int getIconWidth()  { return size; }
        @Override public int getIconHeight() { return size; }
    }

    static javax.swing.Icon eyeIcon(int s, Color c) {
        return icon(s, c, (g, n) -> {
            g.draw(new RoundRectangle2D.Float(0.5f, n * 0.28f, n - 1, n * 0.44f, n * 0.44f, n * 0.44f));
            g.fill(new Ellipse2D.Float(n / 2f - n * 0.11f, n * 0.39f, n * 0.22f, n * 0.22f));
        });
    }

    static javax.swing.Icon eyeOffIcon(int s, Color c) {
        return icon(s, c, (g, n) -> {
            g.draw(new RoundRectangle2D.Float(0.5f, n * 0.28f, n - 1, n * 0.44f, n * 0.44f, n * 0.44f));
            g.drawLine(1, n - 2, n - 2, 1);
        });
    }

    static javax.swing.Icon showAllPwdIcon(int s, Color c) {
        return icon(s, c, (g, n) -> {
            g.draw(new RoundRectangle2D.Float(0.5f, n * 0.3f, n - 1, n * 0.4f, n * 0.4f, n * 0.4f));
            g.drawLine(2, 2, n - 3, n - 3);
            g.fill(new Ellipse2D.Float(n / 2f - n * 0.1f, n * 0.4f, n * 0.2f, n * 0.2f));
        });
    }

    static javax.swing.Icon searchIcon(int s, Color c) {
        return icon(s, c, (g, n) -> {
            g.drawOval(1, 1, (int) (n * 0.62), (int) (n * 0.62));
            g.drawLine((int) (n * 0.60), (int) (n * 0.60), n - 2, n - 2);
        });
    }

    static javax.swing.Icon copyIcon(int s, Color c) {
        return icon(s, c, (g, n) -> {
            g.draw(new RoundRectangle2D.Float(1, 1, n * 0.55f, n * 0.62f, 3, 3));
            g.draw(new RoundRectangle2D.Float(4.5f, 4.5f, n * 0.55f, n * 0.62f, 3, 3));
        });
    }

    // ===================================================================
    //  HỘP THOẠI XÁC NHẬN (kiểu mẫu — header Storm + footer Moonlight-alt)
    // ===================================================================

    /**
     * Hộp thoại xác nhận theo style mẫu HTML.
     *
     * @param danger true → nút xác nhận màu rose (dùng cho thao tác xóa/hủy quyền)
     * @param onResult gọi với {@code true} khi bấm Xác nhận, {@code false} khi hủy/đóng
     */
    private void askConfirm(String title, String message, String btnText,
                            boolean danger, java.util.function.Consumer<Boolean> onResult) {
        JDialog dlg = new JDialog(ownerFrame(), "Xác nhận thao tác", true);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dlg.setUndecorated(true);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(STORM);
        header.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
        JLabel t = new JLabel(title.toUpperCase());
        t.setForeground(MOONLIGHT);
        t.setFont(new Font("SansSerif", Font.BOLD, 11));
        header.add(t, BorderLayout.WEST);
        JButton x = new JButton("✕");
        styleIconButton(x, STORM);
        x.setForeground(FROST_BLUE);
        x.addActionListener(e -> { onResult.accept(false); dlg.dispose(); });
        header.add(x, BorderLayout.EAST);

        JLabel msg = new JLabel("<html><div style='width:330px'>" + message.replace("\n", "<br>") + "</div></html>");
        msg.setForeground(OXFORD);
        msg.setFont(new Font("SansSerif", Font.PLAIN, 13));
        JPanel body = new JPanel(new BorderLayout());
        body.setBackground(MOONLIGHT);
        body.setBorder(BorderFactory.createEmptyBorder(18, 18, 16, 18));
        body.add(msg, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setBackground(CARD_ALT);
        footer.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, LINE),
            BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        JButton cancel = new JButton("Hủy");
        baseButton(cancel, WHITE, OXFORD, STEEL, false);
        cancel.setPreferredSize(new Dimension(110, 34));
        cancel.addActionListener(e -> { onResult.accept(false); dlg.dispose(); });
        JButton ok = new JButton(btnText);
        if (danger) baseButton(ok, Color.decode("#E3516A"), Color.WHITE, ROSE_LINE, true);
        else baseButton(ok, STORM, MOONLIGHT, OXFORD, true);
        ok.setPreferredSize(new Dimension(120, 34));
        ok.addActionListener(e -> { onResult.accept(true); dlg.dispose(); });
        footer.add(cancel);
        footer.add(ok);

        JPanel box = new JPanel(new BorderLayout());
        box.setBackground(MOONLIGHT);
        box.setBorder(BorderFactory.createLineBorder(danger ? ROSE_LINE : STORM, 1));
        box.add(header, BorderLayout.NORTH);
        box.add(body, BorderLayout.CENTER);
        box.add(footer, BorderLayout.SOUTH);

        dlg.setContentPane(box);
        dlg.pack();
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    /** Sao chép vào clipboard + toast nhận xét. */
    private void copyToClipboard(String text, String label) {
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard()
                   .setContents(new StringSelection(text), null);
            toast("Đã sao chép " + label + ": " + text, FROST_BLUE);
        } catch (Exception ex) {
            toast("Không thể sao chép tự động.", ROSE_LINE);
        }
    }

    /** Nút nhỏ dùng trong dòng bảng (kiểu w-[76px] h-7 của mẫu). */
    private static JButton rowButton(String text, Color bg, Color fg, Color border, int w, int h) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setBackground(bg);
        b.setForeground(fg);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setPreferredSize(new Dimension(w, h));
        b.setMinimumSize(new Dimension(w, h));
        b.setMaximumSize(new Dimension(w, h));
        b.setBorder(BorderFactory.createLineBorder(border, 1));
        return b;
    }

    /** Viền trạng thái của nhân viên (đang làm / tạm nghỉ / đã nghỉ việc). */
    private static JLabel statusPill(NhanVien nv) {
        String t = nv.tinhTrangSafe();
        Color bg, fg, bd;
        if (t.contains("Đang")) {
            bg = new Color(209, 216, 221); fg = OXFORD; bd = FROST_BLUE;
        } else if (t.contains("Tạm")) {
            bg = CARD_ALT; fg = STORM; bd = LINE;
        } else {
            bg = MOONLIGHT; fg = STEEL; bd = LINE;
        }
        JLabel l = new JLabel("  " + (t.isEmpty() ? "Chưa cập nhật" : t) + "  ");
        l.setOpaque(true);
        l.setBackground(bg);
        l.setForeground(fg);
        l.setFont(new Font("SansSerif", Font.BOLD, 10));
        l.setBorder(BorderFactory.createLineBorder(bd, 1));
        l.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(bd, 1),
                BorderFactory.createEmptyBorder(3, 7, 3, 7)));
        return l;
    }

    /** Badge vai trò: Quản trị viên (tối) hoặc Nhân viên (sáng). */
    private static JLabel rolePill(NhanVien nv) {
        JLabel l = nv.admin
                ? new JLabel(" Quản trị viên (" + nullSafe(nv.maAdmin) + ") ")
                : new JLabel(" Nhân viên ");
        l.setOpaque(true);
        if (nv.admin) {
            l.setBackground(OXFORD);
            l.setForeground(MOONLIGHT);
            l.setFont(new Font("SansSerif", Font.BOLD, 11));
            l.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(OXFORD, 1),
                    BorderFactory.createEmptyBorder(3, 7, 3, 7)));
        } else {
            l.setBackground(CARD_ALT);
            l.setForeground(STEEL);
            l.setFont(new Font("SansSerif", Font.PLAIN, 11));
            l.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(LINE, 1),
                    BorderFactory.createEmptyBorder(3, 7, 3, 7)));
        }
        return l;
    }

    /** Công tắc tròn kiểu mẫu (track bo tròn + nút tròn), vẽ lại hoàn toàn. */
    private static final class SwitchBtn extends JToggleButton {
        SwitchBtn(boolean on) {
            super();
            setSelected(on);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(30, 16));
            setMinimumSize(new Dimension(30, 16));
            setMaximumSize(new Dimension(30, 16));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean on = isSelected();
            int w = getWidth(), h = getHeight();
            g2.setColor(on ? STORM : LINE);
            g2.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, h, h));
            int r = h - 4;
            int x = on ? (w - 3 - r) : 3;
            g2.setColor(MOONLIGHT);
            g2.fill(new Ellipse2D.Double(x, 2, r, r));
            g2.dispose();
        }
    }

    // ===================================================================
    //  AVATAR TRÒN (chữ cái đầu)
    // ===================================================================

    private final class AvatarPanel extends JPanel {
        private final String initials;
        private final boolean admin;
        private final String imagePath;
        private Image img;
        private boolean imgTried;

        AvatarPanel(String initials, boolean admin) {
            this(initials, admin, null);
        }

        AvatarPanel(String initials, boolean admin, String imagePath) {
            this.initials = initials;
            this.admin = admin;
            this.imagePath = imagePath;
            setOpaque(false);
            setPreferredSize(new Dimension(AVATAR_SIZE, AVATAR_SIZE));
            setMinimumSize(new Dimension(AVATAR_SIZE, AVATAR_SIZE));
            setMaximumSize(new Dimension(AVATAR_SIZE, AVATAR_SIZE));
            setToolTipText(admin ? "Quản trị viên" : "Nhân viên");
        }

        /** Nạp ảnh một lần; lỗi/không có ảnh → trả null để vẽ chữ cái đầu. */
        private Image loadImage() {
            if (!imgTried) {
                imgTried = true;
                File f = resolveAvatarFile(imagePath);
                if (f != null) {
                    try {
                        img = ImageIO.read(f);
                    } catch (IOException ignored) {
                        img = null;
                    }
                }
            }
            return img;
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int d = Math.min(getWidth(), getHeight());
            Image photo = loadImage();
            if (photo != null && photo.getWidth(this) > 0 && photo.getHeight(this) > 0) {
                // Ảnh thật: cắt tròn, phủ kín ô vuông
                Shape old = g2.getClip();
                g2.setClip(new Ellipse2D.Double(0, 0, d, d));
                double scale = Math.max(d / (double) photo.getWidth(this),
                                        d / (double) photo.getHeight(this));
                int w = (int) Math.ceil(photo.getWidth(this) * scale);
                int h = (int) Math.ceil(photo.getHeight(this) * scale);
                g2.drawImage(photo, (d - w) / 2, (d - h) / 2, w, h, this);
                g2.setClip(old);
                g2.setColor(admin ? GOLD : FROST_BLUE);
                g2.setStroke(new BasicStroke(2f));
                g2.draw(new Ellipse2D.Double(1, 1, d - 2, d - 2));
            } else {
                g2.setColor(admin ? GOLD : FROST_BLUE);
                g2.fill(new Ellipse2D.Double(0, 0, d, d));
                g2.setColor(admin ? Color.decode("#5A4413") : OXFORD);
                g2.setFont(new Font("SansSerif", Font.BOLD, Math.max(9, d * 2 / 5)));
                FontMetrics fm = g2.getFontMetrics();
                int tx = (d - fm.stringWidth(initials)) / 2;
                int ty = (d - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(initials, tx, ty);
            }
            g2.dispose();
        }
    }
}
