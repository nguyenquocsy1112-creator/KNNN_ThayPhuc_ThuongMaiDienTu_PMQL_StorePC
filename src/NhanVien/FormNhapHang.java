package NhanVien;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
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
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.math.BigDecimal;
import java.math.RoundingMode;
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
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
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
import javax.swing.filechooser.FileNameExtensionFilter;

import ClassChucNang.ClassChuoiKetNoi;
import ClassChucNang.DownloadButton;

/**
 * FORM NHẬP HÀNG — Lập phiếu nhập kho (nhúng trong Trang Chủ, KHÔNG mở cửa sổ riêng).
 *
 * <p>Chuyển thể từ mẫu HTML "Phiếu Nhập Kho (dbo.PhieuNhap)" sang Swing, bám
 * <b>schema thật</b> DB {@code HeThongThuongMaiDienTuKNNN} (đã kiểm tra
 * {@code INFORMATION_SCHEMA}):</p>
 *
 * <ul>
 *   <li>{@code dbo.PhieuNhap}: {@code MaPN, MaKho, MaNV, NgayNhap, TongTien,
 *       NguoiTao, NguoiSua, NgayTao, NgaySua, GhiChu}. <b>Không có cột
 *       {@code TrangThai}</b> → không giả lập trạng thái phiếu. {@code NguoiTao}
 *       + {@code NgayTao} NOT NULL. {@code TongTien} decimal(18,0).</li>
 *   <li>{@code dbo.ChiTietPhieuNhap}: {@code MaCTPN(int, NOT NULL, không identity),
 *       MaPN, MaSP, SoLuongNhap, DonGiaNhap, ThanhTien}. Khóa ngoại
 *       {@code FK_CTPN_PhieuNhap}, {@code FK_CTPN_SanPham}. {@code ThanhTien}
 *       = SL × Đơn giá. Mã {@code MaCTPN} tự cấp {@code MAX+1}.</li>
 *   <li>{@code dbo.Kho}, {@code dbo.SanPham}, {@code dbo.TaiKhoanNV} — nguồn combo.</li>
 * </ul>
 *
 * <p><b>Ghi DB:</b> Tạo/Sửa/Xóa phiếu trong 1 transaction (header +
 * {@code ChiTietPhieuNhap}). <b>Không</b> tự cập nhật {@code dbo.TonKho}
 * (không có trigger; ngoài phạm vi form nhập hàng).</p>
 *
 * <p>Palette Moonlight: #F0ECDD #8BA3C5 #495B7D #23354D #02122F, card #F7F4EA,
 * alt #E5DEC9, border #D5CEBC, rose #E3516A/#BE123C.</p>
 */
public class FormNhapHang extends JPanel {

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
    private static final Color ROSE       = Color.decode("#E3516A");
    private static final Color ROSE_LINE  = Color.decode("#BE123C");

    private static final SimpleDateFormat DF = new SimpleDateFormat("yyyy-MM-dd HH:mm");
    private static final SimpleDateFormat CODE_DF = new SimpleDateFormat("yyyyMMdd");
    private static final DecimalFormat MONEY = new DecimalFormat("#,###");

    // ===== Session =====
    private final String username;
    private String maNV;          // MaNV của phiên (tra TaiKhoanNV / TaiKhoanAD)
    private String displayName;   // NguoiTao
    private Runnable onClose;

    // ===== Data =====
    private final List<PhieuNhap> allPhieu = new ArrayList<>();
    private final List<PhieuNhap> filtered = new ArrayList<>();
    private final List<Kho> allKho = new ArrayList<>();
    private final List<Nv> allNV = new ArrayList<>();
    private final List<Sp> allSP = new ArrayList<>();
    private String activeMaPN;
    private String khoFilter = "";
    private String search = "";
    private String sortField = "NgayNhap";
    private boolean sortAsc = false;
    private int page = 1;
    private final int pageSize = 8;

    // ===== UI refs =====
    private final JPanel tableBody = new JPanel();
    private final JPanel detailBody = new JPanel();
    private final JLabel lblDetail = new JLabel("Chọn một phiếu nhập để xem chi tiết mặt hàng.");
    private final JLabel lblStatus = new JLabel("0 phiếu nhập");
    private final JTextField txtSearch = new JTextField();
    private final JComboBox<String> cboKhoFilter = new JComboBox<>();
    private final JLabel lblPager = new JLabel("Trang 1");

    private final JLabel statTotal = bigStat();
    private final JLabel statTotalQty = bigStat();
    private final JLabel statTotalMoney = bigStat();
    private final JLabel statTopKho = bigStat();
    private final JLabel statTopKhoSub = smallStat();
    private final JLabel statFiltered = smallStat();
    private final JLabel statLineCount = smallStat();

    private final JButton btnEdit = outlineBtn("Sửa phiếu");
    private final JButton btnDelete = dangerBtn("Xóa phiếu");

    // Card layout: main <-> chi tiết sản phẩm
    private final java.awt.CardLayout rootCards = new java.awt.CardLayout();
    private final JPanel rootCardsPanel = new JPanel(rootCards);
    private final JPanel productDetailPanel = new JPanel(new BorderLayout());

    // ===== Model =====
    private static final class PhieuNhap {
        String maPN, maKho, tenKho, maNV, tenNV, nguoiTao, nguoiSua, ghiChu;
        Date ngayNhap, ngayTao, ngaySua;
        BigDecimal tongTien = BigDecimal.ZERO;
        final List<ChiTiet> chiTiet = new ArrayList<>();
    }

    private static final class ChiTiet {
        int maCTPN;
        String maSP, tenSP;
        int soLuongNhap;
        BigDecimal donGiaNhap = BigDecimal.ZERO;
        BigDecimal thanhTien = BigDecimal.ZERO;
    }

    private static final class Kho { String maKho, tenKho; Kho(String m, String t){maKho=m;tenKho=t;} }
    private static final class Nv  { String maNV, tenDangNhap, hoTen; Nv(String m,String u,String h){maNV=m;tenDangNhap=u;hoTen=h;} }
    private static final class Sp  { String maSP, tenSP; BigDecimal giaNhap; Sp(String m,String t,BigDecimal g){maSP=m;tenSP=t;giaNhap=g;} }

    // ================================================================
    //  CONSTRUCTOR
    // ================================================================
    public FormNhapHang() { this("admin"); }

    public FormNhapHang(String username) {
        this.username = (username == null || username.trim().isEmpty()) ? "admin" : username.trim();
        setBackground(MOONLIGHT);
        setLayout(new BorderLayout());
        resolveSession();
        buildUi();
        bindShortcuts();
        reloadAll();
    }

    /** Entry point thật của app là {@link TrangChu.TrangChu} — chạy lớp này cũng mở TrangChu
     *  để không vào thẳng form nhập hàng khi chưa đăng nhập. */
    public static void main(String[] args) {
        TrangChu.TrangChu.main(new String[0]);
    }

    public void setOnClose(Runnable onClose) { this.onClose = onClose; }

    private Frame ownerFrame() {
        Window w = SwingUtilities.getWindowAncestor(this);
        return (w instanceof Frame) ? (Frame) w : null;
    }

    private void closeView() { if (onClose != null) onClose.run(); }

