package NhanVien;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JWindow;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.Timer;
import javax.swing.border.Border;
import javax.swing.filechooser.FileNameExtensionFilter;

import ClassChucNang.AppIcons;
import ClassChucNang.ClassChuoiKetNoi;
import ClassChucNang.DownloadButton;

/**
 * FORM QUẢN LÝ KHO — Nhân viên/Admin (nhúng trong Trang Chủ).
 *
 * <p>Chuyển thể từ mẫu HTML "Quản Lý Kho — TECHSHOP ERP" sang Swing, bám
 * đúng schema thật của DB {@code HeThongThuongMaiDienTuKNNN}:</p>
 * <ul>
 *   <li>{@code dbo.Kho} — CRUD (MaKho, MaAdmin, TenKho, DiaChi, SoDienThoai,
 *       NguoiTao/NguoiSua/NgayTao/NgaySua)</li>
 *   <li>{@code dbo.TonKho} + {@code SanPham} — xem tồn kho theo kho</li>
 *   <li>{@code dbo.PhieuNhap} — xem phiếu nhập</li>
 *   <li>{@code dbo.PhieuDieuChuyen} — xem phiếu điều chuyển</li>
 * </ul>
 *
 * <p>Palette Moonlight: #F0ECDD #8BA3C5 #495B7D #23354D #02122F, card #F7F4EA,
 * alt #E5DEC9, border #D5CEBC, rose #E3516A/#BE123C.</p>
 */
public class FormQLKho extends JPanel {

    // ===== Palette =====
    private static final Color MOONLIGHT  = Color.decode("#F0ECDD");
    private static final Color FROST_BLUE = Color.decode("#8BA3C5");
    private static final Color STEEL      = Color.decode("#495B7D");
    private static final Color STORM      = Color.decode("#23354D");
    private static final Color OXFORD     = Color.decode("#02122F");
    private static final Color CARD       = Color.decode("#F7F4EA");
    private static final Color CARD_ALT   = Color.decode("#E5DEC9");
    private static final Color LINE       = Color.decode("#D5CEBC");
    private static final Color WHITE      = Color.decode("#FFFFFF");
    private static final Color ICE        = Color.decode("#E8EEF6");
    private static final Color ROSE       = Color.decode("#E3516A");
    private static final Color ROSE_LINE  = Color.decode("#BE123C");
    private static final Color ROSE_SOFT  = Color.decode("#F3DEDB");

    private static final SimpleDateFormat DF = new SimpleDateFormat("yyyy-MM-dd HH:mm");
    private static final DecimalFormat MONEY = new DecimalFormat("#,###");

    // ===== Session =====
    private final String username;
    private String maAdmin; // tra từ TaiKhoanAD nếu có
    private Runnable onClose;

    // ===== Data =====
    private final List<Kho> allKho = new ArrayList<>();
    private final List<Kho> filteredKho = new ArrayList<>();
    private final Set<String> selected = new LinkedHashSet<>();
    private String activeMaKho;
    private String sortField;
    private boolean sortAsc = true;

    // ===== View state =====
    private final CardLayout viewCards = new CardLayout();
    private final JPanel viewRoot = new JPanel(viewCards);
    private String currentView = "warehouses";

    // Sidebar nội bộ FormQLKho (thu gọn/mở rộng)
    private JPanel khoSidebar;
    private boolean khoSidebarCollapsed = false;
    private JLabel khoSideCap;
    private JLabel khoSideTitle;
    private JLabel khoSideWho;
    private JButton khoSidebarToggle;
    private final List<JButton> khoNavButtons = new ArrayList<>();
    private final List<String> khoNavTexts = new ArrayList<>();
    private final List<String> khoNavViews = new ArrayList<>();

    // ===== UI refs =====
    private final JPanel tableBody = new JPanel();
    private final JLabel lblDetail = new JLabel("Chọn một kho hàng để xem chi tiết địa chỉ, tồn kho và nhật ký tạo/sửa.");
    private final JLabel lblStatus = new JLabel("0 bản ghi");
    private final JLabel lblBulk = new JLabel("Đã chọn 0 kho hàng");
    private final JPanel bulkBar = new JPanel(new BorderLayout(10, 0));
    private final JCheckBox chkAll = new JCheckBox();

    private final JTextField txtSearch = new JTextField();
    private final JComboBox<String> cboAdminFilter = new JComboBox<>();

    private final JLabel statTotalWh = bigStat();
    private final JLabel statTotalStock = bigStat();
    private final JLabel statActiveWh = bigStat();
    private final JLabel statImport = bigStat();
    private final JLabel statReceiptCount = smallStat();
    private final JLabel statTransferCount = smallStat();
    private final JLabel statInactive = bigStat();

    // Tồn theo kho (nested): danh sách kho -> sản phẩm trong kho
    private final java.awt.CardLayout stockCards = new java.awt.CardLayout();
    private final JPanel stockCardsPanel = new JPanel(stockCards);
    private final JPanel stockWarehouseBody = new JPanel();
    private final JPanel stockProductBody = new JPanel();
    private final JLabel lblStockProductsTitle = new JLabel("Sản phẩm trong kho");
    // Phiếu nhập kho (nested)
    private final java.awt.CardLayout receiptCards = new java.awt.CardLayout();
    private final JPanel receiptCardsPanel = new JPanel(receiptCards);
    private final JLabel lblReceiptDetailTitle = new JLabel("Chi tiết phiếu nhập");
    // Phiếu điều chuyển (nested)
    private final java.awt.CardLayout transferCards = new java.awt.CardLayout();
    private final JPanel transferCardsPanel = new JPanel(transferCards);
    private final JLabel lblTransferDetailTitle = new JLabel("Chi tiết phiếu điều chuyển");
    private String selectedTransferMaDC = "";
    private boolean suppressStockFilter = false;
    private boolean suppressReceiptFilter = false;
    private boolean suppressTransferFilter = false;
    private Runnable onOpenNhapHang;
    private Runnable onOpenPhieuDieuChuyen;
    private java.util.function.Consumer<String> onEditPhieuDieuChuyen;
    public void setOnOpenNhapHang(Runnable r) { this.onOpenNhapHang = r; }
    public void setOnOpenPhieuDieuChuyen(Runnable r) { this.onOpenPhieuDieuChuyen = r; }
    public void setOnEditPhieuDieuChuyen(java.util.function.Consumer<String> r) { this.onEditPhieuDieuChuyen = r; }

    // ===== Model =====
    private static final class Kho {
        String maKho, maAdmin, tenKho, diaChi, sdt, nguoiTao, nguoiSua;
        Date ngayTao, ngaySua;
        int tonKho; // computed
        Kho(String maKho, String maAdmin, String tenKho, String diaChi, String sdt,
            String nguoiTao, String nguoiSua, Date ngayTao, Date ngaySua) {
            this.maKho = maKho; this.maAdmin = maAdmin; this.tenKho = tenKho;
            this.diaChi = diaChi; this.sdt = sdt; this.nguoiTao = nguoiTao;
            this.nguoiSua = nguoiSua; this.ngayTao = ngayTao; this.ngaySua = ngaySua;
        }
    }

    public FormQLKho() { this("admin"); }

    public FormQLKho(String username) {
        this.username = (username == null || username.trim().isEmpty()) ? "admin" : username.trim();
        resolveMaAdmin();
        setBackground(MOONLIGHT);
        setLayout(new BorderLayout());
        buildUi();
        bindShortcuts();
        reloadAll();
    }

    public void setOnClose(Runnable onClose) { this.onClose = onClose; }

    private Frame ownerFrame() {
        Window w = SwingUtilities.getWindowAncestor(this);
        return (w instanceof Frame) ? (Frame) w : null;
    }

    private void closeView() { if (onClose != null) onClose.run(); }

