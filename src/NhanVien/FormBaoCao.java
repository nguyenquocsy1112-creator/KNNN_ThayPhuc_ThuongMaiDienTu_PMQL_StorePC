package NhanVien;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;	
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

import ClassChucNang.ClassChuoiKetNoi;

/**
 * Màn hình <b>Báo cáo / Thống kê</b> (lồng trong Trang chủ Admin / Nhân viên).
 *
 * <p>Hiển thị KPI (doanh thu, số hóa đơn, sản phẩm đã bán, khách hàng),
 * biểu đồ doanh thu theo thời gian, phân bổ doanh thu theo danh mục và
 * bảng sản phẩm bán chạy. Dữ liệu đọc trực tiếp từ dbo.HoaDon /
 * dbo.ChiTietHoaDon / dbo.SanPham / dbo.DanhMuc.</p>
 */
public class FormBaoCao extends JPanel {

    private static final long serialVersionUID = 1L;

    // Bảng màu dự án (Moonlight)
    private static final Color MOONLIGHT = Color.decode("#F0ECDD");
    private static final Color FROST_BLUE = Color.decode("#8BA3C5");
    private static final Color STEEL = Color.decode("#495B7D");
    private static final Color STORM = Color.decode("#23354D");
    private static final Color OXFORD = Color.decode("#02122F");
    private static final Color CARD = Color.decode("#F7F4EA");
    private static final Color LINE = Color.decode("#D5CEBC");
    private static final Color WHITE = Color.decode("#FFFFFF");
    private static final Color GOLD = Color.decode("#D4A75F");
    private static final Color GREEN = Color.decode("#2F8F6B");
    private static final Color GREEN_BG = Color.decode("#EAF6F1");
    private static final Color RED = Color.decode("#BE123C");
    private static final Color RED_BG = Color.decode("#FBECEE");

    private static final DecimalFormat MONEY = new DecimalFormat("#,###");
    private static final DecimalFormat NUM = new DecimalFormat("#,###");

    private final String username;
    private String displayName = "";
    private Runnable onClose;

    // Bộ lọc
    private final JComboBox<String> cboThang = new JComboBox<>();
    private final JComboBox<String> cboNam = new JComboBox<>();
    private final JComboBox<String> cboTuan = new JComboBox<>();

    // KPI labels
    private final JLabel vRevenue = new JLabel("0 đ");
    private final JLabel vOrders = new JLabel("0");
    private final JLabel vProducts = new JLabel("0");
    private final JLabel vCustomers = new JLabel("0");
    private final JLabel tRevenue = new JLabel(" ");
    private final JLabel tOrders = new JLabel(" ");
    private final JLabel tProducts = new JLabel(" ");
    private final JLabel tCustomers = new JLabel(" ");

    private final JLabel lblStatus = new JLabel("Sẵn sàng");

    // Dữ liệu kỳ hiện tại (dùng cho xuất báo cáo)
    private long lastRevenue, lastOrders, lastProductsSold, lastCustomers;
    private long prevRevenue, prevOrders, prevProductsSold, prevCustomers;
    private LinkedHashMap<String, Long> lastCategoryData = new LinkedHashMap<>();