    // ================================================================
    //  DB — SESSION / LOAD
    // ================================================================
    private void resolveSession() {
        maNV = null;
        displayName = username;
        String sql =
            "SELECT MaNV, HoTenNV FROM dbo.TaiKhoanNV WHERE TenDangNhap = ? " +
            "UNION SELECT nv.MaNV, nv.HoTenNV FROM dbo.TaiKhoanAD ad " +
            "JOIN dbo.TaiKhoanNV nv ON nv.MaNV = ad.MaNV WHERE ad.TenDangNhap = ?";
        try (Connection c = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    maNV = rs.getString(1);
                    String ho = rs.getString(2);
                    if (ho != null && !ho.trim().isEmpty()) displayName = ho.trim();
                }
            }
        } catch (SQLException ignored) { }
    }

    private void reloadAll() {
        loadKho(); loadNV(); loadSanPham(); loadPhieuNhap();
        rebuildKhoFilter();
        applyFilter(); renderTable(); renderDetail(); updateStats();
    }

    private void loadKho() {
        allKho.clear();
        try (Connection c = ClassChuoiKetNoi.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT MaKho, TenKho FROM dbo.Kho ORDER BY MaKho")) {
            while (rs.next()) allKho.add(new Kho(rs.getString(1), safe(rs.getString(2))));
        } catch (SQLException ex) { toast("Không đọc được dbo.Kho: " + ex.getMessage(), ROSE_LINE); }
    }

    private void loadNV() {
        allNV.clear();
        try (Connection c = ClassChuoiKetNoi.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT MaNV, TenDangNhap, HoTenNV FROM dbo.TaiKhoanNV ORDER BY MaNV")) {
            while (rs.next()) allNV.add(new Nv(rs.getString(1), safe(rs.getString(2)), safe(rs.getString(3))));
        } catch (SQLException ex) { toast("Không đọc được dbo.TaiKhoanNV: " + ex.getMessage(), ROSE_LINE); }
    }

    private void loadSanPham() {
        allSP.clear();
        try (Connection c = ClassChuoiKetNoi.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT MaSP, TenSP, GiaNhap FROM dbo.SanPham ORDER BY MaSP")) {
            while (rs.next()) allSP.add(new Sp(rs.getString(1), safe(rs.getString(2)), nz(rs.getBigDecimal(3))));
        } catch (SQLException ex) { toast("Không đọc được dbo.SanPham: " + ex.getMessage(), ROSE_LINE); }
    }

    private void loadPhieuNhap() {
        allPhieu.clear();
        String sql =
            "SELECT pn.MaPN, pn.MaKho, k.TenKho, pn.MaNV, nv.TenDangNhap, pn.NgayNhap, pn.TongTien, " +
            "pn.NguoiTao, pn.NgayTao, pn.NguoiSua, pn.NgaySua, pn.GhiChu " +
            "FROM dbo.PhieuNhap pn " +
            "LEFT JOIN dbo.Kho k ON k.MaKho = pn.MaKho " +
            "LEFT JOIN dbo.TaiKhoanNV nv ON nv.MaNV = pn.MaNV " +
            "ORDER BY pn.NgayNhap DESC, pn.MaPN DESC";
        try (Connection c = ClassChuoiKetNoi.getConnection();
             Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                PhieuNhap p = new PhieuNhap();
                p.maPN = rs.getString("MaPN");
                p.maKho = rs.getString("MaKho");
                p.tenKho = safe(rs.getString("TenKho"));
                p.maNV = rs.getString("MaNV");
                p.tenNV = safe(rs.getString("TenDangNhap"));
                p.ngayNhap = rs.getTimestamp("NgayNhap");
                p.tongTien = nz(rs.getBigDecimal("TongTien"));
                p.nguoiTao = safe(rs.getString("NguoiTao"));
                p.ngayTao = rs.getTimestamp("NgayTao");
                p.nguoiSua = rs.getString("NguoiSua");
                p.ngaySua = rs.getTimestamp("NgaySua");
                p.ghiChu = safe(rs.getString("GhiChu"));
                allPhieu.add(p);
            }
        } catch (SQLException ex) { toast("Không đọc được dbo.PhieuNhap: " + ex.getMessage(), ROSE_LINE); }

        // load line items grouped by MaPN
        String ctSql =
            "SELECT c.MaCTPN, c.MaPN, c.MaSP, sp.TenSP, c.SoLuongNhap, c.DonGiaNhap, c.ThanhTien " +
            "FROM dbo.ChiTietPhieuNhap c LEFT JOIN dbo.SanPham sp ON sp.MaSP = c.MaSP " +
            "ORDER BY c.MaCTPN";
        Map<String, PhieuNhap> byPN = new HashMap<>();
        for (PhieuNhap p : allPhieu) byPN.put(p.maPN, p);
        try (Connection c = ClassChuoiKetNoi.getConnection();
             Statement st = c.createStatement(); ResultSet rs = st.executeQuery(ctSql)) {
            while (rs.next()) {
                PhieuNhap p = byPN.get(rs.getString("MaPN"));
                if (p == null) continue;
                ChiTiet ct = new ChiTiet();
                ct.maCTPN = rs.getInt("MaCTPN");
                ct.maSP = rs.getString("MaSP");
                ct.tenSP = safe(rs.getString("TenSP"));
                ct.soLuongNhap = rs.getInt("SoLuongNhap");
                ct.donGiaNhap = nz(rs.getBigDecimal("DonGiaNhap"));
                ct.thanhTien = nz(rs.getBigDecimal("ThanhTien"));
                p.chiTiet.add(ct);
            }
        } catch (SQLException ex) { toast("Không đọc được dbo.ChiTietPhieuNhap: " + ex.getMessage(), ROSE_LINE); }

        if (activeMaPN == null && !allPhieu.isEmpty()) activeMaPN = allPhieu.get(0).maPN;
        if (activeMaPN != null && allPhieu.stream().noneMatch(p -> p.maPN.equals(activeMaPN)))
            activeMaPN = allPhieu.isEmpty() ? null : allPhieu.get(0).maPN;
    }

    // ================================================================
    //  FILTER / SORT / PAGE
    // ================================================================
    private void rebuildKhoFilter() {
        String keep = khoFilter;
        cboKhoFilter.removeAllItems();
        cboKhoFilter.addItem("Kho nhập: Tất cả");
        for (Kho k : allKho) cboKhoFilter.addItem(k.maKho + " — " + k.tenKho);
        // map item → maKho handled in listener; restore selection index 0
        cboKhoFilter.setSelectedIndex(0);
        if (keep != null && !keep.isEmpty()) {
            for (int i = 1; i < cboKhoFilter.getItemCount(); i++) {
                if (cboKhoFilter.getItemAt(i).startsWith(keep)) { cboKhoFilter.setSelectedIndex(i); break; }
            }
        }
    }

    private void applyFilter() {
        filtered.clear();
        String q = search.trim().toLowerCase(Locale.ROOT);
        for (PhieuNhap p : allPhieu) {
            boolean matchKho = khoFilter.isEmpty() || khoFilter.equals(p.maKho);
            boolean matchQ = q.isEmpty()
                || p.maPN.toLowerCase(Locale.ROOT).contains(q)
                || safe(p.maKho).toLowerCase(Locale.ROOT).contains(q)
                || safe(p.tenKho).toLowerCase(Locale.ROOT).contains(q)
                || safe(p.maNV).toLowerCase(Locale.ROOT).contains(q)
                || safe(p.tenNV).toLowerCase(Locale.ROOT).contains(q)
                || safe(p.nguoiTao).toLowerCase(Locale.ROOT).contains(q)
                || safe(p.ghiChu).toLowerCase(Locale.ROOT).contains(q);
            if (matchKho && matchQ) filtered.add(p);
        }
        Comparator<PhieuNhap> cmp;
        switch (sortField) {
            case "MaPN":     cmp = Comparator.comparing(p -> p.maPN); break;
            case "MaKho":    cmp = Comparator.comparing(p -> safe(p.maKho)); break;
            case "TongTien": cmp = Comparator.comparing(p -> p.tongTien); break;
            case "Ratio": {
                BigDecimal tot = totalMoney(allPhieu);
                cmp = Comparator.comparing(p -> tot.signum() == 0 ? BigDecimal.ZERO
                    : p.tongTien.divide(tot, 10, RoundingMode.HALF_UP));
                break;
            }
            case "NgayNhap":
            default: cmp = Comparator.comparing(p -> p.ngayNhap == null ? new Date(0) : p.ngayNhap); break;
        }
        filtered.sort(sortAsc ? cmp : cmp.reversed());
        if (page < 1) page = 1;
        int totalPages = Math.max(1, (filtered.size() + pageSize - 1) / pageSize);
        if (page > totalPages) page = totalPages;
    }

    private BigDecimal totalMoney(List<PhieuNhap> list) {
        BigDecimal s = BigDecimal.ZERO;
        for (PhieuNhap p : list) s = s.add(p.tongTien);
        return s;
    }

    // ================================================================
    //  UI BUILD
    // ================================================================
    private void buildUi() {
        setLayout(new BorderLayout());
        setBackground(MOONLIGHT);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(MOONLIGHT);

        // ---- Header ----
        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.setBackground(MOONLIGHT);
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
            BorderFactory.createEmptyBorder(12, 18, 12, 18)));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel h1 = new JLabel("Quản Lý Phiếu Nhập Kho");
        h1.setFont(new Font("SansSerif", Font.BOLD, 20)); h1.setForeground(OXFORD);
        JLabel h2 = new JLabel("Lập phiếu nhập hàng vào kho, chi tiết mặt hàng, tổng tiền tự tính (dbo.PhieuNhap + dbo.ChiTietPhieuNhap)");
        h2.setFont(new Font("SansSerif", Font.PLAIN, 12)); h2.setForeground(STEEL);
        titles.add(h1); titles.add(Box.createVerticalStrut(3)); titles.add(h2);
        header.add(titles, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        DownloadButton btnExport = new DownloadButton("Xuất Excel", 150, 34);
        btnExport.addActionListener(e -> exportExcel());
        JButton btnNew = primaryBtn("+ Tạo phiếu nhập");
        btnNew.addActionListener(e -> openEditor(null));
        actions.add(btnExport); actions.add(btnNew);

        JButton close = new JButton("✕"); close.setForeground(STEEL); close.setContentAreaFilled(false);
        close.setBorderPainted(false); close.setFocusPainted(false); close.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        close.addActionListener(e -> closeView());

        JPanel headRight = new JPanel(new BorderLayout(8, 0)); headRight.setOpaque(false);
        headRight.add(actions, BorderLayout.CENTER); headRight.add(close, BorderLayout.EAST);
        header.add(headRight, BorderLayout.EAST);

        mainPanel.add(header, BorderLayout.NORTH);

        // ---- Center: stats + filters + toolbar + table + detail ----
        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(MOONLIGHT);
        center.setBorder(BorderFactory.createEmptyBorder(12, 14, 8, 14));

        JPanel north = new JPanel();
        north.setOpaque(false); north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        north.add(buildStats()); north.add(Box.createVerticalStrut(12));
        north.add(buildFilters()); north.add(Box.createVerticalStrut(8));
        north.add(buildToolbar()); north.add(Box.createVerticalStrut(10));
        center.add(north, BorderLayout.NORTH);

        // table
        JPanel tableCard = roundedPanel(CARD, LINE);
        tableCard.setLayout(new BorderLayout());
        JPanel colPanel = new JPanel();
        colPanel.setOpaque(true); colPanel.setBackground(CARD); colPanel.setLayout(new BoxLayout(colPanel, BoxLayout.Y_AXIS));
        colPanel.add(buildTableHeader());
        tableBody.setOpaque(true); tableBody.setBackground(CARD); tableBody.setLayout(new BoxLayout(tableBody, BoxLayout.Y_AXIS));
        tableBody.setAlignmentX(LEFT_ALIGNMENT);
        colPanel.add(tableBody);
        JScrollPane scroll = new JScrollPane(colPanel); scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16); scroll.setBackground(CARD); scroll.getViewport().setBackground(CARD);
        tableCard.add(scroll, BorderLayout.CENTER);
        tableCard.add(buildPagerRow(), BorderLayout.SOUTH);
        center.add(tableCard, BorderLayout.CENTER);

        // detail strip
        JPanel detail = roundedPanel(MOONLIGHT, LINE);
        detail.setLayout(new BorderLayout());
        detail.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(LINE, 1),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        JPanel dWrap = new JPanel(new BorderLayout()); dWrap.setOpaque(false);
        dWrap.add(lblDetail, BorderLayout.NORTH);
        lblDetail.setFont(new Font("SansSerif", Font.PLAIN, 11)); lblDetail.setForeground(STEEL);
        lblDetail.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));

        JPanel dHead = new JPanel(new java.awt.GridLayout(1, 6, 8, 0)); dHead.setBackground(STORM); dHead.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        String[] dCols = {"Mã CTPN","Mã SP","Tên Sản Phẩm","SL Nhập","Đơn Giá Nhập","Thành Tiền"};
        for (int di = 0; di < dCols.length; di++) {
            JLabel hl = headLabel(dCols[di]);
            if (di >= 3) hl.setHorizontalAlignment(SwingConstants.RIGHT);
            dHead.add(hl);
        }
        detailBody.setLayout(new BoxLayout(detailBody, BoxLayout.Y_AXIS)); detailBody.setBackground(MOONLIGHT); detailBody.setAlignmentX(LEFT_ALIGNMENT);
        JPanel dInner = new JPanel(new BorderLayout()); dInner.setBackground(MOONLIGHT);
        dInner.add(dHead, BorderLayout.NORTH); dInner.add(detailBody, BorderLayout.CENTER);
        JScrollPane dScroll = new JScrollPane(dInner); dScroll.setBorder(BorderFactory.createLineBorder(LINE, 1));
        dScroll.setPreferredSize(new Dimension(100, 120)); dScroll.getViewport().setBackground(MOONLIGHT);
        dWrap.add(dScroll, BorderLayout.CENTER);
        detail.add(dWrap, BorderLayout.CENTER);
        center.add(detail, BorderLayout.SOUTH);

        mainPanel.add(center, BorderLayout.CENTER);

        // ---- status bar ----
        JPanel status = new JPanel(new BorderLayout());
        status.setBackground(OXFORD); status.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
        lblStatus.setForeground(FROST_BLUE); lblStatus.setFont(new Font("SansSerif", Font.BOLD, 11));
        JLabel right = new JLabel("Tạo · Sửa · Xóa · Chi tiết mặt hàng · Xuất Excel (.xls) UTF-8");
        right.setForeground(FROST_BLUE); right.setFont(new Font("SansSerif", Font.PLAIN, 11));
        status.add(lblStatus, BorderLayout.WEST); status.add(right, BorderLayout.EAST);
        mainPanel.add(status, BorderLayout.SOUTH);

        rootCardsPanel.setOpaque(false);
        rootCardsPanel.add(mainPanel, "main");
        productDetailPanel.setBackground(MOONLIGHT);
        rootCardsPanel.add(productDetailPanel, "productDetail");
        rootCards.show(rootCardsPanel, "main");
        add(rootCardsPanel, BorderLayout.CENTER);
    }

    private JPanel buildStats() {
        JPanel row = new JPanel(new java.awt.GridLayout(1, 4, 12, 0)); row.setOpaque(false);
        row.add(statCard("Tổng số phiếu nhập", statTotal, "dbo.PhieuNhap", "Đang hiển thị:", statFiltered, true));
        row.add(statCard("Tổng số lượng nhập", statTotalQty, "SP", "Tổng dòng chi tiết:", statLineCount, false));
        row.add(statCard("Tổng giá trị nhập hàng", statTotalMoney, "đ", "Tổng giá trị theo phiếu lọc", null, true));
        row.add(statCard("Kho nhập nhiều nhất", statTopKho, "Phân bổ", "Tên kho:", statTopKhoSub, false));
        return row;
    }

    private JPanel statCard(String label, JLabel value, String chip, String subL, JLabel subV, boolean highlight) {
        JPanel c = roundedPanel(highlight ? STORM : CARD, highlight ? OXFORD : LINE);
        c.setLayout(new BorderLayout(8, 4));
        c.setBorder(BorderFactory.createEmptyBorder(11, 13, 11, 13));
        JLabel l = new JLabel(label); l.setFont(new Font("SansSerif", Font.BOLD, 11));
        l.setForeground(highlight ? FROST_BLUE : STEEL);
        value.setForeground(highlight ? MOONLIGHT : OXFORD);
        JPanel top = new JPanel(new BorderLayout()); top.setOpaque(false);
        JPanel left = new JPanel(); left.setOpaque(false); left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(l); left.add(Box.createVerticalStrut(2)); left.add(value); top.add(left, BorderLayout.WEST);
        top.add(chip(chip), BorderLayout.EAST); c.add(top, BorderLayout.NORTH);
        JLabel sub = new JLabel(subL + " "); sub.setFont(new Font("SansSerif", Font.PLAIN, 11));
        sub.setForeground(highlight ? FROST_BLUE : STEEL);
        JPanel bottom = new JPanel(new BorderLayout()); bottom.setOpaque(false);
        bottom.add(sub, BorderLayout.WEST);
        if (subV != null) { subV.setFont(new Font("SansSerif", Font.BOLD, 11)); subV.setForeground(highlight ? MOONLIGHT : OXFORD); bottom.add(subV, BorderLayout.EAST); }
        c.add(bottom, BorderLayout.SOUTH);
        return c;
    }

    private JPanel buildFilters() {
        JPanel p = new JPanel(new BorderLayout(10, 0)); p.setOpaque(false);
        JLabel title = new JLabel("Danh sách phiếu nhập (dbo.PhieuNhap) — nhấp đúp dòng để sửa");
        title.setFont(new Font("SansSerif", Font.BOLD, 12)); title.setForeground(STORM);
        p.add(title, BorderLayout.WEST);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); controls.setOpaque(false);
        txtSearch.setPreferredSize(new Dimension(230, 30)); styleField(txtSearch);
        txtSearch.setToolTipText("Tìm mã PN, mã kho, tên kho, NV nhập, ghi chú...");
        txtSearch.getDocument().addDocumentListener(simpleDoc(() -> { search = txtSearch.getText(); page = 1; applyFilter(); renderTable(); renderDetail(); updateStats(); }));
        cboKhoFilter.setPreferredSize(new Dimension(200, 30)); styleCombo(cboKhoFilter);
        cboKhoFilter.addActionListener(e -> {
            int idx = cboKhoFilter.getSelectedIndex();
            if (idx <= 0) khoFilter = "";
            else {
                String item = cboKhoFilter.getItemAt(idx);
                khoFilter = item.contains(" — ") ? item.substring(0, item.indexOf(" — ")) : item;
            }
            page = 1; applyFilter(); renderTable(); renderDetail(); updateStats();
        });
        controls.add(txtSearch); controls.add(cboKhoFilter);
        p.add(controls, BorderLayout.EAST);
        return p;
    }

    private JPanel buildToolbar() {
        JPanel acts = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        acts.setOpaque(false);
        acts.setAlignmentX(LEFT_ALIGNMENT);
        JButton btnCreate = primaryBtn("+ Tạo phiếu nhập"); btnCreate.addActionListener(e -> openEditor(null));
        btnEdit.addActionListener(e -> { PhieuNhap s = active(); if (s != null) openEditor(s.maPN); });
        btnDelete.addActionListener(e -> { PhieuNhap s = active(); if (s != null) confirmDelete(s); });
        DownloadButton btnExcel = new DownloadButton("Xuất Excel", 150, 34); btnExcel.addActionListener(e -> exportExcel());
        btnEdit.setEnabled(false); btnDelete.setEnabled(false);
        acts.add(btnCreate); acts.add(btnEdit); acts.add(btnDelete); acts.add(btnExcel);
        return acts;
    }

    // table widths
    private static final int[] COLW = {150, 250, 145, 155, 140};
    private static final String[] COLH = {"Mã Phiếu Nhập", "Kho Nhập & NV", "Ngày Nhập", "Tổng Tiền Nhập", "Tỉ Trọng Giá Trị"};

    private JPanel buildTableHeader() {
        JPanel h = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)); h.setBackground(STORM);
        h.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        h.setAlignmentX(LEFT_ALIGNMENT);
        int total = 0; for (int w : COLW) total += w; total += 16;
        h.setPreferredSize(new Dimension(total, 34)); h.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        // select-all spacer
        JPanel sp = new JPanel(); sp.setOpaque(true); sp.setBackground(STORM); sp.setPreferredSize(new Dimension(8, 34)); sp.setMaximumSize(new Dimension(8, 34)); h.add(sp);
        for (int i = 0; i < COLH.length; i++) {
            final int col = i;
            JLabel l = headLabel(COLH[i].toUpperCase(Locale.ROOT) + "  ↕");
            if (col == 3) l.setHorizontalAlignment(SwingConstants.RIGHT);
            if (col == 4) l.setHorizontalAlignment(SwingConstants.CENTER);
            l.setPreferredSize(new Dimension(COLW[i], 34)); l.setMinimumSize(new Dimension(COLW[i], 34));
            l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            l.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                    String field = switch (col) { case 0 -> "MaPN"; case 1 -> "MaKho"; case 2 -> "NgayNhap"; case 3 -> "TongTien"; default -> "Ratio"; };
                    if (sortField.equals(field)) sortAsc = !sortAsc; else { sortField = field; sortAsc = true; }
                    page = 1; applyFilter(); renderTable(); renderDetail(); updateStats();
                }
            });
            h.add(l);
        }
        return h;
    }

    private void renderTable() {
        tableBody.removeAll();
        int start = (page - 1) * pageSize;
        int end = Math.min(filtered.size(), start + pageSize);
        BigDecimal tot = totalMoney(allPhieu);
        int idx = 0;
        if (filtered.isEmpty()) {
            tableBody.add(emptyRow("Không tìm thấy phiếu nhập phù hợp."));
        } else {
            for (int i = start; i < end; i++) {
                PhieuNhap p = filtered.get(i);
                tableBody.add(buildRow(p, idx++, tot));
            }
        }
        int totalPages = Math.max(1, (filtered.size() + pageSize - 1) / pageSize);
        lblPager.setText("Trang " + page + " / " + totalPages);
        lblStatus.setText(filtered.size() + " / " + allPhieu.size() + " phiếu nhập");
        boolean hasSel = active() != null;
        btnEdit.setEnabled(hasSel); btnDelete.setEnabled(hasSel);
        tableBody.revalidate(); tableBody.repaint();
    }

    private JPanel buildRow(PhieuNhap p, int idx, BigDecimal tot) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        boolean sel = p.maPN.equals(activeMaPN);
        row.setBackground(sel ? STORM : (idx % 2 == 0 ? CARD : CARD_ALT));
        row.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, LINE));
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        Color fg = sel ? MOONLIGHT : OXFORD;
        Color sub = sel ? FROST_BLUE : STEEL;

        int pct = tot.signum() == 0 ? 0 : Math.min(100, p.tongTien.multiply(BigDecimal.valueOf(100)).divide(tot, 0, RoundingMode.HALF_UP).intValue());
        String[] htmls = {
            "<html><div style='width:" + Math.max(60, COLW[0] - 16) + "px'><span style='color:#" + hex(fg) + "'><b>" + esc(p.maPN) + "</b></span>"
                + "<br><span style='font-size:9px;color:#" + hex(sub) + "'>" + p.chiTiet.size() + " mặt hàng · " + tongQty(p) + " SP</span></div></html>",
            "<html><div style='width:" + Math.max(60, COLW[1] - 16) + "px'><span style='color:#" + hex(fg) + "'><b>" + esc(safe(p.maKho)) + " — " + esc(p.tenKho) + "</b></span>"
                + "<br><span style='font-size:9px;color:#" + hex(sub) + "'>NV: " + esc(safe(p.maNV)) + " (" + esc(p.tenNV) + ")</span></div></html>",
            "<html><span style='color:#" + hex(fg) + "'>" + esc(fmt(p.ngayNhap)) + "</span></html>",
            "<html><span style='color:#" + hex(fg) + "'><b>" + MONEY.format(p.tongTien) + " đ</b></span></html>",
            "<html><span style='color:#" + hex(sub) + "'>" + pct + "% tổng nhập</span></html>"
        };
        int[] aligns = {SwingConstants.LEFT, SwingConstants.LEFT, SwingConstants.LEFT, SwingConstants.RIGHT, SwingConstants.CENTER};

        List<JLabel> labels = new ArrayList<>(COLW.length);
        int rowH = 44;
        for (int i = 0; i < COLW.length; i++) {
            JLabel l = new JLabel(htmls[i], aligns[i]);
            l.setFont(new Font("SansSerif", Font.PLAIN, 11));
            l.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            l.setSize(new Dimension(COLW[i], Short.MAX_VALUE));
            Dimension pref = l.getPreferredSize();
            rowH = Math.max(rowH, pref.height);
            labels.add(l);
        }
        rowH = Math.max(44, Math.min(rowH, 96));

        int total = 8; for (int w : COLW) total += w;
        row.setPreferredSize(new Dimension(total, rowH));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, rowH));
        row.setMinimumSize(new Dimension(total, rowH));

        JPanel sp = new JPanel();
        sp.setOpaque(false);
        sp.setPreferredSize(new Dimension(8, rowH));
        sp.setMaximumSize(new Dimension(8, rowH));
        row.add(sp);
        for (int i = 0; i < labels.size(); i++) {
            JLabel l = labels.get(i);
            l.setPreferredSize(new Dimension(COLW[i], rowH));
            l.setMinimumSize(new Dimension(COLW[i], rowH));
            l.setMaximumSize(new Dimension(COLW[i], rowH));
            row.add(l);
        }

        row.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                activeMaPN = p.maPN; renderTable(); renderDetail();
            }
            @Override public void mousePressed(java.awt.event.MouseEvent e) { activeMaPN = p.maPN; renderTable(); renderDetail(); }
        });
        return row;
    }

    private JPanel spacer(int w, Color c, JPanel host) { JPanel s = new JPanel(); s.setOpaque(false); s.setPreferredSize(new Dimension(w, 34)); s.setMaximumSize(new Dimension(w, 34)); return s; }

    private JLabel cell(String html, int w, int align) {
        JLabel l = new JLabel(html, align); l.setFont(new Font("SansSerif", Font.PLAIN, 11));
        l.setPreferredSize(new Dimension(w, 34)); l.setMinimumSize(new Dimension(w, 34));
        l.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8)); return l;
    }

    private JLabel headLabel(String t) {
        JLabel l = new JLabel(t); l.setForeground(MOONLIGHT); l.setFont(new Font("SansSerif", Font.BOLD, 10));
        l.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8)); return l;
    }

    private JPanel emptyRow(String msg) {
        JPanel p = new JPanel(new BorderLayout()); p.setOpaque(false); p.setMaximumSize(new Dimension(9999, 60));
        p.setAlignmentX(LEFT_ALIGNMENT);
        JLabel l = new JLabel(msg, SwingConstants.CENTER); l.setForeground(STEEL); l.setBorder(BorderFactory.createEmptyBorder(18, 0, 18, 0));
        p.add(l); return p;
    }

    private JPanel buildPagerRow() {
        JPanel p = new JPanel(new BorderLayout(14, 0)); p.setBackground(MOONLIGHT);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, LINE), BorderFactory.createEmptyBorder(7, 14, 7, 14)));
        JLabel info = new JLabel("Phân trang"); info.setForeground(STEEL); info.setFont(new Font("SansSerif", Font.PLAIN, 11));
        p.add(info, BorderLayout.WEST);
        JPanel nav = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0)); nav.setOpaque(false);
        JButton prev = miniBtn("◀", STORM, MOONLIGHT); prev.addActionListener(e -> { if (page > 1) { page--; renderTable(); renderDetail(); } });
        lblPager.setForeground(STORM); lblPager.setFont(new Font("SansSerif", Font.BOLD, 11));
        JButton next = miniBtn("▶", STORM, MOONLIGHT);
        next.addActionListener(e -> { int tp = Math.max(1, (filtered.size() + pageSize - 1) / pageSize); if (page < tp) { page++; renderTable(); renderDetail(); } });
        nav.add(prev); nav.add(lblPager); nav.add(next); p.add(nav, BorderLayout.EAST);
        return p;
    }

    // ================================================================
    //  DETAIL STRIP
    // ================================================================
    private void renderDetail() {
        detailBody.removeAll();
        PhieuNhap p = active();
        if (p == null) {
            lblDetail.setText("Chọn một phiếu nhập để xem chi tiết mặt hàng. (Bấm vào dòng sản phẩm để xem chi tiết sản phẩm)");
            detailBody.add(emptyRow("Chưa có dữ liệu."));
        } else {
            lblDetail.setText("<html>Đang chọn: <b>" + esc(p.maPN) + "</b> · Kho: <b>" + esc(safe(p.maKho)) + "</b> · "
                + "Tổng tiền: <b>" + MONEY.format(p.tongTien) + " đ</b> (" + tongQty(p) + " SP) · "
                + "NV nhập: <b>" + esc(safe(p.maNV)) + "</b> (" + esc(p.tenNV) + ") · Ghi chú: " + esc(p.ghiChu.isEmpty() ? "—" : p.ghiChu)
                + "<br>Tạo: <b>" + esc(p.nguoiTao.isEmpty() ? "—" : p.nguoiTao) + "</b> (" + esc(fmt(p.ngayTao)) + ") · "
                + "Sửa: <b>" + esc(safe(p.nguoiSua)) + "</b> (" + esc(fmt(p.ngaySua)) + ")"
                + "<br><span style='color:#495B7D'>Bấm vào dòng sản phẩm bên dưới để xem <b>chi tiết sản phẩm (dbo.ChiTietSanPham)</b>.</span></html>");
            int i = 0;
            if (p.chiTiet.isEmpty()) detailBody.add(emptyRow("Phiếu không có dòng chi tiết."));
            for (ChiTiet ct : p.chiTiet) {
                JPanel row = simpleRow(i++, new String[]{
                    String.valueOf(ct.maCTPN), safe(ct.maSP), safe(ct.tenSP),
                    MONEY.format(ct.soLuongNhap), MONEY.format(ct.donGiaNhap), MONEY.format(ct.thanhTien) + " đ"
                }, 6, MOONLIGHT, CARD_ALT);
                final String maSP = ct.maSP;
                final String tenSP = ct.tenSP;
                row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                row.setToolTipText("Bấm để xem chi tiết sản phẩm: " + safe(maSP));
                row.addMouseListener(new java.awt.event.MouseAdapter() {
                    @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                        showProductDetails(maSP, tenSP);
                    }
                });
                detailBody.add(row);
            }
        }
        detailBody.revalidate(); detailBody.repaint();
    }

    private void showProductDetails(String maSP, String tenSP) {
        String ma = safe(maSP).trim();
        if (ma.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Dòng này không có mã sản phẩm.", "Chi tiết sản phẩm", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String[] sp = null; // MaSP,MaNV,MaTH,MaDanhMuc,MaGG,TenSP,Gia,GiaNhap,TinhTrang,HinhAnh,NgayTao,NgaySua,NguoiTao,NguoiSua,BaoHanh,GiamGia,TrangThai,SoLuong
        java.util.List<String[]> details = new ArrayList<>();
        try (java.sql.Connection con = ClassChuoiKetNoi.getConnection()) {
            try (java.sql.PreparedStatement ps = con.prepareStatement(
                    "SELECT MaSP,MaNV,MaTH,MaDanhMuc,MaGG,TenSP,Gia,GiaNhap,TinhTrang,HinhAnh,NgayTao,NgaySua,NguoiTao,NguoiSua,BaoHanh,GiamGia,TrangThai,SoLuong "
                    + "FROM dbo.SanPham WHERE MaSP = ?")) {
                ps.setString(1, ma);
                try (java.sql.ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        sp = new String[]{
                            safe(rs.getString("MaSP")), safe(rs.getString("MaNV")), safe(rs.getString("MaTH")),
                            String.valueOf(rs.getInt("MaDanhMuc")), safe(rs.getString("MaGG")), safe(rs.getString("TenSP")),
                            rs.getBigDecimal("Gia") == null ? "" : MONEY.format(rs.getBigDecimal("Gia")),
                            rs.getBigDecimal("GiaNhap") == null ? "" : MONEY.format(rs.getBigDecimal("GiaNhap")),
                            safe(rs.getString("TinhTrang")), safe(rs.getString("HinhAnh")),
                            fmt(rs.getTimestamp("NgayTao")), fmt(rs.getTimestamp("NgaySua")),
                            safe(rs.getString("NguoiTao")), safe(rs.getString("NguoiSua")),
                            rs.getObject("BaoHanh") == null ? "" : String.valueOf(rs.getInt("BaoHanh")),
                            rs.getObject("GiamGia") == null ? "" : String.valueOf(rs.getDouble("GiamGia")),
                            safe(rs.getString("TrangThai")), String.valueOf(rs.getInt("SoLuong"))
                        };
                    }
                }
            }
            try (java.sql.PreparedStatement ps = con.prepareStatement(
                    "SELECT MaCTSP, MaSP, TenMoTa, MoTa FROM dbo.ChiTietSanPham WHERE MaSP = ? ORDER BY MaCTSP")) {
                ps.setString(1, ma);
                try (java.sql.ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        details.add(new String[]{
                            safe(rs.getString("MaCTSP")), safe(rs.getString("MaSP")),
                            safe(rs.getString("TenMoTa")), safe(rs.getString("MoTa"))
                        });
                    }
                }
            }
        } catch (java.sql.SQLException ex) {
            JOptionPane.showMessageDialog(this, "Không tải được chi tiết sản phẩm: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }

        final String[] spRow = sp;
        final java.util.List<String[]> detailRows = details;

        productDetailPanel.removeAll();
        productDetailPanel.setBackground(MOONLIGHT);

        // Header
        JPanel head = new JPanel(new BorderLayout(10, 0));
        head.setBackground(MOONLIGHT);
        head.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
            BorderFactory.createEmptyBorder(12, 18, 12, 18)));

        JButton back = outlineBtn("← Quay lại phiếu nhập");
        back.addActionListener(e -> rootCards.show(rootCardsPanel, "main"));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel h1 = new JLabel("Chi tiết sản phẩm: " + ma + (spRow != null ? " — " + spRow[5] : " — " + safe(tenSP)));
        h1.setFont(new Font("SansSerif", Font.BOLD, 20)); h1.setForeground(OXFORD);
        JLabel h2 = new JLabel("Đầy đủ thông tin dbo.SanPham + dbo.ChiTietSanPham (để admin biết người nhập/chỉnh sửa cuối)");
        h2.setFont(new Font("SansSerif", Font.PLAIN, 12)); h2.setForeground(STEEL);
        titles.add(h1); titles.add(Box.createVerticalStrut(3)); titles.add(h2);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        left.add(back);
        left.add(titles);
        head.add(left, BorderLayout.WEST);
        productDetailPanel.add(head, BorderLayout.NORTH);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        // SanPham info card
        JPanel infoCard = roundedPanel(CARD, LINE);
        infoCard.setLayout(new BorderLayout());
        infoCard.setAlignmentX(LEFT_ALIGNMENT);
        infoCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 260));

        JPanel infoHead = new JPanel(new BorderLayout());
        infoHead.setBackground(STORM);
        infoHead.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        JLabel infoTitle = new JLabel("THÔNG TIN SẢN PHẨM (dbo.SanPham)");
        infoTitle.setForeground(MOONLIGHT); infoTitle.setFont(new Font("SansSerif", Font.BOLD, 12));
        infoHead.add(infoTitle, BorderLayout.WEST);
        infoCard.add(infoHead, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setBackground(CARD);
        grid.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        String[] labels = {"Mã SP","Tên SP","Mã NV","Mã TH","Mã danh mục","Mã GG","Giá bán","Giá nhập","Tình trạng","Trạng thái","Số lượng","Bảo hành","Giảm giá","Hình ảnh","Người tạo","Ngày tạo","Người sửa","Ngày sửa"};
        String[] values = spRow == null ? new String[labels.length] : new String[]{
            spRow[0], spRow[5], spRow[1], spRow[2], spRow[3], spRow[4],
            spRow[6], spRow[7], spRow[8], spRow[16], spRow[17], spRow[14], spRow[15], spRow[9],
            spRow[12], spRow[10], spRow[13], spRow[11]
        };
        for (int i = 0; i < labels.length; i++) {
            int col = i % 3;
            int row = i / 3;
            int base = col * 2;
            g.gridy = row;
            g.gridx = base; g.weightx = 0;
            JLabel lb = new JLabel(labels[i] + ":");
            lb.setForeground(STEEL); lb.setFont(new Font("SansSerif", Font.BOLD, 11));
            grid.add(lb, g);
            g.gridx = base + 1; g.weightx = 1;
            JLabel val = new JLabel(values[i] == null || values[i].isEmpty() ? "—" : values[i]);
            val.setForeground(OXFORD); val.setFont(new Font("SansSerif", Font.PLAIN, 11));
            // highlight audit fields
            if (labels[i].startsWith("Người") || labels[i].startsWith("Ngày")) {
                val.setFont(new Font("SansSerif", Font.BOLD, 11));
                val.setForeground(new Color(35, 53, 77));
            }
            grid.add(val, g);
        }
        infoCard.add(grid, BorderLayout.CENTER);
        content.add(infoCard);
        content.add(Box.createVerticalStrut(12));

        // ChiTietSanPham table
        JPanel detailCard = roundedPanel(CARD, LINE);
        detailCard.setLayout(new BorderLayout());
        detailCard.setAlignmentX(LEFT_ALIGNMENT);
        JPanel dHead = new JPanel(new BorderLayout());
        dHead.setBackground(STORM);
        dHead.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        JLabel dTitle = new JLabel("CHI TIẾT SẢN PHẨM (dbo.ChiTietSanPham) — " + detailRows.size() + " dòng");
        dTitle.setForeground(MOONLIGHT); dTitle.setFont(new Font("SansSerif", Font.BOLD, 12));
        dHead.add(dTitle, BorderLayout.WEST);
        detailCard.add(dHead, BorderLayout.NORTH);

        String[] cols = {"Mã CTSP", "Mã SP", "Tên mô tả", "Mô tả"};
        javax.swing.table.DefaultTableModel model = new javax.swing.table.DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        for (String[] dr : detailRows) model.addRow(dr);
        javax.swing.JTable table = new javax.swing.JTable(model);
        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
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
        table.setSelectionBackground(new Color(232, 238, 246));
        table.setSelectionForeground(OXFORD);
        table.setGridColor(LINE);
        table.setShowGrid(true);
        table.getColumnModel().getColumn(0).setPreferredWidth(120);
        table.getColumnModel().getColumn(1).setPreferredWidth(120);
        table.getColumnModel().getColumn(2).setPreferredWidth(220);
        table.getColumnModel().getColumn(3).setPreferredWidth(520);
        JScrollPane spScroll = new JScrollPane(table);
        spScroll.setBorder(BorderFactory.createEmptyBorder());
        spScroll.getViewport().setBackground(WHITE);
        detailCard.add(spScroll, BorderLayout.CENTER);
        content.add(detailCard);

        JScrollPane wrap = new JScrollPane(content);
        wrap.setBorder(BorderFactory.createEmptyBorder());
        wrap.getViewport().setBackground(MOONLIGHT);
        wrap.getVerticalScrollBar().setUnitIncrement(16);
        productDetailPanel.add(wrap, BorderLayout.CENTER);

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 10));
        foot.setBackground(OXFORD);
        foot.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
        JLabel tip = new JLabel("Admin có thể kiểm tra Người tạo/Ngày tạo/Người sửa/Ngày sửa của sản phẩm tại đây.");
        tip.setForeground(FROST_BLUE); tip.setFont(new Font("SansSerif", Font.PLAIN, 11));
        foot.add(tip);
        productDetailPanel.add(foot, BorderLayout.SOUTH);

        productDetailPanel.revalidate();
        productDetailPanel.repaint();
        rootCards.show(rootCardsPanel, "productDetail");
    }

    private JPanel simpleRow(int idx, String[] vals, int cols, Color card, Color alt) {
        JPanel row = new JPanel(new java.awt.GridLayout(1, cols, 8, 0));
        row.setBackground(idx % 2 == 0 ? card : alt);
        row.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, LINE), BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        row.setMaximumSize(new Dimension(9999, 38)); row.setAlignmentX(LEFT_ALIGNMENT);
        for (int i = 0; i < vals.length; i++) {
            JLabel l = new JLabel(safe(vals[i])); l.setForeground(OXFORD); l.setFont(new Font("SansSerif", Font.PLAIN, 11));
            l.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            if (i >= 3) l.setHorizontalAlignment(SwingConstants.RIGHT);
            if (i == vals.length - 1) l.setFont(new Font("SansSerif", Font.BOLD, 11));
            row.add(l);
        }
        return row;
    }

    // ================================================================
    //  STATS
    // ================================================================
    private void updateStats() {
        int totalPhieu = allPhieu.size();
        int totalQty = 0;
        int totalLines = 0;
        BigDecimal totalMoney = BigDecimal.ZERO;
        Map<String, BigDecimal> moneyByKho = new HashMap<>();
        for (PhieuNhap p : allPhieu) {
            totalQty += tongQty(p);
            totalLines += p.chiTiet.size();
            totalMoney = totalMoney.add(p.tongTien);
            moneyByKho.merge(safe(p.maKho), p.tongTien, BigDecimal::add);
        }
        String topKho = "—";
        BigDecimal max = BigDecimal.valueOf(-1);
        for (Map.Entry<String, BigDecimal> e : moneyByKho.entrySet()) {
            if (e.getValue().compareTo(max) > 0) { max = e.getValue(); topKho = e.getKey(); }
        }
        statTotal.setText(String.valueOf(totalPhieu));
        statFiltered.setText(filtered.size() + " / " + totalPhieu + " phiếu");
        statTotalQty.setText(totalQty + " SP");
        statLineCount.setText(totalLines + " dòng");
        statTotalMoney.setText(MONEY.format(totalMoney));
        statTopKho.setText(topKho.isEmpty() ? "—" : topKho);
        statTopKhoSub.setText(khoName(topKho));
    }

    private String khoName(String maKho) {
        for (Kho k : allKho) if (k.maKho.equals(maKho)) return k.tenKho;
        return "—";
    }

    private int tongQty(PhieuNhap p) { int s = 0; for (ChiTiet c : p.chiTiet) s += c.soLuongNhap; return s; }

    // ================================================================
    //  EDITOR (Tạo / Sửa)
    // ================================================================
    private void openEditor(String editingMaPN) {
        boolean edit = editingMaPN != null;
        PhieuNhap existing = edit ? findByMa(editingMaPN) : null;
        if (edit && existing == null) return;

        JDialog dlg = new JDialog(ownerFrame(), edit ? "Cập nhật phiếu nhập" : "Tạo phiếu nhập kho mới", true);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dlg.getContentPane().setBackground(MOONLIGHT);
        dlg.setLayout(new BorderLayout());

        JPanel head = new JPanel(new BorderLayout()); head.setBackground(STORM); head.setBorder(BorderFactory.createEmptyBorder(11, 15, 11, 15));
        head.add(new JLabel("<html><b style='color:#F0ECDD;font-size:13px'>" + (edit ? "Cập Nhật Phiếu Nhập — " + esc(existing.maPN) : "Tạo Phiếu Nhập Kho Mới")
            + "</b><br><span style='color:#8BA3C5;font-size:10px'>dbo.PhieuNhap + dbo.ChiTietPhieuNhap · Thành tiền = SL × Đơn giá</span></html>"), BorderLayout.CENTER);
        JButton x = new JButton("✕"); x.setForeground(FROST_BLUE); x.setContentAreaFilled(false); x.setBorderPainted(false); x.setFocusPainted(false);
        x.addActionListener(e -> dlg.dispose()); head.add(x, BorderLayout.EAST); dlg.add(head, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout()); form.setBackground(CARD); form.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        GridBagConstraints gc = new GridBagConstraints(); gc.insets = new Insets(4, 4, 4, 4); gc.fill = GridBagConstraints.HORIZONTAL; gc.weightx = 1;

        JTextField fMa = field(edit ? existing.maPN : suggestMaPN());
        if (edit) { fMa.setEditable(false); fMa.setBackground(CARD_ALT); }

        JComboBox<String> fKho = new JComboBox<>();
        for (Kho k : allKho) fKho.addItem(k.maKho + " — " + k.tenKho);
        styleCombo(fKho);
        if (edit) selectCombo(fKho, existing.maKho);

        JComboBox<String> fNV = new JComboBox<>();
        for (Nv n : allNV) fNV.addItem(n.maNV + " — " + (n.hoTen.isEmpty() ? n.tenDangNhap : n.hoTen));
        styleCombo(fNV);
        String wantNv = edit ? existing.maNV : maNV;
        if (wantNv != null) selectCombo(fNV, wantNv);
        if (fNV.getItemCount() == 0) fNV.addItem(safe(maNV));

        JTextField fNgay = field(edit ? (existing.ngayNhap == null ? nowStr() : DF.format(existing.ngayNhap)) : nowStr());
        JTextField fGhiChu = field(edit ? existing.ghiChu : "");

        int r = 0;
        addFormRow(form, gc, r++, "Mã phiếu nhập (MaPN) *", fMa, "Kho nhập (MaKho) *", fKho);
        addFormRow(form, gc, r++, "Nhân viên nhập (MaNV) *", fNV, "Ngày nhập (yyyy-MM-dd HH:mm) *", fNgay);
        gc.gridx = 0; gc.gridy = r; gc.gridwidth = 1; gc.weightx = 0; form.add(label("Ghi chú"), gc);
        gc.gridx = 1; gc.gridy = r++; gc.gridwidth = 3; gc.weightx = 1; form.add(fGhiChu, gc); gc.gridwidth = 1;

        // ---- line items ----
        JPanel linesBox = roundedPanel(CARD_ALT, LINE); linesBox.setLayout(new BorderLayout()); linesBox.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        JPanel linesTop = new JPanel(new BorderLayout()); linesTop.setOpaque(false);
        JLabel lt = new JLabel("Chi tiết mặt hàng nhập (dbo.ChiTietPhieuNhap)"); lt.setFont(new Font("SansSerif", Font.BOLD, 12)); lt.setForeground(STORM);
        JLabel lh = new JLabel("Thành tiền tự động = SL Nhập × Đơn Giá Nhập"); lh.setFont(new Font("SansSerif", Font.PLAIN, 10)); lh.setForeground(STEEL);
        JPanel ltWrap = new JPanel(); ltWrap.setOpaque(false); ltWrap.setLayout(new BoxLayout(ltWrap, BoxLayout.Y_AXIS)); ltWrap.add(lt); ltWrap.add(lh);
        linesTop.add(ltWrap, BorderLayout.WEST); linesBox.add(linesTop, BorderLayout.NORTH);

        // draft lines model
        List<ChiTiet> draft = new ArrayList<>();
        if (edit) for (ChiTiet ct : existing.chiTiet) { ChiTiet c = copy(ct); draft.add(c); }

        JPanel draftPanel = new JPanel(); draftPanel.setOpaque(true); draftPanel.setBackground(CARD); draftPanel.setLayout(new BoxLayout(draftPanel, BoxLayout.Y_AXIS)); draftPanel.setAlignmentX(LEFT_ALIGNMENT);
        JScrollPane draftScroll = new JScrollPane(draftPanel); draftScroll.setBorder(BorderFactory.createLineBorder(LINE, 1)); draftScroll.setPreferredSize(new Dimension(100, 120)); draftScroll.getViewport().setBackground(CARD);

        JPanel addBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4)); addBar.setOpaque(false);
        JComboBox<String> fProd = new JComboBox<>(); styleCombo(fProd); fProd.setPreferredSize(new Dimension(260, 28));
        for (Sp sp : allSP) fProd.addItem(sp.maSP + " — " + sp.tenSP + " (" + MONEY.format(sp.giaNhap) + " đ)");
        JTextField fQty = field("10"); fQty.setPreferredSize(new Dimension(70, 28));
        JTextField fPrice = field("0"); fPrice.setPreferredSize(new Dimension(110, 28));
        syncPriceFromProduct(fProd, fPrice);
        fProd.addActionListener(e -> syncPriceFromProduct(fProd, fPrice));
        JButton addLine = primaryBtn("+ Thêm dòng"); addLine.setFont(new Font("SansSerif", Font.BOLD, 11));
        JButton btnNewSp = outlineBtn("+ SP mới"); btnNewSp.setFont(new Font("SansSerif", Font.BOLD, 11));
        btnNewSp.setToolTipText("Tạo nhanh sản phẩm chưa có trong dbo.SanPham rồi chọn vào phiếu nhập");
        btnNewSp.addActionListener(e -> openNewProductDialog(dlg, fProd, fPrice));
        addBar.add(fProd); addBar.add(fQty); addBar.add(fPrice); addBar.add(addLine); addBar.add(btnNewSp);

        JPanel linesCenter = new JPanel(new BorderLayout()); linesCenter.setOpaque(false);
        linesCenter.add(addBar, BorderLayout.NORTH); linesCenter.add(draftScroll, BorderLayout.CENTER);
        linesBox.add(linesCenter, BorderLayout.CENTER);

        JLabel modalSum = new JLabel("Tổng số lượng: 0 SP · Tổng tiền: 0 đ"); modalSum.setForeground(OXFORD); modalSum.setFont(new Font("SansSerif", Font.BOLD, 12));
        JPanel sumBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4)); sumBar.setOpaque(false); sumBar.add(modalSum); linesBox.add(sumBar, BorderLayout.SOUTH);

        gc.gridx = 0; gc.gridy = r++; gc.gridwidth = 4; form.add(linesBox, gc); gc.gridwidth = 1;

        JLabel err = new JLabel(" "); err.setForeground(ROSE_LINE); err.setFont(new Font("SansSerif", Font.BOLD, 11));
        gc.gridx = 0; gc.gridy = r++; gc.gridwidth = 4; form.add(err, gc); gc.gridwidth = 1;

        JPanel draftContent = draftPanel; // alias
        Runnable[] renderDraft = new Runnable[1]; renderDraft[0] = new Runnable() {
            @Override public void run() {
                draftContent.removeAll();
                JPanel h = new JPanel(new java.awt.GridLayout(1, 6, 8, 0)); h.setBackground(STORM); h.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10)); h.setMaximumSize(new Dimension(9999, 30)); h.setAlignmentX(LEFT_ALIGNMENT);
                String[] draftCols = {"Mã SP","Tên Sản Phẩm","SL Nhập","Đơn Giá Nhập","Thành Tiền","Xóa"};
                for (int di = 0; di < draftCols.length; di++) {
                    JLabel hl = headLabel(draftCols[di]);
                    if (di >= 2 && di <= 4) hl.setHorizontalAlignment(SwingConstants.RIGHT);
                    if (di == 5) hl.setHorizontalAlignment(SwingConstants.CENTER);
                    h.add(hl);
                }
                draftContent.add(h);
                if (draft.isEmpty()) {
                    draftContent.add(emptyRow("Chưa có mặt hàng. Chọn sản phẩm + bấm \"+ Thêm dòng\"."));
                } else {
                    int idx = 0;
                    for (ChiTiet ct : new ArrayList<>(draft)) {
                        JPanel row = new JPanel(new java.awt.GridLayout(1, 6, 8, 0));
                        row.setBackground(idx % 2 == 0 ? CARD : CARD_ALT); row.setMaximumSize(new Dimension(9999, 34)); row.setAlignmentX(LEFT_ALIGNMENT);
                        row.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, LINE), BorderFactory.createEmptyBorder(5, 10, 5, 10)));
                        row.add(lbl(esc(safe(ct.maSP))));
                        row.add(lbl(esc(safe(ct.tenSP))));
                        JLabel lQty = lbl(String.valueOf(ct.soLuongNhap)); lQty.setHorizontalAlignment(SwingConstants.RIGHT); row.add(lQty);
                        JLabel lPrice = lbl(MONEY.format(ct.donGiaNhap)); lPrice.setHorizontalAlignment(SwingConstants.RIGHT); row.add(lPrice);
                        JLabel lAmt = lbl("<html><b>" + MONEY.format(ct.thanhTien) + "</b></html>"); lAmt.setHorizontalAlignment(SwingConstants.RIGHT); row.add(lAmt);
                        JButton rm = miniBtn("Xóa", ROSE, WHITE); final ChiTiet ref = ct;
                        rm.addActionListener(e -> { draft.remove(ref); renderDraft[0].run(); updateModalSum(draft, modalSum); });
                        JPanel cell = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0)); cell.setOpaque(false); cell.add(rm); row.add(cell);
                        draftContent.add(row); idx++;
                    }
                }
                draftContent.revalidate(); draftContent.repaint();
            }
        };
        renderDraft[0].run();
        updateModalSum(draft, modalSum);

        addLine.addActionListener(e -> {
            int prodIdx = fProd.getSelectedIndex();
            if (prodIdx < 0 || allSP.isEmpty()) { err.setText("Chưa có sản phẩm để thêm."); return; }
            Sp sp = allSP.get(prodIdx);
            int qty; BigDecimal price;
            try { qty = Integer.parseInt(fQty.getText().trim()); } catch (NumberFormatException ex) { err.setText("Số lượng nhập phải là số nguyên > 0."); return; }
            try { price = new BigDecimal(fPrice.getText().trim()); } catch (NumberFormatException ex) { err.setText("Đơn giá nhập không hợp lệ."); return; }
            if (qty <= 0) { err.setText("Số lượng nhập phải lớn hơn 0."); return; }
            if (price.signum() <= 0) { err.setText("Đơn giá nhập phải lớn hơn 0."); return; }
            err.setText(" ");
            // merge same product
            ChiTiet found = null;
            for (ChiTiet c : draft) if (c.maSP.equals(sp.maSP)) { found = c; break; }
            if (found != null) {
                found.soLuongNhap += qty; found.donGiaNhap = price;
                found.thanhTien = found.donGiaNhap.multiply(BigDecimal.valueOf(found.soLuongNhap));
            } else {
                ChiTiet ct = new ChiTiet(); ct.maSP = sp.maSP; ct.tenSP = sp.tenSP; ct.soLuongNhap = qty;
                ct.donGiaNhap = price; ct.thanhTien = price.multiply(BigDecimal.valueOf(qty)); draft.add(ct);
            }
            renderDraft[0].run(); updateModalSum(draft, modalSum);
        });

        dlg.add(form, BorderLayout.CENTER);

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10)); foot.setBackground(MOONLIGHT); foot.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, LINE));
        JButton cancel = outlineBtn("Hủy bỏ"); cancel.addActionListener(e -> dlg.dispose());
        JButton save = primaryBtn(edit ? "Lưu thay đổi" : "Lưu phiếu nhập");
        save.addActionListener(e -> {
            String ma = fMa.getText().trim();
            String kho = comboMa(fKho);
            String nv = comboMa(fNV);
            String ngayStr = fNgay.getText().trim();
            String ghiChu = fGhiChu.getText().trim();
            if (ma.isEmpty()) { err.setText("Vui lòng nhập Mã phiếu nhập (MaPN)."); return; }
            if (kho.isEmpty()) { err.setText("Vui lòng chọn Kho nhập (MaKho)."); return; }
            if (nv.isEmpty()) { err.setText("Vui lòng chọn Nhân viên nhập (MaNV)."); return; }
            Date ngayNhap;
            try { ngayNhap = DF.parse(ngayStr); } catch (Exception ex) { err.setText("Ngày nhập không hợp lệ (yyyy-MM-dd HH:mm)."); return; }
            if (draft.isEmpty()) { err.setText("Phiếu nhập cần ít nhất 1 dòng chi tiết sản phẩm."); return; }
            if (!edit) {
                for (PhieuNhap p : allPhieu) if (p.maPN.equalsIgnoreCase(ma)) { err.setText("Mã phiếu nhập \"" + ma + "\" đã tồn tại."); return; }
            }
            err.setText(" ");
            try {
                if (edit) updatePhieu(ma, kho, nv, ngayNhap, ghiChu, draft);
                else insertPhieu(ma, kho, nv, ngayNhap, ghiChu, draft);
                dlg.dispose(); activeMaPN = ma; reloadAll();
                toast((edit ? "Đã cập nhật phiếu nhập " : "Đã tạo phiếu nhập ") + ma, new Color(0x2E7D32));
            } catch (SQLException ex) {
                err.setText("Lỗi lưu CSDL: " + ex.getMessage());
            }
        });
        foot.add(cancel); foot.add(save); dlg.add(foot, BorderLayout.SOUTH);

        dlg.pack(); dlg.setMinimumSize(new Dimension(760, 520)); dlg.setLocationRelativeTo(ownerFrame()); dlg.setVisible(true);
    }

    private void updateModalSum(List<ChiTiet> draft, JLabel sum) {
        int qty = 0; BigDecimal money = BigDecimal.ZERO;
        for (ChiTiet c : draft) { qty += c.soLuongNhap; money = money.add(c.thanhTien); }
        sum.setText("Tổng số lượng: " + qty + " SP · Tổng tiền: " + MONEY.format(money) + " đ");
    }

    private void openNewProductDialog(JDialog owner, JComboBox<String> fProd, JTextField fPrice) {
        JDialog dlg = new JDialog(owner, "Thêm sản phẩm mới (chưa có trong cửa hàng)", true);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dlg.getContentPane().setBackground(MOONLIGHT);
        dlg.setLayout(new BorderLayout());

        JPanel head = new JPanel(new BorderLayout());
        head.setBackground(STORM);
        head.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        JLabel ht = new JLabel("<html><b style='color:#F0ECDD;font-size:12px'>Tạo sản phẩm nhanh (dbo.SanPham + dbo.ChiTietSanPham)</b>"
                + "<br><span style='color:#8BA3C5;font-size:10px'>Nhập tên/mã SP chưa có trong cửa hàng, có thể thêm nhiều dòng chi tiết sản phẩm, rồi lưu để chọn vào phiếu nhập.</span></html>");
        ht.setForeground(MOONLIGHT);
        head.add(ht, BorderLayout.CENTER);
        dlg.add(head, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(CARD);
        form.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 6, 4, 6);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;
        int r = 0;

        java.util.List<String> dmthItems = new ArrayList<>();
        java.util.List<String[]> dmthParts = new ArrayList<>(); // [maDanhMuc, maTH]
        java.util.List<String> maggItems = new ArrayList<>();
        String suggestedMaSP = "SP001";
        int nextCtspNum = 1;
        try (java.sql.Connection con = ClassChuoiKetNoi.getConnection()) {
            try (java.sql.Statement st = con.createStatement();
                 java.sql.ResultSet rs = st.executeQuery(
                         "SELECT dmt.MaDanhMuc, dm.TenDanhMuc, dmt.MaTH, th.TenTH "
                         + "FROM dbo.DanhMuc_ThuongHieu dmt "
                         + "JOIN dbo.DanhMuc dm ON dmt.MaDanhMuc = dm.MaDanhMuc "
                         + "JOIN dbo.ThuongHieu th ON dmt.MaTH = th.MaTH ORDER BY dm.TenDanhMuc, th.TenTH")) {
                while (rs.next()) {
                    String md = rs.getString("MaDanhMuc");
                    String td = rs.getString("TenDanhMuc");
                    String mt = rs.getString("MaTH");
                    String tt = rs.getString("TenTH");
                    dmthItems.add(md + " — " + td + " | " + mt + " — " + tt);
                    dmthParts.add(new String[]{md, mt});
                }
            }
            try (java.sql.Statement st = con.createStatement();
                 java.sql.ResultSet rs = st.executeQuery(
                         "SELECT DISTINCT MaGG FROM dbo.SanPham WHERE MaGG IS NOT NULL AND LTRIM(RTRIM(MaGG))<>'' ORDER BY MaGG")) {
                while (rs.next()) maggItems.add(rs.getString(1));
            }
            if (maggItems.isEmpty()) maggItems.add("GG_LAP15");
            try (java.sql.Statement st = con.createStatement();
                 java.sql.ResultSet rs = st.executeQuery("SELECT MAX(MaSP) FROM dbo.SanPham")) {
                if (rs.next() && rs.getString(1) != null) {
                    String mx = rs.getString(1).trim();
                    try {
                        int n = Integer.parseInt(mx.replaceAll("[^0-9]", ""));
                        suggestedMaSP = "SP" + String.format(java.util.Locale.ROOT, "%03d", n + 1);
                    } catch (Exception ignored) { suggestedMaSP = "SP" + System.currentTimeMillis() % 100000; }
                }
            }
            try (java.sql.Statement st = con.createStatement();
                 java.sql.ResultSet rs = st.executeQuery("SELECT MAX(MaCTSP) FROM dbo.ChiTietSanPham")) {
                if (rs.next() && rs.getString(1) != null) {
                    String mx = rs.getString(1).trim();
                    try { nextCtspNum = Integer.parseInt(mx.replaceAll("[^0-9]", "")) + 1; } catch (Exception ignored) { nextCtspNum = 1; }
                }
            }
        } catch (java.sql.SQLException ex) {
            JOptionPane.showMessageDialog(owner, "Không tải được dữ liệu danh mục/thương hiệu: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }

        final int[] ctspSeq = {nextCtspNum};
        JLabel err = new JLabel(" "); err.setForeground(ROSE_LINE); err.setFont(new Font("SansSerif", Font.BOLD, 11));

        JTextField fMaSP = field(suggestedMaSP);
        JTextField fTenSP = field("");
        fTenSP.setToolTipText("Nhập tên sản phẩm chưa có trong cửa hàng");
        JComboBox<String> cboDMTH = new JComboBox<>(dmthItems.toArray(new String[0]));
        styleCombo(cboDMTH);
        JComboBox<String> cboMaGG = new JComboBox<>(maggItems.toArray(new String[0]));
        styleCombo(cboMaGG);
        JTextField fGiaNhap = field("0");
        JTextField fGiaBan = field("0");
        JTextField fTinhTrang = field("Mới 100%");
        JTextField fTrangThai = field("Active");

        addLabel(form, gc, r, "Mã SP (tự tăng gợi ý)");
        gc.gridx = 1; gc.weightx = 1.0; form.add(fMaSP, gc); r++;
        addLabel(form, gc, r, "Tên sản phẩm mới *");
        gc.gridx = 1; gc.weightx = 1.0; form.add(fTenSP, gc); r++;
        addLabel(form, gc, r, "Danh mục + Thương hiệu *");
        gc.gridx = 1; gc.weightx = 1.0; form.add(cboDMTH, gc); r++;
        addLabel(form, gc, r, "Mã giảm giá (MaGG) *");
        gc.gridx = 1; gc.weightx = 1.0; form.add(cboMaGG, gc); r++;
        addLabel(form, gc, r, "Giá nhập (đ) *");
        gc.gridx = 1; gc.weightx = 1.0; form.add(fGiaNhap, gc); r++;
        addLabel(form, gc, r, "Giá bán (đ)");
        gc.gridx = 1; gc.weightx = 1.0; form.add(fGiaBan, gc); r++;
        addLabel(form, gc, r, "Tình trạng");
        gc.gridx = 1; gc.weightx = 1.0; form.add(fTinhTrang, gc); r++;
        addLabel(form, gc, r, "Trạng thái (SP)");
        gc.gridx = 1; gc.weightx = 1.0; form.add(fTrangThai, gc); r++;

        // --- Chi tiết sản phẩm (nhiều dòng) ---
        JPanel detailBox = new JPanel(new BorderLayout(0, 6));
        detailBox.setOpaque(false);
        detailBox.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, LINE),
            BorderFactory.createEmptyBorder(10, 0, 0, 0)));
        JPanel detailHead = new JPanel(new BorderLayout(8, 0));
        detailHead.setOpaque(false);
        JLabel dTitle = new JLabel("Chi tiết sản phẩm (dbo.ChiTietSanPham) — 1 sản phẩm có thể có nhiều dòng");
        dTitle.setForeground(STORM); dTitle.setFont(new Font("SansSerif", Font.BOLD, 11));
        JButton btnAddDetail = outlineBtn("+ Thêm dòng chi tiết");
        btnAddDetail.setFont(new Font("SansSerif", Font.BOLD, 11));
        detailHead.add(dTitle, BorderLayout.WEST);
        detailHead.add(btnAddDetail, BorderLayout.EAST);
        detailBox.add(detailHead, BorderLayout.NORTH);

        JPanel detailList = new JPanel();
        detailList.setLayout(new BoxLayout(detailList, BoxLayout.Y_AXIS));
        detailList.setOpaque(false);
        JScrollPane detailScroll = new JScrollPane(detailList);
        detailScroll.setBorder(BorderFactory.createLineBorder(LINE, 1));
        detailScroll.getViewport().setBackground(CARD);
        detailScroll.setPreferredSize(new Dimension(100, 180));
        detailBox.add(detailScroll, BorderLayout.CENTER);

        class CtRow {
            JTextField tenMoTa = field("");
            JTextField moTa = field("");
        }
        java.util.List<CtRow> ctRows = new ArrayList<>();

        Runnable[] renderCt = new Runnable[1];
        renderCt[0] = () -> {
            detailList.removeAll();
            if (ctRows.isEmpty()) {
                JLabel empty = new JLabel("Chưa có dòng chi tiết. Bấm '+ Thêm dòng chi tiết' để nhập (ví dụ: Hiệu năng & Pin / Cấu hình ...)");
                empty.setForeground(STEEL); empty.setFont(new Font("SansSerif", Font.ITALIC, 11));
                empty.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
                JPanel wrap = new JPanel(new BorderLayout()); wrap.setOpaque(false); wrap.add(empty, BorderLayout.WEST);
                wrap.setMaximumSize(new Dimension(9999, 40));
                detailList.add(wrap);
            } else {
                for (int i = 0; i < ctRows.size(); i++) {
                    final int idx = i;
                    CtRow row = ctRows.get(i);
                    JPanel line = new JPanel(new GridBagLayout());
                    line.setBackground(i % 2 == 0 ? CARD : CARD_ALT);
                    line.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
                        BorderFactory.createEmptyBorder(6, 8, 6, 8)));
                    line.setMaximumSize(new Dimension(9999, 72));
                    GridBagConstraints dg = new GridBagConstraints();
                    dg.insets = new Insets(2, 4, 2, 4);
                    dg.fill = GridBagConstraints.HORIZONTAL;
                    dg.gridy = 0;
                    dg.gridx = 0; dg.weightx = 0;
                    JLabel lb = new JLabel("Tên mô tả " + (i + 1));
                    lb.setForeground(OXFORD); lb.setFont(new Font("SansSerif", Font.BOLD, 11));
                    line.add(lb, dg);
                    dg.gridx = 1; dg.weightx = 0.35;
                    row.tenMoTa.setToolTipText("Ví dụ: Hiệu năng & Pin, Camera & AI...");
                    line.add(row.tenMoTa, dg);
                    dg.gridx = 2; dg.weightx = 0;
                    JLabel lb2 = new JLabel("Mô tả");
                    lb2.setForeground(OXFORD); lb2.setFont(new Font("SansSerif", Font.BOLD, 11));
                    line.add(lb2, dg);
                    dg.gridx = 3; dg.weightx = 0.65;
                    row.moTa.setToolTipText("Nội dung mô tả chi tiết");
                    line.add(row.moTa, dg);
                    dg.gridx = 4; dg.weightx = 0;
                    JButton rm = dangerBtn("Xóa");
                    rm.setMargin(new Insets(4, 8, 4, 8));
                    rm.addActionListener(e -> { ctRows.remove(idx); renderCt[0].run(); });
                    line.add(rm, dg);
                    detailList.add(line);
                }
            }
            detailList.revalidate();
            detailList.repaint();
        };

        btnAddDetail.addActionListener(e -> { ctRows.add(new CtRow()); renderCt[0].run(); });
        // default 1 dòng để người dùng thấy ngay
        ctRows.add(new CtRow());
        renderCt[0].run();

        gc.gridx = 0; gc.gridy = r; gc.gridwidth = 2; gc.weightx = 1.0; form.add(detailBox, gc); gc.gridwidth = 1; r++;
        gc.gridx = 0; gc.gridy = r; gc.gridwidth = 2; gc.weightx = 1.0; form.add(err, gc); gc.gridwidth = 1; r++;

        dlg.add(new JScrollPane(form, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER) {{
            setBorder(BorderFactory.createEmptyBorder());
            getViewport().setBackground(CARD);
        }}, BorderLayout.CENTER);

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        foot.setBackground(MOONLIGHT);
        foot.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, LINE));
        JButton cancel = outlineBtn("Hủy");
        cancel.addActionListener(e -> dlg.dispose());
        JButton save = primaryBtn("Lưu sản phẩm");
        save.addActionListener(e -> {
            String maSP = fMaSP.getText().trim();
            String tenSP = fTenSP.getText().trim();
            if (maSP.isEmpty()) { err.setText("Mã SP không được trống."); return; }
            if (tenSP.isEmpty()) { err.setText("Tên sản phẩm mới không được trống."); return; }
            int selDmth = cboDMTH.getSelectedIndex();
            if (selDmth < 0 || selDmth >= dmthParts.size()) { err.setText("Chọn Danh mục + Thương hiệu."); return; }
            String maDM = dmthParts.get(selDmth)[0];
            String maTH = dmthParts.get(selDmth)[1];
            String maGG = cboMaGG.getSelectedItem() == null ? "" : String.valueOf(cboMaGG.getSelectedItem()).trim();
            if (maGG.isEmpty()) { err.setText("Chọn Mã giảm giá."); return; }
            BigDecimal giaNhap;
            BigDecimal giaBan;
            try { giaNhap = new BigDecimal(fGiaNhap.getText().trim()); } catch (Exception ex) { err.setText("Giá nhập không hợp lệ."); return; }
            try {
                String gb = fGiaBan.getText().trim();
                giaBan = gb.isEmpty() ? giaNhap : new BigDecimal(gb);
            } catch (Exception ex) { err.setText("Giá bán không hợp lệ."); return; }
            if (giaNhap.signum() < 0 || giaBan.signum() < 0) { err.setText("Giá không được âm."); return; }
            String tinhTrang = fTinhTrang.getText().trim();
            String trangThai = fTrangThai.getText().trim();
            if (tinhTrang.isEmpty()) tinhTrang = "Mới 100%";
            if (trangThai.isEmpty()) trangThai = "Active";

            // validate detail rows (allow empty rows to be skipped, but keep non-empty)
            java.util.List<String[]> details = new ArrayList<>();
            for (CtRow row : ctRows) {
                String t = row.tenMoTa.getText().trim();
                String m = row.moTa.getText().trim();
                if (t.isEmpty() && m.isEmpty()) continue;
                if (t.isEmpty()) { err.setText("Tên mô tả chi tiết không được trống (hoặc xóa dòng trống)."); return; }
                details.add(new String[]{t, m});
            }

            String sqlSp = "INSERT INTO dbo.SanPham (MaSP,MaNV,MaTH,MaDanhMuc,MaGG,TenSP,Gia,GiaNhap,TinhTrang,HinhAnh,NgayTao,NgaySua,NguoiTao,NguoiSua,BaoHanh,GiamGia,TrangThai,SoLuong) "
                    + "VALUES (?,?,?,?,?,?,?,?,?,NULL,GETDATE(),NULL,?,NULL,NULL,NULL,?,0)";
            String sqlCt = "INSERT INTO dbo.ChiTietSanPham (MaCTSP,MaSP,TenMoTa,MoTa) VALUES (?,?,?,?)";
            try (java.sql.Connection con = ClassChuoiKetNoi.getConnection()) {
                con.setAutoCommit(false);
                try (java.sql.PreparedStatement ps = con.prepareStatement(sqlSp)) {
                    ps.setString(1, maSP);
                    ps.setString(2, maNV == null ? "" : maNV);
                    ps.setString(3, maTH);
                    ps.setInt(4, Integer.parseInt(maDM));
                    ps.setString(5, maGG);
                    ps.setNString(6, tenSP);
                    ps.setBigDecimal(7, giaBan);
                    ps.setBigDecimal(8, giaNhap);
                    ps.setNString(9, tinhTrang);
                    ps.setString(10, displayName == null || displayName.isEmpty() ? username : displayName);
                    ps.setString(11, trangThai);
                    ps.executeUpdate();
                }
                try (java.sql.PreparedStatement ps = con.prepareStatement(sqlCt)) {
                    int seq = ctspSeq[0];
                    for (String[] d : details) {
                        String maCTSP = "CTSP" + String.format(java.util.Locale.ROOT, "%03d", seq++);
                        ps.setString(1, maCTSP);
                        ps.setString(2, maSP);
                        ps.setNString(3, d[0]);
                        ps.setNString(4, d[1]);
                        ps.addBatch();
                    }
                    if (!details.isEmpty()) ps.executeBatch();
                }
                con.commit();

                loadSanPham();
                fProd.removeAllItems();
                for (Sp sp : allSP) fProd.addItem(sp.maSP + " — " + sp.tenSP);
                selectCombo(fProd, maSP);
                syncPriceFromProduct(fProd, fPrice);
                JOptionPane.showMessageDialog(dlg,
                    "Đã tạo sản phẩm " + maSP + " - " + tenSP + (details.isEmpty() ? "" : " (" + details.size() + " dòng chi tiết).")
                        + "\nBạn có thể thêm vào phiếu nhập.",
                    "Thành công", JOptionPane.INFORMATION_MESSAGE);
                dlg.dispose();
            } catch (java.sql.SQLException ex) {
                err.setText("Lỗi lưu SP/chi tiết: " + ex.getMessage());
            }
        });
        foot.add(cancel);
        foot.add(save);
        dlg.add(foot, BorderLayout.SOUTH);

        dlg.setMinimumSize(new Dimension(760, 620));
        dlg.pack();
        dlg.setLocationRelativeTo(owner);
        dlg.setVisible(true);
    }

    private void syncPriceFromProduct(JComboBox<String> fProd, JTextField fPrice) {
        int idx = fProd.getSelectedIndex();
        if (idx >= 0 && idx < allSP.size()) fPrice.setText(allSP.get(idx).giaNhap.stripTrailingZeros().toPlainString());
    }

    private void selectCombo(JComboBox<String> cbo, String ma) {
        for (int i = 0; i < cbo.getItemCount(); i++) {
            String it = cbo.getItemAt(i);
            if (it != null && (it.equals(ma) || it.startsWith(ma + " ") || it.startsWith(ma + " —"))) { cbo.setSelectedIndex(i); return; }
        }
    }

    private String comboMa(JComboBox<String> cbo) {
        if (cbo.getItemCount() == 0 || cbo.getSelectedItem() == null) return "";
        String s = String.valueOf(cbo.getSelectedItem()).trim();
        int idx = s.indexOf(" — "); if (idx > 0) return s.substring(0, idx).trim();
        int sp = s.indexOf(' '); return sp > 0 ? s.substring(0, sp).trim() : s;
    }

    private ChiTiet copy(ChiTiet c) {
        ChiTiet n = new ChiTiet(); n.maCTPN = c.maCTPN; n.maSP = c.maSP; n.tenSP = c.tenSP;
        n.soLuongNhap = c.soLuongNhap; n.donGiaNhap = c.donGiaNhap; n.thanhTien = c.thanhTien; return n;
    }

    private JLabel lbl(String html) {
        JLabel l = new JLabel(html);
        l.setFont(new Font("SansSerif", Font.PLAIN, 11));
        l.setForeground(OXFORD);
        l.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        return l;
    }

    private void addFormRow(JPanel form, GridBagConstraints gc, int row, String l1, JComponent f1, String l2, JComponent f2) {
        gc.gridwidth = 1; gc.weightx = 0; gc.gridx = 0; gc.gridy = row; form.add(label(l1), gc);
        gc.gridx = 1; gc.weightx = 1; form.add(f1, gc);
        gc.gridx = 2; gc.weightx = 0; form.add(label(l2), gc);
        gc.gridx = 3; gc.weightx = 1; form.add(f2, gc);
    }

    private String suggestMaPN() {
        String base = "PN" + CODE_DF.format(new Date()) + "_";
        int n = 1; String cand;
        Set<String> used = new LinkedHashSet<>();
        for (PhieuNhap p : allPhieu) used.add(p.maPN.toUpperCase(Locale.ROOT));
        do { cand = base + String.format(Locale.ROOT, "%02d", n++); } while (used.contains(cand.toUpperCase(Locale.ROOT)));
        return cand;
    }

    private String nowStr() { return DF.format(new Date()); }

    // ================================================================
    //  DB — CRUD (transaction)
    // ================================================================
    private BigDecimal tongTien(List<ChiTiet> lines) {
        BigDecimal s = BigDecimal.ZERO;
        for (ChiTiet c : lines) s = s.add(c.thanhTien == null || c.thanhTien.signum() == 0
            ? c.donGiaNhap.multiply(BigDecimal.valueOf(c.soLuongNhap)) : c.thanhTien);
        return s;
    }

    private void insertPhieu(String maPN, String maKho, String maNV, Date ngayNhap, String ghiChu, List<ChiTiet> lines) throws SQLException {
        String headSql = "INSERT INTO dbo.PhieuNhap (MaPN,MaKho,MaNV,NgayNhap,TongTien,NguoiTao,NguoiSua,NgayTao,NgaySua,GhiChu) VALUES (?,?,?,?,?,?,NULL,?,NULL,?)";
        String lineSql = "INSERT INTO dbo.ChiTietPhieuNhap (MaCTPN,MaPN,MaSP,SoLuongNhap,DonGiaNhap,ThanhTien) VALUES (?,?,?,?,?,?)";
        try (Connection con = ClassChuoiKetNoi.getConnection()) {
            con.setAutoCommit(false);
            try {
                BigDecimal tong = tongTien(lines);
                try (PreparedStatement ps = con.prepareStatement(headSql)) {
                    ps.setString(1, maPN); ps.setString(2, maKho); ps.setString(3, maNV);
                    ps.setTimestamp(4, new Timestamp(ngayNhap.getTime())); ps.setBigDecimal(5, tong);
                    ps.setString(6, displayName); ps.setTimestamp(7, new Timestamp(System.currentTimeMillis()));
                    ps.setString(8, ghiChu.isEmpty() ? null : ghiChu); ps.executeUpdate();
                }
                int nextCt = nextMaCTPN(con);
                try (PreparedStatement ps = con.prepareStatement(lineSql)) {
                    for (ChiTiet c : lines) {
                        BigDecimal thanh = c.donGiaNhap.multiply(BigDecimal.valueOf(c.soLuongNhap));
                        ps.setInt(1, nextCt++); ps.setString(2, maPN); ps.setString(3, c.maSP);
                        ps.setInt(4, c.soLuongNhap); ps.setBigDecimal(5, c.donGiaNhap); ps.setBigDecimal(6, thanh); ps.addBatch();
                    }
                    ps.executeBatch();
                }
                con.commit();
            } catch (SQLException ex) { con.rollback(); throw ex; }
            finally { con.setAutoCommit(true); }
        }
    }

    private void updatePhieu(String maPN, String maKho, String maNV, Date ngayNhap, String ghiChu, List<ChiTiet> lines) throws SQLException {
        String headSql = "UPDATE dbo.PhieuNhap SET MaKho=?,MaNV=?,NgayNhap=?,TongTien=?,NguoiSua=?,NgaySua=?,GhiChu=? WHERE MaPN=?";
        String lineSql = "INSERT INTO dbo.ChiTietPhieuNhap (MaCTPN,MaPN,MaSP,SoLuongNhap,DonGiaNhap,ThanhTien) VALUES (?,?,?,?,?,?)";
        try (Connection con = ClassChuoiKetNoi.getConnection()) {
            con.setAutoCommit(false);
            try {
                BigDecimal tong = tongTien(lines);
                try (PreparedStatement ps = con.prepareStatement(headSql)) {
                    ps.setString(1, maKho); ps.setString(2, maNV); ps.setTimestamp(3, new Timestamp(ngayNhap.getTime()));
                    ps.setBigDecimal(4, tong); ps.setString(5, displayName); ps.setTimestamp(6, new Timestamp(System.currentTimeMillis()));
                    ps.setString(7, ghiChu.isEmpty() ? null : ghiChu); ps.setString(8, maPN); ps.executeUpdate();
                }
                try (PreparedStatement ps = con.prepareStatement("DELETE FROM dbo.ChiTietPhieuNhap WHERE MaPN=?")) {
                    ps.setString(1, maPN); ps.executeUpdate();
                }
                int nextCt = nextMaCTPN(con);
                try (PreparedStatement ps = con.prepareStatement(lineSql)) {
                    for (ChiTiet c : lines) {
                        BigDecimal thanh = c.donGiaNhap.multiply(BigDecimal.valueOf(c.soLuongNhap));
                        ps.setInt(1, nextCt++); ps.setString(2, maPN); ps.setString(3, c.maSP);
                        ps.setInt(4, c.soLuongNhap); ps.setBigDecimal(5, c.donGiaNhap); ps.setBigDecimal(6, thanh); ps.addBatch();
                    }
                    ps.executeBatch();
                }
                con.commit();
            } catch (SQLException ex) { con.rollback(); throw ex; }
            finally { con.setAutoCommit(true); }
        }
    }

    private int nextMaCTPN(Connection con) throws SQLException {
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery("SELECT ISNULL(MAX(MaCTPN),0)+1 FROM dbo.ChiTietPhieuNhap")) {
            return rs.next() ? rs.getInt(1) : 1;
        }
    }

    private void confirmDelete(PhieuNhap p) {
        int ok = JOptionPane.showConfirmDialog(ownerFrame(),
            "Xóa phiếu nhập \"" + p.maPN + "\"?\nSẽ xóa luôn " + p.chiTiet.size() + " dòng chi tiết. Thao tác không thể hoàn tác.",
            "Xóa phiếu nhập", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) return;
        try { deletePhieu(p.maPN); activeMaPN = null; reloadAll(); toast("Đã xóa phiếu nhập " + p.maPN, ROSE_LINE); }
        catch (SQLException ex) { toast("Xóa thất bại: " + ex.getMessage(), ROSE_LINE); }
    }

    private void deletePhieu(String maPN) throws SQLException {
        try (Connection con = ClassChuoiKetNoi.getConnection()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement("DELETE FROM dbo.ChiTietPhieuNhap WHERE MaPN=?")) { ps.setString(1, maPN); ps.executeUpdate(); }
                try (PreparedStatement ps = con.prepareStatement("DELETE FROM dbo.PhieuNhap WHERE MaPN=?")) { ps.setString(1, maPN); ps.executeUpdate(); }
                con.commit();
            } catch (SQLException ex) { con.rollback(); throw ex; }
            finally { con.setAutoCommit(true); }
        }
    }

    // ================================================================
    //  EXPORT EXCEL (.xls HTML, UTF-8 BOM)
    // ================================================================
    private void exportExcel() {
        if (filtered.isEmpty()) { toast("Không có phiếu nhập để xuất.", ROSE_LINE); return; }
        JFileChooser fc = new JFileChooser(); fc.setDialogTitle("Xuất Excel danh sách phiếu nhập");
        fc.setSelectedFile(new File("DanhSachPhieuNhap_" + new SimpleDateFormat("yyyy-MM-dd").format(new Date()) + ".xls"));
        fc.setFileFilter(new FileNameExtensionFilter("Excel (*.xls)", "xls"));
        if (fc.showSaveDialog(ownerFrame()) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase(Locale.ROOT).endsWith(".xls")) f = new File(f.getParentFile(), f.getName() + ".xls");
        StringBuilder sb = new StringBuilder();
        sb.append("<html xmlns:o='urn:schemas-microsoft-com:office:office' xmlns:x='urn:schemas-microsoft-com:office:excel' xmlns='http://www.w3.org/TR/REC-html40'>");
        sb.append("<head><meta http-equiv='Content-Type' content='text/html; charset=UTF-8'>");
        sb.append("<style>table{border-collapse:collapse;font-family:Arial;font-size:11pt;}th{background:#23354D;color:#F0ECDD;font-weight:bold;border:1px solid #02122F;padding:8px;}td{border:1px solid #CBD5E1;padding:6px 8px;}</style></head><body>");
        sb.append("<h3>BÁO CÁO PHIẾU NHẬP KHO — HeThongThuongMaiDienTuKNNN</h3><table><thead><tr>");
        for (String h : new String[]{"STT","MaPN","MaKho","TenKho","MaNV","NgayNhap","TongTien","TongSoLuong","NguoiTao","NgayTao","GhiChu"}) sb.append("<th>").append(h).append("</th>");
        sb.append("</tr></thead><tbody>");
        int i = 1;
        for (PhieuNhap p : filtered) {
            sb.append("<tr>").append(td(String.valueOf(i++), "center")).append(td(p.maPN, "left")).append(td(safe(p.maKho), "left"))
              .append(td(p.tenKho, "left")).append(td(safe(p.maNV), "left")).append(td(fmt(p.ngayNhap), "left"))
              .append(td(p.tongTien.toPlainString(), "right")).append(td(String.valueOf(tongQty(p)), "right"))
              .append(td(p.nguoiTao, "left")).append(td(fmt(p.ngayTao), "left")).append(td(p.ghiChu, "left")).append("</tr>");
        }
        sb.append("</tbody></table></body></html>");
        try (Writer w = new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8)) {
            w.write('\uFEFF'); w.write(sb.toString());
        } catch (Exception ex) { toast("Xuất Excel thất bại: " + ex.getMessage(), ROSE_LINE); return; }
        toast("Đã xuất Excel (" + filtered.size() + " phiếu).", new Color(0x2E7D32));
    }

    private static String td(String v, String align) { return "<td style='text-align:" + align + "'>" + esc(safe(v)) + "</td>"; }

    // ================================================================
    //  SHORTCUTS
    // ================================================================
    private void bindShortcuts() {
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0), "add", e -> openEditor(null));
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F4, 0), "xls", e -> exportExcel());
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
    private PhieuNhap active() { if (activeMaPN == null) return null; return findByMa(activeMaPN); }
    private PhieuNhap findByMa(String ma) { for (PhieuNhap p : allPhieu) if (p.maPN.equals(ma)) return p; return null; }

    private static BigDecimal nz(BigDecimal b) { return b == null ? BigDecimal.ZERO : b; }
    private static String safe(String s) { return s == null ? "" : s; }
    private static String fmt(Date d) { return d == null ? "—" : DF.format(d); }
    private static String hex(Color c) { return String.format("%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue()); }
    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static JLabel bigStat() { JLabel l = new JLabel("0"); l.setFont(new Font("SansSerif", Font.BOLD, 20)); return l; }
    private static JLabel smallStat() { JLabel l = new JLabel("0"); l.setFont(new Font("SansSerif", Font.BOLD, 11)); return l; }

    private static JPanel roundedPanel(Color bg, Color border) {
        JPanel p = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bg); g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.setColor(border); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12); g2.dispose();
            }
        };
        p.setOpaque(false); return p;
    }

    private static JLabel chip(String text) {
        JLabel l = new JLabel(text); l.setOpaque(true); l.setBackground(new Color(139, 163, 197, 60)); l.setForeground(STORM);
        l.setFont(new Font("SansSerif", Font.BOLD, 10)); l.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8)); return l;
    }

    private static JButton primaryBtn(String t) { return styleBtn(t, STORM, MOONLIGHT, OXFORD, true); }
    private static JButton dangerBtn(String t) { return styleBtn(t, ROSE, WHITE, ROSE_LINE, true); }
    private static JButton outlineBtn(String t) { return styleBtn(t, WHITE, OXFORD, CARD_ALT, false); }

    private static JButton styleBtn(String t, Color bg, Color fg, Color hover, boolean filled) {
        JButton b = new JButton(t) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color c = getModel().isPressed() ? hover.darker() : getModel().isRollover() ? hover : bg;
                g2.setColor(c); g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(filled ? new Color(0, 0, 0, 40) : LINE); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10); g2.dispose(); super.paintComponent(g);
            }
        };
        b.setForeground(fg); b.setFont(new Font("SansSerif", Font.BOLD, 11)); b.setContentAreaFilled(false);
        b.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14)); b.setFocusPainted(false); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); return b;
    }

    private static JButton miniBtn(String t, Color bg, Color fg) {
        JButton b = styleBtn(t, bg, fg, bg.darker(), true); b.setBorder(BorderFactory.createEmptyBorder(4, 9, 4, 9)); b.setFont(new Font("SansSerif", Font.BOLD, 11)); return b;
    }

    private static JTextField field(String v) { JTextField f = new JTextField(v == null ? "" : v); styleField(f); return f; }
    private static void styleField(JTextField f) {
        f.setFont(new Font("SansSerif", Font.PLAIN, 12)); f.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        f.setBackground(WHITE); f.setForeground(OXFORD);
    }
    private static void styleCombo(JComboBox<?> c) { c.setFont(new Font("SansSerif", Font.PLAIN, 12)); c.setBackground(WHITE); c.setForeground(OXFORD); }
    private void addLabel(JPanel form, GridBagConstraints gc, int r, String text) {
        gc.gridx = 0; gc.gridy = r; gc.weightx = 0;
        form.add(label(text), gc);
    }

    private static JLabel label(String t) { JLabel l = new JLabel(t); l.setForeground(OXFORD); l.setFont(new Font("SansSerif", Font.BOLD, 12)); return l; }

    private void toast(String msg, Color accent) {
        JWindow w = new JWindow(); w.setBackground(new Color(0, 0, 0, 0));
        JPanel p = new JPanel(new BorderLayout(8, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create(); g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(OXFORD); g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14); g2.setColor(accent); g2.fillRoundRect(0, 0, 6, getHeight(), 14, 14); g2.dispose();
            }
        };
        p.setOpaque(false); p.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 14));
        JLabel l = new JLabel(msg); l.setForeground(MOONLIGHT); l.setFont(new Font("SansSerif", Font.BOLD, 12)); p.add(l); w.setContentPane(p); w.pack();
        Dimension scr = Toolkit.getDefaultToolkit().getScreenSize(); w.setLocation(scr.width - w.getWidth() - 24, scr.height - w.getHeight() - 60);
        w.setAlwaysOnTop(true); w.setVisible(true);
        new Timer(2600, e -> { w.dispose(); ((Timer) e.getSource()).stop(); }).start();
    }

    private static javax.swing.event.DocumentListener simpleDoc(Runnable r) {
        return new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { r.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { r.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { r.run(); }
        };
    }
}