    // ================================================================
    //  DB
    // ================================================================
    private void resolveMaAdmin() {
        String sql = "SELECT MaAdmin FROM dbo.TaiKhoanAD WHERE TenDangNhap = ?";
        try (Connection c = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                maAdmin = rs.next() ? rs.getString(1) : null;
            }
        } catch (SQLException ex) {
            maAdmin = null;
        }
    }

    private void reloadAll() {
        loadKho();
        applyFilter();
        renderKhoTable();
        renderStockView();
        renderReceiptView();
        renderTransferView();
        updateStats();
        updateDetail();
    }

    private void loadKho() {
        allKho.clear();
        String sql = "SELECT k.MaKho, k.MaAdmin, k.TenKho, k.DiaChi, k.SoDienThoai, "
                   + "k.NguoiTao, k.NguoiSua, k.NgayTao, k.NgaySua, "
                   + "ISNULL(SUM(t.SoLuongTon),0) AS TongTon "
                   + "FROM dbo.Kho k LEFT JOIN dbo.TonKho t ON t.MaKho = k.MaKho "
                   + "GROUP BY k.MaKho,k.MaAdmin,k.TenKho,k.DiaChi,k.SoDienThoai,k.NguoiTao,k.NguoiSua,k.NgayTao,k.NgaySua "
                   + "ORDER BY k.NgayTao DESC, k.MaKho";
        try (Connection c = ClassChuoiKetNoi.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Kho k = new Kho(
                    rs.getString("MaKho"), rs.getString("MaAdmin"),
                    rs.getString("TenKho"), rs.getString("DiaChi"),
                    rs.getString("SoDienThoai"), rs.getString("NguoiTao"),
                    rs.getString("NguoiSua"), rs.getTimestamp("NgayTao"),
                    rs.getTimestamp("NgaySua"));
                k.tonKho = rs.getInt("TongTon");
                allKho.add(k);
            }
        } catch (SQLException ex) {
            toast("Không đọc được dbo.Kho: " + ex.getMessage(), ROSE_LINE);
        }
        if (activeMaKho == null && !allKho.isEmpty()) activeMaKho = allKho.get(0).maKho;
        if (activeMaKho != null && allKho.stream().noneMatch(k -> k.maKho.equals(activeMaKho))) {
            activeMaKho = allKho.isEmpty() ? null : allKho.get(0).maKho;
        }
        rebuildAdminFilter();
    }

    private void rebuildAdminFilter() {
        Object old = cboAdminFilter.getSelectedItem();
        cboAdminFilter.removeAllItems();
        cboAdminFilter.addItem("Admin phụ trách: Tất cả");
        LinkedHashSet<String> seen = new LinkedHashSet<>();
        for (Kho k : allKho) if (k.maAdmin != null && seen.add(k.maAdmin)) cboAdminFilter.addItem(k.maAdmin);
        if (old != null) cboAdminFilter.setSelectedItem(old);
        if (cboAdminFilter.getSelectedIndex() < 0) cboAdminFilter.setSelectedIndex(0);
    }

    private void applyFilter() {
        String kw = txtSearch.getText().trim().toLowerCase(Locale.ROOT);
        String admin = String.valueOf(cboAdminFilter.getSelectedItem());
        boolean allAdmin = admin == null || admin.startsWith("Admin phụ trách");
        filteredKho.clear();
        for (Kho k : allKho) {
            boolean okKw = kw.isEmpty()
                || contains(k.maKho, kw) || contains(k.tenKho, kw)
                || contains(k.diaChi, kw) || contains(k.sdt, kw);
            boolean okAd = allAdmin || (k.maAdmin != null && k.maAdmin.equals(admin));
            if (okKw && okAd) filteredKho.add(k);
        }
        if (sortField != null) {
            filteredKho.sort((a, b) -> {
                int cmp;
                if ("tonKho".equals(sortField)) cmp = Integer.compare(a.tonKho, b.tonKho);
                else if ("tenKho".equals(sortField)) cmp = safe(a.tenKho).compareToIgnoreCase(safe(b.tenKho));
                else cmp = safe(a.maKho).compareToIgnoreCase(safe(b.maKho));
                return sortAsc ? cmp : -cmp;
            });
        }
    }

    private static boolean contains(String s, String kw) {
        return s != null && s.toLowerCase(Locale.ROOT).contains(kw);
    }
    private String comboMaStr(Object v) {
        if (v == null) return "";
        String s = String.valueOf(v).trim();
        int i = s.indexOf(" — ");
        if (i > 0) return s.substring(0, i).trim();
        int j = s.indexOf(" - ");
        return j > 0 ? s.substring(0, j).trim() : s;
    }

    private static String safe(String s) { return s == null ? "" : s; }

    private boolean insertKho(Kho k) {
        String sql = "INSERT INTO dbo.Kho (MaKho, MaAdmin, TenKho, DiaChi, SoDienThoai, NguoiTao, NguoiSua, NgayTao, NgaySua) "
                   + "VALUES (?,?,?,?,?,?,?,?,?)";
        Timestamp now = new Timestamp(System.currentTimeMillis());
        try (Connection c = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, k.maKho); ps.setString(2, k.maAdmin);
            ps.setString(3, k.tenKho); ps.setString(4, k.diaChi);
            ps.setString(5, k.sdt); ps.setString(6, k.nguoiTao);
            ps.setString(7, k.nguoiSua); ps.setTimestamp(8, now); ps.setTimestamp(9, now);
            ps.executeUpdate();
            return true;
        } catch (SQLException ex) {
            toast("Thêm kho thất bại: " + ex.getMessage(), ROSE_LINE);
            return false;
        }
    }

    private boolean updateKho(Kho k) {
        String sql = "UPDATE dbo.Kho SET MaAdmin=?, TenKho=?, DiaChi=?, SoDienThoai=?, NguoiSua=?, NgaySua=? WHERE MaKho=?";
        try (Connection c = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, k.maAdmin); ps.setString(2, k.tenKho);
            ps.setString(3, k.diaChi); ps.setString(4, k.sdt);
            ps.setString(5, k.nguoiSua);
            ps.setTimestamp(6, new Timestamp(System.currentTimeMillis()));
            ps.setString(7, k.maKho);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            toast("Cập nhật kho thất bại: " + ex.getMessage(), ROSE_LINE);
            return false;
        }
    }

    private boolean deleteKho(String maKho) {
        String sql = "DELETE FROM dbo.Kho WHERE MaKho=?";
        try (Connection c = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maKho);
            ps.executeUpdate();
            return true;
        } catch (SQLException ex) {
            toast("Xóa kho thất bại (có thể đang có tồn kho/phiếu): " + ex.getMessage(), ROSE_LINE);
            return false;
        }
    }
    // ================================================================
    //  UI
    // ================================================================
    private void buildUi() {
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(buildTitleBar());
        top.add(buildMenuBar());
        add(top, BorderLayout.NORTH);

        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(MOONLIGHT);
        main.add(buildSidebar(), BorderLayout.WEST);

        viewRoot.setOpaque(false);
        viewRoot.add(buildWarehouseView(), "warehouses");
        viewRoot.add(buildStockView(), "stock");
        viewRoot.add(buildReceiptView(), "receipts");
        viewRoot.add(buildTransferView(), "transfers");

        main.add(viewRoot, BorderLayout.CENTER);
        add(main, BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
    }

    private JPanel buildTitleBar() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(OXFORD);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0,0,1,0,STORM),
            BorderFactory.createEmptyBorder(6,12,6,12)));
        JLabel left = new JLabel("  TECHSHOP ERP — Quản Lý Kho Hàng, Tồn Kho & Điều Chuyển");
        left.setForeground(MOONLIGHT); left.setFont(new Font("SansSerif", Font.BOLD, 12));
        JLabel badge = chip("Module Kho (dbo.Kho)");
        JPanel l = new JPanel(new FlowLayout(FlowLayout.LEFT,0,0)); l.setOpaque(false);
        JLabel logo = new JLabel(AppIcons.warehouse(14, FROST_BLUE), SwingConstants.CENTER);
        logo.setOpaque(true); logo.setBackground(STORM);
        logo.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(139,163,197,120)),
            BorderFactory.createEmptyBorder(3,3,3,3)));
        logo.setPreferredSize(new Dimension(24,24));
        logo.setToolTipText("Phân hệ Kho hàng");
        l.add(logo); l.add(left); l.add(Box.createHorizontalStrut(8)); l.add(badge);
        p.add(l, BorderLayout.WEST);

        JPanel r = new JPanel(new FlowLayout(FlowLayout.RIGHT,4,0)); r.setOpaque(false);
        JButton close = winBtn(AppIcons.close(13, FROST_BLUE), true, e -> closeView());
        r.add(winBtn(AppIcons.minimize(13, FROST_BLUE), false, e -> {}));
        r.add(winBtn(AppIcons.maximize(12, FROST_BLUE), false, e -> {}));
        r.add(close);
        p.add(r, BorderLayout.EAST);
        return p;
    }

    private JPanel buildMenuBar() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(STORM);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0,0,1,0,OXFORD),
            BorderFactory.createEmptyBorder(4,10,4,10)));
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT,6,0)); left.setOpaque(false);
        left.add(menuBtn("Thêm kho (F2)", e -> openEditor(null)));
        DownloadButton btnXls = new DownloadButton("Xuất Excel", 128, 30);
        btnXls.setToolTipText("Xuất danh sách kho ra Excel (.xls) — F4");
        btnXls.addActionListener(e -> exportExcel(filteredKho, "DanhSachKho"));
        left.add(btnXls);
        left.add(menuBtn("Làm mới (F5)", e -> reloadAll()));
        p.add(left, BorderLayout.WEST);
        JLabel who = new JLabel("Người thao tác: " + username + (maAdmin != null ? " ("+maAdmin+")" : ""));
        who.setForeground(FROST_BLUE); who.setFont(new Font("SansSerif", Font.BOLD, 11));
        p.add(who, BorderLayout.EAST);
        return p;
    }

    private JPanel buildSidebar() {
        khoNavButtons.clear();
        khoNavTexts.clear();
        khoNavViews.clear();

        khoSidebar = new JPanel();
        khoSidebar.setBackground(OXFORD);
        khoSidebar.setPreferredSize(new Dimension(210, 0));
        khoSidebar.setLayout(new GridBagLayout());
        khoSidebar.setBorder(BorderFactory.createMatteBorder(0,0,0,1,STORM));

        JPanel head = new JPanel(new BorderLayout(4, 0));
        head.setOpaque(false);
        head.setBorder(BorderFactory.createEmptyBorder(14,14,10,10));
        head.setMaximumSize(new Dimension(999, 60));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        khoSideCap = new JLabel("PHÂN HỆ KHO HÀNG");
        khoSideCap.setForeground(FROST_BLUE);
        khoSideCap.setFont(new Font("SansSerif", Font.BOLD, 10));
        khoSideTitle = new JLabel("Quản Lý Kho");
        khoSideTitle.setForeground(MOONLIGHT);
        khoSideTitle.setFont(new Font("SansSerif", Font.BOLD, 14));
        titles.add(khoSideCap);
        titles.add(Box.createVerticalStrut(2));
        titles.add(khoSideTitle);

        khoSidebarToggle = new JButton(AppIcons.collapse(15, FROST_BLUE));
        khoSidebarToggle.setForeground(FROST_BLUE);
        khoSidebarToggle.setBackground(STORM);
        khoSidebarToggle.setFocusPainted(false);
        khoSidebarToggle.setBorder(BorderFactory.createLineBorder(FROST_BLUE, 1));
        khoSidebarToggle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        khoSidebarToggle.setPreferredSize(new Dimension(28, 28));
        khoSidebarToggle.setToolTipText("Thu gọn / Mở rộng sidebar kho");
        khoSidebarToggle.addActionListener(e -> toggleKhoSidebar());

        head.add(titles, BorderLayout.CENTER);
        head.add(khoSidebarToggle, BorderLayout.EAST);
        addSidebarRow(head, false);

        addSidebarRow(navBtn("Danh sách kho hàng", "warehouses"), false);
        addSidebarRow(Box.createVerticalStrut(4), false);
        addSidebarRow(navBtn("Tồn kho theo kho", "stock"), false);
        addSidebarRow(Box.createVerticalStrut(4), false);
        addSidebarRow(navBtn("Phiếu nhập kho", "receipts"), false);
        addSidebarRow(Box.createVerticalStrut(4), false);
        addSidebarRow(navBtn("Phiếu điều chuyển", "transfers"), false);
        addSidebarRow(Box.createVerticalGlue(), true);

        JPanel foot = new JPanel(new BorderLayout(8,0)); foot.setBackground(OXFORD);
        foot.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1,0,0,0,STORM),
            BorderFactory.createEmptyBorder(10,12,10,12)));
        khoSideWho = new JLabel("<html><b style='color:#F0ECDD'>" + esc(username) + "</b><br><span style='color:#8BA3C5;font-size:10px'>"
            + (maAdmin != null ? "Admin " + esc(maAdmin) : "Nhân viên") + "</span></html>");
        foot.add(khoSideWho, BorderLayout.CENTER);
        foot.setMaximumSize(new Dimension(999, 60));
        addSidebarRow(foot, false);
        refreshNavIcons();
        return khoSidebar;
    }

    /** Xếp từng hàng của sidebar kho thành 1 cột: luôn căn trái và rộng hết bề ngang sidebar. */
    private void addSidebarRow(java.awt.Component comp, boolean stretchVertical) {
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.gridy = khoSidebar.getComponentCount();
        gc.weightx = 1.0;
        gc.weighty = stretchVertical ? 1.0 : 0.0;
        gc.fill = stretchVertical ? GridBagConstraints.BOTH : GridBagConstraints.HORIZONTAL;
        gc.anchor = GridBagConstraints.NORTHWEST;
        gc.insets = new Insets(0, 0, 0, 0);
        khoSidebar.add(comp, gc);
    }

    private JButton navBtn(String text, String view) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                boolean active = view.equals(currentView);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(active ? STORM : getModel().isRollover() ? new Color(35,53,77,170) : OXFORD);
                g2.fillRoundRect(6,0,getWidth()-12,getHeight(),10,10);
                if (active) { g2.setColor(new Color(139,163,197,90)); g2.drawRoundRect(6,0,getWidth()-13,getHeight()-1,10,10); }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setForeground(MOONLIGHT); b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setIcon(navIconFor(view, MOONLIGHT));
        b.setIconTextGap(9);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setBorder(BorderFactory.createEmptyBorder(8,14,8,10));
        b.setContentAreaFilled(false); b.setFocusPainted(false); b.setOpaque(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setMaximumSize(new Dimension(999, 38)); b.setAlignmentX(LEFT_ALIGNMENT);
        b.setToolTipText(text);
        b.addActionListener(e -> switchView(view));
        khoNavButtons.add(b);
        khoNavTexts.add(text);
        khoNavViews.add(view);
        return b;
    }

    /** Icon tương ứng từng view của phân hệ kho. */
    private static javax.swing.Icon navIconFor(String view, Color color) {
        if ("stock".equals(view))     return AppIcons.boxes(16, color);
        if ("receipts".equals(view))  return AppIcons.receipt(16, color);
        if ("transfers".equals(view)) return AppIcons.transfer(16, color);
        return AppIcons.list(16, color);
    }

    /** Tô lại icon: view đang mở dùng Frost Blue, các view khác dùng Moonlight. */
    private void refreshNavIcons() {
        for (int i = 0; i < khoNavButtons.size(); i++) {
            String view = khoNavViews.get(i);
            khoNavButtons.get(i).setIcon(navIconFor(view, view.equals(currentView) ? FROST_BLUE : MOONLIGHT));
        }
    }

    private void toggleKhoSidebar() {
        khoSidebarCollapsed = !khoSidebarCollapsed;
        int w = khoSidebarCollapsed ? 52 : 210;
        khoSidebar.setPreferredSize(new Dimension(w, 0));
        khoSidebar.setMinimumSize(new Dimension(w, 0));
        khoSidebar.setMaximumSize(new Dimension(w, Integer.MAX_VALUE));

        JPanel titlesPanel = (khoSideCap != null && khoSideCap.getParent() instanceof JPanel tp) ? tp : null;
        if (titlesPanel != null) titlesPanel.setVisible(!khoSidebarCollapsed);
        if (khoSideCap != null) khoSideCap.setVisible(!khoSidebarCollapsed);
        if (khoSideTitle != null) khoSideTitle.setVisible(!khoSidebarCollapsed);

        if (khoSideWho != null) {
            khoSideWho.setVisible(!khoSidebarCollapsed);
            java.awt.Container foot = khoSideWho.getParent();
            if (foot instanceof JPanel fp) {
                Component avComp = null;
                for (Component c : fp.getComponents()) if (c != khoSideWho) { avComp = c; break; }
                fp.removeAll();
                fp.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1,0,0,0,STORM),
                    BorderFactory.createEmptyBorder(10, khoSidebarCollapsed ? 8 : 12, 10, khoSidebarCollapsed ? 8 : 12)));
                if (khoSidebarCollapsed) {
                    fp.setLayout(new FlowLayout(FlowLayout.CENTER, 0, 0));
                    if (avComp != null) fp.add(avComp);
                } else {
                    fp.setLayout(new BorderLayout(8, 0));
                    if (avComp != null) fp.add(avComp, BorderLayout.WEST);
                    fp.add(khoSideWho, BorderLayout.CENTER);
                }
            }
        }

        if (khoSidebarToggle != null) {
            khoSidebarToggle.setIcon(khoSidebarCollapsed
                ? AppIcons.expand(15, FROST_BLUE)
                : AppIcons.collapse(15, FROST_BLUE));
            khoSidebarToggle.setToolTipText(khoSidebarCollapsed ? "Mở rộng sidebar kho" : "Thu gọn sidebar kho");
            java.awt.Container head = khoSidebarToggle.getParent();
            if (head instanceof JPanel hp) {
                hp.removeAll();
                if (khoSidebarCollapsed) {
                    hp.setLayout(new FlowLayout(FlowLayout.CENTER, 0, 0));
                    hp.setBorder(BorderFactory.createEmptyBorder(12, 0, 10, 0));
                    hp.add(khoSidebarToggle);
                } else {
                    hp.setLayout(new BorderLayout(4, 0));
                    hp.setBorder(BorderFactory.createEmptyBorder(14, 14, 10, 10));
                    if (titlesPanel != null) hp.add(titlesPanel, BorderLayout.CENTER);
                    hp.add(khoSidebarToggle, BorderLayout.EAST);
                }
            }
        }
        for (int i = 0; i < khoNavButtons.size(); i++) {
            JButton b = khoNavButtons.get(i);
            String full = khoNavTexts.get(i);
            if (khoSidebarCollapsed) {
                b.setText("");
                b.setHorizontalAlignment(SwingConstants.CENTER);
                b.setBorder(BorderFactory.createEmptyBorder(8, 4, 8, 4));
                b.setFont(new Font("SansSerif", Font.BOLD, 11));
            } else {
                b.setText(full);
                b.setHorizontalAlignment(SwingConstants.LEFT);
                b.setBorder(BorderFactory.createEmptyBorder(8,14,8,10));
                b.setFont(new Font("SansSerif", Font.BOLD, 12));
            }
        }
        refreshNavIcons();
        khoSidebar.revalidate();
        khoSidebar.repaint();
        java.awt.Container p = khoSidebar.getParent();
        if (p != null) { p.revalidate(); p.repaint(); }
    }

    private void switchView(String view) {
        currentView = view;
        viewCards.show(viewRoot, view);
        refreshNavIcons();
        if ("warehouses".equals(view)) { renderKhoTable(); updateStats(); updateDetail(); lblStatus.setText(filteredKho.size()+" kho"); }
        else if ("stock".equals(view)) { renderStockView(); lblStatus.setText(stockWarehouseBody.getComponentCount()+" kho"); }
        else if ("receipts".equals(view)) { renderReceiptView(); }
        else if ("transfers".equals(view)) { renderTransferView(); }
        repaint();
    }
    // ===== Warehouse view =====
    private JPanel buildWarehouseView() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(MOONLIGHT);

        JPanel header = new JPanel(new BorderLayout(10,0));
        header.setBackground(MOONLIGHT);
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0,0,1,0,LINE),
            BorderFactory.createEmptyBorder(12,18,12,18)));
        JLabel title = new JLabel("<html><div style='font-size:16px;font-weight:800;color:#02122F'>Quản Lý Kho Hàng</div>"
            + "<div style='font-size:11px;color:#495B7D'>Thêm, sửa, xóa danh mục kho, theo dõi tồn kho và xuất báo cáo Excel</div></html>");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0)); actions.setOpaque(false);
        DownloadButton exp = new DownloadButton("Xuất Excel", 150, 34); exp.addActionListener(e -> exportExcel(filteredKho, "DanhSachKho"));
        JButton add = primaryBtn("+ Thêm kho mới"); add.addActionListener(e -> openEditor(null));
        actions.add(exp); actions.add(add);
        header.add(title, BorderLayout.WEST); header.add(actions, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        JPanel content = new JPanel(); content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(12,14,12,14));

        content.add(buildStatsRow());
        content.add(Box.createVerticalStrut(10));
        content.add(buildKhoTableBlock());
        root.add(content, BorderLayout.CENTER);
        return root;
    }

    private JPanel buildStatsRow() {
        JPanel row = new JPanel(new java.awt.GridLayout(1,4,10,10));
        row.setOpaque(false); row.setMaximumSize(new Dimension(9999, 120));
        row.add(statCardDark("Tổng số kho", statTotalWh, "Hệ thống kho", "Tổng tồn kho:", statTotalStock));
        row.add(statCardLight("Kho đang hoạt động", statActiveWh, "Vận hành", FROST_BLUE));
        row.add(statCardIce("Tổng giá trị nhập", statImport, "Phiếu nhập", "Số phiếu nhập:", statReceiptCount));
        row.add(statCardLight("Điều chuyển liên kho", statTransferCount, "Kiểm soát", OXFORD));
        // adjust labels
        statTotalStock.setFont(new Font("SansSerif", Font.BOLD, 13));
        statReceiptCount.setFont(new Font("SansSerif", Font.BOLD, 13));
        statTransferCount.setFont(new Font("SansSerif", Font.BOLD, 22));
        return row;
    }

    private JPanel statCardDark(String label, JLabel value, String chipText, String sub, JLabel subVal) {
        JPanel p = roundedPanel(new Color(35,53,77), OXFORD);
        p.setLayout(new BorderLayout(0,4));
        p.setBorder(BorderFactory.createEmptyBorder(12,14,12,14));
        JPanel top = new JPanel(new BorderLayout(8,0)); top.setOpaque(false);
        JLabel lb = new JLabel(label); lb.setForeground(FROST_BLUE); lb.setFont(new Font("SansSerif", Font.PLAIN, 11));
        top.add(lb, BorderLayout.CENTER); top.add(chip(chipText), BorderLayout.EAST);
        value.setForeground(MOONLIGHT);
        value.setBorder(BorderFactory.createEmptyBorder(2,0,2,0));
        JPanel bot = new JPanel(new BorderLayout(8,0)); bot.setOpaque(false);
        JLabel s = new JLabel(sub); s.setForeground(FROST_BLUE); s.setFont(new Font("SansSerif", Font.PLAIN, 11));
        subVal.setForeground(MOONLIGHT); bot.add(s, BorderLayout.WEST); bot.add(subVal, BorderLayout.EAST);
        p.add(top, BorderLayout.NORTH); p.add(value, BorderLayout.CENTER); p.add(bot, BorderLayout.SOUTH);
        return p;
    }

    private JPanel statCardLight(String label, JLabel value, String chipText, Color topBorder) {
        JPanel p = roundedPanel(WHITE, LINE);
        p.setLayout(new BorderLayout(0,4));
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(3,1,1,1, topBorder),
            BorderFactory.createEmptyBorder(10,14,12,14)));
        JPanel top = new JPanel(new BorderLayout(8,0)); top.setOpaque(false);
        JLabel lb = new JLabel(label); lb.setForeground(STEEL); lb.setFont(new Font("SansSerif", Font.PLAIN, 11));
        top.add(lb, BorderLayout.CENTER); top.add(chipLight(chipText), BorderLayout.EAST);
        value.setForeground(OXFORD);
        value.setBorder(BorderFactory.createEmptyBorder(2,0,2,0));
        p.add(top, BorderLayout.NORTH); p.add(value, BorderLayout.CENTER);
        return p;
    }

    private JPanel statCardIce(String label, JLabel value, String chipText, String sub, JLabel subVal) {
        JPanel p = roundedPanel(ICE, FROST_BLUE);
        p.setLayout(new BorderLayout(0,4));
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(3,1,1,1, STEEL),
            BorderFactory.createEmptyBorder(10,14,12,14)));
        JPanel top = new JPanel(new BorderLayout(8,0)); top.setOpaque(false);
        JLabel lb = new JLabel(label); lb.setForeground(STORM); lb.setFont(new Font("SansSerif", Font.PLAIN, 11));
        top.add(lb, BorderLayout.CENTER); top.add(chipLight(chipText), BorderLayout.EAST);
        value.setForeground(OXFORD);
        value.setFont(new Font("SansSerif", Font.BOLD, 18));
        value.setBorder(BorderFactory.createEmptyBorder(2,0,2,0));
        JPanel bot = new JPanel(new BorderLayout(8,0)); bot.setOpaque(false);
        JLabel s = new JLabel(sub); s.setForeground(STEEL); s.setFont(new Font("SansSerif", Font.PLAIN, 11));
        subVal.setForeground(OXFORD); bot.add(s, BorderLayout.WEST); bot.add(subVal, BorderLayout.EAST);
        p.add(top, BorderLayout.NORTH); p.add(value, BorderLayout.CENTER); p.add(bot, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildKhoTableBlock() {
        JPanel block = roundedPanel(CARD, LINE);
        block.setLayout(new BorderLayout());
        block.setMaximumSize(new Dimension(9999, 9999));

        // filter row
        JPanel filter = new JPanel(new BorderLayout(10,0));
        filter.setBackground(MOONLIGHT);
        filter.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0,0,1,0,LINE),
            BorderFactory.createEmptyBorder(8,10,8,10)));
        JLabel hint = new JLabel("Danh sách kho (dbo.Kho) — nhấp đúp để sửa");
        hint.setForeground(STEEL); hint.setFont(new Font("SansSerif", Font.BOLD, 11));
        filter.add(hint, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0)); right.setOpaque(false);
        txtSearch.setPreferredSize(new Dimension(260,30));
        styleField(txtSearch);
        txtSearch.putClientProperty("JTextField.placeholderText", "Tìm mã kho, tên kho, địa chỉ, SĐT...");
        txtSearch.getDocument().addDocumentListener(simpleDoc(() -> { applyFilter(); renderKhoTable(); updateStats(); }));
        styleCombo(cboAdminFilter);
        cboAdminFilter.addActionListener(e -> { applyFilter(); renderKhoTable(); updateStats(); });
        right.add(txtSearch); right.add(cboAdminFilter);
        filter.add(right, BorderLayout.EAST);
        block.add(filter, BorderLayout.NORTH);

        // center: toolbar + bulk + table
        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.add(buildToolbar(), BorderLayout.NORTH);

        JPanel mid = new JPanel(new BorderLayout()); mid.setOpaque(false);
        bulkBar.setBackground(new Color(139,163,197,80));
        bulkBar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0,0,1,0,FROST_BLUE),
            BorderFactory.createEmptyBorder(6,10,6,10)));
        bulkBar.setVisible(false);
        lblBulk.setForeground(OXFORD); lblBulk.setFont(new Font("SansSerif", Font.BOLD, 12));
        JPanel bulkL = new JPanel(new FlowLayout(FlowLayout.LEFT,8,0)); bulkL.setOpaque(false); bulkL.add(lblBulk);
        JPanel bulkR = new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0)); bulkR.setOpaque(false);
        DownloadButton be = new DownloadButton("Xuất Excel", 150, 30);
        be.setToolTipText("Xuất Excel các kho đã chọn");
        be.addActionListener(e -> exportExcel(selectedKho(), "KhoDaChon"));
        JButton bd = dangerBtn("Xóa đã chọn"); bd.addActionListener(e -> bulkDelete());
        JButton bc = outlineBtn("Bỏ chọn"); bc.addActionListener(e -> { selected.clear(); renderKhoTable(); });
        bulkR.add(be); bulkR.add(bd); bulkR.add(bc);
        bulkBar.add(bulkL, BorderLayout.WEST); bulkBar.add(bulkR, BorderLayout.EAST);
        mid.add(bulkBar, BorderLayout.NORTH);

        tableBody.setLayout(new BoxLayout(tableBody, BoxLayout.Y_AXIS));
        tableBody.setBackground(CARD);
        JPanel tableWrap = new JPanel(new BorderLayout());
        tableWrap.setBackground(CARD);
        tableWrap.add(buildTableHeader(), BorderLayout.NORTH);
        tableWrap.add(tableBody, BorderLayout.CENTER);
        JScrollPane sp = new JScrollPane(tableWrap);
        sp.setBorder(null); sp.getViewport().setBackground(CARD);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        mid.add(sp, BorderLayout.CENTER);
        center.add(mid, BorderLayout.CENTER);

        block.add(center, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(MOONLIGHT);
        footer.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1,0,0,0,LINE),
            BorderFactory.createEmptyBorder(8,12,8,12)));
        lblDetail.setForeground(STEEL); lblDetail.setFont(new Font("SansSerif", Font.PLAIN, 11));
        footer.add(lblDetail, BorderLayout.CENTER);
        block.add(footer, BorderLayout.SOUTH);
        return block;
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel(new BorderLayout(8,0));
        bar.setBackground(CARD);
        bar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0,0,1,0,LINE),
            BorderFactory.createEmptyBorder(7,10,7,10)));
        JLabel hint = new JLabel("Thao tác nhanh trên kho đang chọn (hoặc nhấp đúp dòng để sửa):");
        hint.setForeground(STEEL); hint.setFont(new Font("SansSerif", Font.BOLD, 11));
        JPanel r = new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0)); r.setOpaque(false);
        JButton add = primaryBtn("+ Thêm kho"); add.addActionListener(e -> openEditor(null));
        JButton edit = frostBtn("Sửa kho"); edit.addActionListener(e -> { Kho k = activeKho(); if (k!=null) openEditor(k); else toast("Chọn một kho để sửa.", ROSE_LINE); });
        JButton del = dangerBtn("Xóa kho"); del.addActionListener(e -> { Kho k = activeKho(); if (k!=null) confirmDelete(k); else toast("Chọn một kho để xóa.", ROSE_LINE); });
        DownloadButton ex = new DownloadButton("Xuất Excel", 150, 32); ex.addActionListener(e -> exportExcel(filteredKho, "DanhSachKho"));
        r.add(add); r.add(edit); r.add(del); r.add(ex);
        bar.add(hint, BorderLayout.WEST); bar.add(r, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildTableHeader() {
        JPanel h = new JPanel(new BorderLayout());
        h.setBackground(STORM);
        h.setBorder(BorderFactory.createEmptyBorder(8,10,8,10));
        h.setMaximumSize(new Dimension(9999, 38));

        chkAll.setOpaque(false); chkAll.setForeground(MOONLIGHT);
        chkAll.addActionListener(e -> {
            if (chkAll.isSelected()) for (Kho k : filteredKho) selected.add(k.maKho);
            else for (Kho k : filteredKho) selected.remove(k.maKho);
            renderKhoTable();
        });
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT,0,0)); left.setOpaque(false);
        chkAll.setPreferredSize(new Dimension(36,20)); left.add(chkAll);
        h.add(left, BorderLayout.WEST);

        JPanel cols = khoColsPanel(
            headBtn("MÃ KHO", "maKho"),
            headBtn("TÊN KHO & ĐỊA CHỈ", "tenKho"),
            headLabel("SỐ ĐIỆN THOẠI"),
            headBtn("TỒN KHO", "tonKho"),
            headLabel("ADMIN & NHẬT KÝ"),
            headLabelRight("THAO TÁC")
        );
        h.add(cols, BorderLayout.CENTER);
        return h;
    }

    private JButton headBtn(String text, String field) {
        JButton b = new JButton(text + " ↕");
        b.setForeground(MOONLIGHT); b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setBorder(BorderFactory.createEmptyBorder(2,2,2,2));
        b.setContentAreaFilled(false); b.setFocusPainted(false);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> { if (field.equals(sortField)) sortAsc = !sortAsc; else { sortField = field; sortAsc = true; } applyFilter(); renderKhoTable(); });
        return b;
    }
    private JLabel headLabel(String t) { JLabel l = new JLabel(t); l.setForeground(MOONLIGHT); l.setFont(new Font("SansSerif", Font.BOLD, 11)); return l; }
    private JLabel headLabelRight(String t) { JLabel l = headLabel(t); l.setHorizontalAlignment(SwingConstants.RIGHT); return l; }

    private JPanel khoColsPanel(Component... comps) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        double[] w = {0.11, 0.30, 0.12, 0.14, 0.19, 0.14};
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridy = 0;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.anchor = GridBagConstraints.WEST;
        for (int i = 0; i < comps.length && i < w.length; i++) {
            gc.gridx = i;
            gc.weightx = w[i];
            gc.insets = new Insets(0, 0, 0, i == comps.length - 1 ? 0 : 8);
            p.add(comps[i], gc);
        }
        return p;
    }
    private void renderKhoTable() {
        tableBody.removeAll();
        chkAll.setSelected(!filteredKho.isEmpty() && filteredKho.stream().allMatch(k -> selected.contains(k.maKho)));
        bulkBar.setVisible(!selected.isEmpty());
        lblBulk.setText("Đã chọn " + selected.size() + " kho hàng");

        if (filteredKho.isEmpty()) {
            JLabel empty = new JLabel("Không tìm thấy kho hàng phù hợp", SwingConstants.CENTER);
            empty.setForeground(STEEL); empty.setFont(new Font("SansSerif", Font.BOLD, 13));
            empty.setBorder(BorderFactory.createEmptyBorder(30,0,30,0));
            empty.setAlignmentX(LEFT_ALIGNMENT);
            empty.setMaximumSize(new Dimension(9999, 90));
            tableBody.add(empty);
        } else {
            for (int i = 0; i < filteredKho.size(); i++) tableBody.add(khoRow(filteredKho.get(i), i));
        }
        lblStatus.setText(filteredKho.size() + " kho");
        tableBody.revalidate(); tableBody.repaint();
    }

    private JPanel khoRow(Kho k, int idx) {
        boolean active = k.maKho.equals(activeMaKho);
        Color bg = active ? new Color(35,53,77,22) : (idx % 2 == 0 ? CARD : CARD_ALT);
        JPanel row = new JPanel(new BorderLayout());
        row.setBackground(bg);
        row.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, active?4:0, 1, 0, active ? STORM : LINE),
            BorderFactory.createEmptyBorder(6,10,6,10)));
        row.setMaximumSize(new Dimension(9999, 64));
        row.setAlignmentX(LEFT_ALIGNMENT);

        JCheckBox cb = new JCheckBox();
        cb.setOpaque(false); cb.setSelected(selected.contains(k.maKho));
        cb.addActionListener(e -> { if (cb.isSelected()) selected.add(k.maKho); else selected.remove(k.maKho); renderKhoTable(); });
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT,0,0)); left.setOpaque(false);
        cb.setPreferredSize(new Dimension(36,20)); left.add(cb);
        row.add(left, BorderLayout.WEST);

        JLabel ma = new JLabel(k.maKho);
        ma.setOpaque(true); ma.setBackground(CARD_ALT); ma.setForeground(OXFORD);
        ma.setFont(new Font("Monospaced", Font.BOLD, 12));
        ma.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(3,6,3,6)));
        JPanel maP = new JPanel(new FlowLayout(FlowLayout.LEFT,0,10)); maP.setOpaque(false); maP.add(ma);

        JLabel name = new JLabel("<html><b style='color:#02122F'>" + esc(k.tenKho) + "</b><br><span style='color:#495B7D;font-size:10px'>" + esc(k.diaChi) + "</span></html>");

        JLabel sdt = new JLabel(safe(k.sdt)); sdt.setForeground(OXFORD); sdt.setFont(new Font("Monospaced", Font.BOLD, 12));

        JLabel ton = new JLabel("<html><b style='color:#02122F'>" + MONEY.format(k.tonKho) + " sản phẩm</b><br>"
            + "<span style='color:#23354D;font-size:10px'>● Đang hoạt động</span></html>");

        JLabel ad = new JLabel("<html><b style='color:#23354D'>" + esc(safe(k.maAdmin)) + "</b><br><span style='color:#495B7D;font-size:10px'>Sửa: "
            + esc(fmt(k.ngaySua != null ? k.ngaySua : k.ngayTao)) + "</span></html>");

        JPanel act = new JPanel(new FlowLayout(FlowLayout.RIGHT,6,8)); act.setOpaque(false);
        JButton edit = miniBtn("Sửa", FROST_BLUE, OXFORD, STEEL);
        edit.addActionListener(e -> openEditor(k));
        JButton del = miniBtn("Xóa", ROSE, WHITE, ROSE_LINE);
        del.addActionListener(e -> confirmDelete(k));
        act.add(edit); act.add(del);

        JPanel cols = khoColsPanel(maP, name, sdt, ton, ad, act);
        row.add(cols, BorderLayout.CENTER);

        MouseAdapter pick = new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) { openEditor(k); return; }
                activeMaKho = k.maKho; renderKhoTable(); updateDetail();
            }
        };
        row.addMouseListener(pick); cols.addMouseListener(pick); name.addMouseListener(pick);
        return row;
    }

    private void updateDetail() {
        Kho k = activeKho();
        if (k == null) { lblDetail.setText("Chọn một kho hàng để xem chi tiết địa chỉ, tồn kho và nhật ký tạo/sửa."); return; }
        lblDetail.setText("<html><b style='color:#02122F'>Đang chọn: " + esc(k.tenKho) + " (" + esc(k.maKho) + ")</b>"
            + " &nbsp;•&nbsp; Tồn kho: <b style='color:#23354D'>" + MONEY.format(k.tonKho) + " SP</b>"
            + " &nbsp;•&nbsp; Tạo: <b style='color:#23354D'>" + esc(safe(k.nguoiTao)) + "</b> (" + esc(fmt(k.ngayTao)) + ")"
            + " &nbsp;•&nbsp; Sửa: <b style='color:#23354D'>" + esc(fmt(k.ngaySua)) + "</b></html>");
    }

    private void updateStats() {
        int total = allKho.size();
        int ton = 0; for (Kho k : allKho) ton += k.tonKho;
        statTotalWh.setText(String.valueOf(total));
        statTotalStock.setText(MONEY.format(ton) + " SP");
        statActiveWh.setText(String.valueOf(total)); // no TrangThai column in DB
        long importVal = sumImport(); int receipts = countRows("SELECT COUNT(*) FROM dbo.PhieuNhap");
        int transfers = countRows("SELECT COUNT(*) FROM dbo.PhieuDieuChuyen");
        statImport.setText(MONEY.format(importVal) + " đ");
        statReceiptCount.setText(receipts + " phiếu");
        statTransferCount.setText(String.valueOf(transfers));
        statInactive.setText("0");
    }

    private long sumImport() {
        String sql = "SELECT ISNULL(SUM(TongTien),0) FROM dbo.PhieuNhap";
        try (Connection c = ClassChuoiKetNoi.getConnection();
             Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getLong(1) : 0;
        } catch (SQLException ex) { return 0; }
    }
    private int countRows(String sql) {
        try (Connection c = ClassChuoiKetNoi.getConnection();
             Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) { return 0; }
    }

    private Kho activeKho() {
        if (activeMaKho == null) return null;
        for (Kho k : allKho) if (k.maKho.equals(activeMaKho)) return k;
        return null;
    }
    private List<Kho> selectedKho() {
        List<Kho> out = new ArrayList<>();
        for (Kho k : filteredKho) if (selected.contains(k.maKho)) out.add(k);
        return out;
    }
    // ================================================================
    //  READ-ONLY VIEWS
    // ================================================================
    private JPanel buildSimpleView(String title, String sub, JPanel body, String[] cols) {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(MOONLIGHT);
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(MOONLIGHT);
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0,0,1,0,LINE),
            BorderFactory.createEmptyBorder(12,18,12,18)));
        header.add(new JLabel("<html><div style='font-size:16px;font-weight:800;color:#02122F'>" + esc(title)
            + "</div><div style='font-size:11px;color:#495B7D'>" + esc(sub) + "</div></html>"), BorderLayout.WEST);
        root.add(header, BorderLayout.NORTH);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.setBorder(BorderFactory.createEmptyBorder(12,14,12,14));

        JPanel block = roundedPanel(CARD, LINE);
        block.setLayout(new BorderLayout());
        JPanel h = new JPanel(new java.awt.GridLayout(1, cols.length, 8, 0));
        h.setBackground(STORM); h.setBorder(BorderFactory.createEmptyBorder(8,12,8,12));
        for (String c : cols) { JLabel l = headLabel(c.toUpperCase(Locale.ROOT)); h.add(l); }
        h.setMaximumSize(new Dimension(9999,36));
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS)); body.setBackground(CARD);
        JPanel tWrap = new JPanel(new BorderLayout()); tWrap.setBackground(CARD);
        tWrap.add(h, BorderLayout.NORTH); tWrap.add(body, BorderLayout.CENTER);
        JScrollPane sp = new JScrollPane(tWrap); sp.setBorder(null); sp.getViewport().setBackground(CARD);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        block.add(sp, BorderLayout.CENTER);
        wrap.add(block, BorderLayout.CENTER);
        root.add(wrap, BorderLayout.CENTER);
        return root;
    }

    private JPanel buildStockView() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(MOONLIGHT);

        // ===== Card 1: danh sách kho =====
        JPanel whPanel = new JPanel(new BorderLayout());
        whPanel.setBackground(MOONLIGHT);

        JPanel whHeader = new JPanel(new BorderLayout());
        whHeader.setBackground(MOONLIGHT);
        whHeader.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0,0,1,0,LINE),
            BorderFactory.createEmptyBorder(12,18,12,18)));
        whHeader.add(new JLabel("<html><div style='font-size:16px;font-weight:800;color:#02122F'>Tồn Kho Theo Kho</div>"
            + "<div style='font-size:11px;color:#495B7D'>Chọn kho trong listbox để lọc, hoặc bấm dòng kho để xem toàn bộ sản phẩm tồn trong kho đó.</div></html>"), BorderLayout.WEST);
        whPanel.add(whHeader, BorderLayout.NORTH);

        JPanel whWrap = new JPanel(new BorderLayout(10,0));
        whWrap.setOpaque(false);
        whWrap.setBorder(BorderFactory.createEmptyBorder(12,14,12,14));

        // filter listbox
        javax.swing.DefaultListModel<String> khoFilterModel = new javax.swing.DefaultListModel<>();
        javax.swing.JList<String> khoFilterList = new javax.swing.JList<>(khoFilterModel);
        khoFilterList.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        khoFilterList.setFont(new Font("SansSerif", Font.PLAIN, 12));
        khoFilterList.setBackground(WHITE);
        khoFilterList.setFixedCellHeight(28);
        JScrollPane khoFilterSp = new JScrollPane(khoFilterList);
        khoFilterSp.setBorder(BorderFactory.createLineBorder(LINE));
        khoFilterSp.setPreferredSize(new Dimension(220, 0));
        JPanel filterBox = roundedPanel(CARD, LINE);
        filterBox.setLayout(new BorderLayout());
        JLabel fl = new JLabel("  Lọc theo kho");
        fl.setFont(new Font("SansSerif", Font.BOLD, 12)); fl.setForeground(OXFORD);
        fl.setBorder(BorderFactory.createEmptyBorder(8,8,8,8));
        filterBox.add(fl, BorderLayout.NORTH);
        filterBox.add(khoFilterSp, BorderLayout.CENTER);
        whWrap.add(filterBox, BorderLayout.WEST);

        JPanel whBlock = roundedPanel(CARD, LINE);
        whBlock.setLayout(new BorderLayout());

        String[] whCols = {"Mã kho", "Tên kho", "Địa chỉ", "SĐT", "Số SP tồn", "Tổng SL tồn", "Người tạo"};
        javax.swing.table.DefaultTableModel whModel = new javax.swing.table.DefaultTableModel(whCols, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        javax.swing.JTable whTable = new javax.swing.JTable(whModel);
        styleGridTable(whTable);
        whTable.setName("stockWarehouseTable");
        whTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                int row = whTable.getSelectedRow();
                if (row < 0) return;
                String maKho = String.valueOf(whTable.getValueAt(row, 0));
                String tenKho = String.valueOf(whTable.getValueAt(row, 1));
                renderStockProducts(maKho, tenKho);
                stockCards.show(stockCardsPanel, "products");
            }
        });
        JScrollPane whSp = new JScrollPane(whTable);
        whSp.setBorder(BorderFactory.createEmptyBorder());
        whSp.getViewport().setBackground(WHITE);
        whBlock.add(whSp, BorderLayout.CENTER);
        whWrap.add(whBlock, BorderLayout.CENTER);
        whPanel.add(whWrap, BorderLayout.CENTER);

        // keep a reference by putting table in client property of body panel
        stockWarehouseBody.setLayout(new BorderLayout());
        stockWarehouseBody.putClientProperty("table", whTable);
        stockWarehouseBody.putClientProperty("model", whModel);
        // also store in stockCardsPanel
        stockCardsPanel.putClientProperty("whModel", whModel);
        stockCardsPanel.putClientProperty("whTable", whTable);
        stockCardsPanel.putClientProperty("khoFilterModel", khoFilterModel);
        stockCardsPanel.putClientProperty("khoFilterList", khoFilterList);
        khoFilterList.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || suppressStockFilter) return;
            renderStockView();
        });

        // ===== Card 2: sản phẩm trong kho =====
        JPanel prPanel = new JPanel(new BorderLayout());
        prPanel.setBackground(MOONLIGHT);

        JPanel prHeader = new JPanel(new BorderLayout(10,0));
        prHeader.setBackground(MOONLIGHT);
        prHeader.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0,0,1,0,LINE),
            BorderFactory.createEmptyBorder(12,18,12,18)));
        JButton back = outlineBtn("← Quay lại danh sách kho");
        back.addActionListener(e -> stockCards.show(stockCardsPanel, "warehouses"));
        lblStockProductsTitle.setText("Sản phẩm trong kho");
        lblStockProductsTitle.setFont(new Font("SansSerif", Font.BOLD, 16));
        lblStockProductsTitle.setForeground(OXFORD);
        JLabel prSub = new JLabel("Toàn bộ sản phẩm tồn trong kho đã chọn (dbo.TonKho + dbo.SanPham)");
        prSub.setFont(new Font("SansSerif", Font.PLAIN, 12));
        prSub.setForeground(STEEL);
        JPanel titleBox = new JPanel(); titleBox.setOpaque(false); titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.add(lblStockProductsTitle); titleBox.add(Box.createVerticalStrut(3)); titleBox.add(prSub);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0)); left.setOpaque(false);
        left.add(back); left.add(titleBox);
        prHeader.add(left, BorderLayout.WEST);
        prPanel.add(prHeader, BorderLayout.NORTH);

        JPanel prWrap = new JPanel(new BorderLayout());
        prWrap.setOpaque(false);
        prWrap.setBorder(BorderFactory.createEmptyBorder(12,14,12,14));
        JPanel prBlock = roundedPanel(CARD, LINE);
        prBlock.setLayout(new BorderLayout());

        String[] prCols = {"Mã tồn kho", "Mã kho", "Tên kho", "Mã SP", "Tên sản phẩm", "Số lượng tồn", "Giá nhập", "Giá bán", "Tình trạng", "Người tạo SP"};
        javax.swing.table.DefaultTableModel prModel = new javax.swing.table.DefaultTableModel(prCols, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        javax.swing.JTable prTable = new javax.swing.JTable(prModel);
        styleGridTable(prTable);
        JScrollPane prSp = new JScrollPane(prTable);
        prSp.setBorder(BorderFactory.createEmptyBorder());
        prSp.getViewport().setBackground(WHITE);
        prBlock.add(prSp, BorderLayout.CENTER);
        prWrap.add(prBlock, BorderLayout.CENTER);
        prPanel.add(prWrap, BorderLayout.CENTER);

        stockProductBody.setLayout(new BorderLayout());
        stockProductBody.putClientProperty("model", prModel);
        stockProductBody.putClientProperty("table", prTable);
        stockCardsPanel.putClientProperty("prModel", prModel);

        stockCardsPanel.setOpaque(false);
        stockCardsPanel.add(whPanel, "warehouses");
        stockCardsPanel.add(prPanel, "products");
        stockCards.show(stockCardsPanel, "warehouses");
        root.add(stockCardsPanel, BorderLayout.CENTER);
        return root;
    }

    private void styleGridTable(javax.swing.JTable table) {
        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.setSelectionBackground(new Color(232, 238, 246));
        table.setSelectionForeground(OXFORD);
        table.setGridColor(LINE);
        table.setShowGrid(true);
        table.setAutoResizeMode(javax.swing.JTable.AUTO_RESIZE_OFF);

        // Header tự vẽ: nền Storm, chữ Moonlight — không phụ thuộc Look&Feel
        // (mặc định Windows LAF vẽ header trắng, chữ Moonlight sẽ vô hình).
        JTableHeader th = table.getTableHeader();
        if (th != null) {
            th.setReorderingAllowed(false);
            th.setPreferredSize(new java.awt.Dimension(120, 32));
            th.setDefaultRenderer(new DefaultTableCellRenderer() {
                private static final long serialVersionUID = 1L;
                @Override
                public java.awt.Component getTableCellRendererComponent(
                        javax.swing.JTable tbl, Object value, boolean isSelected, boolean hasFocus,
                        int row, int column) {
                    super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                    setOpaque(true);
                    setBackground(STORM);
                    setForeground(MOONLIGHT);
                    setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 11));
                    setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createMatteBorder(0, 0, 1, 1, OXFORD),
                            BorderFactory.createEmptyBorder(0, 10, 0, 10)));
                    setHorizontalAlignment(SwingConstants.LEFT);
                    return this;
                }
            });
        }
    }

    private void renderStockView() {
        Object m = stockCardsPanel.getClientProperty("whModel");
        if (!(m instanceof javax.swing.table.DefaultTableModel)) return;
        javax.swing.table.DefaultTableModel whModel = (javax.swing.table.DefaultTableModel) m;
        whModel.setRowCount(0);

        // populate filter list
        Object fmObj = stockCardsPanel.getClientProperty("khoFilterModel");
        Object flObj = stockCardsPanel.getClientProperty("khoFilterList");
        String selectedFilter = "Tất cả kho";
        if (flObj instanceof javax.swing.JList) {
            Object sv = ((javax.swing.JList<?>) flObj).getSelectedValue();
            if (sv != null) selectedFilter = String.valueOf(sv);
        }
        if (fmObj instanceof javax.swing.DefaultListModel) {
            @SuppressWarnings("unchecked")
            javax.swing.DefaultListModel<String> fm = (javax.swing.DefaultListModel<String>) fmObj;
            suppressStockFilter = true;
            try {
                fm.clear();
                fm.addElement("Tất cả kho");
                try (Connection c = ClassChuoiKetNoi.getConnection();
                     Statement st = c.createStatement();
                     ResultSet rs = st.executeQuery("SELECT MaKho, TenKho FROM dbo.Kho ORDER BY MaKho")) {
                    while (rs.next()) fm.addElement(safe(rs.getString("MaKho")) + " — " + safe(rs.getString("TenKho")));
                } catch (SQLException ignored) {}
                if (flObj instanceof javax.swing.JList) {
                    @SuppressWarnings("unchecked")
                    javax.swing.JList<String> fl = (javax.swing.JList<String>) flObj;
                    fl.setSelectedIndex(0);
                    for (int i=0;i<fm.size();i++) if (fm.get(i).equals(selectedFilter)) { fl.setSelectedIndex(i); break; }
                    Object sv2 = fl.getSelectedValue();
                    if (sv2 != null) selectedFilter = String.valueOf(sv2);
                }
            } finally {
                suppressStockFilter = false;
            }
        }
        String filterMa = "Tất cả kho".equals(selectedFilter) ? "" : comboMaStr(selectedFilter);

        String sql = "SELECT k.MaKho, k.TenKho, k.DiaChi, k.SoDienThoai, k.NguoiTao, "
                   + "COUNT(t.MaSP) AS SoSP, ISNULL(SUM(t.SoLuongTon),0) AS TongSL "
                   + "FROM dbo.Kho k LEFT JOIN dbo.TonKho t ON t.MaKho = k.MaKho "
                   + (filterMa.isEmpty() ? "" : "WHERE k.MaKho = ? ")
                   + "GROUP BY k.MaKho, k.TenKho, k.DiaChi, k.SoDienThoai, k.NguoiTao "
                   + "ORDER BY k.MaKho";
        int n = 0;
        try (Connection c = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (!filterMa.isEmpty()) ps.setString(1, filterMa);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    n++;
                    whModel.addRow(new Object[]{
                        safe(rs.getString("MaKho")),
                        safe(rs.getString("TenKho")),
                        safe(rs.getString("DiaChi")),
                        safe(rs.getString("SoDienThoai")),
                        rs.getInt("SoSP"),
                        rs.getInt("TongSL"),
                        safe(rs.getString("NguoiTao"))
                    });
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Lỗi đọc danh sách kho: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
        // set column widths
        Object tObj = stockCardsPanel.getClientProperty("whTable");
        if (tObj instanceof javax.swing.JTable) {
            javax.swing.JTable whTable = (javax.swing.JTable) tObj;
            int[] w = {100, 180, 260, 120, 80, 100, 160};
            for (int i = 0; i < w.length && i < whTable.getColumnModel().getColumnCount(); i++) {
                whTable.getColumnModel().getColumn(i).setPreferredWidth(w[i]);
            }
        }
        lblStatus.setText(n + " kho");
    }

    private void renderStockProducts(String maKho, String tenKho) {
        lblStockProductsTitle.setText("Sản phẩm trong kho: " + safe(maKho) + " — " + safe(tenKho));
        Object m = stockCardsPanel.getClientProperty("prModel");
        if (!(m instanceof javax.swing.table.DefaultTableModel)) return;
        javax.swing.table.DefaultTableModel prModel = (javax.swing.table.DefaultTableModel) m;
        prModel.setRowCount(0);
        String sql = "SELECT t.MaTonKho, t.MaKho, k.TenKho, t.MaSP, sp.TenSP, t.SoLuongTon, sp.GiaNhap, sp.Gia, sp.TinhTrang, sp.NguoiTao "
                   + "FROM dbo.TonKho t "
                   + "LEFT JOIN dbo.Kho k ON k.MaKho = t.MaKho "
                   + "LEFT JOIN dbo.SanPham sp ON sp.MaSP = t.MaSP "
                   + "WHERE t.MaKho = ? ORDER BY t.MaSP";
        try (Connection c = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maKho);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    prModel.addRow(new Object[]{
                        safe(rs.getString("MaTonKho")),
                        safe(rs.getString("MaKho")),
                        safe(rs.getString("TenKho")),
                        safe(rs.getString("MaSP")),
                        safe(rs.getString("TenSP")),
                        rs.getInt("SoLuongTon"),
                        rs.getBigDecimal("GiaNhap") == null ? "" : MONEY.format(rs.getBigDecimal("GiaNhap")),
                        rs.getBigDecimal("Gia") == null ? "" : MONEY.format(rs.getBigDecimal("Gia")),
                        safe(rs.getString("TinhTrang")),
                        safe(rs.getString("NguoiTao"))
                    });
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Lỗi đọc sản phẩm tồn kho: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JPanel buildReceiptView() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(MOONLIGHT);

        JPanel listPanel = new JPanel(new BorderLayout());
        listPanel.setBackground(MOONLIGHT);
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(MOONLIGHT);
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0,0,1,0,LINE),
            BorderFactory.createEmptyBorder(12,18,12,18)));
        header.add(new JLabel("<html><div style='font-size:16px;font-weight:800;color:#02122F'>Phiếu Nhập Kho</div>"
            + "<div style='font-size:11px;color:#495B7D'>Chọn kho trong listbox để lọc phiếu nhập. Bấm dòng phiếu để xem chi tiết.</div></html>"), BorderLayout.WEST);
        JButton btnCreatePN = primaryBtn("+ Tạo Phiếu nhập");
        btnCreatePN.addActionListener(e -> { if (onOpenNhapHang != null) onOpenNhapHang.run(); });
        JPanel ha = new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0)); ha.setOpaque(false); ha.add(btnCreatePN);
        header.add(ha, BorderLayout.EAST);
        listPanel.add(header, BorderLayout.NORTH);

        JPanel wrap = new JPanel(new BorderLayout(10,0)); wrap.setOpaque(false); wrap.setBorder(BorderFactory.createEmptyBorder(12,14,12,14));

        javax.swing.DefaultListModel<String> khoFilterModel = new javax.swing.DefaultListModel<>();
        javax.swing.JList<String> khoFilterList = new javax.swing.JList<>(khoFilterModel);
        khoFilterList.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        khoFilterList.setFont(new Font("SansSerif", Font.PLAIN, 12));
        khoFilterList.setFixedCellHeight(28);
        JScrollPane khoFilterSp = new JScrollPane(khoFilterList);
        khoFilterSp.setBorder(BorderFactory.createLineBorder(LINE));
        khoFilterSp.setPreferredSize(new Dimension(220, 0));
        JPanel filterBox = roundedPanel(CARD, LINE);
        filterBox.setLayout(new BorderLayout());
        JLabel fl = new JLabel("  Lọc theo kho");
        fl.setFont(new Font("SansSerif", Font.BOLD, 12)); fl.setForeground(OXFORD);
        fl.setBorder(BorderFactory.createEmptyBorder(8,8,8,8));
        filterBox.add(fl, BorderLayout.NORTH);
        filterBox.add(khoFilterSp, BorderLayout.CENTER);
        wrap.add(filterBox, BorderLayout.WEST);

        JPanel block = roundedPanel(CARD, LINE); block.setLayout(new BorderLayout());
        String[] cols = {"Mã PN","Kho nhập","Mã NV","Ngày nhập","Tổng tiền","Người tạo","Người sửa","Ghi chú"};
        javax.swing.table.DefaultTableModel model = new javax.swing.table.DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        javax.swing.JTable table = new javax.swing.JTable(model); styleGridTable(table);
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                int row = table.getSelectedRow(); if (row < 0) return;
                String maPN = String.valueOf(table.getValueAt(row, 0));
                renderReceiptDetails(maPN);
                receiptCards.show(receiptCardsPanel, "details");
            }
        });
        JScrollPane sp = new JScrollPane(table); sp.setBorder(BorderFactory.createEmptyBorder()); sp.getViewport().setBackground(WHITE);
        block.add(sp, BorderLayout.CENTER); wrap.add(block, BorderLayout.CENTER); listPanel.add(wrap, BorderLayout.CENTER);
        receiptCardsPanel.putClientProperty("model", model);
        receiptCardsPanel.putClientProperty("table", table);
        receiptCardsPanel.putClientProperty("khoFilterModel", khoFilterModel);
        receiptCardsPanel.putClientProperty("khoFilterList", khoFilterList);
        khoFilterList.addListSelectionListener(e -> { if (e.getValueIsAdjusting() || suppressReceiptFilter) return; renderReceiptView(); });

        // detail card
        JPanel detailPanel = new JPanel(new BorderLayout()); detailPanel.setBackground(MOONLIGHT);
        JPanel dHeader = new JPanel(new BorderLayout(10,0)); dHeader.setBackground(MOONLIGHT);
        dHeader.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,0,1,0,LINE), BorderFactory.createEmptyBorder(12,18,12,18)));
        JButton back = outlineBtn("← Quay lại danh sách phiếu nhập");
        back.addActionListener(e -> receiptCards.show(receiptCardsPanel, "list"));
        lblReceiptDetailTitle.setFont(new Font("SansSerif", Font.BOLD, 16)); lblReceiptDetailTitle.setForeground(OXFORD);
        JLabel sub = new JLabel("Chi tiết phiếu nhập + toàn bộ sản phẩm trong phiếu (dbo.PhieuNhap + dbo.ChiTietPhieuNhap)");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 12)); sub.setForeground(STEEL);
        JPanel tbox = new JPanel(); tbox.setOpaque(false); tbox.setLayout(new BoxLayout(tbox, BoxLayout.Y_AXIS));
        tbox.add(lblReceiptDetailTitle); tbox.add(Box.createVerticalStrut(3)); tbox.add(sub);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT,10,0)); left.setOpaque(false); left.add(back); left.add(tbox);
        dHeader.add(left, BorderLayout.WEST); detailPanel.add(dHeader, BorderLayout.NORTH);

        JPanel dWrap = new JPanel(new BorderLayout()); dWrap.setOpaque(false); dWrap.setBorder(BorderFactory.createEmptyBorder(12,14,12,14));
        JPanel dBlock = roundedPanel(CARD, LINE); dBlock.setLayout(new BorderLayout());
        String[] dCols = {"Mã CTPN","Mã PN","Mã SP","Tên sản phẩm","SL nhập","Đơn giá nhập","Thành tiền"};
        javax.swing.table.DefaultTableModel dModel = new javax.swing.table.DefaultTableModel(dCols, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        javax.swing.JTable dTable = new javax.swing.JTable(dModel); styleGridTable(dTable);
        JScrollPane dSp = new JScrollPane(dTable); dSp.setBorder(BorderFactory.createEmptyBorder()); dSp.getViewport().setBackground(WHITE);
        dBlock.add(dSp, BorderLayout.CENTER); dWrap.add(dBlock, BorderLayout.CENTER); detailPanel.add(dWrap, BorderLayout.CENTER);
        receiptCardsPanel.putClientProperty("dModel", dModel);
        receiptCardsPanel.putClientProperty("dTable", dTable);

        receiptCardsPanel.setOpaque(false);
        receiptCardsPanel.add(listPanel, "list");
        receiptCardsPanel.add(detailPanel, "details");
        receiptCards.show(receiptCardsPanel, "list");
        root.add(receiptCardsPanel, BorderLayout.CENTER);
        return root;
    }

    private void renderReceiptView() {
        Object m = receiptCardsPanel.getClientProperty("model");
        if (!(m instanceof javax.swing.table.DefaultTableModel)) return;
        javax.swing.table.DefaultTableModel model = (javax.swing.table.DefaultTableModel) m;
        model.setRowCount(0);

        Object fmObj = receiptCardsPanel.getClientProperty("khoFilterModel");
        Object flObj = receiptCardsPanel.getClientProperty("khoFilterList");
        String selectedFilter = "Tất cả kho";
        if (flObj instanceof javax.swing.JList) { Object sv = ((javax.swing.JList<?>) flObj).getSelectedValue(); if (sv != null) selectedFilter = String.valueOf(sv); }
        if (fmObj instanceof javax.swing.DefaultListModel) {
            @SuppressWarnings("unchecked") javax.swing.DefaultListModel<String> fm = (javax.swing.DefaultListModel<String>) fmObj;
            suppressReceiptFilter = true;
            try {
                fm.clear(); fm.addElement("Tất cả kho");
                try (Connection c = ClassChuoiKetNoi.getConnection(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT MaKho, TenKho FROM dbo.Kho ORDER BY MaKho")) {
                    while (rs.next()) fm.addElement(safe(rs.getString("MaKho")) + " — " + safe(rs.getString("TenKho")));
                } catch (SQLException ignored) {}
                if (flObj instanceof javax.swing.JList) {
                    @SuppressWarnings("unchecked") javax.swing.JList<String> fl = (javax.swing.JList<String>) flObj;
                    fl.setSelectedIndex(0);
                    for (int i=0;i<fm.size();i++) if (fm.get(i).equals(selectedFilter)) { fl.setSelectedIndex(i); break; }
                    Object sv2 = fl.getSelectedValue(); if (sv2 != null) selectedFilter = String.valueOf(sv2);
                }
            } finally {
                suppressReceiptFilter = false;
            }
        }
        String filterMa = "Tất cả kho".equals(selectedFilter) ? "" : comboMaStr(selectedFilter);

        String sql = "SELECT MaPN, MaKho, MaNV, NgayNhap, TongTien, NguoiTao, NguoiSua, GhiChu FROM dbo.PhieuNhap "
                   + (filterMa.isEmpty() ? "" : "WHERE MaKho = ? ")
                   + "ORDER BY NgayNhap DESC, MaPN DESC";
        int n = 0;
        try (Connection c = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (!filterMa.isEmpty()) ps.setString(1, filterMa);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    n++;
                    model.addRow(new Object[]{
                        safe(rs.getString("MaPN")), safe(rs.getString("MaKho")), safe(rs.getString("MaNV")),
                        fmt(rs.getTimestamp("NgayNhap")), MONEY.format(rs.getLong("TongTien")) + " đ",
                        safe(rs.getString("NguoiTao")), safe(rs.getString("NguoiSua")), safe(rs.getString("GhiChu"))
                    });
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Lỗi đọc Phiếu nhập: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
        Object tObj = receiptCardsPanel.getClientProperty("table");
        if (tObj instanceof javax.swing.JTable) {
            javax.swing.JTable table = (javax.swing.JTable) tObj;
            int[] w = {140, 100, 100, 150, 130, 140, 140, 240};
            for (int i = 0; i < w.length && i < table.getColumnModel().getColumnCount(); i++) table.getColumnModel().getColumn(i).setPreferredWidth(w[i]);
        }
        lblStatus.setText(n + " phiếu nhập");
    }

    private void renderReceiptDetails(String maPN) {
        lblReceiptDetailTitle.setText("Chi tiết phiếu nhập: " + safe(maPN));
        Object m = receiptCardsPanel.getClientProperty("dModel");
        if (!(m instanceof javax.swing.table.DefaultTableModel)) return;
        javax.swing.table.DefaultTableModel model = (javax.swing.table.DefaultTableModel) m;
        model.setRowCount(0);
        String sql = "SELECT ct.MaCTPN, ct.MaPN, ct.MaSP, sp.TenSP, ct.SoLuongNhap, ct.DonGiaNhap, ct.ThanhTien "
                   + "FROM dbo.ChiTietPhieuNhap ct LEFT JOIN dbo.SanPham sp ON sp.MaSP = ct.MaSP "
                   + "WHERE ct.MaPN = ? ORDER BY ct.MaCTPN";
        try (Connection c = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maPN);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{
                        rs.getInt("MaCTPN"), safe(rs.getString("MaPN")), safe(rs.getString("MaSP")), safe(rs.getString("TenSP")),
                        rs.getInt("SoLuongNhap"), MONEY.format(rs.getBigDecimal("DonGiaNhap")), MONEY.format(rs.getBigDecimal("ThanhTien"))
                    });
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Lỗi đọc chi tiết phiếu nhập: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
        Object tObj = receiptCardsPanel.getClientProperty("dTable");
        if (tObj instanceof javax.swing.JTable) {
            javax.swing.JTable table = (javax.swing.JTable) tObj;
            int[] w = {90, 140, 120, 260, 90, 130, 130};
            for (int i = 0; i < w.length && i < table.getColumnModel().getColumnCount(); i++) table.getColumnModel().getColumn(i).setPreferredWidth(w[i]);
        }
    }

    private JPanel buildTransferView() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(MOONLIGHT);

        JPanel listPanel = new JPanel(new BorderLayout());
        listPanel.setBackground(MOONLIGHT);
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(MOONLIGHT);
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0,0,1,0,LINE),
            BorderFactory.createEmptyBorder(12,18,12,18)));
        header.add(new JLabel("<html><div style='font-size:16px;font-weight:800;color:#02122F'>Phiếu Điều Chuyển</div>"
            + "<div style='font-size:11px;color:#495B7D'>Chọn kho trong listbox để lọc (kho gửi/nhận). Bấm dòng phiếu để xem chi tiết.</div></html>"), BorderLayout.WEST);
        JButton btnCreateDC = primaryBtn("+ Tạo phiếu điều chuyển");
        btnCreateDC.addActionListener(e -> { if (onOpenPhieuDieuChuyen != null) onOpenPhieuDieuChuyen.run(); });
        JPanel ha2 = new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0)); ha2.setOpaque(false); ha2.add(btnCreateDC);
        header.add(ha2, BorderLayout.EAST);
        listPanel.add(header, BorderLayout.NORTH);

        JPanel wrap = new JPanel(new BorderLayout(10,0)); wrap.setOpaque(false); wrap.setBorder(BorderFactory.createEmptyBorder(12,14,12,14));

        javax.swing.DefaultListModel<String> khoFilterModel = new javax.swing.DefaultListModel<>();
        javax.swing.JList<String> khoFilterList = new javax.swing.JList<>(khoFilterModel);
        khoFilterList.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        khoFilterList.setFont(new Font("SansSerif", Font.PLAIN, 12));
        khoFilterList.setFixedCellHeight(28);
        JScrollPane khoFilterSp = new JScrollPane(khoFilterList);
        khoFilterSp.setBorder(BorderFactory.createLineBorder(LINE));
        khoFilterSp.setPreferredSize(new Dimension(220, 0));
        JPanel filterBox = roundedPanel(CARD, LINE);
        filterBox.setLayout(new BorderLayout());
        JLabel fl = new JLabel("  Lọc theo kho");
        fl.setFont(new Font("SansSerif", Font.BOLD, 12)); fl.setForeground(OXFORD);
        fl.setBorder(BorderFactory.createEmptyBorder(8,8,8,8));
        filterBox.add(fl, BorderLayout.NORTH);
        filterBox.add(khoFilterSp, BorderLayout.CENTER);
        wrap.add(filterBox, BorderLayout.WEST);

        JPanel block = roundedPanel(CARD, LINE); block.setLayout(new BorderLayout());
        String[] cols = {"Mã ĐC","Kho gửi","Kho nhận","Mã VC","Mã vận đơn","Mã NV","Trạng thái","Ngày tạo","Người tạo"};
        javax.swing.table.DefaultTableModel model = new javax.swing.table.DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        javax.swing.JTable table = new javax.swing.JTable(model); styleGridTable(table);
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                int row = table.getSelectedRow(); if (row < 0) return;
                String maDC = String.valueOf(table.getValueAt(row, 0));
                renderTransferDetails(maDC);
                transferCards.show(transferCardsPanel, "details");
            }
        });
        JScrollPane sp = new JScrollPane(table); sp.setBorder(BorderFactory.createEmptyBorder()); sp.getViewport().setBackground(WHITE);
        block.add(sp, BorderLayout.CENTER); wrap.add(block, BorderLayout.CENTER); listPanel.add(wrap, BorderLayout.CENTER);
        transferCardsPanel.putClientProperty("model", model);
        transferCardsPanel.putClientProperty("table", table);
        transferCardsPanel.putClientProperty("khoFilterModel", khoFilterModel);
        transferCardsPanel.putClientProperty("khoFilterList", khoFilterList);
        khoFilterList.addListSelectionListener(e -> { if (e.getValueIsAdjusting() || suppressTransferFilter) return; renderTransferView(); });

        JPanel detailPanel = new JPanel(new BorderLayout()); detailPanel.setBackground(MOONLIGHT);
        JPanel dHeader = new JPanel(new BorderLayout(10,0)); dHeader.setBackground(MOONLIGHT);
        dHeader.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,0,1,0,LINE), BorderFactory.createEmptyBorder(12,18,12,18)));
        JButton back = outlineBtn("← Quay lại danh sách phiếu điều chuyển");
        back.addActionListener(e -> transferCards.show(transferCardsPanel, "list"));
        lblTransferDetailTitle.setFont(new Font("SansSerif", Font.BOLD, 16)); lblTransferDetailTitle.setForeground(OXFORD);
        JLabel sub = new JLabel("Đầy đủ thông tin phiếu điều chuyển (dbo.PhieuDieuChuyen)");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 12)); sub.setForeground(STEEL);
        JPanel tbox = new JPanel(); tbox.setOpaque(false); tbox.setLayout(new BoxLayout(tbox, BoxLayout.Y_AXIS));
        tbox.add(lblTransferDetailTitle); tbox.add(Box.createVerticalStrut(3)); tbox.add(sub);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT,10,0)); left.setOpaque(false); left.add(back); left.add(tbox);
        dHeader.add(left, BorderLayout.WEST);

        JPanel acts = new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0)); acts.setOpaque(false);
        JButton btnEditDC = outlineBtn("Sửa phiếu");
        JButton btnDeleteDC = dangerBtn("Xóa phiếu");
        btnEditDC.addActionListener(e -> {
            if (selectedTransferMaDC == null || selectedTransferMaDC.isBlank()) { JOptionPane.showMessageDialog(this, "Chưa chọn phiếu điều chuyển."); return; }
            if (onEditPhieuDieuChuyen != null) onEditPhieuDieuChuyen.accept(selectedTransferMaDC);
            else if (onOpenPhieuDieuChuyen != null) onOpenPhieuDieuChuyen.run();
        });
        btnDeleteDC.addActionListener(e -> deleteTransferByMa(selectedTransferMaDC));
        acts.add(btnEditDC); acts.add(btnDeleteDC);
        dHeader.add(acts, BorderLayout.EAST);
        detailPanel.add(dHeader, BorderLayout.NORTH);

        JPanel dWrap = new JPanel(new BorderLayout()); dWrap.setOpaque(false); dWrap.setBorder(BorderFactory.createEmptyBorder(12,14,12,14));
        JPanel dBlock = roundedPanel(CARD, LINE); dBlock.setLayout(new BorderLayout());
        String[] dCols = {"Mã ĐC","Kho gửi","Kho nhận","Mã VC","Mã vận đơn","Mã NV","Trạng thái","Ngày tạo","Ngày dự kiến nhận","Ngày nhận","Người tạo","Người duyệt","Người sửa","Ngày sửa","Ghi chú","Lý do hủy"};
        javax.swing.table.DefaultTableModel dModel = new javax.swing.table.DefaultTableModel(dCols, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        javax.swing.JTable dTable = new javax.swing.JTable(dModel); styleGridTable(dTable);
        JScrollPane dSp = new JScrollPane(dTable); dSp.setBorder(BorderFactory.createEmptyBorder()); dSp.getViewport().setBackground(WHITE);
        dBlock.add(dSp, BorderLayout.CENTER); dWrap.add(dBlock, BorderLayout.CENTER); detailPanel.add(dWrap, BorderLayout.CENTER);
        transferCardsPanel.putClientProperty("dModel", dModel);
        transferCardsPanel.putClientProperty("dTable", dTable);

        transferCardsPanel.setOpaque(false);
        transferCardsPanel.add(listPanel, "list");
        transferCardsPanel.add(detailPanel, "details");
        transferCards.show(transferCardsPanel, "list");
        root.add(transferCardsPanel, BorderLayout.CENTER);
        return root;
    }

    private void renderTransferView() {
        Object m = transferCardsPanel.getClientProperty("model");
        if (!(m instanceof javax.swing.table.DefaultTableModel)) return;
        javax.swing.table.DefaultTableModel model = (javax.swing.table.DefaultTableModel) m;
        model.setRowCount(0);

        Object fmObj = transferCardsPanel.getClientProperty("khoFilterModel");
        Object flObj = transferCardsPanel.getClientProperty("khoFilterList");
        String selectedFilter = "Tất cả kho";
        if (flObj instanceof javax.swing.JList) { Object sv = ((javax.swing.JList<?>) flObj).getSelectedValue(); if (sv != null) selectedFilter = String.valueOf(sv); }
        if (fmObj instanceof javax.swing.DefaultListModel) {
            @SuppressWarnings("unchecked") javax.swing.DefaultListModel<String> fm = (javax.swing.DefaultListModel<String>) fmObj;
            suppressTransferFilter = true;
            try {
                fm.clear(); fm.addElement("Tất cả kho");
                try (Connection c = ClassChuoiKetNoi.getConnection(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT MaKho, TenKho FROM dbo.Kho ORDER BY MaKho")) {
                    while (rs.next()) fm.addElement(safe(rs.getString("MaKho")) + " — " + safe(rs.getString("TenKho")));
                } catch (SQLException ignored) {}
                if (flObj instanceof javax.swing.JList) {
                    @SuppressWarnings("unchecked") javax.swing.JList<String> fl = (javax.swing.JList<String>) flObj;
                    fl.setSelectedIndex(0);
                    for (int i=0;i<fm.size();i++) if (fm.get(i).equals(selectedFilter)) { fl.setSelectedIndex(i); break; }
                    Object sv2 = fl.getSelectedValue(); if (sv2 != null) selectedFilter = String.valueOf(sv2);
                }
            } finally {
                suppressTransferFilter = false;
            }
        }
        String filterMa = "Tất cả kho".equals(selectedFilter) ? "" : comboMaStr(selectedFilter);

        String sql = "SELECT MaDC, MaKhoGui, MaKhoNhan, MaVC, MaVanDon, MaNV, TrangThai, NgayTao, NguoiTao FROM dbo.PhieuDieuChuyen "
                   + (filterMa.isEmpty() ? "" : "WHERE MaKhoGui = ? OR MaKhoNhan = ? ")
                   + "ORDER BY NgayTao DESC, MaDC DESC";
        int n = 0;
        try (Connection c = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (!filterMa.isEmpty()) { ps.setString(1, filterMa); ps.setString(2, filterMa); }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    n++;
                    model.addRow(new Object[]{
                        safe(rs.getString("MaDC")), safe(rs.getString("MaKhoGui")), safe(rs.getString("MaKhoNhan")),
                        safe(rs.getString("MaVC")), safe(rs.getString("MaVanDon")), safe(rs.getString("MaNV")),
                        safe(rs.getString("TrangThai")), fmt(rs.getTimestamp("NgayTao")), safe(rs.getString("NguoiTao"))
                    });
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Lỗi đọc Phiếu điều chuyển: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
        Object tObj = transferCardsPanel.getClientProperty("table");
        if (tObj instanceof javax.swing.JTable) {
            javax.swing.JTable table = (javax.swing.JTable) tObj;
            int[] w = {120, 100, 100, 120, 140, 100, 120, 150, 140};
            for (int i = 0; i < w.length && i < table.getColumnModel().getColumnCount(); i++) table.getColumnModel().getColumn(i).setPreferredWidth(w[i]);
        }
        lblStatus.setText(n + " phiếu điều chuyển");
    }

    private void renderTransferDetails(String maDC) {
        selectedTransferMaDC = safe(maDC);
        lblTransferDetailTitle.setText("Chi tiết phiếu điều chuyển: " + safe(maDC));
        Object m = transferCardsPanel.getClientProperty("dModel");
        if (!(m instanceof javax.swing.table.DefaultTableModel)) return;
        javax.swing.table.DefaultTableModel model = (javax.swing.table.DefaultTableModel) m;
        model.setRowCount(0);
        String sql = "SELECT MaDC, MaKhoGui, MaKhoNhan, MaVC, MaVanDon, MaNV, TrangThai, NgayTao, NgayDuKienNhan, NgayNhan, NguoiTao, NguoiDuyet, NguoiSua, NgaySua, GhiChu, LyDoHuy "
                   + "FROM dbo.PhieuDieuChuyen WHERE MaDC = ?";
        try (Connection c = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maDC);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{
                        safe(rs.getString("MaDC")), safe(rs.getString("MaKhoGui")), safe(rs.getString("MaKhoNhan")),
                        safe(rs.getString("MaVC")), safe(rs.getString("MaVanDon")), safe(rs.getString("MaNV")),
                        safe(rs.getString("TrangThai")), fmt(rs.getTimestamp("NgayTao")), fmt(rs.getTimestamp("NgayDuKienNhan")), fmt(rs.getTimestamp("NgayNhan")),
                        safe(rs.getString("NguoiTao")), safe(rs.getString("NguoiDuyet")), safe(rs.getString("NguoiSua")), fmt(rs.getTimestamp("NgaySua")),
                        safe(rs.getString("GhiChu")), safe(rs.getString("LyDoHuy"))
                    });
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Lỗi đọc chi tiết phiếu điều chuyển: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
        Object tObj = transferCardsPanel.getClientProperty("dTable");
        if (tObj instanceof javax.swing.JTable) {
            javax.swing.JTable table = (javax.swing.JTable) tObj;
            int[] w = {110,90,90,110,120,90,110,140,140,140,120,120,120,140,200,200};
            for (int i = 0; i < w.length && i < table.getColumnModel().getColumnCount(); i++) table.getColumnModel().getColumn(i).setPreferredWidth(w[i]);
        }
    }

    private String suggestMaKho() {
        String prefix = "KHO_";
        int max = 0;
        try (Connection c = ClassChuoiKetNoi.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT MaKho FROM dbo.Kho")) {
            while (rs.next()) {
                String v = safe(rs.getString(1)).trim().toUpperCase(Locale.ROOT);
                if (v.startsWith(prefix)) {
                    String digits = v.substring(prefix.length()).replaceAll("[^0-9]", "");
                    if (!digits.isEmpty()) {
                        try { max = Math.max(max, Integer.parseInt(digits)); } catch (Exception ignored) {}
                    }
                }
            }
        } catch (Exception ignored) {}
        String candidate = prefix + String.format(Locale.ROOT, "%02d", max + 1);
        boolean exists = true;
        int n = max + 1;
        while (exists && n < 10000) {
            candidate = prefix + String.format(Locale.ROOT, "%02d", n);
            exists = false;
            for (Kho k : allKho) {
                if (k.maKho != null && k.maKho.equalsIgnoreCase(candidate)) { exists = true; break; }
            }
            if (exists) n++;
        }
        return candidate;
    }

    private void openEditor(Kho existing) {
        boolean edit = existing != null;
        JDialog dlg = new JDialog(ownerFrame(), edit ? "Cập nhật kho hàng" : "Thêm kho hàng mới", true);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dlg.getContentPane().setBackground(MOONLIGHT);
        dlg.setLayout(new BorderLayout());

        JPanel head = new JPanel(new BorderLayout());
        head.setBackground(STORM);
        head.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        head.add(new JLabel("<html><b style='color:#F0ECDD;font-size:13px'>" + (edit ? "Cập nhật kho: " + esc(existing.maKho) : "Thêm kho hàng mới") + "</b></html>"), BorderLayout.CENTER);
        JButton x = new JButton("✕"); x.setForeground(FROST_BLUE); x.setContentAreaFilled(false); x.setBorderPainted(false); x.setFocusPainted(false);
        x.addActionListener(e -> dlg.dispose()); head.add(x, BorderLayout.EAST);
        dlg.add(head, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(CARD);
        form.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 6, 5, 6); gc.anchor = GridBagConstraints.WEST; gc.fill = GridBagConstraints.HORIZONTAL;

        JTextField fMa = field(edit ? existing.maKho : suggestMaKho());
        JTextField fMaAdmin = field(edit ? safe(existing.maAdmin) : safe(maAdmin));
        JTextField fTen = field(edit ? safe(existing.tenKho) : "");
        JTextField fDiaChi = field(edit ? safe(existing.diaChi) : "");
        JTextField fSdt = field(edit ? safe(existing.sdt) : "");
        if (edit) { fMa.setEditable(false); fMa.setBackground(new Color(245,242,232)); }

        int r = 0;
        gc.gridx=0; gc.gridy=r; gc.weightx=0; form.add(label("Mã kho *"), gc); gc.gridx=1; gc.weightx=1; form.add(fMa, gc); r++;
        gc.gridx=0; gc.gridy=r; gc.weightx=0; form.add(label("Mã admin"), gc); gc.gridx=1; gc.weightx=1; form.add(fMaAdmin, gc); r++;
        gc.gridx=0; gc.gridy=r; gc.weightx=0; form.add(label("Tên kho *"), gc); gc.gridx=1; gc.weightx=1; form.add(fTen, gc); r++;
        gc.gridx=0; gc.gridy=r; gc.weightx=0; form.add(label("Địa chỉ *"), gc); gc.gridx=1; gc.weightx=1; form.add(fDiaChi, gc); r++;
        gc.gridx=0; gc.gridy=r; gc.weightx=0; form.add(label("Số điện thoại *"), gc); gc.gridx=1; gc.weightx=1; form.add(fSdt, gc); r++;

        JLabel err = new JLabel(" "); err.setForeground(ROSE_LINE); err.setFont(new Font("SansSerif", Font.BOLD, 11));
        gc.gridx=0; gc.gridy=r; gc.gridwidth=2; form.add(err, gc); gc.gridwidth=1;

        dlg.add(form, BorderLayout.CENTER);

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        foot.setBackground(MOONLIGHT);
        foot.setBorder(BorderFactory.createMatteBorder(1,0,0,0,LINE));
        JButton cancel = outlineBtn("Hủy"); cancel.addActionListener(e -> dlg.dispose());
        JButton save = primaryBtn(edit ? "Lưu thay đổi" : "Thêm kho");
        save.addActionListener(e -> {
            String maKho = fMa.getText().trim();
            String maAd = fMaAdmin.getText().trim();
            String ten = fTen.getText().trim();
            String diaChi = fDiaChi.getText().trim();
            String sdt = fSdt.getText().trim();
            if (maKho.isEmpty()) { err.setText("Mã kho không được trống."); return; }
            if (ten.isEmpty()) { err.setText("Tên kho không được trống."); return; }
            if (diaChi.isEmpty()) { err.setText("Địa chỉ không được trống."); return; }
            if (sdt.isEmpty()) { err.setText("Số điện thoại không được trống."); return; }
            if (maAd.isEmpty()) maAd = maAdmin;

            Kho k = new Kho(maKho, maAd, ten, diaChi, sdt,
                edit ? existing.nguoiTao : (displayNameOrUsername()),
                displayNameOrUsername(),
                edit ? existing.ngayTao : null,
                null);
            k.tonKho = edit ? existing.tonKho : 0;

            boolean ok = edit ? updateKho(k) : insertKho(k);
            if (ok) {
                reloadAll();
                dlg.dispose();
                toast(edit ? "Đã cập nhật kho " + maKho : "Đã thêm kho " + maKho, STORM);
            }
        });
        foot.add(cancel); foot.add(save);
        dlg.add(foot, BorderLayout.SOUTH);

        dlg.pack();
        dlg.setMinimumSize(new Dimension(520, 360));
        dlg.setLocationRelativeTo(ownerFrame());
        dlg.setVisible(true);
    }

    private String displayNameOrUsername() {
        return (username == null || username.isBlank()) ? "admin" : username;
    }

    private void deleteTransferByMa(String maDC) {
        String ma = safe(maDC).trim();
        if (ma.isEmpty()) { JOptionPane.showMessageDialog(this, "Chưa chọn phiếu điều chuyển."); return; }
        String trangThai = "";
        try (Connection c = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT TrangThai FROM dbo.PhieuDieuChuyen WHERE MaDC=?")) {
            ps.setString(1, ma);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) trangThai = safe(rs.getString(1)); }
        } catch (SQLException ex) { JOptionPane.showMessageDialog(this, "Lỗi đọc phiếu: " + ex.getMessage()); return; }
        String st = trangThai.toLowerCase(Locale.ROOT);
        if (st.contains("đã duyệt") || st.contains("da duyet")) { JOptionPane.showMessageDialog(this, "Phiếu đã duyệt không được xóa."); return; }
        int ok = JOptionPane.showConfirmDialog(this, "Xóa phiếu điều chuyển " + ma + "?", "Xác nhận", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;
        try (Connection c = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM dbo.PhieuDieuChuyen WHERE MaDC=?")) {
            ps.setString(1, ma);
            ps.executeUpdate();
            selectedTransferMaDC = "";
            renderTransferView();
            transferCards.show(transferCardsPanel, "list");
            JOptionPane.showMessageDialog(this, "Đã xóa phiếu điều chuyển " + ma + ".");
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Không xóa được: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void confirmDelete(Kho k) {
        String msg = "Xóa kho \"" + k.tenKho + "\" (" + k.maKho + ")?\nKho hiện có "
            + MONEY.format(k.tonKho) + " sản phẩm tồn kho. Thao tác này không thể hoàn tác.";
        int ok = JOptionPane.showConfirmDialog(ownerFrame(), msg, "Xóa kho hàng",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok == JOptionPane.OK_OPTION) {
            if (deleteKho(k.maKho)) {
                selected.remove(k.maKho);
                toast("Đã xóa kho " + k.tenKho, ROSE_LINE);
                reloadAll();
            }
        }
    }

    private void bulkDelete() {
        if (selected.isEmpty()) return;
        int ok = JOptionPane.showConfirmDialog(ownerFrame(),
            "Xóa " + selected.size() + " kho đã chọn? Thao tác không thể hoàn tác.",
            "Xóa hàng loạt", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) return;
        int n = 0;
        for (String ma : new ArrayList<>(selected)) { if (deleteKho(ma)) { selected.remove(ma); n++; } }
        toast("Đã xóa " + n + " kho.", ROSE_LINE);
        reloadAll();
    }
    // ================================================================
    //  EXPORT EXCEL (.xls HTML, UTF-8 BOM)
    // ================================================================
    private void exportExcel(List<Kho> list, String suffix) {
        if (list == null || list.isEmpty()) { toast("Không có dữ liệu kho để xuất.", ROSE_LINE); return; }
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Xuất Excel danh sách kho");
        fc.setSelectedFile(new File(suffix + "_" + new SimpleDateFormat("yyyy-MM-dd").format(new Date()) + ".xls"));
        fc.setFileFilter(new FileNameExtensionFilter("Excel (*.xls)", "xls"));
        if (fc.showSaveDialog(ownerFrame()) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase(Locale.ROOT).endsWith(".xls")) f = new File(f.getParentFile(), f.getName() + ".xls");

        StringBuilder sb = new StringBuilder();
        sb.append("<html xmlns:o='urn:schemas-microsoft-com:office:office' xmlns:x='urn:schemas-microsoft-com:office:excel' xmlns='http://www.w3.org/TR/REC-html40'>");
        sb.append("<head><meta http-equiv='Content-Type' content='text/html; charset=UTF-8'>");
        sb.append("<style>table{border-collapse:collapse;font-family:Arial;font-size:11pt;}th{background:#23354D;color:#F0ECDD;font-weight:bold;border:1px solid #02122F;padding:8px;}td{border:1px solid #CBD5E1;padding:6px 8px;}</style></head><body>");
        sb.append("<h3>BÁO CÁO DANH SÁCH KHO HÀNG — HeThongThuongMaiDienTuKNNN</h3><table><thead><tr>");
        for (String h : new String[]{"STT","Mã Kho","Tên Kho","Địa Chỉ","Số Điện Thoại","Số Lượng Tồn","Admin","Ngày Tạo","Ngày Sửa"}) sb.append("<th>").append(h).append("</th>");
        sb.append("</tr></thead><tbody>");
        int i = 1;
        for (Kho k : list) {
            sb.append("<tr>")
              .append(td(String.valueOf(i++), "center")).append(td(k.maKho, "left"))
              .append(td(k.tenKho, "left")).append(td(k.diaChi, "left"))
              .append(td(k.sdt, "left")).append(td(String.valueOf(k.tonKho), "right"))
              .append(td(safe(k.maAdmin), "left")).append(td(fmt(k.ngayTao), "left"))
              .append(td(fmt(k.ngaySua), "left")).append("</tr>");
        }
        sb.append("</tbody></table></body></html>");
        try (Writer w = new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8)) {
            w.write('\uFEFF'); w.write(sb.toString());
        } catch (Exception ex) {
            toast("Xuất Excel thất bại: " + ex.getMessage(), ROSE_LINE); return;
        }
        toast("Đã xuất Excel (" + list.size() + " kho).", new Color(0x2E7D32));
    }
    private static String td(String v, String align) {
        return "<td style='text-align:" + align + "'>" + esc(safe(v)) + "</td>";
    }

    // ================================================================
    //  STATUS BAR / SHORTCUTS
    // ================================================================
    private JPanel buildStatusBar() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(OXFORD);
        p.setBorder(BorderFactory.createEmptyBorder(5,12,5,12));
        lblStatus.setForeground(FROST_BLUE); lblStatus.setFont(new Font("SansSerif", Font.BOLD, 11));
        JLabel right = new JLabel("Hỗ trợ Thêm · Sửa · Xóa · Xuất Excel (.xls) UTF-8");
        right.setForeground(FROST_BLUE); right.setFont(new Font("SansSerif", Font.PLAIN, 11));
        p.add(lblStatus, BorderLayout.WEST); p.add(right, BorderLayout.EAST);
        return p;
    }

    private void bindShortcuts() {
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0), "add", e -> openEditor(null));
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F4, 0), "xls", e -> exportExcel(filteredKho, "DanhSachKho"));
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "reload", e -> reloadAll());
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK), "find", e -> { txtSearch.requestFocusInWindow(); txtSearch.selectAll(); });
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "esc", e -> closeView());
    }
    private void bind(KeyStroke ks, String name, java.awt.event.ActionListener act) {
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(ks, name);
        getActionMap().put(name, new javax.swing.AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { if (isShowing()) act.actionPerformed(e); }
        });
    }

    // ================================================================
    //  HELPERS / STYLE
    // ================================================================
    private static JLabel bigStat() { JLabel l = new JLabel("0"); l.setFont(new Font("SansSerif", Font.BOLD, 20)); return l; }
    private static JLabel smallStat() { JLabel l = new JLabel("0"); l.setFont(new Font("SansSerif", Font.BOLD, 13)); return l; }

    private static JPanel roundedPanel(Color bg, Color border) {
        JPanel p = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bg); g2.fillRoundRect(0,0,getWidth()-1,getHeight()-1,14,14);
                g2.setColor(border); g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,14,14);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        return p;
    }

    private static JLabel chip(String text) {
        JLabel l = new JLabel(text); l.setOpaque(true); l.setBackground(STORM);
        l.setForeground(FROST_BLUE); l.setFont(new Font("SansSerif", Font.BOLD, 10));
        l.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(139,163,197,80)),
            BorderFactory.createEmptyBorder(2,8,2,8)));
        return l;
    }
    private static JLabel chipLight(String text) {
        JLabel l = new JLabel(text); l.setOpaque(true); l.setBackground(ICE);
        l.setForeground(STORM); l.setFont(new Font("SansSerif", Font.BOLD, 10));
        l.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(FROST_BLUE),
            BorderFactory.createEmptyBorder(2,8,2,8)));
        return l;
    }

    private static JButton primaryBtn(String t) { return styleBtn(t, STORM, MOONLIGHT, OXFORD, true); }
    private static JButton frostBtn(String t)   { return styleBtn(t, FROST_BLUE, OXFORD, STEEL, true); }
    private static JButton dangerBtn(String t)  { return styleBtn(t, ROSE, WHITE, ROSE_LINE, true); }
    private static JButton outlineBtn(String t) { return styleBtn(t, WHITE, OXFORD, CARD_ALT, false); }

    private static JButton styleBtn(String t, Color bg, Color fg, Color hover, boolean filled) {
        JButton b = new JButton(t) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color c = getModel().isPressed() ? hover.darker() : getModel().isRollover() ? hover : bg;
                g2.setColor(c); g2.fillRoundRect(0,0,getWidth(),getHeight(),10,10);
                g2.setColor(filled ? new Color(0,0,0,40) : LINE); g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,10,10);
                g2.dispose(); super.paintComponent(g);
            }
        };
        b.setForeground(fg); b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setContentAreaFilled(false); b.setBorder(BorderFactory.createEmptyBorder(7,14,7,14));
        b.setFocusPainted(false); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private static JButton miniBtn(String t, Color bg, Color fg, Color hover) {
        JButton b = styleBtn(t, bg, fg, hover, true);
        b.setBorder(BorderFactory.createEmptyBorder(4,10,4,10));
        b.setFont(new Font("SansSerif", Font.BOLD, 11));
        return b;
    }

    private static JButton menuBtn(String t, java.awt.event.ActionListener a) {
        JButton b = new JButton(t);
        b.setForeground(MOONLIGHT); b.setBackground(new Color(2,18,47,140));
        b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setFocusPainted(false); b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(139,163,197,80)), BorderFactory.createEmptyBorder(3,10,3,10)));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(a); return b;
    }

    private static JButton winBtn(javax.swing.Icon icon, boolean danger, java.awt.event.ActionListener a) {
        JButton b = new JButton(icon);
        b.setForeground(FROST_BLUE); b.setContentAreaFilled(false); b.setBorderPainted(false);
        b.setFocusPainted(false); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(4,6,4,6));
        b.setToolTipText(danger ? "Đóng" : null);
        if (danger) {
            b.addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { b.setIcon(AppIcons.close(13, ROSE)); }
                @Override public void mouseExited(MouseEvent e)  { b.setIcon(AppIcons.close(13, FROST_BLUE)); }
            });
        }
        b.addActionListener(a); return b;
    }

    private static JTextField field(String v) {
        JTextField f = new JTextField(v == null ? "" : v);
        styleField(f); return f;
    }
    private static void styleField(JTextField f) {
        f.setFont(new Font("SansSerif", Font.PLAIN, 12));
        f.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(6,8,6,8)));
        f.setBackground(WHITE); f.setForeground(OXFORD);
    }
    private static void styleCombo(JComboBox<?> c) {
        c.setFont(new Font("SansSerif", Font.PLAIN, 12));
        c.setBackground(WHITE); c.setForeground(OXFORD);
    }
    private static JLabel label(String t) { JLabel l = new JLabel(t); l.setForeground(OXFORD); l.setFont(new Font("SansSerif", Font.BOLD, 12)); return l; }

    private void toast(String msg, Color accent) {
        JWindow w = new JWindow();
        w.setBackground(new Color(0,0,0,0));
        JPanel p = new JPanel(new BorderLayout(8,0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(OXFORD); g2.fillRoundRect(0,0,getWidth(),getHeight(),14,14);
                g2.setColor(accent); g2.fillRoundRect(0,0,6,getHeight(),14,14);
                g2.dispose();
            }
        };
        p.setOpaque(false); p.setBorder(BorderFactory.createEmptyBorder(10,16,10,14));
        JLabel l = new JLabel(msg); l.setForeground(MOONLIGHT); l.setFont(new Font("SansSerif", Font.BOLD, 12));
        p.add(l); w.setContentPane(p); w.pack();
        Dimension scr = Toolkit.getDefaultToolkit().getScreenSize();
        w.setLocation(scr.width - w.getWidth() - 24, scr.height - w.getHeight() - 60);
        w.setAlwaysOnTop(true); w.setVisible(true);
        new Timer(2600, e -> { w.dispose(); ((Timer)e.getSource()).stop(); }).start();
    }

    private static javax.swing.event.DocumentListener simpleDoc(Runnable r) {
        return new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { r.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { r.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { r.run(); }
        };
    }

    private static String fmt(Date d) { return d == null ? "—" : DF.format(d); }
    private static String initials(String name) {
        if (name == null || name.trim().isEmpty()) return "NV";
        String[] p = name.trim().split("\\s+");
        String s = (p[0].substring(0,1) + (p.length>1 ? p[p.length-1].substring(0,1) : "")).toUpperCase(Locale.ROOT);
        return s.length() > 2 ? s.substring(0,2) : s;
    }
    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;");
    }

    /** Entry point thật của app là {@link TrangChu.TrangChu} — chạy lớp này cũng mở TrangChu
     *  để không vào thẳng form quản lý kho khi chưa đăng nhập. */
    public static void main(String[] args) {
        TrangChu.TrangChu.main(new String[0]);
    }
}