    // Chart + table
    private final BarChartPanel barChart = new BarChartPanel();
    private final DonutChartPanel donutChart = new DonutChartPanel();
    private final DefaultTableModel topModel = new DefaultTableModel(
            new String[]{"#", "Mã SP", "Tên sản phẩm", "SL bán", "Doanh thu", "Tỷ trọng"}, 0) {
        private static final long serialVersionUID = 1L;
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable topTable = new JTable(topModel);

    public FormBaoCao() { this("admin"); }

    public FormBaoCao(String username) {
        this.username = (username == null || username.isBlank()) ? "admin" : username;
        setLayout(new BorderLayout());
        setBackground(MOONLIGHT);
        resolveSession();
        buildUi();
        initFilters();
        reload();
    }

    public void setOnClose(Runnable onClose) { this.onClose = onClose; }
    private void closeView() { if (onClose != null) onClose.run(); }

    private void resolveSession() {
        displayName = username;
        try (Connection con = ClassChuoiKetNoi.getConnection()) {
            String sql = "SELECT TenDangNhap, HoTen FROM dbo.TaiKhoanAD WHERE TenDangNhap = ? "
                    + "UNION ALL SELECT TenDangNhap, HoTenNV FROM dbo.TaiKhoanNV WHERE TenDangNhap = ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, username);
                ps.setString(2, username);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String ten = safe(rs.getString(2));
                        displayName = ten.isBlank() ? safe(rs.getString(1)) : ten;
                    }
                }
            }
        } catch (SQLException ignored) { }
        if (displayName.isBlank()) displayName = username;
    }

    private void buildUi() {
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(MOONLIGHT);
        header.setBorder(BorderFactory.createEmptyBorder(10, 14, 8, 14));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        JButton back = outlineBtn("← Quay lại");
        back.addActionListener(e -> closeView());
        left.add(back);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel cap = new JLabel("BÁO CÁO / THỐNG KÊ");
        cap.setFont(new Font("SansSerif", Font.BOLD, 20));
        cap.setForeground(OXFORD);
        cap.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sub = new JLabel("Doanh thu, hóa đơn và sản phẩm bán chạy — " + displayName);
        sub.setFont(new Font("SansSerif", Font.PLAIN, 12));
        sub.setForeground(STEEL);
        sub.setAlignmentX(LEFT_ALIGNMENT);
        titles.add(cap);
        titles.add(Box.createVerticalStrut(2));
        titles.add(sub);
        left.add(titles);
        header.add(left, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        actions.setOpaque(false);
        actions.add(labelSmall("Tháng:"));
        styleCombo(cboThang);
        actions.add(cboThang);
        actions.add(labelSmall("Tuần:"));
        styleCombo(cboTuan);
        actions.add(cboTuan);
        actions.add(labelSmall("Năm:"));
        styleCombo(cboNam);
        actions.add(cboNam);
        JButton btnRefresh = primaryBtn("Làm mới");
        btnRefresh.addActionListener(e -> reload());
        actions.add(btnRefresh);
        JButton btnExcel = outlineBtn("Xuất Excel");
        btnExcel.addActionListener(e -> exportExcel());
        actions.add(btnExcel);
        JButton btnWord = outlineBtn("Xuất Word");
        btnWord.addActionListener(e -> exportWord());
        actions.add(btnWord);
        header.add(actions, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(BorderFactory.createEmptyBorder(0, 14, 14, 14));

        body.add(buildKpiRow());
        body.add(Box.createVerticalStrut(12));
        body.add(buildChartsRow());
        body.add(Box.createVerticalStrut(12));
        body.add(buildTableCard());
        body.add(Box.createVerticalGlue());

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(MOONLIGHT);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        add(scroll, BorderLayout.CENTER);

        JPanel status = new JPanel(new BorderLayout());
        status.setBackground(OXFORD);
        status.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
        lblStatus.setForeground(FROST_BLUE);
        lblStatus.setFont(new Font("SansSerif", Font.BOLD, 11));
        JLabel right = new JLabel("Dữ liệu từ dbo.HoaDon / dbo.ChiTietHoaDon");
        right.setForeground(FROST_BLUE);
        right.setFont(new Font("SansSerif", Font.PLAIN, 11));
        status.add(lblStatus, BorderLayout.WEST);
        status.add(right, BorderLayout.EAST);
        add(status, BorderLayout.SOUTH);
    }

    private JPanel buildKpiRow() {
        JPanel row = new JPanel(new GridLayout(1, 4, 12, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 128));
        row.setPreferredSize(new Dimension(100, 128));
        row.add(kpiCard("DOANH THU", vRevenue, tRevenue, STORM));
        row.add(kpiCard("SỐ HÓA ĐƠN", vOrders, tOrders, FROST_BLUE));
        row.add(kpiCard("SẢN PHẨM ĐÃ BÁN", vProducts, tProducts, GOLD));
        row.add(kpiCard("KHÁCH HÀNG", vCustomers, tCustomers, STEEL));
        return row;
    }

    private JPanel kpiCard(String title, JLabel value, JLabel trend, Color accent) {
        JPanel card = roundedCard();
        card.setLayout(new BorderLayout(0, 6));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(new Font("SansSerif", Font.BOLD, 11));
        t.setForeground(STEEL);
        JPanel dot = new JPanel();
        dot.setPreferredSize(new Dimension(10, 10));
        dot.setBackground(accent);
        dot.setBorder(BorderFactory.createLineBorder(LINE));
        top.add(t, BorderLayout.WEST);
        top.add(dot, BorderLayout.EAST);

        value.setFont(new Font("SansSerif", Font.BOLD, 28));
        value.setForeground(OXFORD);

        trend.setFont(new Font("SansSerif", Font.PLAIN, 11));
        trend.setForeground(STEEL);
        trend.setOpaque(true);
        trend.setBackground(CARD);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.add(value, BorderLayout.WEST);

        JPanel trendWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        trendWrap.setOpaque(false);
        trendWrap.add(trend);

        card.add(top, BorderLayout.NORTH);
        card.add(bottom, BorderLayout.CENTER);
        card.add(trendWrap, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildChartsRow() {
        JPanel row = new JPanel(new GridLayout(1, 2, 12, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 360));
        row.setPreferredSize(new Dimension(100, 360));

        row.add(chartCard("Tổng quan doanh thu", "Doanh thu theo thời gian (đã thanh toán)", barChart, true));
        row.add(chartCard("Phân bổ theo danh mục", "Tỷ trọng doanh thu theo nhóm sản phẩm", donutChart, false));
        return row;
    }

    private JPanel chartCard(String title, String sub, JPanel chart, boolean showLegendHint) {
        JPanel card = roundedCard();
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title);
        t.setFont(new Font("SansSerif", Font.BOLD, 15));
        t.setForeground(OXFORD);
        JLabel s = new JLabel(sub);
        s.setFont(new Font("SansSerif", Font.PLAIN, 11));
        s.setForeground(STEEL);
        titles.add(t);
        titles.add(Box.createVerticalStrut(2));
        titles.add(s);
        head.add(titles, BorderLayout.WEST);
        if (showLegendHint) {
            JLabel hint = new JLabel("Đơn vị: VNĐ");
            hint.setFont(new Font("SansSerif", Font.PLAIN, 11));
            hint.setForeground(STEEL);
            head.add(hint, BorderLayout.EAST);
        }
        card.add(head, BorderLayout.NORTH);
        chart.setOpaque(false);
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildTableCard() {
        JPanel card = roundedCard();
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 320));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        JLabel t = new JLabel("Sản phẩm bán chạy");
        t.setFont(new Font("SansSerif", Font.BOLD, 15));
        t.setForeground(OXFORD);
        JLabel s = new JLabel("Top sản phẩm theo số lượng bán trong kỳ đã chọn");
        s.setFont(new Font("SansSerif", Font.PLAIN, 11));
        s.setForeground(STEEL);
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(t);
        titles.add(Box.createVerticalStrut(2));
        titles.add(s);
        head.add(titles, BorderLayout.WEST);
        card.add(head, BorderLayout.NORTH);

        styleTable(topTable);
        topTable.getColumnModel().getColumn(0).setPreferredWidth(36);
        topTable.getColumnModel().getColumn(1).setPreferredWidth(80);
        topTable.getColumnModel().getColumn(2).setPreferredWidth(320);
        topTable.getColumnModel().getColumn(3).setPreferredWidth(70);
        topTable.getColumnModel().getColumn(4).setPreferredWidth(130);
        topTable.getColumnModel().getColumn(5).setPreferredWidth(80);
        JScrollPane sp = new JScrollPane(topTable);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(WHITE);
        sp.setPreferredSize(new Dimension(100, 220));
        card.add(sp, BorderLayout.CENTER);
        return card;
    }


    // ---------------------------------------------------------------- filters / reload

    private void initFilters() {
        cboThang.addItem("Tất cả");
        for (int m = 1; m <= 12; m++) cboThang.addItem("Tháng " + m);
        cboTuan.addItem("Tất cả");
        cboTuan.addItem("Tuần 1 (ngày 1-7)");
        cboTuan.addItem("Tuần 2 (ngày 8-14)");
        cboTuan.addItem("Tuần 3 (ngày 15-21)");
        cboTuan.addItem("Tuần 4 (ngày 22-hết tháng)");
        int year = LocalDate.now().getYear();
        cboNam.addItem("Tất cả");
        for (int y = year; y >= year - 5; y--) cboNam.addItem(String.valueOf(y));
        cboThang.setSelectedItem("Tháng " + LocalDate.now().getMonthValue());
        cboNam.setSelectedItem(String.valueOf(year));
        syncWeekEnabled();
        cboThang.addActionListener(e -> { syncWeekEnabled(); reload(); });
        cboTuan.addActionListener(e -> reload());
        cboNam.addActionListener(e -> reload());
    }

    private void syncWeekEnabled() {
        boolean hasMonth = selectedMonth() != null;
        cboTuan.setEnabled(hasMonth);
        if (!hasMonth) cboTuan.setSelectedIndex(0);
    }

    private Integer selectedMonth() {
        int idx = cboThang.getSelectedIndex(); // 0 = all
        return idx <= 0 ? null : idx;
    }

    private Integer selectedYear() {
        String s = String.valueOf(cboNam.getSelectedItem());
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return null; }
    }

    /** Tuần trong tháng: 1..4 hoặc null (tất cả). Chỉ có hiệu lực khi đã chọn tháng. */
    private Integer selectedWeek() {
        if (selectedMonth() == null) return null;
        int idx = cboTuan.getSelectedIndex(); // 0 = all
        return (idx >= 1 && idx <= 4) ? idx : null;
    }

    private int[] weekDayRange(Integer week) {
        if (week == null) return new int[]{1, 31};
        switch (week) {
            case 1: return new int[]{1, 7};
            case 2: return new int[]{8, 14};
            case 3: return new int[]{15, 21};
            default: return new int[]{22, 31};
        }
    }

    private void reload() {
        Integer month = selectedMonth();
        Integer year = selectedYear();
        Integer week = selectedWeek();
        lblStatus.setText("Đang tải báo cáo...");
        SwingUtilities.invokeLater(() -> {
            try {
                loadKpis(month, year, week);
                loadRevenueChart(month, year, week);
                loadCategoryDonut(month, year, week);
                loadTopProducts(month, year, week);
                lblStatus.setText("Đã cập nhật báo cáo" + periodLabel(month, year, week) + " • " + displayName);
            } catch (Exception ex) {
                lblStatus.setText("Lỗi tải báo cáo: " + ex.getMessage());
            }
        });
    }

    private String periodLabel(Integer month, Integer year, Integer week) {
        String base;
        if (month == null && year == null) base = " (tất cả thời gian)";
        else if (month == null) base = " (năm " + year + ")";
        else if (year == null) base = " (tháng " + month + ")";
        else base = " (tháng " + month + "/" + year + ")";
        if (week != null && month != null) {
            int[] r = weekDayRange(week);
            base = " (tuần " + week + " - ngày " + r[0] + "-" + (week == 4 ? "hết tháng" : String.valueOf(r[1]))
                    + (year != null ? ", tháng " + month + "/" + year : ", tháng " + month) + ")";
        }
        return base;
    }

    private String wherePeriod(String alias) {
        String col = alias + ".NgayTao";
        return "YEAR(" + col + ") = COALESCE(?, YEAR(" + col + ")) "
                + "AND MONTH(" + col + ") = COALESCE(?, MONTH(" + col + ")) "
                + "AND DAY(" + col + ") >= ? AND DAY(" + col + ") <= ? ";
    }

    private void setPeriod(PreparedStatement ps, int startIdx, Integer month, Integer year, Integer week) throws SQLException {
        if (year == null) ps.setNull(startIdx, java.sql.Types.INTEGER); else ps.setInt(startIdx, year);
        if (month == null) ps.setNull(startIdx + 1, java.sql.Types.INTEGER); else ps.setInt(startIdx + 1, month);
        int[] r = weekDayRange(week);
        ps.setInt(startIdx + 2, r[0]);
        ps.setInt(startIdx + 3, r[1]);
    }

    // ---------------------------------------------------------------- KPI

    private void loadKpis(Integer month, Integer year, Integer week) {
        long revenue = 0, orders = 0, productsSold = 0, customers = 0;
        String sql = "SELECT COUNT(*) AS SoHD, ISNULL(SUM(ThanhTien),0) AS DoanhThu, "
                + "COUNT(DISTINCT COALESCE(NULLIF(RTRIM(TenKH),''), NULLIF(RTRIM(SoDienThoai),''), MaHD)) AS SoKH "
                + "FROM dbo.HoaDon h WHERE " + wherePeriod("h")
                + "AND (h.TrangThai IS NULL OR h.TrangThai LIKE N'%thanh%')";
        String sql2 = "SELECT ISNULL(SUM(ct.SoLuong),0) AS SoSP "
                + "FROM dbo.ChiTietHoaDon ct JOIN dbo.HoaDon h ON h.MaHD = ct.MaHD "
                + "WHERE " + wherePeriod("h")
                + "AND (h.TrangThai IS NULL OR h.TrangThai LIKE N'%thanh%')";
        try (Connection con = ClassChuoiKetNoi.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                setPeriod(ps, 1, month, year, week);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        orders = rs.getLong("SoHD");
                        revenue = rs.getBigDecimal("DoanhThu").longValue();
                        customers = rs.getLong("SoKH");
                    }
                }
            }
            try (PreparedStatement ps = con.prepareStatement(sql2)) {
                setPeriod(ps, 1, month, year, week);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) productsSold = rs.getLong("SoSP");
                }
            }
        } catch (Exception ignored) { }

  l      // previous period
        long prevRevenue = 0, prevOrders = 0, prevProducts = 0, prevCustomers = 0;
        Integer pm = month, py = year, pw = week;
        if (month != null && year != null && week != null) {
            // so sánh với cùng tuần của tháng trước
            pm = month == 1 ? 12 : month - 1;
            py = month == 1 ? year - 1 : year;
            pw = week;
        } else if (month != null && year != null) {
            pm = month == 1 ? 12 : month - 1;
            py = month == 1 ? year - 1 : year;
            pw = null;
        } else if (month == null && year != null) {
            py = year - 1;
            pm = null;
            pw = null;
        } else {
            pm = null; py = null; pw = null; // no previous for "all"
        }
        if (!(month == null && year == null)) {
            try (Connection con = ClassChuoiKetNoi.getConnection()) {
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    setPeriod(ps, 1, pm, py, pw);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            prevOrders = rs.getLong("SoHD");
                            prevRevenue = rs.getBigDecimal("DoanhThu").longValue();
                            prevCustomers = rs.getLong("SoKH");
                        }
                    }
                }
                try (PreparedStatement ps = con.prepareStatement(sql2)) {
                    setPeriod(ps, 1, pm, py, pw);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) prevProducts = rs.getLong("SoSP");
                    }
                }
            } catch (Exception ignored) { }
        }

        vRevenue.setText(MONEY.format(revenue) + " đ");
        vOrders.setText(NUM.format(orders));
        vProducts.setText(NUM.format(productsSold));
        vCustomers.setText(NUM.format(customers));

        this.lastRevenue = revenue; this.lastOrders = orders; this.lastProductsSold = productsSold; this.lastCustomers = customers;
        this.prevRevenue = prevRevenue; this.prevOrders = prevOrders; this.prevProductsSold = prevProducts; this.prevCustomers = prevCustomers;

        applyTrend(tRevenue, revenue, prevRevenue, "so với kỳ trước");
        applyTrend(tOrders, orders, prevOrders, "so với kỳ trước");
        applyTrend(tProducts, productsSold, prevProducts, "so với kỳ trước");
        applyTrend(tCustomers, customers, prevCustomers, "so với kỳ trước");
    }

    private void applyTrend(JLabel lbl, long cur, long prev, String suffix) {
        if (prev <= 0 && cur <= 0) {
            lbl.setText("Chưa có dữ liệu");
            styleTrend(lbl, null);
            return;
        }
        if (prev <= 0) {
            lbl.setText("  Mới có dữ liệu  ");
            styleTrend(lbl, Boolean.TRUE);
            return;
        }
        double pct = ((double) (cur - prev) / prev) * 100.0;
        String arrow = pct >= 0 ? "↗ " : "↘ ";
        lbl.setText("  " + arrow + String.format(java.util.Locale.US, "%.1f", Math.abs(pct)) + "% " + suffix + "  ");
        styleTrend(lbl, pct >= 0);
    }

    private void styleTrend(JLabel lbl, Boolean positive) {
        if (positive == null) {
            lbl.setForeground(STEEL);
            lbl.setBackground(CARD);
        } else if (positive) {
            lbl.setForeground(GREEN);
            lbl.setBackground(GREEN_BG);
        } else {
            lbl.setForeground(RED);
            lbl.setBackground(RED_BG);
        }
        lbl.setOpaque(true);
        lbl.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
    }

    // ---------------------------------------------------------------- charts

    private void loadRevenueChart(Integer month, Integer year, Integer week) {
        LinkedHashMap<String, Long> data = new LinkedHashMap<>();
        String sql;
        boolean byDay = (month != null && year != null);
        boolean byMonth = (month == null && year != null);

        try (Connection con = ClassChuoiKetNoi.getConnection()) {
            if (byDay) {
                int[] r = weekDayRange(week);
                int maxDay = java.time.YearMonth.of(year, month).lengthOfMonth();
                int from = r[0];
                int to = Math.min(r[1], maxDay);
                for (int d = from; d <= to; d++) data.put(String.valueOf(d), 0L);
                sql = "SELECT DAY(NgayTao) AS K, ISNULL(SUM(ThanhTien),0) AS V "
                        + "FROM dbo.HoaDon WHERE YEAR(NgayTao)=? AND MONTH(NgayTao)=? "
                        + "AND DAY(NgayTao) >= ? AND DAY(NgayTao) <= ? "
                        + "AND (TrangThai IS NULL OR TrangThai LIKE N'%thanh%') GROUP BY DAY(NgayTao) ORDER BY K";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, year); ps.setInt(2, month); ps.setInt(3, from); ps.setInt(4, to);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) data.put(String.valueOf(rs.getInt("K")), rs.getBigDecimal("V").longValue());
                    }
                }
                String title = (week != null)
                        ? "Doanh thu theo ngày (tuần " + week + ", tháng " + month + "/" + year + ")"
                        : "Doanh thu theo ngày (tháng " + month + "/" + year + ")";
                barChart.setData(title, data, "ngày");
            } else if (byMonth) {
                for (int m = 1; m <= 12; m++) data.put("T" + m, 0L);
                sql = "SELECT MONTH(NgayTao) AS K, ISNULL(SUM(ThanhTien),0) AS V "
                        + "FROM dbo.HoaDon WHERE YEAR(NgayTao)=? "
                        + "AND (TrangThai IS NULL OR TrangThai LIKE N'%thanh%') GROUP BY MONTH(NgayTao) ORDER BY K";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, year);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) data.put("T" + rs.getInt("K"), rs.getBigDecimal("V").longValue());
                    }
                }
                barChart.setData("Doanh thu theo tháng (năm " + year + ")", data, "tháng");
            } else {
                // all time: by year
                sql = "SELECT YEAR(NgayTao) AS K, ISNULL(SUM(ThanhTien),0) AS V "
                        + "FROM dbo.HoaDon WHERE NgayTao IS NOT NULL "
                        + "AND (TrangThai IS NULL OR TrangThai LIKE N'%thanh%') GROUP BY YEAR(NgayTao) ORDER BY K";
                try (PreparedStatement ps = con.prepareStatement(sql);
                     ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) data.put(String.valueOf(rs.getInt("K")), rs.getBigDecimal("V").longValue());
                }
                if (data.isEmpty()) data.put(String.valueOf(LocalDate.now().getYear()), 0L);
                barChart.setData("Doanh thu theo năm", data, "năm");
            }
        } catch (Exception ex) {
            barChart.setData("Không tải được dữ liệu", data, "");
        }
    }

    private void loadCategoryDonut(Integer month, Integer year, Integer week) {
        LinkedHashMap<String, Long> data = new LinkedHashMap<>();
        String sql = "SELECT ISNULL(dm.TenDanhMuc, N'Khác') AS TenDM, ISNULL(SUM(ct.ThanhTien),0) AS V "
                + "FROM dbo.ChiTietHoaDon ct "
                + "JOIN dbo.HoaDon h ON h.MaHD = ct.MaHD "
                + "LEFT JOIN dbo.SanPham sp ON sp.MaSP = ct.MaSP "
                + "LEFT JOIN dbo.DanhMuc dm ON dm.MaDanhMuc = sp.MaDanhMuc "
                + "WHERE " + wherePeriod("h")
                + "AND (h.TrangThai IS NULL OR h.TrangThai LIKE N'%thanh%') "
                + "GROUP BY ISNULL(dm.TenDanhMuc, N'Khác') ORDER BY V DESC";
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            setPeriod(ps, 1, month, year, week);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String name = safe(rs.getString("TenDM"));
                    if (name.isBlank()) name = "Khác";
                    data.put(name, rs.getBigDecimal("V").longValue());
                }
            }
        } catch (Exception ignored) { }
        if (data.isEmpty()) data.put("Chưa có dữ liệu", 0L);
        lastCategoryData = new LinkedHashMap<>(data);
        donutChart.setData(data);
    }

    private void loadTopProducts(Integer month, Integer year, Integer week) {
        topModel.setRowCount(0);
        String sql = "SELECT TOP 10 ct.MaSP, ISNULL(sp.TenSP, ct.MaSP) AS TenSP, "
                + "ISNULL(SUM(ct.SoLuong),0) AS SL, ISNULL(SUM(ct.ThanhTien),0) AS DT "
                + "FROM dbo.ChiTietHoaDon ct "
                + "JOIN dbo.HoaDon h ON h.MaHD = ct.MaHD "
                + "LEFT JOIN dbo.SanPham sp ON sp.MaSP = ct.MaSP "
                + "WHERE " + wherePeriod("h")
                + "AND (h.TrangThai IS NULL OR h.TrangThai LIKE N'%thanh%') "
                + "GROUP BY ct.MaSP, ISNULL(sp.TenSP, ct.MaSP) "
                + "ORDER BY SL DESC, DT DESC";
        long totalQty = 0;
        List<Object[]> rows = new ArrayList<>();
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            setPeriod(ps, 1, month, year, week);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long sl = rs.getLong("SL");
                    long dt = rs.getBigDecimal("DT").longValue();
                    totalQty += sl;
                    rows.add(new Object[]{safe(rs.getString("MaSP")), safe(rs.getString("TenSP")), sl, dt});
                }
            }
        } catch (Exception ignored) { }
        int rank = 1;
        for (Object[] r : rows) {
            long sl = ((Number) r[2]).longValue();
            long dt = ((Number) r[3]).longValue();
            String pct = totalQty > 0 ? String.format(java.util.Locale.US, "%.1f%%", (sl * 100.0 / totalQty)) : "0%";
            topModel.addRow(new Object[]{rank++, r[0], r[1], NUM.format(sl), MONEY.format(dt) + " đ", pct});
        }
        if (rows.isEmpty()) {
            topModel.addRow(new Object[]{"—", "—", "Chưa có hóa đơn trong kỳ này", "0", "0 đ", "0%"});
        }
    }

    // ---------------------------------------------------------------- UI helpers

    private void styleTable(JTable t) {
        t.setRowHeight(28);
        t.setFillsViewportHeight(true);
        t.setFont(new Font("SansSerif", Font.PLAIN, 12));
        JTableHeader th = t.getTableHeader();
        if (th != null) {
            th.setReorderingAllowed(false);
            th.setPreferredSize(new Dimension(120, 32));
            th.setDefaultRenderer(new DefaultTableCellRenderer() {
                private static final long serialVersionUID = 1L;
                @Override
                public java.awt.Component getTableCellRendererComponent(
                        JTable tbl, Object value, boolean isSelected, boolean hasFocus,
                        int row, int column) {
                    super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                    setOpaque(true);
                    setBackground(STORM);
                    setForeground(MOONLIGHT);
                    setFont(new Font("SansSerif", Font.BOLD, 11));
                    setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createMatteBorder(0, 0, 1, 1, OXFORD),
                            BorderFactory.createEmptyBorder(0, 10, 0, 10)));
                    setHorizontalAlignment(SwingConstants.LEFT);
                    return this;
                }
            });
        }
        t.setSelectionBackground(Color.decode("#E8EEF6"));
        t.setSelectionForeground(OXFORD);
        t.setGridColor(LINE);
        t.setShowGrid(true);
        t.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
    }

    private static JPanel roundedCard() {
        return new JPanel() {
            private static final long serialVersionUID = 1L;
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 14, 14));
                g2.dispose();
                super.paintComponent(g);
            }
        };
    }

    private static JButton outlineBtn(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("SansSerif", Font.PLAIN, 12));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBackground(WHITE);
        b.setForeground(OXFORD);
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(7, 12, 7, 12)));
        return b;
    }

    private static JButton primaryBtn(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("SansSerif", Font.BOLD, 12));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBackground(STORM);
        b.setForeground(MOONLIGHT);
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(STORM), BorderFactory.createEmptyBorder(7, 14, 7, 14)));
        return b;
    }

    private static JLabel labelSmall(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", Font.BOLD, 12));
        l.setForeground(OXFORD);
        return l;
    }

    private static void styleCombo(JComboBox<?> cb) {
        cb.setFont(new Font("SansSerif", Font.PLAIN, 12));
        cb.setBackground(WHITE);
        cb.setForeground(OXFORD);
    }

    private static String safe(String s) { return s == null ? "" : s.trim(); }

    // ---------------------------------------------------------------- bar chart

    private static final class BarChartPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private String title = "";
        private String unit = "";
        private LinkedHashMap<String, Long> data = new LinkedHashMap<>();
        private int hoverIndex = -1;

        BarChartPanel() {
            setOpaque(false);
            addMouseMotionListener(new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) { updateHover(e.getX(), e.getY()); }
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseExited(MouseEvent e) { hoverIndex = -1; repaint(); }
            });
        }

        void setData(String title, LinkedHashMap<String, Long> data, String unit) {
            this.title = title == null ? "" : title;
            this.data = data == null ? new LinkedHashMap<>() : new LinkedHashMap<>(data);
            this.unit = unit == null ? "" : unit;
            this.hoverIndex = -1;
            repaint();
        }

        private void updateHover(int mx, int my) {
            int idx = barIndexAt(mx, my);
            if (idx != hoverIndex) { hoverIndex = idx; repaint(); }
        }

        private java.awt.Rectangle chartArea() {
            return new java.awt.Rectangle(44, 18, Math.max(10, getWidth() - 58), Math.max(10, getHeight() - 54));
        }

        private int barIndexAt(int mx, int my) {
            if (data.isEmpty()) return -1;
            java.awt.Rectangle a = chartArea();
            if (!a.contains(mx, my)) return -1;
            int n = data.size();
            double slot = a.width / (double) n;
            int idx = (int) ((mx - a.x) / slot);
            if (idx < 0 || idx >= n) return -1;
            return idx;
        }

        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            java.awt.Rectangle a = chartArea();
            // axes
            g.setColor(LINE);
            g.drawLine(a.x, a.y, a.x, a.y + a.height);
            g.drawLine(a.x, a.y + a.height, a.x + a.width, a.y + a.height);

            long max = 1;
            for (long v : data.values()) max = Math.max(max, v);

            // grid lines
            g.setFont(new Font("SansSerif", Font.PLAIN, 10));
            FontMetrics fm = g.getFontMetrics();
            for (int i = 0; i <= 4; i++) {
                int y = a.y + a.height - (int) (a.height * i / 4.0);
                g.setColor(new Color(0xE6E0D2));
                g.drawLine(a.x + 1, y, a.x + a.width, y);
                g.setColor(STEEL);
                String lab = shortMoney(max * i / 4);
                g.drawString(lab, a.x - fm.stringWidth(lab) - 6, y + 4);
            }

            if (data.isEmpty()) {
                g.setColor(STEEL);
                g.setFont(new Font("SansSerif", Font.PLAIN, 12));
                String msg = "Chưa có dữ liệu";
                g.drawString(msg, a.x + (a.width - g.getFontMetrics().stringWidth(msg)) / 2, a.y + a.height / 2);
                g.dispose();
                return;
            }

            int n = data.size();
            double slot = a.width / (double) n;
            int barW = (int) Math.max(6, Math.min(42, slot * 0.58));
            int i = 0;
            int hoverX = -1, hoverY = -1; String hoverLabel = null; long hoverVal = 0;
            for (Map.Entry<String, Long> e : data.entrySet()) {
                long v = e.getValue() == null ? 0 : e.getValue();
                int bh = (int) Math.round((v / (double) max) * (a.height - 8));
                int x = a.x + (int) (i * slot + (slot - barW) / 2);
                int y = a.y + a.height - bh;
                boolean hover = (i == hoverIndex);
                g.setColor(hover ? GOLD : STORM);
                if (bh > 0) g.fill(new RoundRectangle2D.Float(x, y, barW, bh, 6, 6));
                else { g.setColor(LINE); g.fill(new RoundRectangle2D.Float(x, a.y + a.height - 2, barW, 2, 2, 2)); }

                // x label (skip some if dense)
                int step = n > 20 ? (int) Math.ceil(n / 12.0) : 1;
                if (i % step == 0 || i == n - 1 || hover) {
                    g.setColor(STEEL);
                    g.setFont(new Font("SansSerif", Font.PLAIN, 10));
                    String k = e.getKey();
                    int kw = g.getFontMetrics().stringWidth(k);
                    g.drawString(k, x + (barW - kw) / 2, a.y + a.height + 16);
                }

                if (hover) { hoverX = x + barW / 2; hoverY = y; hoverLabel = e.getKey(); hoverVal = v; }
                i++;
            }

            if (hoverLabel != null) {
                String txt = (unit.isEmpty() ? "" : (unit + " ")) + hoverLabel + ": " + MONEY.format(hoverVal) + " đ";
                g.setFont(new Font("SansSerif", Font.BOLD, 11));
                FontMetrics fm2 = g.getFontMetrics();
                int tw = fm2.stringWidth(txt) + 16;
                int th = 24;
                int tx = Math.min(getWidth() - tw - 6, Math.max(6, hoverX - tw / 2));
                int ty = Math.max(4, hoverY - th - 8);
                g.setColor(OXFORD);
                g.fill(new RoundRectangle2D.Float(tx, ty, tw, th, 8, 8));
                g.setColor(MOONLIGHT);
                g.drawString(txt, tx + 8, ty + 16);
            }
            g.dispose();
        }

        private static String shortMoney(long v) {
            long abs = Math.abs(v);
            if (abs >= 1_000_000_000L) return String.format(java.util.Locale.US, "%.1fB", v / 1_000_000_000.0);
            if (abs >= 1_000_000L) return String.format(java.util.Locale.US, "%.1fM", v / 1_000_000.0);
            if (abs >= 1_000L) return String.format(java.util.Locale.US, "%.0fK", v / 1_000.0);
            return String.valueOf(v);
        }
    }

    // ---------------------------------------------------------------- donut chart

    private static final class DonutChartPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private LinkedHashMap<String, Long> data = new LinkedHashMap<>();
        private int hoverIndex = -1;

        private static final Color[] PALETTE = {
                Color.decode("#23354D"), // Storm
                Color.decode("#8BA3C5"), // Frost Blue
                Color.decode("#D4A75F"), // Gold
                Color.decode("#495B7D"), // Steel
                Color.decode("#2F8F6B"), // Green
                Color.decode("#BE123C"), // Red accent
                Color.decode("#A7B8CC"), // light
                Color.decode("#7A8EA8")
        };

        DonutChartPanel() {
            setOpaque(false);
            addMouseMotionListener(new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) { updateHover(e.getX(), e.getY()); }
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseExited(MouseEvent e) { hoverIndex = -1; repaint(); }
            });
        }

        void setData(LinkedHashMap<String, Long> data) {
            this.data = data == null ? new LinkedHashMap<>() : new LinkedHashMap<>(data);
            this.hoverIndex = -1;
            repaint();
        }

        private void updateHover(int mx, int my) {
            // simple: map hover by legend rows / ring proximity
            int idx = hitTest(mx, my);
            if (idx != hoverIndex) { hoverIndex = idx; repaint(); }
        }

        private java.awt.Rectangle ringBounds() {
            int size = Math.min(getWidth() * 52 / 100, getHeight() - 20);
            size = Math.max(120, size);
            int x = 18;
            int y = (getHeight() - size) / 2;
            return new java.awt.Rectangle(x, y, size, size);
        }

        private int hitTest(int mx, int my) {
            List<Map.Entry<String, Long>> entries = entries();
            if (entries.isEmpty()) return -1;
            java.awt.Rectangle r = ringBounds();
            double cx = r.getCenterX(), cy = r.getCenterY();
            double dx = mx - cx, dy = my - cy;
            double dist = Math.sqrt(dx * dx + dy * dy);
            double outer = r.width / 2.0;
            double inner = outer * 0.58;
            if (dist < inner || dist > outer + 4) {
                // also allow legend hover
                int legendX = r.x + r.width + 26;
                int legendY = Math.max(18, r.y + 10);
                for (int i = 0; i < entries.size() && i < 6; i++) {
                    int ly = legendY + i * 34;
                    if (mx >= legendX - 4 && mx <= getWidth() - 8 && my >= ly - 8 && my <= ly + 22) return i;
                }
                return -1;
            }
            double angle = Math.toDegrees(Math.atan2(dy, dx));
            angle = (angle + 90 + 360) % 360; // 0 at top, clockwise
            double total = total(entries);
            double start = 0;
            for (int i = 0; i < entries.size(); i++) {
                double sweep = total <= 0 ? (360.0 / entries.size()) : (entries.get(i).getValue() * 360.0 / total);
                if (angle >= start && angle < start + sweep) return i;
                start += sweep;
            }
            return entries.size() - 1;
        }

        private List<Map.Entry<String, Long>> entries() {
            return new ArrayList<>(data.entrySet());
        }

        private long total(List<Map.Entry<String, Long>> entries) {
            long t = 0; for (Map.Entry<String, Long> e : entries) t += Math.max(0, e.getValue()); return t;
        }

        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            List<Map.Entry<String, Long>> entries = entries();
            long total = total(entries);
            java.awt.Rectangle r = ringBounds();
            double outer = r.width;
            double inner = outer * 0.58;
            double start = 90; // top

            if (entries.isEmpty()) {
                g.setColor(LINE);
                g.setStroke(new BasicStroke(18f));
                g.draw(new Arc2D.Double(r.x, r.y, outer, outer, 0, 360, Arc2D.OPEN));
            } else {
                for (int i = 0; i < entries.size(); i++) {
                    double val = Math.max(0, entries.get(i).getValue());
                    double sweep = total <= 0 ? (360.0 / entries.size()) : (val * 360.0 / total);
                    if (sweep <= 0) continue;
                    double actualSweep = -sweep + (i == entries.size() - 1 ? 0 : 0); // clockwise
                    // leave small gap
                    double gap = entries.size() > 1 ? 2.0 : 0.0;
                    double drawSweep = -(Math.max(0, sweep - gap));
                    double drawStart = start - gap / 2.0;

                    Color c = PALETTE[i % PALETTE.length];
                    if (i == hoverIndex) c = brighten(c);
                    g.setColor(c);
                    g.fill(new Arc2D.Double(r.x, r.y, outer, outer, drawStart, drawSweep, Arc2D.PIE));
                    start -= sweep;
                }
            }

            // hole
            double holeX = r.x + (outer - inner) / 2.0;
            double holeY = r.y + (outer - inner) / 2.0;
            g.setColor(CARD);
            g.fill(new Arc2D.Double(holeX, holeY, inner, inner, 0, 360, Arc2D.PIE));

            // center text
            g.setColor(OXFORD);
            g.setFont(new Font("SansSerif", Font.BOLD, 16));
            String center = total > 0 ? shortMoney(total) : "0";
            FontMetrics fm = g.getFontMetrics();
            g.drawString(center, (int) (r.getCenterX() - fm.stringWidth(center) / 2), (int) (r.getCenterY() + 2));
            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            g.setColor(STEEL);
            String sub = "Tổng doanh thu";
            fm = g.getFontMetrics();
            g.drawString(sub, (int) (r.getCenterX() - fm.stringWidth(sub) / 2), (int) (r.getCenterY() + 20));

            // legend
            int legendX = r.x + r.width + 26;
            int legendY = Math.max(18, r.y + 10);
            int maxLegend = 6;
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            for (int i = 0; i < entries.size() && i < maxLegend; i++) {
                Map.Entry<String, Long> e = entries.get(i);
                long v = Math.max(0, e.getValue());
                double pct = total > 0 ? (v * 100.0 / total) : 0;
                int ly = legendY + i * 34;
                Color c = PALETTE[i % PALETTE.length];
                g.setColor(c);
                g.fillRoundRect(legendX, ly, 10, 10, 3, 3);
                g.setColor(i == hoverIndex ? OXFORD : STEEL);
                g.setFont(new Font("SansSerif", i == hoverIndex ? Font.BOLD : Font.PLAIN, 12));
                String name = e.getKey();
                if (name.length() > 18) name = name.substring(0, 17) + "…";
                g.drawString(name, legendX + 16, ly + 10);
                g.setColor(OXFORD);
                g.setFont(new Font("SansSerif", Font.BOLD, 11));
                String val = MONEY.format(v) + " đ (" + String.format(java.util.Locale.US, "%.1f", pct) + "%)";
                g.drawString(val, legendX + 16, ly + 24);
            }
            if (entries.size() > maxLegend) {
                g.setColor(STEEL);
                g.setFont(new Font("SansSerif", Font.ITALIC, 11));
                g.drawString("+" + (entries.size() - maxLegend) + " nhóm khác", legendX + 16, legendY + maxLegend * 34 + 6);
            }

            g.dispose();
        }

        private static Color brighten(Color c) {
            int r = Math.min(255, (int) (c.getRed() * 1.15));
            int g = Math.min(255, (int) (c.getGreen() * 1.15));
            int b = Math.min(255, (int) (c.getBlue() * 1.15));
            return new Color(r, g, b);
        }

        private static String shortMoney(long v) {
            long abs = Math.abs(v);
            if (abs >= 1_000_000_000L) return String.format(java.util.Locale.US, "%.1fB", v / 1_000_000_000.0);
            if (abs >= 1_000_000L) return String.format(java.util.Locale.US, "%.1fM", v / 1_000_000.0);
            if (abs >= 1_000L) return String.format(java.util.Locale.US, "%.0fK", v / 1_000.0);
            return String.valueOf(v);
        }
    }
    // ---------------------------------------------------------------- export

    private void exportExcel() {
        Integer month = selectedMonth();
        Integer year = selectedYear();
        Integer week = selectedWeek();
        String period = periodLabel(month, year, week).trim();
        String defaultName = "BaoCao_KNNN_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".xls";
        File file = chooseSaveFile("Xuất báo cáo Excel", defaultName, "Excel (*.xls)", "xls");
        if (file == null) return;
        try {
            String html = buildReportHtml(period, true);
            // UTF-8 BOM để Excel nhận đúng tiếng Việt
            try (FileOutputStream fos = new FileOutputStream(file);
                 OutputStreamWriter osw = new OutputStreamWriter(fos, StandardCharsets.UTF_8)) {
                osw.write('\uFEFF');
                osw.write(html);
            }
            lblStatus.setText("Đã xuất Excel: " + file.getName());
            JOptionPane.showMessageDialog(this, "Đã xuất báo cáo Excel:\n" + file.getAbsolutePath(),
                    "Xuất Excel thành công", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Không xuất được Excel:\n" + ex.getMessage(),
                    "Lỗi xuất Excel", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void exportWord() {
        Integer month = selectedMonth();
        Integer year = selectedYear();
        Integer week = selectedWeek();
        String period = periodLabel(month, year, week).trim();
        String defaultName = "BaoCao_KNNN_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".doc";
        File file = chooseSaveFile("Xuất báo cáo Word", defaultName, "Word (*.doc)", "doc");
        if (file == null) return;
        try {
            String html = buildReportHtml(period, false);
            try (FileOutputStream fos = new FileOutputStream(file);
                 OutputStreamWriter osw = new OutputStreamWriter(fos, StandardCharsets.UTF_8)) {
                osw.write('\uFEFF');
                osw.write(html);
            }
            lblStatus.setText("Đã xuất Word: " + file.getName());
            JOptionPane.showMessageDialog(this, "Đã xuất báo cáo Word:\n" + file.getAbsolutePath(),
                    "Xuất Word thành công", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Không xuất được Word:\n" + ex.getMessage(),
                    "Lỗi xuất Word", JOptionPane.ERROR_MESSAGE);
        }
    }

    private File chooseSaveFile(String title, String defaultName, String filterName, String ext) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle(title);
        fc.setSelectedFile(new File(defaultName));
        fc.setFileFilter(new FileNameExtensionFilter(filterName, ext));
        int r = fc.showSaveDialog(this);
        if (r != JFileChooser.APPROVE_OPTION) return null;
        File f = fc.getSelectedFile();
        if (f == null) return null;
        String name = f.getName().toLowerCase();
        if (!name.endsWith("." + ext)) f = new File(f.getParentFile(), f.getName() + "." + ext);
        if (f.exists()) {
            int ok = JOptionPane.showConfirmDialog(this, "File đã tồn tại. Ghi đè?", "Xác nhận", JOptionPane.YES_NO_OPTION);
            if (ok != JOptionPane.YES_OPTION) return null;
        }
        return f;
    }

    private String buildReportHtml(String period, boolean excel) {
        StringBuilder sb = new StringBuilder();
        sb.append("<html xmlns:o='urn:schemas-microsoft-com:office:office' ")
          .append("xmlns:w='urn:schemas-microsoft-com:office:word' ")
          .append("xmlns:x='urn:schemas-microsoft-com:office:excel' ")
          .append("xmlns='http://www.w3.org/TR/REC-html40'>\n<head>\n<meta charset='UTF-8'>\n");
        sb.append("<style>\n");
        // Căn lề Word
        sb.append("@page Section1 { size: A4 landscape; margin: 2.0cm 2.0cm 2.0cm 2.0cm; mso-page-orientation: landscape; }\n");
        sb.append("div.Section1 { page: Section1; }\n");
        sb.append("body { font-family: 'Times New Roman', serif; font-size: 12pt; color: #02122F; }\n");
        sb.append("h1 { font-size: 18pt; color: #23354D; margin: 0 0 4px 0; }\n");
        sb.append("h2 { font-size: 13pt; color: #23354D; margin: 16px 0 6px 0; }\n");
        sb.append("p { margin: 4px 0 8px 0; line-height: 1.4; }\n");
        sb.append(".muted { color: #495B7D; font-size: 11pt; }\n");
        sb.append("table { border-collapse: collapse; width: 100%; margin: 6px 0 10px 0; }\n");
        sb.append("th { background: #23354D; color: #F0ECDD; padding: 7px 8px; border: 1px solid #495B7D; text-align: left; font-size: 11pt; }\n");
        sb.append("td { padding: 6px 8px; border: 1px solid #D5CEBC; font-size: 11pt; background: #F7F4EA; }\n");
        sb.append("tr.alt td { background: #F0ECDD; }\n");
        sb.append(".num { text-align: right; }\n");
        sb.append(".kpi { font-size: 14pt; font-weight: bold; color: #02122F; }\n");
        sb.append(".up { color: #2F8F6B; font-weight: bold; }\n");
        sb.append(".down { color: #BE123C; font-weight: bold; }\n");
        sb.append(".note { background: #F7F4EA; border: 1px solid #D5CEBC; padding: 10px 12px; }\n");
        sb.append("</style>\n");
        // Excel orientation hint
        if (excel) {
            sb.append("<!--[if gte mso 9]><xml><x:ExcelWorkbook><x:ExcelWorksheets><x:ExcelWorksheet>")
              .append("<x:Name>BaoCao</x:Name><x:WorksheetOptions><x:Print><x:ValidPrinterInfo/></x:Print>")
              .append("</x:WorksheetOptions></x:ExcelWorksheet></x:ExcelWorksheets></x:ExcelWorkbook></xml><![endif]-->\n");
        } else {
            sb.append("<!--[if gte mso 9]><xml><w:WordDocument><w:View>Print</w:View><w:Zoom>100</w:Zoom>")
              .append("</w:WordDocument></xml><![endif]-->\n");
        }
        sb.append("</head><body><div class='Section1'>\n");

        sb.append("<h1>BÁO CÁO KINH DOANH - CỬA HÀNG ĐIỆN TỬ KNNN</h1>\n");
        sb.append("<p class='muted'>Kỳ báo cáo: <b>").append(esc(period)).append("</b>")
          .append(" &nbsp;|&nbsp; Người lập: <b>").append(esc(displayName)).append("</b>")
          .append(" &nbsp;|&nbsp; Thời gian xuất: ").append(esc(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"))))
          .append("</p>\n");

        // KPI table
        sb.append("<h2>1. Bảng dashboard tổng quan (KPI)</h2>\n");
        sb.append("<table><tr><th>Chỉ số</th><th>Giá trị kỳ này</th><th>Kỳ trước</th><th>Chênh lệch</th><th>Đánh giá</th></tr>\n");
        appendKpiRow(sb, "Doanh thu", MONEY.format(lastRevenue) + " đ", MONEY.format(prevRevenue) + " đ", lastRevenue, prevRevenue, true, 0);
        appendKpiRow(sb, "Số hóa đơn", NUM.format(lastOrders), NUM.format(prevOrders), lastOrders, prevOrders, false, 1);
        appendKpiRow(sb, "Sản phẩm đã bán", NUM.format(lastProductsSold), NUM.format(prevProductsSold), lastProductsSold, prevProductsSold, false, 2);
        appendKpiRow(sb, "Khách hàng", NUM.format(lastCustomers), NUM.format(prevCustomers), lastCustomers, prevCustomers, false, 3);
        sb.append("</table>\n");

        // Category table
        sb.append("<h2>2. Bảng phân bổ doanh thu theo danh mục</h2>\n");
        sb.append("<table><tr><th>#</th><th>Danh mục</th><th>Doanh thu</th><th>Tỷ trọng</th></tr>\n");
        long catTotal = 0;
        for (Long v : lastCategoryData.values()) catTotal += Math.max(0, v == null ? 0 : v);
        int idx = 1;
        boolean alt = false;
        for (Map.Entry<String, Long> e : lastCategoryData.entrySet()) {
            long v = e.getValue() == null ? 0 : e.getValue();
            double pct = catTotal > 0 ? (v * 100.0 / catTotal) : 0;
            sb.append("<tr").append(alt ? " class='alt'" : "").append(">")
              .append("<td>").append(idx++).append("</td>")
              .append("<td>").append(esc(e.getKey())).append("</td>")
              .append("<td class='num'>").append(MONEY.format(v)).append(" đ</td>")
              .append("<td class='num'>").append(String.format(java.util.Locale.US, "%.1f", pct)).append("%</td>")
              .append("</tr>\n");
            alt = !alt;
        }
        if (lastCategoryData.isEmpty()) {
            sb.append("<tr><td colspan='4'>Chưa có dữ liệu</td></tr>\n");
        }
        sb.append("</table>\n");

        // Top products
        sb.append("<h2>3. Bảng top sản phẩm bán chạy</h2>\n");
        sb.append("<table><tr><th>#</th><th>Mã SP</th><th>Tên sản phẩm</th><th>SL bán</th><th>Doanh thu</th><th>Tỷ trọng</th></tr>\n");
        for (int r = 0; r < topModel.getRowCount(); r++) {
            sb.append("<tr").append(r % 2 == 1 ? " class='alt'" : "").append(">");
            for (int c = 0; c < topModel.getColumnCount(); c++) {
                Object val = topModel.getValueAt(r, c);
                boolean numeric = (c == 3 || c == 4 || c == 5);
                sb.append(numeric ? "<td class='num'>" : "<td>").append(esc(String.valueOf(val))).append("</td>");
            }
            sb.append("</tr>\n");
        }
        sb.append("</table>\n");

        // Explanation
        sb.append("<h2>4. Giải thích dashboard</h2>\n");
        sb.append("<div class='note'>\n");
        sb.append(buildExplanationHtml());
        sb.append("</div>\n");

        sb.append("<p class='muted' style='margin-top:16px;'>Ghi chú: Báo cáo được xuất tự động từ hệ thống KNNN. Số liệu tính trên các hóa đơn đã thanh toán trong kỳ được chọn.</p>\n");
        sb.append("</div></body></html>");
        return sb.toString();
    }

    private void appendKpiRow(StringBuilder sb, String name, String cur, String prev, long curV, long prevV, boolean money, int row) {
        String diff;
        String eval;
        String cls;
        if (prevV <= 0 && curV <= 0) {
            diff = "0"; eval = "Chưa phát sinh dữ liệu trong kỳ và kỳ trước."; cls = "";
        } else if (prevV <= 0) {
            diff = "+ " + (money ? MONEY.format(curV) + " đ" : NUM.format(curV));
            eval = "Phát sinh mới so với kỳ trước (kỳ trước chưa có dữ liệu)."; cls = "up";
        } else {
            long delta = curV - prevV;
            double pct = (delta * 100.0 / prevV);
            diff = (delta >= 0 ? "+" : "-") + (money ? MONEY.format(Math.abs(delta)) + " đ" : NUM.format(Math.abs(delta)))
                    + " (" + String.format(java.util.Locale.US, "%.1f", Math.abs(pct)) + "%)";
            if (delta > 0) { eval = "Tăng so với kỳ trước, xu hướng tích cực."; cls = "up"; }
            else if (delta < 0) { eval = "Giảm so với kỳ trước, cần theo dõi nguyên nhân."; cls = "down"; }
            else { eval = "Không thay đổi so với kỳ trước."; cls = ""; }
        }
        sb.append("<tr").append(row % 2 == 1 ? " class='alt'" : "").append(">")
          .append("<td><b>").append(esc(name)).append("</b></td>")
          .append("<td class='num kpi'>").append(esc(cur)).append("</td>")
          .append("<td class='num'>").append(esc(prev)).append("</td>")
          .append("<td class='num ").append(cls).append("'>").append(esc(diff)).append("</td>")
          .append("<td>").append(esc(eval)).append("</td>")
          .append("</tr>\n");
    }

    private String buildExplanationHtml() {
        StringBuilder sb = new StringBuilder();
        Integer month = selectedMonth(); Integer year = selectedYear(); Integer week = selectedWeek();
        sb.append("<p><b>Phạm vi báo cáo:</b> ").append(esc(periodLabel(month, year, week).trim())).append(".</p>");
        sb.append("<p><b>1) Doanh thu:</b> Tổng doanh thu đạt <b>").append(MONEY.format(lastRevenue)).append(" đ</b>");
        if (prevRevenue > 0) {
            double pct = ((lastRevenue - prevRevenue) * 100.0 / prevRevenue);
            sb.append(", ").append(lastRevenue >= prevRevenue ? "tăng" : "giảm").append(" ")
              .append(String.format(java.util.Locale.US, "%.1f", Math.abs(pct))).append("% so với kỳ trước (")
              .append(MONEY.format(prevRevenue)).append(" đ).");
        } else {
            sb.append(". Kỳ trước chưa có dữ liệu để so sánh.");
        }
        sb.append("</p>");

        sb.append("<p><b>2) Đơn hàng &amp; sản phẩm:</b> Có <b>").append(NUM.format(lastOrders))
          .append("</b> hóa đơn đã thanh toán, tổng <b>").append(NUM.format(lastProductsSold))
          .append("</b> sản phẩm đã bán, phục vụ <b>").append(NUM.format(lastCustomers))
          .append("</b> khách hàng (đếm theo tên/SĐT/Mã hóa đơn).");
        if (lastOrders > 0) {
            long avg = lastRevenue / lastOrders;
            sb.append(" Giá trị trung bình mỗi hóa đơn khoảng <b>").append(MONEY.format(avg)).append(" đ</b>.");
        }
        sb.append("</p>");

        // top category
        String topCat = null; long topCatVal = 0; long totalCat = 0;
        for (Map.Entry<String, Long> e : lastCategoryData.entrySet()) {
            long v = e.getValue() == null ? 0 : e.getValue();
            totalCat += v;
            if (v > topCatVal) { topCatVal = v; topCat = e.getKey(); }
        }
        sb.append("<p><b>3) Phân bổ danh mục:</b> ");
        if (topCat != null && totalCat > 0) {
            sb.append("Danh mục đóng góp lớn nhất là <b>").append(esc(topCat)).append("</b> với ")
              .append(MONEY.format(topCatVal)).append(" đ (")
              .append(String.format(java.util.Locale.US, "%.1f", topCatVal * 100.0 / totalCat))
              .append("% tổng doanh thu). ");
        } else {
            sb.append("Chưa có dữ liệu phân bổ danh mục trong kỳ. ");
        }
        sb.append("Cần ưu tiên tồn kho và chương trình bán cho nhóm có tỷ trọng cao, đồng thời theo dõi nhóm tỷ trọng thấp để điều chỉnh.</p>");

        // top product
        sb.append("<p><b>4) Sản phẩm bán chạy:</b> ");
        if (topModel.getRowCount() > 0 && !"—".equals(String.valueOf(topModel.getValueAt(0,0)))) {
            sb.append("Sản phẩm dẫn đầu là <b>").append(esc(String.valueOf(topModel.getValueAt(0,2))))
              .append("</b> (mã ").append(esc(String.valueOf(topModel.getValueAt(0,1))))
              .append("), bán ").append(esc(String.valueOf(topModel.getValueAt(0,3))))
              .append(" sản phẩm, doanh thu ").append(esc(String.valueOf(topModel.getValueAt(0,4)))).append(". ");
        } else {
            sb.append("Chưa có sản phẩm bán chạy trong kỳ. ");
        }
        sb.append("Danh sách top sản phẩm dùng để hỗ trợ quyết định nhập hàng và khuyến mãi.</p>");

        sb.append("<p><b>5) Kết luận:</b> Dashboard trên phản ánh tình hình kinh doanh theo kỳ lọc đã chọn. ");
        if (lastRevenue >= prevRevenue) sb.append("Nhìn chung kết quả ổn định/tích cực; nên duy trì nhóm bán tốt và kiểm soát giảm giá.");
        else sb.append("Doanh thu giảm so với kỳ trước; nên rà soát giá, tồn kho, chương trình khuyến mãi và nhu cầu khách hàng.");
        sb.append("</p>");
        return sb.toString();
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

}
