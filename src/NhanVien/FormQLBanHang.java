package NhanVien;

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
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

import ClassChucNang.AppIcons;
import ClassChucNang.ClassChuoiKetNoi;

/**
 * Màn hình <b>Bán hàng (POS)</b> — lồng trong khung Trang Chủ.
 *
 * <p>Chức năng: chọn kho bán, tìm sản phẩm, thêm vào giỏ, chỉnh số lượng,
 * nhập khách hàng / giảm giá, <b>Thanh toán</b> (ghi {@code dbo.HoaDon} +
 * {@code dbo.ChiTietHoaDon} và trừ {@code dbo.TonKho} trong 1 transaction),
 * xem lịch sử hóa đơn và <b>in hóa đơn</b>.</p>
 */
public class FormQLBanHang extends JPanel {

    private static final Color MOONLIGHT = Color.decode("#F0ECDD");
    private static final Color FROST_BLUE = Color.decode("#8BA3C5");
    private static final Color STEEL = Color.decode("#495B7D");
    private static final Color STORM = Color.decode("#23354D");
    private static final Color OXFORD = Color.decode("#02122F");
    private static final Color CARD = Color.decode("#F7F4EA");
    private static final Color LINE = Color.decode("#D5CEBC");
    private static final Color WHITE = Color.decode("#FFFFFF");
    private static final Color ROSE = Color.decode("#E3516A");
    private static final Color ROSE_LINE = Color.decode("#BE123C");
    private static final Color GOLD = Color.decode("#D4A75F");

    private static final SimpleDateFormat DF = new SimpleDateFormat("yyyy-MM-dd HH:mm");
    private static final DecimalFormat MONEY = new DecimalFormat("#,##0");

    private final String username;
    private String maNV = "";
    private String displayName = "";
    private boolean isAdmin = false;
    private Runnable onClose;

    // ===== Danh mục sản phẩm (hiển thị dạng LƯỚI THẺ) =====
    private final List<Product> products = new ArrayList<>();
    private final JPanel productGrid = new JPanel(new WrapLayout(FlowLayout.LEFT, 12, 12));
    private final JPanel categoryBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
    private final JLabel lblProductCount = new JLabel("0 sản phẩm");
    private final List<ProductCard> cards = new ArrayList<>();
    /** Danh mục đang lọc — {@code null} = tất cả. */
    private Integer filterDanhMuc;
    /** Thẻ sản phẩm đang chọn (dùng cho nút "+ Thêm vào giỏ"). */
    private Product selectedProduct;
    /** Ảnh thu nhỏ theo đường dẫn {@code HinhAnh} (đệm để không đọc file lặp lại). */
    private final Map<String, Image> thumbCache = new HashMap<>();
    private final List<Integer> danhMucs = new ArrayList<>();
    private final Map<Integer, Integer> danhMucCount = new HashMap<>();
    private boolean chipsBuilt;
    private JButton btnAddToCart;
    /** CardLayout của cột trái tab Bán hàng: "grid" (lưới thẻ) ⇄ "detail" (chi tiết sản phẩm). */
    private final CardLayout saleCards = new CardLayout();
    private final JPanel saleCardsPanel = new JPanel(saleCards);
    private JPanel productDetailCard;
    private int detailQty = 1;
    private final JTextField txtSearch = new JTextField(18);
    private final JComboBox<KhoItem> cboKho = new JComboBox<>();

    /** Ảnh giữ chỗ: đánh dấu "đã tra nhưng không có file" trong {@link #thumbCache}. */
    private static final BufferedImage EMPTY_THUMB = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);

    // ===== Giỏ hàng =====
    private final List<CartItem> cart = new ArrayList<>();
    private final CartTableModel cartModel = new CartTableModel();
    private final JTable cartTable = new JTable(cartModel);

    // ===== Thanh toán =====
    private final JTextField txtTenKH = new JTextField(14);
    private final JTextField txtSDT = new JTextField(11);
    private final JTextField txtGiamGia = new JTextField("0", 4);
            private final JComboBox<String> cboPTTT = new JComboBox<>(new String[]{"Tiền mặt", "Chuyển khoản"});
    private final JLabel lblTongTien = new JLabel("0 đ");
    private final JLabel lblGiamTien = new JLabel("0 đ");
    private final JLabel lblThanhTien = new JLabel("0 đ");
    private final JLabel lblCartCount = new JLabel("0 mặt hàng");

    // ===== Hóa đơn =====
    private final DefaultTableModel invoiceModel = new DefaultTableModel(
            new String[]{"Mã HĐ", "Ngày tạo", "Kho", "Nhân viên", "Khách hàng", "SĐT",
                    "Tổng tiền", "Giảm giá", "Thành tiền", "Thanh toán", "Trạng thái"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable invoiceTable = new JTable(invoiceModel);
    private final DefaultTableModel detailModel = new DefaultTableModel(
            new String[]{"Mã SP", "Tên sản phẩm", "Số lượng", "Đơn giá", "Giảm giá", "Thành tiền"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable detailTable = new JTable(detailModel);
    private final JTextField txtInvoiceSearch = new JTextField(16);
    private final JComboBox<String> cboFilterNgay = new JComboBox<>();
    private final JComboBox<String> cboFilterThang = new JComboBox<>();
    private final JComboBox<String> cboFilterNam = new JComboBox<>();
    private final javax.swing.JPopupMenu suggestPopup = new javax.swing.JPopupMenu();
    private final javax.swing.DefaultListModel<String> suggestModel = new javax.swing.DefaultListModel<>();
    private final javax.swing.JList<String> suggestList = new javax.swing.JList<>(suggestModel);
    private boolean suppressSuggest = false;

    private final JLabel lblStatus = new JLabel("Sẵn sàng bán hàng");
    private final JTabbedPane tabs = new JTabbedPane();

    public FormQLBanHang() { this("admin"); }

    public FormQLBanHang(String username) {
        this.username = (username == null || username.isBlank()) ? "admin" : username;
        setLayout(new BorderLayout());
        setBackground(MOONLIGHT);
        resolveSession();
        buildUi();
        loadKho();
        reloadProducts();
        loadInvoices();
    }

    public void setOnClose(Runnable onClose) { this.onClose = onClose; }
    private void closeView() { if (onClose != null) onClose.run(); }

    // =====================================================================
    // Phiên đăng nhập
    // =====================================================================

    private void resolveSession() {
        displayName = username;
        try (Connection con = ClassChuoiKetNoi.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT TOP 1 MaAdmin, TenDangNhap, HoTen FROM dbo.TaiKhoanAD WHERE TenDangNhap = ?")) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        isAdmin = true;
                        maNV = safe(rs.getString("MaAdmin"));
                        displayName = safe(rs.getString("HoTen"));
                        if (displayName.isBlank()) displayName = safe(rs.getString("TenDangNhap"));
                        return;
                    }
                }
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT TOP 1 MaNV, TenDangNhap, HoTenNV FROM dbo.TaiKhoanNV WHERE TenDangNhap = ?")) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        maNV = safe(rs.getString("MaNV"));
                        displayName = safe(rs.getString("HoTenNV"));
                        if (displayName.isBlank()) displayName = safe(rs.getString("TenDangNhap"));
                    }
                }
            }
        } catch (SQLException ignored) { }
        if (displayName.isBlank()) displayName = username;
    }

    // =====================================================================
    // Giao diện
    // =====================================================================

    private void buildUi() {
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(MOONLIGHT);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
                BorderFactory.createEmptyBorder(12, 18, 12, 18)));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel h1 = new JLabel("BÁN HÀNG");
        h1.setFont(new Font("SansSerif", Font.BOLD, 20));
        h1.setForeground(OXFORD);
        JLabel h2 = new JLabel("Thu ngân: " + displayName + " (" + (maNV.isBlank() ? username : maNV) + ")"
                + " · Chọn sản phẩm → thêm vào giỏ → thanh toán");
        h2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        h2.setForeground(STEEL);
        titles.add(h1);
        titles.add(Box.createVerticalStrut(3));
        titles.add(h2);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton back = outlineBtn("← Quay lại");
        back.addActionListener(e -> closeView());
        JButton refresh = outlineBtn("Làm mới");
        refresh.addActionListener(e -> { loadKho(); reloadProducts(); loadInvoices(); });
        actions.add(back);
        actions.add(refresh);
        header.add(titles, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        tabs.setFont(new Font("SansSerif", Font.BOLD, 12));
        tabs.setBackground(MOONLIGHT);
        tabs.addTab("  Bán hàng  ", buildSaleTab());
        tabs.addTab("  Lịch sử hóa đơn  ", buildInvoiceTab());
        add(tabs, BorderLayout.CENTER);

        JPanel status = new JPanel(new BorderLayout());
        status.setBackground(OXFORD);
        status.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
        lblStatus.setForeground(FROST_BLUE);
        lblStatus.setFont(new Font("SansSerif", Font.BOLD, 11));
        JLabel right = new JLabel("Tồn kho bị trừ ngay khi thanh toán");
        right.setForeground(FROST_BLUE);
        right.setFont(new Font("SansSerif", Font.PLAIN, 11));
        status.add(lblStatus, BorderLayout.WEST);
        status.add(right, BorderLayout.EAST);
        add(status, BorderLayout.SOUTH);
    }

    // ---------------------------------------------------------------- sale

    private JPanel buildSaleTab() {
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(MOONLIGHT);
        root.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        // ----- Panel sản phẩm -----
        JPanel productPanel = new JPanel(new BorderLayout(0, 8));
        productPanel.setOpaque(false);

        JPanel productHead = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        productHead.setOpaque(false);
        JLabel lk = new JLabel("Kho bán:");
        lk.setFont(new Font("SansSerif", Font.BOLD, 12));
        lk.setForeground(OXFORD);
        cboKho.setPreferredSize(new Dimension(230, 30));
        cboKho.setFont(new Font("SansSerif", Font.PLAIN, 12));
        cboKho.addActionListener(e -> reloadProducts());
        JLabel ls = new JLabel("Tìm:");
        ls.setFont(new Font("SansSerif", Font.BOLD, 12));
        ls.setForeground(OXFORD);
        txtSearch.setFont(new Font("SansSerif", Font.PLAIN, 12));
        txtSearch.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        txtSearch.setToolTipText("Nhập mã hoặc tên sản phẩm, nhấn Enter để lọc");
        txtSearch.addActionListener(e -> reloadProducts());
        txtSearch.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override public void keyReleased(java.awt.event.KeyEvent e) {
                int k = e.getKeyCode();
                if (k == java.awt.event.KeyEvent.VK_ENTER || k == java.awt.event.KeyEvent.VK_UP
                        || k == java.awt.event.KeyEvent.VK_DOWN) return;
                reloadProducts();
            }
        });
        JButton btnFind = outlineBtn("Tìm");
        btnFind.addActionListener(e -> reloadProducts());

        productHead.add(lk);
        productHead.add(cboKho);
        productHead.add(ls);
        productHead.add(txtSearch);
        productHead.add(btnFind);

        categoryBar.setOpaque(false);
        JPanel northBox = new JPanel();
        northBox.setOpaque(false);
        northBox.setLayout(new BoxLayout(northBox, BoxLayout.Y_AXIS));
        productHead.setAlignmentX(LEFT_ALIGNMENT);
        categoryBar.setAlignmentX(LEFT_ALIGNMENT);
        northBox.add(productHead);
        northBox.add(Box.createVerticalStrut(6));
        northBox.add(categoryBar);
        productPanel.add(northBox, BorderLayout.NORTH);

        productGrid.setBackground(MOONLIGHT);
        productGrid.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        JScrollPane sp = new JScrollPane(productGrid);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setViewportBorder(null);
        sp.getViewport().setBackground(MOONLIGHT);
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        JPanel pcard = roundedPanel(MOONLIGHT, LINE);
        pcard.setLayout(new BorderLayout());
        pcard.add(sp, BorderLayout.CENTER);
        productPanel.add(pcard, BorderLayout.CENTER);

        JPanel productFoot = new JPanel(new BorderLayout(8, 0));
        productFoot.setOpaque(false);
        JLabel hint = new JLabel("Bấm thẻ sản phẩm để xem chi tiết · thêm vào giỏ ngay trong màn chi tiết · tồn kho theo kho đang chọn");
        hint.setFont(new Font("SansSerif", Font.PLAIN, 11));
        hint.setForeground(STEEL);
        lblProductCount.setFont(new Font("SansSerif", Font.BOLD, 11));
        lblProductCount.setForeground(STEEL);
        lblProductCount.setHorizontalAlignment(SwingConstants.RIGHT);
        productFoot.add(hint, BorderLayout.WEST);
        productFoot.add(lblProductCount, BorderLayout.EAST);
        productPanel.add(productFoot, BorderLayout.SOUTH);

        // ----- Panel giỏ hàng -----
        JPanel cartPanel = new JPanel(new BorderLayout(0, 8));
        cartPanel.setOpaque(false);

        JPanel cartHead = new JPanel(new BorderLayout());
        cartHead.setOpaque(false);
        JLabel lc = new JLabel("GIỎ HÀNG");
        lc.setFont(new Font("SansSerif", Font.BOLD, 13));
        lc.setForeground(OXFORD);
        lblCartCount.setFont(new Font("SansSerif", Font.BOLD, 11));
        lblCartCount.setForeground(STEEL);
        lblCartCount.setHorizontalAlignment(SwingConstants.RIGHT);
        cartHead.add(lc, BorderLayout.WEST);
        cartHead.add(lblCartCount, BorderLayout.EAST);
        cartPanel.add(cartHead, BorderLayout.NORTH);

        styleTable(cartTable);
        cartTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        cartTable.getColumnModel().getColumn(0).setPreferredWidth(58);
        cartTable.getColumnModel().getColumn(1).setPreferredWidth(140);
        cartTable.getColumnModel().getColumn(2).setPreferredWidth(88);
        cartTable.getColumnModel().getColumn(3).setPreferredWidth(44);
        cartTable.getColumnModel().getColumn(4).setPreferredWidth(104);
        cartTable.getColumnModel().getColumn(3).setCellEditor(new javax.swing.DefaultCellEditor(new JTextField()));
        JScrollPane csp = new JScrollPane(cartTable);
        csp.setBorder(BorderFactory.createEmptyBorder());
        csp.getViewport().setBackground(WHITE);
        JPanel ccard = roundedPanel(CARD, LINE);
        ccard.setLayout(new BorderLayout());
        ccard.add(csp, BorderLayout.CENTER);
        cartPanel.add(ccard, BorderLayout.CENTER);

        JPanel cartTools = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        cartTools.setOpaque(false);
        JButton btnAdd = primaryBtn("+ Thêm vào giỏ");
        btnAddToCart = btnAdd;
        JButton btnPlus = outlineBtn("SL +");
        JButton btnMinus = outlineBtn("SL −");
        JButton btnRemove = dangerBtn("Bỏ dòng");
        JButton btnClear = outlineBtn("Xóa giỏ");
        btnAdd.setEnabled(false);
        btnAdd.addActionListener(e -> addSelectedToCart(1));
        btnPlus.addActionListener(e -> changeQty(1));
        btnMinus.addActionListener(e -> changeQty(-1));
        btnRemove.addActionListener(e -> removeSelectedCartRow());
        btnClear.addActionListener(e -> clearCart());
        cartTools.add(btnAdd);
        cartTools.add(btnPlus);
        cartTools.add(btnMinus);
        cartTools.add(btnRemove);
        cartTools.add(btnClear);
        cartPanel.add(cartTools, BorderLayout.SOUTH);

        // ----- Thanh toán -----
        JPanel pay = new JPanel(new BorderLayout(12, 0));
        pay.setBackground(CARD);
        pay.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, LINE),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));

        JPanel customer = new JPanel(new GridLayout(2, 4, 8, 6));
        customer.setOpaque(false);
        customer.add(label("Khách hàng:"));
        customer.add(txtTenKH);
        customer.add(label("Số điện thoại:"));
        customer.add(txtSDT);
        customer.add(label("Giảm giá (%):"));
        customer.add(txtGiamGia);
        customer.add(label("Thanh toán:"));
        customer.add(cboPTTT);
        txtGiamGia.setHorizontalAlignment(SwingConstants.RIGHT);
        txtGiamGia.addActionListener(e -> recalcCart());
        txtGiamGia.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusLost(java.awt.event.FocusEvent e) { recalcCart(); }
        });
        pay.add(customer, BorderLayout.WEST);

        JPanel totals = new JPanel();
        totals.setOpaque(false);
        totals.setLayout(new BoxLayout(totals, BoxLayout.Y_AXIS));
        JPanel row1 = totalRow("Tạm tính:", lblTongTien, OXFORD, Font.PLAIN);
        JPanel row2 = totalRow("Giảm giá:", lblGiamTien, ROSE_LINE, Font.PLAIN);
        JPanel row3 = totalRow("THÀNH TIỀN:", lblThanhTien, OXFORD, Font.BOLD);
        totals.add(row1);
        totals.add(row2);
        totals.add(row3);
        pay.add(totals, BorderLayout.CENTER);

        JButton btnPay = primaryBtn("THANH TOÁN");
        btnPay.setBackground(GOLD);
        btnPay.setForeground(OXFORD);
        btnPay.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnPay.setPreferredSize(new Dimension(170, 52));
        btnPay.addActionListener(e -> pay());
        pay.add(btnPay, BorderLayout.EAST);

        // Cột trái có 2 màn: lưới thẻ ("grid") ⇄ chi tiết sản phẩm ("detail")
        saleCardsPanel.setOpaque(false);
        saleCardsPanel.add(productPanel, "grid");

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, saleCardsPanel, cartPanel);
        split.setResizeWeight(0.56);
        split.setDividerSize(8);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setOpaque(false);

        root.add(split, BorderLayout.CENTER);
        root.add(pay, BorderLayout.SOUTH);
        return root;
    }

    private JPanel totalRow(String caption, JLabel value, Color valueColor, int style) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setOpaque(false);
        JLabel l = new JLabel(caption);
        l.setFont(new Font("SansSerif", Font.PLAIN, 12));
        l.setForeground(STEEL);
        value.setFont(new Font("SansSerif", style, 14));
        value.setForeground(valueColor);
        value.setHorizontalAlignment(SwingConstants.RIGHT);
        p.add(l, BorderLayout.WEST);
        p.add(value, BorderLayout.EAST);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        return p;
    }

    private JLabel label(String t) {
        JLabel l = new JLabel(t);
        l.setFont(new Font("SansSerif", Font.BOLD, 12));
        l.setForeground(OXFORD);
        return l;
    }

    // ------------------------------------------------------------- invoice

    private JPanel buildInvoiceTab() {
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(MOONLIGHT);
        root.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JPanel toolbar = new JPanel();
        toolbar.setOpaque(false);
        toolbar.setLayout(new BoxLayout(toolbar, BoxLayout.Y_AXIS));

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        row1.setOpaque(false);
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        row2.setOpaque(false);

        JLabel ls = new JLabel("Tìm hóa đơn:");
        ls.setFont(new Font("SansSerif", Font.BOLD, 12));
        ls.setForeground(OXFORD);
        txtInvoiceSearch.setFont(new Font("SansSerif", Font.PLAIN, 12));
        txtInvoiceSearch.setPreferredSize(new Dimension(260, 30));
        txtInvoiceSearch.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        txtInvoiceSearch.setToolTipText("Nhập mã HĐ / tên khách hàng / số điện thoại (có gợi ý)");
        txtInvoiceSearch.addActionListener(e -> { hideSuggest(); loadInvoices(); });
        setupInvoiceSuggestion();

        // Bộ lọc ngày / tháng / năm
        initDateFilterCombos();
        JLabel ld = labelSmall("Ngày:"); JLabel lm = labelSmall("Tháng:"); JLabel ly = labelSmall("Năm:");
        styleFilterCombo(cboFilterNgay, 84);
        styleFilterCombo(cboFilterThang, 84);
        styleFilterCombo(cboFilterNam, 96);
        cboFilterNgay.addActionListener(e -> loadInvoices());
        cboFilterThang.addActionListener(e -> loadInvoices());
        cboFilterNam.addActionListener(e -> loadInvoices());

        JButton btnFind = outlineBtn("Tìm");
        btnFind.addActionListener(e -> loadInvoices());
        JButton btnPrint = primaryBtn("In hóa đơn");
        btnPrint.addActionListener(e -> printSelectedInvoice());
        JButton btnReload = outlineBtn("Làm mới");
        btnReload.addActionListener(e -> { resetInvoiceFilters(); loadInvoices(); });

        row1.add(ls);
        row1.add(txtInvoiceSearch);
        row1.add(btnFind);
        row1.add(btnReload);
        row1.add(btnPrint);

        row2.add(labelSmall("Lọc theo ngày:"));
        row2.add(ld); row2.add(cboFilterNgay);
        row2.add(lm); row2.add(cboFilterThang);
        row2.add(ly); row2.add(cboFilterNam);

        toolbar.add(row1);
        toolbar.add(row2);
        root.add(toolbar, BorderLayout.NORTH);

        styleTable(invoiceTable);
        invoiceTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        invoiceTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadSelectedInvoiceDetail();
        });
        JScrollPane isp = new JScrollPane(invoiceTable);
        isp.setBorder(BorderFactory.createEmptyBorder());
        isp.getViewport().setBackground(WHITE);
        JPanel icard = roundedPanel(CARD, LINE);
        icard.setLayout(new BorderLayout());
        icard.add(isp, BorderLayout.CENTER);

        styleTable(detailTable);
        JScrollPane dsp = new JScrollPane(detailTable);
        dsp.setBorder(BorderFactory.createEmptyBorder());
        dsp.getViewport().setBackground(WHITE);
        JPanel dcard = roundedPanel(CARD, LINE);
        dcard.setLayout(new BorderLayout());
        JLabel dl = new JLabel("  Chi tiết hóa đơn đang chọn");
        dl.setFont(new Font("SansSerif", Font.BOLD, 12));
        dl.setForeground(OXFORD);
        dl.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        dcard.add(dl, BorderLayout.NORTH);
        dcard.add(dsp, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, icard, dcard);
        split.setResizeWeight(0.55);
        split.setDividerSize(8);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setOpaque(false);
        root.add(split, BorderLayout.CENTER);
        return root;
    }

    // =====================================================================
    // Dữ liệu
    // =====================================================================

    private void loadKho() {
        String keep = null;
        KhoItem cur = (KhoItem) cboKho.getSelectedItem();
        if (cur != null) keep = cur.ma;
        cboKho.removeAllItems();
        try (Connection con = ClassChuoiKetNoi.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT MaKho, TenKho FROM dbo.Kho ORDER BY TenKho")) {
            while (rs.next()) {
                cboKho.addItem(new KhoItem(safe(rs.getString("MaKho")), safe(rs.getString("TenKho"))));
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Không tải được danh sách kho: " + ex.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
        if (keep != null) {
            for (int i = 0; i < cboKho.getItemCount(); i++) {
                if (keep.equals(cboKho.getItemAt(i).ma)) { cboKho.setSelectedIndex(i); break; }
            }
        }
        if (cboKho.getItemCount() == 0) {
            lblStatus.setText("Chưa có kho nào trong CSDL — hãy tạo kho trước khi bán hàng");
        }
    }

    private void reloadProducts() {
        products.clear();
        cards.clear();
        productGrid.removeAll();
        selectedProduct = null;
        KhoItem k = (KhoItem) cboKho.getSelectedItem();
        String kw = txtSearch.getText() == null ? "" : txtSearch.getText().trim();
        int dm = (filterDanhMuc == null) ? -1 : filterDanhMuc;
        String sql = "SELECT SP.MaSP, SP.TenSP, SP.Gia, SP.MaDanhMuc, SP.MaTH, SP.HinhAnh, "
                + "ISNULL(T.SoLuongTon,0) AS Ton "
                + "FROM dbo.SanPham SP "
                + "LEFT JOIN dbo.TonKho T ON T.MaSP = SP.MaSP AND T.MaKho = ? "
                + "WHERE (? = '' OR SP.MaSP LIKE ? OR SP.TenSP LIKE ?) "
                + "AND (? = -1 OR SP.MaDanhMuc = ?) "
                + "ORDER BY SP.TenSP";
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, k == null ? "" : k.ma);
            ps.setString(2, kw);
            ps.setString(3, "%" + kw + "%");
            ps.setString(4, "%" + kw + "%");
            ps.setInt(5, dm);
            ps.setInt(6, dm);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal gia = rs.getBigDecimal("Gia");
                    int maDm = rs.getInt("MaDanhMuc");
                    Product p = new Product(safe(rs.getString("MaSP")), safe(rs.getString("TenSP")),
                            gia == null ? BigDecimal.ZERO : gia, rs.getInt("Ton"),
                            Integer.valueOf(maDm),
                            safe(rs.getString("MaTH")), safe(rs.getString("HinhAnh")));
                    products.add(p);
                    ProductCard card = new ProductCard(p);
                    cards.add(card);
                    productGrid.add(card);
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Không tải được sản phẩm: " + ex.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
        if (products.isEmpty()) {
            JLabel empty = new JLabel("Không tìm thấy sản phẩm phù hợp ở kho này.");
            empty.setFont(new Font("SansSerif", Font.PLAIN, 13));
            empty.setForeground(STEEL);
            empty.setBorder(BorderFactory.createEmptyBorder(26, 14, 0, 0));
            productGrid.add(empty);
        }
        rebuildCategoryChips();
        updateAddButtonState();
        lblProductCount.setText(products.size() + " sản phẩm");
        lblStatus.setText(products.size() + " sản phẩm · kho: " + (k == null ? "—" : k.ten));
        productGrid.revalidate();
        productGrid.repaint();
        showProductGrid();
    }

    // =====================================================================
    // Lưới thẻ sản phẩm + lọc danh mục
    // =====================================================================

    /** Tên hiển thị của danh mục ({@code dbo.SanPham.MaDanhMuc}). */
    private static String danhMucName(Integer dm) {
        if (dm == null) return "Tất cả";
        switch (dm) {
            case 1: return "Laptop";
            case 2: return "Điện thoại";
            case 3: return "Phụ kiện";
            default: return "Danh mục " + dm;
        }
    }

    /** Icon minh hoạ theo danh mục (dùng khi sản phẩm chưa có ảnh). */
    private static javax.swing.Icon danhMucIcon(int dm, int px, Color color) {
        switch (dm) {
            case 1: return AppIcons.laptop(px, color);
            case 2: return AppIcons.phone(px, color);
            case 3: return AppIcons.headphones(px, color);
            default: return AppIcons.boxes(px, color);
        }
    }

    /** Dựng lại hàng chip lọc danh mục (Tất cả + các danh mục có trong dbo.SanPham). */
    private void rebuildCategoryChips() {
        if (!chipsBuilt) {
            try (Connection con = ClassChuoiKetNoi.getConnection();
                 Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT MaDanhMuc, COUNT(*) AS SoSP FROM dbo.SanPham "
                       + "WHERE MaDanhMuc IS NOT NULL GROUP BY MaDanhMuc ORDER BY MaDanhMuc")) {
                while (rs.next()) {
                    int dm = rs.getInt(1);
                    danhMucs.add(dm);
                    danhMucCount.put(dm, rs.getInt(2));
                }
            } catch (SQLException ignored) { }
            chipsBuilt = true;
        }
        categoryBar.removeAll();
        categoryBar.add(categoryChip("Tất cả", null, totalProductCount()));
        for (Integer dmItem : danhMucs) {
            Integer cnt = danhMucCount.get(dmItem);
            categoryBar.add(categoryChip(danhMucName(dmItem), dmItem, cnt == null ? 0 : cnt));
        }
        categoryBar.revalidate();
        categoryBar.repaint();
    }

    /** Tổng số sản phẩm trong toàn bộ danh mục (đếm 1 lần từ DB). */
    private int totalProductCount() {
        int sum = 0;
        for (Integer c : danhMucCount.values()) sum += (c == null ? 0 : c);
        return sum;
    }

    /** Một chip lọc danh mục. */
    private JButton categoryChip(String text, Integer dm, int count) {
        boolean active = (dm == null && filterDanhMuc == null)
                || (dm != null && dm.equals(filterDanhMuc));
        String caption = (dm == null || count <= 0) ? text : text + " (" + count + ")";
        JButton b = new JButton(caption);
        b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(active ? STORM : LINE),
                BorderFactory.createEmptyBorder(6, 14, 6, 14)));
        b.setBackground(active ? STORM : CARD);
        b.setForeground(active ? MOONLIGHT : STEEL);
        b.setContentAreaFilled(true);
        b.setOpaque(true);
        b.setToolTipText(dm == null ? "Hiện tất cả sản phẩm" : "Chỉ hiện nhóm " + danhMucName(dm));
        b.addActionListener(e -> {
            if (dm == null ? filterDanhMuc == null : dm.equals(filterDanhMuc)) return;
            filterDanhMuc = dm;
            reloadProducts();
        });
        return b;
    }

    /** Chọn một sản phẩm trên lưới (đổi viền thẻ + bật nút thêm). */
    private void selectProduct(Product p) {
        selectedProduct = p;
        for (ProductCard c : cards) c.repaint();
        updateAddButtonState();
    }

    private void updateAddButtonState() {
        if (btnAddToCart != null) {
            boolean ok = selectedProduct != null && selectedProduct.ton > 0;
            btnAddToCart.setEnabled(ok);
            btnAddToCart.setToolTipText(selectedProduct == null
                    ? "Bấm vào một thẻ sản phẩm để chọn"
                    : (selectedProduct.ton > 0 ? null : "Sản phẩm đã hết hàng ở kho này"));
        }
    }

    /** Ảnh thu nhỏ của sản phẩm — đọc từ {@code dbo.SanPham.HinhAnh} nếu file tồn tại. */
    private Image thumbOf(Product p) {
        String raw = p.hinhAnh == null ? "" : p.hinhAnh.trim();
        if (raw.isEmpty()) return null;
        if (thumbCache.containsKey(raw)) return thumbCache.get(raw);
        Image found = EMPTY_THUMB;
        for (File f : imageCandidates(raw)) {
            if (f != null && f.isFile()) {
                try {
                    BufferedImage img = ImageIO.read(f);
                    if (img != null) { found = img; }
                } catch (Exception ignored) { }
                if (found != EMPTY_THUMB) break;
            }
        }
        thumbCache.put(raw, found);
        return found == EMPTY_THUMB ? null : found;
    }

    /** Các vị trí có thể chứa file ảnh ứng với giá trị {@code HinhAnh}. */
    private static List<File> imageCandidates(String raw) {
        List<File> out = new ArrayList<>(4);
        File direct = new File(raw);
        out.add(direct);
        String rel = raw.startsWith("/") || raw.startsWith("\\") ? raw.substring(1) : raw;
        out.add(new File(System.getProperty("user.dir", "."), rel));
        out.add(new File("C:/JavaProjectKnnn", rel));
        out.add(new File("C:/JavaProjectKnnn/images", new File(rel).getName()));
        return out;
    }

    // =====================================================================
    // Chi tiết sản phẩm (màn lồng trong tab Bán hàng)
    // =====================================================================

    /** Quay lại lưới thẻ sản phẩm. */
    private void showProductGrid() {
        if (saleCardsPanel.getComponentCount() == 0) {
            return;
        }
        saleCards.show(saleCardsPanel, "grid");
    }

    /** Mở màn chi tiết của {@code p} — thay chỗ lưới thẻ, giỏ hàng bên phải vẫn hiển thị. */
    private void showProductDetail(Product p) {
        JPanel detail = buildProductDetail(p);
        if (productDetailCard != null) {
            saleCardsPanel.remove(productDetailCard);
        }
        productDetailCard = detail;
        saleCardsPanel.add(detail, "detail");
        saleCards.show(saleCardsPanel, "detail");
        saleCardsPanel.revalidate();
        saleCardsPanel.repaint();
    }

    private JPanel buildProductDetail(Product p) {
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(MOONLIGHT);
        root.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        // ----- Đầu trang -----
        JPanel head = new JPanel(new BorderLayout(10, 0));
        head.setOpaque(false);
        JButton back = outlineBtn("← Danh sách");
        back.setToolTipText("Quay lại lưới sản phẩm");
        back.addActionListener(e -> showProductGrid());

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel cap = new JLabel("CHI TIẾT SẢN PHẨM");
        cap.setFont(new Font("SansSerif", Font.BOLD, 17));
        cap.setForeground(OXFORD);
        cap.setAlignmentX(LEFT_ALIGNMENT);
        JLabel name = new JLabel(cut(p.tenSP, 70));
        name.setFont(new Font("SansSerif", Font.BOLD, 12));
        name.setForeground(STEEL);
        name.setAlignmentX(LEFT_ALIGNMENT);
        titles.add(cap);
        titles.add(Box.createVerticalStrut(2));
        titles.add(name);

        JPanel headLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        headLeft.setOpaque(false);
        headLeft.add(back);
        headLeft.add(titles);

        JLabel code = new JLabel("  " + p.maSP + "  ");
        code.setOpaque(true);
        code.setBackground(STORM);
        code.setForeground(MOONLIGHT);
        code.setFont(new Font("SansSerif", Font.BOLD, 12));
        code.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        head.add(headLeft, BorderLayout.WEST);
        head.add(code, BorderLayout.EAST);
        root.add(head, BorderLayout.NORTH);

        // ----- Ảnh + nhãn tồn -----
        JPanel imgCard = roundedPanel(CARD, LINE);
        imgCard.setLayout(new BorderLayout(0, 8));
        imgCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        imgCard.setPreferredSize(new Dimension(250, 292));
        imgCard.add(new ProductThumb(p, 228, 210), BorderLayout.CENTER);
        JPanel imgFoot = new JPanel(new BorderLayout(6, 0));
        imgFoot.setOpaque(false);
        JLabel stock = new JLabel("Tồn kho: " + p.ton);
        stock.setFont(new Font("SansSerif", Font.BOLD, 13));
        stock.setForeground(p.ton > 0 ? OXFORD : ROSE_LINE);
        JLabel dm = new JLabel(danhMucName(p.maDanhMuc));
        dm.setFont(new Font("SansSerif", Font.PLAIN, 11));
        dm.setForeground(STEEL);
        imgFoot.add(stock, BorderLayout.WEST);
        imgFoot.add(dm, BorderLayout.EAST);
        imgCard.add(imgFoot, BorderLayout.SOUTH);

        // ----- Bảng thông tin -----
        JPanel infoCard = roundedPanel(CARD, LINE);
        infoCard.setLayout(new BorderLayout(0, 10));
        infoCard.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JPanel rows = new JPanel(new GridLayout(0, 4, 8, 8));
        rows.setOpaque(false);
        for (String[] kv : productInfoRows(p)) {
            rows.add(infoLabel(kv[0]));
            rows.add(infoValue(kv[1], kv.length > 2 && "price".equals(kv[2])));
        }
        infoCard.add(rows, BorderLayout.NORTH);

        // ----- ChiTietSanPham -----
        JPanel specBox = new JPanel(new BorderLayout(0, 6));
        specBox.setOpaque(false);
        JLabel specCap = new JLabel("THÔNG TIN CHI TIẾT (dbo.ChiTietSanPham)");
        specCap.setFont(new Font("SansSerif", Font.BOLD, 12));
        specCap.setForeground(OXFORD);
        specBox.add(specCap, BorderLayout.NORTH);

        DefaultTableModel specModel = new DefaultTableModel(
                new String[]{"Mã CTSP", "Tên mô tả", "Mô tả"}, 0) {
            private static final long serialVersionUID = 1L;
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        loadProductSpecs(p.maSP, specModel);
        JTable specTable = new JTable(specModel);
        styleTable(specTable);
        specTable.getColumnModel().getColumn(0).setPreferredWidth(96);
        specTable.getColumnModel().getColumn(1).setPreferredWidth(170);
        specTable.getColumnModel().getColumn(2).setPreferredWidth(420);
        JScrollPane specSp = new JScrollPane(specTable);
        specSp.setBorder(BorderFactory.createEmptyBorder());
        specSp.getViewport().setBackground(WHITE);
        specBox.add(specSp, BorderLayout.CENTER);
        if (specModel.getRowCount() == 0) {
            JLabel none = new JLabel("Sản phẩm chưa có dòng nào trong dbo.ChiTietSanPham.");
            none.setFont(new Font("SansSerif", Font.ITALIC, 11));
            none.setForeground(STEEL);
            specBox.add(none, BorderLayout.SOUTH);
        }
        infoCard.add(specBox, BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(12, 0));
        center.setOpaque(false);
        center.add(imgCard, BorderLayout.WEST);
        center.add(infoCard, BorderLayout.CENTER);

        JScrollPane sc = new JScrollPane(center);
        sc.setBorder(BorderFactory.createEmptyBorder());
        sc.setOpaque(false);
        sc.getViewport().setOpaque(false);
        sc.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sc.getVerticalScrollBar().setUnitIncrement(16);
        root.add(sc, BorderLayout.CENTER);

        // ----- Thanh thao tác -----
        JPanel bar = new JPanel(new BorderLayout(10, 0));
        bar.setBackground(CARD);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, LINE),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));

        JPanel qtyBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        qtyBox.setOpaque(false);
        JLabel ql = new JLabel("Số lượng:");
        ql.setFont(new Font("SansSerif", Font.BOLD, 12));
        ql.setForeground(OXFORD);
        detailQty = 1;
        JLabel qtyValue = new JLabel("1", SwingConstants.CENTER);
        qtyValue.setFont(new Font("SansSerif", Font.BOLD, 15));
        qtyValue.setForeground(OXFORD);
        qtyValue.setOpaque(true);
        qtyValue.setBackground(WHITE);
        qtyValue.setBorder(BorderFactory.createLineBorder(LINE));
        qtyValue.setPreferredSize(new Dimension(46, 32));
        JButton minus = stepBtn("−");
        JButton plus = stepBtn("+");
        minus.setEnabled(p.ton > 0);
        plus.setEnabled(p.ton > 0);
        minus.addActionListener(e -> {
            detailQty = Math.max(1, detailQty - 1);
            qtyValue.setText(String.valueOf(detailQty));
        });
        plus.addActionListener(e -> {
            if (p.ton <= 0) {
                return;
            }
            detailQty = Math.min(p.ton, detailQty + 1);
            qtyValue.setText(String.valueOf(detailQty));
        });
        qtyBox.add(ql);
        qtyBox.add(minus);
        qtyBox.add(qtyValue);
        qtyBox.add(plus);

        JLabel msg = new JLabel(p.ton > 0
                ? "Còn " + p.ton + " sản phẩm ở kho đang chọn"
                : "Sản phẩm đã hết hàng ở kho này");
        msg.setFont(new Font("SansSerif", Font.PLAIN, 12));
        msg.setForeground(p.ton > 0 ? STEEL : ROSE_LINE);
        msg.setHorizontalAlignment(SwingConstants.CENTER);

        JButton add = primaryBtn("+ Thêm vào giỏ");
        add.setPreferredSize(new Dimension(168, 40));
        add.setEnabled(p.ton > 0);
        add.addActionListener(e -> {
            if (p.ton <= 0) {
                return;
            }
            addSelectedToCart(detailQty);
            msg.setForeground(STEEL);
            msg.setText("Đã thêm " + detailQty + " × " + cut(p.tenSP, 30) + " vào giỏ hàng.");
            lblStatus.setText("Đã thêm vào giỏ: " + p.tenSP + " × " + detailQty);
        });

        bar.add(qtyBox, BorderLayout.WEST);
        bar.add(msg, BorderLayout.CENTER);
        bar.add(add, BorderLayout.EAST);
        root.add(bar, BorderLayout.SOUTH);

        return root;
    }

    /** Nhãn (cột trái) của bảng thông tin. */
    private JLabel infoLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", Font.PLAIN, 11));
        l.setForeground(STEEL);
        return l;
    }

    /** Giá trị (cột phải) của bảng thông tin; {@code highlight} = giá tiền. */
    private JLabel infoValue(String text, boolean highlight) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", Font.BOLD, 12));
        l.setForeground(highlight ? ROSE_LINE : OXFORD);
        l.setToolTipText(text);
        return l;
    }

    /** Nút − / + trong thanh số lượng. */
    private JButton stepBtn(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("SansSerif", Font.BOLD, 14));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBackground(WHITE);
        b.setForeground(OXFORD);
        b.setBorder(BorderFactory.createLineBorder(LINE));
        b.setPreferredSize(new Dimension(34, 32));
        return b;
    }

    /** Đọc toàn bộ thông tin sản phẩm (kèm danh mục, thương hiệu, tồn kho) cho màn chi tiết. */
    private java.util.List<String[]> productInfoRows(Product p) {
        java.util.List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Mã sản phẩm", p.maSP});
        KhoItem k = (KhoItem) cboKho.getSelectedItem();
        String sql = "SELECT SP.Gia, SP.GiaNhap, SP.GiamGia, SP.BaoHanh, SP.TinhTrang, SP.TrangThai, "
                + "SP.SoLuong, SP.MaGG, SP.HinhAnh, SP.NgayTao, SP.NgaySua, SP.NguoiTao, SP.NguoiSua, "
                + "ISNULL(DM.TenDanhMuc,'') AS TenDanhMuc, ISNULL(TH.TenTH,'') AS TenTH, "
                + "ISNULL(TK.SoLuongTon,0) AS TonKho "
                + "FROM dbo.SanPham SP "
                + "LEFT JOIN dbo.DanhMuc DM ON DM.MaDanhMuc = SP.MaDanhMuc "
                + "LEFT JOIN dbo.ThuongHieu TH ON TH.MaTH = SP.MaTH "
                + "LEFT JOIN dbo.TonKho TK ON TK.MaSP = SP.MaSP AND TK.MaKho = ? "
                + "WHERE SP.MaSP = ?";
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, k == null ? "" : k.ma);
            ps.setString(2, p.maSP);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal gia = rs.getBigDecimal("Gia");
                    if (gia == null) {
                        gia = BigDecimal.ZERO;
                    }
                    BigDecimal giaNhap = rs.getBigDecimal("GiaNhap");
                    double giam = rs.getDouble("GiamGia");
                    boolean coGiam = !rs.wasNull() && giam > 0;
                    BigDecimal sauGiam = coGiam
                            ? gia.multiply(BigDecimal.valueOf(100 - giam))
                                    .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                            : gia;
                    int bh = rs.getInt("BaoHanh");
                    boolean coBH = !rs.wasNull();

                    rows.add(new String[]{"Danh mục", orDash(rs.getString("TenDanhMuc"))});
                    rows.add(new String[]{"Thương hiệu", orDash(rs.getString("TenTH"))});
                    rows.add(new String[]{"Giá bán", money(gia) + " đ", "price"});
                    rows.add(new String[]{"Giảm giá", coGiam ? trimNum(giam) + "%" : "—"});
                    rows.add(new String[]{"Giá sau giảm", money(sauGiam) + " đ", "price"});
                    rows.add(new String[]{"Giá nhập", giaNhap == null ? "—" : money(giaNhap) + " đ"});
                    rows.add(new String[]{"Bảo hành", coBH ? bh + " tháng" : "—"});
                    rows.add(new String[]{"Tình trạng", orDash(rs.getString("TinhTrang"))});
                    rows.add(new String[]{"Trạng thái", orDash(rs.getString("TrangThai"))});
                    rows.add(new String[]{"Tồn kho" + (k == null ? "" : " (" + k.ma + ")"),
                            String.valueOf(rs.getInt("TonKho"))});
                    rows.add(new String[]{"Tổng số lượng", String.valueOf(rs.getInt("SoLuong"))});
                    rows.add(new String[]{"Mã giảm giá", orDash(rs.getString("MaGG"))});
                    rows.add(new String[]{"Ngày tạo", orDash(fmt(rs.getTimestamp("NgayTao")))});
                    rows.add(new String[]{"Người tạo", orDash(rs.getString("NguoiTao"))});
                    rows.add(new String[]{"Ngày sửa", orDash(fmt(rs.getTimestamp("NgaySua")))});
                    rows.add(new String[]{"Người sửa", orDash(rs.getString("NguoiSua"))});
                    rows.add(new String[]{"Hình ảnh", orDash(rs.getString("HinhAnh"))});
                }
            }
        } catch (SQLException ex) {
            rows.add(new String[]{"Lỗi đọc dữ liệu", ex.getMessage()});
        }
        return rows;
    }

    /** Nạp các dòng {@code dbo.ChiTietSanPham} của sản phẩm. */
    private void loadProductSpecs(String maSP, DefaultTableModel model) {
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT MaCTSP, TenMoTa, MoTa FROM dbo.ChiTietSanPham "
                     + "WHERE MaSP = ? ORDER BY MaCTSP")) {
            ps.setString(1, maSP);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{
                            safe(rs.getString("MaCTSP")),
                            orDash(rs.getString("TenMoTa")),
                            orDash(rs.getString("MoTa"))});
                }
            }
        } catch (SQLException ignored) { }
    }

    /** 10.0 → "10", 7.5 → "7.5". */
    private static String trimNum(double v) {
        if (v == Math.rint(v)) {
            return String.valueOf((long) v);
        }
        return String.format(java.util.Locale.US, "%.1f", v);
    }

    private void addSelectedToCart(int qty) {
        Product p = selectedProduct;
        if (p == null) {
            JOptionPane.showMessageDialog(this, "Bấm vào một thẻ sản phẩm để chọn trước.");
            return;
        }
        if (p.ton <= 0) {
            JOptionPane.showMessageDialog(this, "Sản phẩm \"" + p.tenSP + "\" đã hết hàng ở kho này.",
                    "Hết hàng", JOptionPane.WARNING_MESSAGE);
            return;
        }
        for (CartItem it : cart) {
            if (it.maSP.equals(p.maSP)) {
                if (it.soLuong + qty > it.ton) {
                    JOptionPane.showMessageDialog(this, "Chỉ còn " + it.ton + " sản phẩm trong kho.");
                    return;
                }
                it.soLuong += qty;
                refreshCart();
                return;
            }
        }
        cart.add(new CartItem(p.maSP, p.tenSP, p.gia, Math.min(qty, p.ton), p.ton));
        refreshCart();
        lblStatus.setText("Đã thêm: " + p.tenSP);
    }

    private void changeQty(int delta) {
        int row = cartTable.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Chọn một dòng trong giỏ hàng."); return; }
        CartItem it = cart.get(row);
        int next = it.soLuong + delta;
        if (next <= 0) { cart.remove(row); refreshCart(); return; }
        if (next > it.ton) {
            JOptionPane.showMessageDialog(this, "Chỉ còn " + it.ton + " sản phẩm trong kho.");
            return;
        }
        it.soLuong = next;
        refreshCart();
        cartTable.setRowSelectionInterval(row, row);
    }

    private void removeSelectedCartRow() {
        int row = cartTable.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Chọn một dòng trong giỏ hàng."); return; }
        cart.remove(row);
        refreshCart();
    }

    private void clearCart() {
        if (cart.isEmpty()) return;
        if (JOptionPane.showConfirmDialog(this, "Xóa toàn bộ giỏ hàng?", "Xác nhận",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        cart.clear();
        refreshCart();
    }

    private void refreshCart() {
        cartModel.setRowCount(0);
        for (CartItem it : cart) {
            cartModel.addRow(new Object[]{it.maSP, it.tenSP, money(it.donGia) + " đ",
                    it.soLuong, money(it.thanhTien()) + " đ"});
        }
        recalcCart();
    }

    private void recalcCart() {
        BigDecimal tong = BigDecimal.ZERO;
        for (CartItem it : cart) tong = tong.add(it.thanhTien());
        BigDecimal pct = parsePercent(txtGiamGia.getText());
        BigDecimal giam = tong.multiply(pct).divide(new BigDecimal("100"), 0, RoundingMode.HALF_UP);
        BigDecimal thanhTien = tong.subtract(giam);
        lblTongTien.setText(money(tong) + " đ");
        lblGiamTien.setText(money(giam) + " đ");
        lblThanhTien.setText(money(thanhTien) + " đ");
        lblCartCount.setText(cart.size() + " mặt hàng");
    }

    private BigDecimal parsePercent(String raw) {
        try {
            BigDecimal v = new BigDecimal(raw.trim().isEmpty() ? "0" : raw.trim());
            if (v.signum() < 0) v = BigDecimal.ZERO;
            if (v.compareTo(new BigDecimal("100")) > 0) v = new BigDecimal("100");
            return v;
        } catch (NumberFormatException ex) {
            return BigDecimal.ZERO;
        }
    }

    // =====================================================================
    // Thanh toán
    // =====================================================================

    private void pay() {
        if (cart.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Giỏ hàng đang trống.", "Bán hàng", JOptionPane.WARNING_MESSAGE);
            return;
        }
        KhoItem k = (KhoItem) cboKho.getSelectedItem();
        if (k == null) {
            JOptionPane.showMessageDialog(this, "Chưa chọn kho bán.", "Bán hàng", JOptionPane.WARNING_MESSAGE);
            return;
        }
        BigDecimal tong = BigDecimal.ZERO;
        for (CartItem it : cart) tong = tong.add(it.thanhTien());
        BigDecimal pct = parsePercent(txtGiamGia.getText());
        BigDecimal giam = tong.multiply(pct).divide(new BigDecimal("100"), 0, RoundingMode.HALF_UP);
        BigDecimal thanhTien = tong.subtract(giam);

        String msg = "Xác nhận thanh toán " + cart.size() + " mặt hàng\n"
                + "Kho: " + k.ten + "\n"
                + "Tạm tính: " + money(tong) + " đ\n"
                + "Giảm giá: " + money(giam) + " đ\n"
                + "THÀNH TIỀN: " + money(thanhTien) + " đ";
        if (JOptionPane.showConfirmDialog(this, msg, "Xác nhận thanh toán",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;

        String tenKH = txtTenKH.getText().trim();
        String sdt = txtSDT.getText().trim();
        String pttt = String.valueOf(cboPTTT.getSelectedItem());

        Connection con = null;
        String maHD;
        try {
            con = ClassChuoiKetNoi.getConnection();
            con.setAutoCommit(false);

            // 1) Kiểm tra tồn kho (khóa dòng)
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT SoLuongTon FROM dbo.TonKho WITH (UPDLOCK, HOLDLOCK) WHERE MaKho = ? AND MaSP = ?")) {
                for (CartItem it : cart) {
                    ps.setString(1, k.ma);
                    ps.setString(2, it.maSP);
                    int stock = 0;
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) stock = rs.getInt(1);
                    }
                    if (stock < it.soLuong) {
                        throw new SQLException("Sản phẩm \"" + it.tenSP + "\" chỉ còn " + stock + " trong kho.");
                    }
                }
            }

            // 2) Sinh mã hóa đơn duy nhất
            maHD = nextMaHD(con);

            // 3) Ghi hóa đơn
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO dbo.HoaDon (MaHD, MaNV, MaKho, MaKH, TenKH, SoDienThoai, NgayTao, "
                    + "TongTien, GiamGia, ThanhTien, PhuongThucTT, TrangThai, GhiChu) "
                    + "VALUES (?, ?, ?, NULL, ?, ?, GETDATE(), ?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, maHD);
                ps.setString(2, maNV.isBlank() ? username : maNV);
                ps.setString(3, k.ma);
                ps.setString(4, tenKH.isEmpty() ? null : tenKH);
                ps.setString(5, sdt.isEmpty() ? null : sdt);
                ps.setBigDecimal(6, tong);
                ps.setBigDecimal(7, giam);
                ps.setBigDecimal(8, thanhTien);
                ps.setString(9, pttt);
                ps.setString(10, "Đã thanh toán");
                ps.setString(11, null);
                ps.executeUpdate();
            }

            // 4) Ghi chi tiết + trừ tồn kho
            try (PreparedStatement psCt = con.prepareStatement(
                    "INSERT INTO dbo.ChiTietHoaDon (MaHD, MaSP, SoLuong, DonGia, GiamGia, ThanhTien) "
                    + "VALUES (?, ?, ?, ?, ?, ?)");
                 PreparedStatement psTon = con.prepareStatement(
                    "UPDATE dbo.TonKho SET SoLuongTon = SoLuongTon - ? WHERE MaKho = ? AND MaSP = ? AND SoLuongTon >= ?")) {
                for (CartItem it : cart) {
                    psCt.setString(1, maHD);
                    psCt.setString(2, it.maSP);
                    psCt.setInt(3, it.soLuong);
                    psCt.setBigDecimal(4, it.donGia);
                    psCt.setDouble(5, 0);
                    psCt.setBigDecimal(6, it.thanhTien());
                    psCt.executeUpdate();

                    psTon.setInt(1, it.soLuong);
                    psTon.setString(2, k.ma);
                    psTon.setString(3, it.maSP);
                    psTon.setInt(4, it.soLuong);
                    if (psTon.executeUpdate() == 0) {
                        throw new SQLException("Không trừ được tồn kho cho \"" + it.tenSP + "\".");
                    }
                }
            }

            con.commit();
            lblStatus.setText("Đã thanh toán hóa đơn " + maHD);
        } catch (Exception ex) {
            if (con != null) {
                try { con.rollback(); } catch (SQLException ignored) { }
            }
            JOptionPane.showMessageDialog(this, "Thanh toán thất bại: " + ex.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        } finally {
            if (con != null) {
                try { con.setAutoCommit(true); con.close(); } catch (SQLException ignored) { }
            }
        }

        cart.clear();
        refreshCart();
        txtTenKH.setText("");
        txtSDT.setText("");
        txtGiamGia.setText("0");
        reloadProducts();
        loadInvoices();

        if (JOptionPane.showConfirmDialog(this, "Đã thanh toán hóa đơn " + maHD + ".\nIn hóa đơn ngay?",
                "Thanh toán thành công", JOptionPane.YES_NO_OPTION,
                JOptionPane.INFORMATION_MESSAGE) == JOptionPane.YES_OPTION) {
            printInvoice(maHD);
        }
    }

    private String nextMaHD(Connection con) throws SQLException {
        String stamp = new SimpleDateFormat("yyyyMMddHHmmss").format(new java.util.Date());
        java.util.Random rnd = new java.util.Random();
        for (int i = 0; i < 50; i++) {
            String ma = "HD" + stamp + String.format("%02d", rnd.nextInt(100));
            try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM dbo.HoaDon WHERE MaHD = ?")) {
                ps.setString(1, ma);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return ma;
                }
            }
        }
        return "HD" + System.currentTimeMillis();
    }

    // =====================================================================
    // Hóa đơn — danh sách / chi tiết / in
    // =====================================================================

    private void loadInvoices() {
        invoiceModel.setRowCount(0);
        detailModel.setRowCount(0);
        String kw = txtInvoiceSearch.getText().trim();
        Integer d = selectedFilterInt(cboFilterNgay);
        Integer m = selectedFilterInt(cboFilterThang);
        Integer y = selectedFilterInt(cboFilterNam);

        StringBuilder sql = new StringBuilder("SELECT MaHD, NgayTao, MaKho, MaNV, TenKH, SoDienThoai, TongTien, GiamGia, ThanhTien, "
                + "PhuongThucTT, TrangThai FROM dbo.HoaDon "
                + "WHERE (? = '' OR MaHD LIKE ? OR TenKH LIKE ? OR SoDienThoai LIKE ?) ");
        if (d != null) sql.append("AND DAY(NgayTao) = ? ");
        if (m != null) sql.append("AND MONTH(NgayTao) = ? ");
        if (y != null) sql.append("AND YEAR(NgayTao) = ? ");
        sql.append("ORDER BY NgayTao DESC");

        int n = 0;
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            int i = 1;
            ps.setString(i++, kw);
            ps.setString(i++, "%" + kw + "%");
            ps.setString(i++, "%" + kw + "%");
            ps.setString(i++, "%" + kw + "%");
            if (d != null) ps.setInt(i++, d);
            if (m != null) ps.setInt(i++, m);
            if (y != null) ps.setInt(i++, y);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    n++;
                    invoiceModel.addRow(new Object[]{
                            safe(rs.getString("MaHD")), fmt(rs.getTimestamp("NgayTao")),
                            safe(rs.getString("MaKho")), safe(rs.getString("MaNV")),
                            safe(rs.getString("TenKH")), safe(rs.getString("SoDienThoai")),
                            money(rs.getBigDecimal("TongTien")), money(rs.getBigDecimal("GiamGia")),
                            money(rs.getBigDecimal("ThanhTien")), safe(rs.getString("PhuongThucTT")),
                            safe(rs.getString("TrangThai"))
                    });
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Không tải được hóa đơn: " + ex.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
        lblStatus.setText(n + " hóa đơn" + describeInvoiceFilter(d, m, y, kw));
    }

    private void initDateFilterCombos() {
        if (cboFilterNgay.getItemCount() > 0) return;
        cboFilterNgay.addItem("Tất cả");
        for (int i = 1; i <= 31; i++) cboFilterNgay.addItem(String.valueOf(i));
        cboFilterThang.addItem("Tất cả");
        for (int i = 1; i <= 12; i++) cboFilterThang.addItem(String.valueOf(i));
        cboFilterNam.addItem("Tất cả");
        int curYear = java.time.LocalDate.now().getYear();
        for (int y = curYear - 5; y <= curYear + 1; y++) cboFilterNam.addItem(String.valueOf(y));
        cboFilterNam.setSelectedIndex(0); // Tất cả
    }

    private void resetInvoiceFilters() {
        suppressSuggest = true;
        txtInvoiceSearch.setText("");
        suppressSuggest = false;
        hideSuggest();
        if (cboFilterNgay.getItemCount() > 0) cboFilterNgay.setSelectedIndex(0);
        if (cboFilterThang.getItemCount() > 0) cboFilterThang.setSelectedIndex(0);
        if (cboFilterNam.getItemCount() > 0) cboFilterNam.setSelectedIndex(0);
    }

    private Integer selectedFilterInt(JComboBox<String> combo) {
        Object v = combo.getSelectedItem();
        if (v == null) return null;
        String s = String.valueOf(v).trim();
        if (s.isEmpty() || "Tất cả".equalsIgnoreCase(s)) return null;
        try { return Integer.parseInt(s); } catch (NumberFormatException ex) { return null; }
    }

    private String describeInvoiceFilter(Integer d, Integer m, Integer y, String kw) {
        StringBuilder sb = new StringBuilder();
        if (d != null || m != null || y != null) {
            sb.append(" (lọc: ");
            if (d != null) sb.append("ngày ").append(d);
            if (m != null) { if (d != null) sb.append("/"); sb.append("tháng ").append(m); }
            if (y != null) { if (d != null || m != null) sb.append("/"); sb.append("năm ").append(y); }
            sb.append(")");
        }
        if (kw != null && !kw.isBlank()) sb.append(" · từ khóa: \"").append(kw).append("\"");
        return sb.toString();
    }

    private JLabel labelSmall(String t) {
        JLabel l = new JLabel(t);
        l.setFont(new Font("SansSerif", Font.BOLD, 12));
        l.setForeground(OXFORD);
        return l;
    }

    private void styleFilterCombo(JComboBox<String> combo, int width) {
        combo.setFont(new Font("SansSerif", Font.PLAIN, 12));
        combo.setBackground(WHITE);
        combo.setPreferredSize(new Dimension(width, 30));
    }

    private void setupInvoiceSuggestion() {
        suggestList.setFont(new Font("SansSerif", Font.PLAIN, 12));
        suggestList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        suggestList.setBackground(WHITE);
        suggestList.setForeground(OXFORD);
        suggestList.setSelectionBackground(new Color(232, 238, 246));
        suggestList.setSelectionForeground(OXFORD);
        suggestList.setVisibleRowCount(8);
        suggestPopup.setBorder(BorderFactory.createLineBorder(LINE));
        suggestPopup.setFocusable(false);

        suggestList.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                applySuggestion();
            }
        });
        suggestList.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override public void keyPressed(java.awt.event.KeyEvent e) {
                if (e.getKeyCode() == java.awt.event.KeyEvent.VK_ENTER) {
                    applySuggestion();
                    e.consume();
                } else if (e.getKeyCode() == java.awt.event.KeyEvent.VK_ESCAPE) {
                    hideSuggest();
                }
            }
        });

        txtInvoiceSearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { showInvoiceSuggestions(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { showInvoiceSuggestions(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { showInvoiceSuggestions(); }
        });
        txtInvoiceSearch.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override public void keyPressed(java.awt.event.KeyEvent e) {
                if (e.getKeyCode() == java.awt.event.KeyEvent.VK_DOWN && suggestPopup.isVisible()) {
                    suggestList.requestFocusInWindow();
                    if (suggestList.getModel().getSize() > 0) suggestList.setSelectedIndex(0);
                } else if (e.getKeyCode() == java.awt.event.KeyEvent.VK_ESCAPE) {
                    hideSuggest();
                }
            }
        });
        txtInvoiceSearch.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusLost(java.awt.event.FocusEvent e) {
                // delay hide to allow click on suggestion
                javax.swing.Timer t = new javax.swing.Timer(150, ev -> {
                    if (!suggestList.isFocusOwner()) hideSuggest();
                });
                t.setRepeats(false);
                t.start();
            }
        });
    }

    private void applySuggestion() {
        String v = suggestList.getSelectedValue();
        if (v == null) return;
        suppressSuggest = true;
        txtInvoiceSearch.setText(v);
        suppressSuggest = false;
        hideSuggest();
        loadInvoices();
    }

    private void hideSuggest() {
        suggestPopup.setVisible(false);
    }

    private void showInvoiceSuggestions() {
        if (suppressSuggest) return;
        String kw = txtInvoiceSearch.getText().trim();
        if (kw.isEmpty()) { hideSuggest(); return; }

        List<String> items = new ArrayList<>();
        String sql = "SELECT TOP 10 val FROM ("
                + " SELECT MaHD AS val, MAX(NgayTao) AS d FROM dbo.HoaDon WHERE MaHD LIKE ? GROUP BY MaHD"
                + " UNION ALL"
                + " SELECT TenKH AS val, MAX(NgayTao) AS d FROM dbo.HoaDon WHERE TenKH LIKE ? AND TenKH IS NOT NULL AND LTRIM(RTRIM(TenKH)) <> '' GROUP BY TenKH"
                + " UNION ALL"
                + " SELECT SoDienThoai AS val, MAX(NgayTao) AS d FROM dbo.HoaDon WHERE SoDienThoai LIKE ? AND SoDienThoai IS NOT NULL AND LTRIM(RTRIM(SoDienThoai)) <> '' GROUP BY SoDienThoai"
                + ") t GROUP BY val ORDER BY MAX(d) DESC";
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            String like = "%" + kw + "%";
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String v = safe(rs.getString(1));
                    if (!v.isBlank()) items.add(v);
                }
            }
        } catch (SQLException ex) {
            // không làm phiền người dùng khi đang gõ gợi ý
            hideSuggest();
            return;
        }

        if (items.isEmpty()) { hideSuggest(); return; }
        // don't show popup if it's the only exact match already in field
        if (items.size() == 1 && items.get(0).equalsIgnoreCase(kw)) { hideSuggest(); return; }

        suggestModel.clear();
        for (String it : items) suggestModel.addElement(it);
        suggestList.setVisibleRowCount(Math.min(8, items.size()));

        suggestPopup.removeAll();
        JScrollPane sp = new JScrollPane(suggestList);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setPreferredSize(new Dimension(Math.max(260, txtInvoiceSearch.getWidth()), Math.min(220, items.size() * 28 + 4)));
        suggestPopup.add(sp);
        suggestPopup.pack();
        suggestPopup.setPopupSize(Math.max(260, txtInvoiceSearch.getWidth()), Math.min(220, items.size() * 28 + 6));
        if (txtInvoiceSearch.isShowing()) {
            suggestPopup.show(txtInvoiceSearch, 0, txtInvoiceSearch.getHeight());
            txtInvoiceSearch.requestFocusInWindow();
        }
    }

    private String selectedInvoiceMa() {
        int row = invoiceTable.getSelectedRow();
        if (row < 0) return null;
        return String.valueOf(invoiceModel.getValueAt(invoiceTable.convertRowIndexToModel(row), 0));
    }

    private void loadSelectedInvoiceDetail() {
        detailModel.setRowCount(0);
        String ma = selectedInvoiceMa();
        if (ma == null) return;
        String sql = "SELECT CT.MaSP, ISNULL(SP.TenSP,'') AS TenSP, CT.SoLuong, CT.DonGia, CT.GiamGia, CT.ThanhTien "
                + "FROM dbo.ChiTietHoaDon CT LEFT JOIN dbo.SanPham SP ON SP.MaSP = CT.MaSP "
                + "WHERE CT.MaHD = ? ORDER BY CT.MaCTHD";
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, ma);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    detailModel.addRow(new Object[]{
                            safe(rs.getString("MaSP")), safe(rs.getString("TenSP")), rs.getInt("SoLuong"),
                            money(rs.getBigDecimal("DonGia")), rs.getDouble("GiamGia"),
                            money(rs.getBigDecimal("ThanhTien"))
                    });
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Không tải được chi tiết hóa đơn: " + ex.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void printSelectedInvoice() {
        String ma = selectedInvoiceMa();
        if (ma == null) {
            JOptionPane.showMessageDialog(this, "Chọn một hóa đơn trong danh sách trước.");
            return;
        }
        printInvoice(ma);
    }

    /** In hóa đơn bằng hộp thoại in của Java (không cần thư viện ngoài). */
    private void printInvoice(String maHD) {
        String sqlHd = "SELECT MaHD, NgayTao, MaKho, MaNV, TenKH, SoDienThoai, TongTien, GiamGia, ThanhTien, "
                + "PhuongThucTT, TrangThai FROM dbo.HoaDon WHERE MaHD = ?";
        StringBuilder sb = new StringBuilder();
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement(sqlHd)) {
            ps.setString(1, maHD);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    JOptionPane.showMessageDialog(this, "Không tìm thấy hóa đơn " + maHD);
                    return;
                }
                sb.append("            HÓA ĐƠN BÁN HÀNG\n");
                sb.append("                  KNNN\n");
                sb.append("====================================================\n");
                sb.append("Mã hóa đơn : ").append(safe(rs.getString("MaHD"))).append("\n");
                sb.append("Ngày tạo   : ").append(fmt(rs.getTimestamp("NgayTao"))).append("\n");
                sb.append("Kho        : ").append(safe(rs.getString("MaKho"))).append("\n");
                sb.append("Nhân viên  : ").append(safe(rs.getString("MaNV"))).append("\n");
                sb.append("Khách hàng : ").append(orDash(safe(rs.getString("TenKH")))).append("\n");
                sb.append("Điện thoại : ").append(orDash(safe(rs.getString("SoDienThoai")))).append("\n");
                sb.append("----------------------------------------------------\n");
                sb.append(String.format("%-8s %-24s %5s %12s%n", "Mã SP", "Tên sản phẩm", "SL", "Thành tiền"));
                sb.append("----------------------------------------------------\n");

                BigDecimal tong = rs.getBigDecimal("TongTien");
                BigDecimal giam = rs.getBigDecimal("GiamGia");
                BigDecimal thanhTien = rs.getBigDecimal("ThanhTien");
                String pttt = safe(rs.getString("PhuongThucTT"));
                String trangThai = safe(rs.getString("TrangThai"));

                try (PreparedStatement psCt = con.prepareStatement(
                        "SELECT CT.MaSP, ISNULL(SP.TenSP,'') AS TenSP, CT.SoLuong, CT.ThanhTien "
                        + "FROM dbo.ChiTietHoaDon CT LEFT JOIN dbo.SanPham SP ON SP.MaSP = CT.MaSP "
                        + "WHERE CT.MaHD = ? ORDER BY CT.MaCTHD")) {
                    psCt.setString(1, maHD);
                    try (ResultSet rc = psCt.executeQuery()) {
                        while (rc.next()) {
                            sb.append(String.format("%-8s %-24s %5d %12s%n",
                                    safe(rc.getString("MaSP")), cut(safe(rc.getString("TenSP")), 24),
                                    rc.getInt("SoLuong"), money(rc.getBigDecimal("ThanhTien"))));
                        }
                    }
                }
                sb.append("----------------------------------------------------\n");
                sb.append(String.format("%-38s %12s%n", "Tạm tính:", money(tong)));
                sb.append(String.format("%-38s %12s%n", "Giảm giá:", money(giam)));
                sb.append(String.format("%-38s %12s%n", "THÀNH TIỀN:", money(thanhTien)));
                sb.append("----------------------------------------------------\n");
                sb.append("Thanh toán : ").append(orDash(pttt)).append("\n");
                sb.append("Trạng thái : ").append(orDash(trangThai)).append("\n");
                sb.append("====================================================\n");
                sb.append("        Cảm ơn quý khách — hẹn gặp lại!\n");
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Không đọc được hóa đơn: " + ex.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }

        JTextArea area = new JTextArea(sb.toString());
        area.setFont(new Font("Monospaced", Font.PLAIN, 11));
        area.setEditable(false);
        area.setBackground(WHITE);
        area.setForeground(OXFORD);
        JScrollPane sp = new JScrollPane(area);
        sp.setPreferredSize(new Dimension(520, 520));

        Object[] options = {"In", "Đóng"};
        int choice = JOptionPane.showOptionDialog(this, sp, "Xem trước hóa đơn " + maHD,
                JOptionPane.YES_NO_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
        if (choice != 0) return;
        try {
            area.print(null, null, true, null, null, true);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Không in được hóa đơn: " + ex.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // =====================================================================
    // Tiện ích
    // =====================================================================

    private void styleTable(JTable t) {
        t.setRowHeight(27);
        t.setFillsViewportHeight(true);
        t.setFont(new Font("SansSerif", Font.PLAIN, 12));
        JTableHeader th = t.getTableHeader();
        if (th != null) {
            th.setReorderingAllowed(false);
            th.setPreferredSize(new java.awt.Dimension(120, 32));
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
                    setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 11));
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

    private static JPanel roundedPanel(Color bg, Color border) {
        JPanel p = new JPanel();
        p.setBackground(bg);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border), BorderFactory.createEmptyBorder(0, 0, 0, 0)));
        return p;
    }

    private static JButton primaryBtn(String t) {
        JButton b = new JButton(t);
        b.setBackground(STORM);
        b.setForeground(MOONLIGHT);
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        b.setFont(new Font("SansSerif", Font.BOLD, 12));
        return b;
    }

    private static JButton outlineBtn(String t) {
        JButton b = new JButton(t);
        b.setBackground(WHITE);
        b.setForeground(OXFORD);
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(7, 11, 7, 11)));
        b.setFont(new Font("SansSerif", Font.BOLD, 12));
        return b;
    }

    private static JButton dangerBtn(String t) {
        JButton b = new JButton(t);
        b.setBackground(ROSE);
        b.setForeground(WHITE);
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        b.setFont(new Font("SansSerif", Font.BOLD, 12));
        return b;
    }

    private static String safe(String s) { return s == null ? "" : s; }
    private static String orDash(String s) { return (s == null || s.isBlank()) ? "—" : s; }
    private static String fmt(Timestamp ts) { return ts == null ? "" : DF.format(ts); }

    private static String money(BigDecimal v) {
        if (v == null) return "0";
        return MONEY.format(v.setScale(0, RoundingMode.HALF_UP));
    }

    private static String cut(String s, int max) {
        if (s.length() <= max) return s;
        return s.substring(0, Math.max(0, max - 1)) + "…";
    }

    private static final class Product {
        final String maSP;
        final String tenSP;
        final BigDecimal gia;
        final int ton;
        final Integer maDanhMuc;
        final String maTH;
        final String hinhAnh;

        Product(String maSP, String tenSP, BigDecimal gia, int ton,
                Integer maDanhMuc, String maTH, String hinhAnh) {
            this.maSP = maSP;
            this.tenSP = tenSP;
            this.gia = gia;
            this.ton = ton;
            this.maDanhMuc = maDanhMuc;
            this.maTH = maTH;
            this.hinhAnh = hinhAnh;
        }
    }

    private static final class KhoItem {
        final String ma;
        final String ten;

        KhoItem(String ma, String ten) {
            this.ma = ma;
            this.ten = ten;
        }

        @Override public String toString() { return ma + " — " + ten; }
    }

    private final class CartItem {
        final String maSP;
        final String tenSP;
        final BigDecimal donGia;
        int soLuong;
        final int ton;

        CartItem(String maSP, String tenSP, BigDecimal donGia, int soLuong, int ton) {
            this.maSP = maSP;
            this.tenSP = tenSP;
            this.donGia = donGia;
            this.soLuong = soLuong;
            this.ton = ton;
        }

        BigDecimal thanhTien() {
            return donGia.multiply(BigDecimal.valueOf(soLuong));
        }
    }

    /** Model giỏ hàng: cho sửa cột SL, tự kẹp theo tồn kho. */
    private final class CartTableModel extends DefaultTableModel {
        CartTableModel() {
            super(new String[]{"Mã SP", "Tên sản phẩm", "Đơn giá", "SL", "Thành tiền"}, 0);
        }

        @Override public boolean isCellEditable(int r, int c) { return c == 3; }

        @Override public void setValueAt(Object value, int row, int col) {
            if (col != 3 || row < 0 || row >= cart.size()) return;
            CartItem it = cart.get(row);
            int q;
            try {
                q = Integer.parseInt(String.valueOf(value).trim());
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(FormQLBanHang.this, "Số lượng phải là số nguyên dương.");
                SwingUtilities.invokeLater(FormQLBanHang.this::refreshCart);
                return;
            }
            if (q <= 0) {
                cart.remove(row);
                SwingUtilities.invokeLater(FormQLBanHang.this::refreshCart);
                return;
            }
            if (q > it.ton) {
                JOptionPane.showMessageDialog(FormQLBanHang.this, "Chỉ còn " + it.ton + " sản phẩm trong kho.");
                q = it.ton;
            }
            it.soLuong = q;
            SwingUtilities.invokeLater(FormQLBanHang.this::refreshCart);
        }
    }

    // =====================================================================
    // Thẻ sản phẩm trong lưới
    // =====================================================================

    /** Một thẻ sản phẩm trong lưới bán hàng (ảnh + tên + giá + tồn). */
    private final class ProductCard extends JPanel {

        private static final long serialVersionUID = 1L;

        static final int CARD_W = 196;
        static final int CARD_H = 212;

        private final Product p;
        private boolean hover;

        ProductCard(Product p) {
            this.p = p;
            setPreferredSize(new Dimension(CARD_W, CARD_H));
            setMaximumSize(new Dimension(CARD_W, CARD_H));
            setMinimumSize(new Dimension(CARD_W, CARD_H));
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("<html><b>" + escape(p.tenSP) + "</b><br>" + escape(p.maSP)
                    + " · " + money(p.gia) + " đ<br>Tồn: " + p.ton + "</html>");
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) {
                    selectProduct(p);
                    showProductDetail(p);
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            boolean selected = selectedProduct == p;
            int w = getWidth();
            int h = getHeight();
            RoundRectangle2D.Float body = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, 16f, 16f);

            // --- Nền thẻ ---
            g.setColor(selected ? new Color(0xF3F6FB) : (hover ? new Color(0xFBF9F0) : CARD));
            g.fill(body);

            // --- Ảnh sản phẩm (hoặc ảnh giữ chỗ theo danh mục) ---
            final int pad = 10;
            int imgW = w - pad * 2;
            int imgH = 124;
            RoundRectangle2D.Float imgBox = new RoundRectangle2D.Float(pad, pad, imgW, imgH, 12f, 12f);
            Shape oldClip = g.getClip();
            g.setClip(imgBox);
            g.setColor(new Color(0xEDE7D7));
            g.fill(imgBox);
            Image thumb = thumbOf(p);
            if (thumb != null) {
                drawCover(g, thumb, pad, pad, imgW, imgH);
            } else {
                int size = 46;
                int dm = (p.maDanhMuc == null) ? -1 : p.maDanhMuc.intValue();
                danhMucIcon(dm, size, STEEL).paintIcon(this, g,
                        pad + (imgW - size) / 2, pad + (imgH - size) / 2);
            }
            g.setClip(oldClip);
            g.setColor(LINE);
            g.setStroke(new BasicStroke(1f));
            g.draw(imgBox);

            // --- Nhãn tồn kho ---
            String stock = p.ton > 0 ? "Còn " + p.ton : "Hết hàng";
            g.setFont(new Font("SansSerif", Font.BOLD, 10));
            FontMetrics fm = g.getFontMetrics();
            int sw = fm.stringWidth(stock) + 14;
            int sh = 18;
            int sx = pad + imgW - sw - 6;
            int sy = pad + 6;
            g.setColor(p.ton > 0 ? STORM : ROSE_LINE);
            g.fill(new RoundRectangle2D.Float(sx, sy, sw, sh, 9f, 9f));
            g.setColor(MOONLIGHT);
            g.drawString(stock, sx + 7, sy + 13);

            // --- Tên sản phẩm (tối đa 2 dòng) ---
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            fm = g.getFontMetrics();
            int textX = pad + 2;
            int textW = w - pad * 2 - 34;
            int y = pad + imgH + 22;
            for (String line : wrapLines(p.tenSP, fm, textW, 2)) {
                g.setColor(OXFORD);
                g.drawString(line, textX, y);
                y += fm.getHeight();
            }

            // --- Giá bán ---
            g.setFont(new Font("SansSerif", Font.BOLD, 15));
            g.setColor(ROSE_LINE);
            g.drawString(money(p.gia) + " đ", textX, h - 12);

            // --- Mã sản phẩm ---
            g.setFont(new Font("SansSerif", Font.PLAIN, 10));
            g.setColor(STEEL);
            FontMetrics fmCode = g.getFontMetrics();
            g.drawString(p.maSP, w - pad - fmCode.stringWidth(p.maSP), h - 14);

            // --- Viền thẻ ---
            if (selected) {
                g.setColor(STORM);
                g.setStroke(new BasicStroke(2f));
                g.draw(new RoundRectangle2D.Float(1f, 1f, w - 2f, h - 2f, 16f, 16f));
            } else {
                g.setColor(hover ? FROST_BLUE : LINE);
                g.setStroke(new BasicStroke(hover ? 1.6f : 1f));
                g.draw(new RoundRectangle2D.Float(0.75f, 0.75f, w - 1.5f, h - 1.5f, 16f, 16f));
            }
            g.dispose();
        }

        /** Vẽ ảnh phủ kín khung (cắt phần thừa) — giữ tỉ lệ. */
        private void drawCover(Graphics2D g, Image img, int x, int y, int w, int h) {
            int iw = img.getWidth(this);
            int ih = img.getHeight(this);
            if (iw <= 0 || ih <= 0) {
                return;
            }
            double scale = Math.max((double) w / iw, (double) h / ih);
            int dw = (int) Math.round(iw * scale);
            int dh = (int) Math.round(ih * scale);
            g.drawImage(img, x + (w - dw) / 2, y + (h - dh) / 2, dw, dh, this);
        }

        /** Ngắt chuỗi thành tối đa {@code maxLines} dòng vừa bề ngang {@code maxW}. */
        private java.util.List<String> wrapLines(String text, FontMetrics fm, int maxW, int maxLines) {
            java.util.List<String> out = new ArrayList<>(maxLines);
            String s = text == null ? "" : text.trim().replaceAll("\\s+", " ");
            if (s.isEmpty()) {
                return out;
            }
            int pos = 0;
            while (pos < s.length() && out.size() < maxLines) {
                int end = pos;
                int lastSpace = -1;
                while (end < s.length()) {
                    if (fm.stringWidth(s.substring(pos, end + 1)) > maxW) {
                        break;
                    }
                    if (s.charAt(end) == ' ') {
                        lastSpace = end;
                    }
                    end++;
                }
                if (end >= s.length()) {
                    out.add(s.substring(pos));
                    break;
                }
                if (out.size() == maxLines - 1) {
                    out.add(ellipsize(s.substring(pos), fm, maxW));
                    break;
                }
                int cut = (lastSpace > pos) ? lastSpace : end;
                if (cut <= pos) {
                    cut = pos + 1;
                }
                out.add(s.substring(pos, cut));
                pos = cut;
                while (pos < s.length() && s.charAt(pos) == ' ') {
                    pos++;
                }
            }
            return out;
        }

        /** Cắt bớt chuỗi cho vừa {@code maxW}, thêm "…". */
        private String ellipsize(String s, FontMetrics fm, int maxW) {
            if (fm.stringWidth(s) <= maxW) {
                return s;
            }
            String ell = "…";
            int i = s.length();
            while (i > 0 && fm.stringWidth(s.substring(0, i) + ell) > maxW) {
                i--;
            }
            return s.substring(0, i) + ell;
        }
    }

    /** Ảnh lớn của sản phẩm trong màn chi tiết (bo góc + viền). */
    private final class ProductThumb extends JPanel {

        private static final long serialVersionUID = 1L;

        private final Product p;

        ProductThumb(Product p, int w, int h) {
            this.p = p;
            setOpaque(false);
            setPreferredSize(new Dimension(w, h));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            int w = getWidth();
            int h = getHeight();
            RoundRectangle2D.Float box = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, 14f, 14f);
            g.setColor(new Color(0xEDE7D7));
            g.fill(box);
            Shape oldClip = g.getClip();
            g.setClip(box);
            Image th = thumbOf(p);
            if (th != null) {
                drawImageCover(g, th, this, 0, 0, w, h);
            } else {
                int size = Math.min(w, h) / 2;
                int dm = (p.maDanhMuc == null) ? -1 : p.maDanhMuc.intValue();
                danhMucIcon(dm, size, STEEL).paintIcon(this, g, (w - size) / 2, (h - size) / 2);
            }
            g.setClip(oldClip);
            g.setColor(LINE);
            g.setStroke(new BasicStroke(1f));
            g.draw(box);
            g.dispose();
        }
    }

    /** Vẽ ảnh phủ kín khung (cắt phần thừa, giữ tỉ lệ). */
    private static void drawImageCover(Graphics2D g, Image img, Component obs,
            int x, int y, int w, int h) {
        int iw = img.getWidth(obs);
        int ih = img.getHeight(obs);
        if (iw <= 0 || ih <= 0) {
            return;
        }
        double scale = Math.max((double) w / iw, (double) h / ih);
        int dw = (int) Math.round(iw * scale);
        int dh = (int) Math.round(ih * scale);
        g.drawImage(img, x + (w - dw) / 2, y + (h - dh) / 2, dw, dh, obs);
    }

    /** FlowLayout tự xuống dòng khi hết bề ngang — dùng cho lưới thẻ sản phẩm. */
    private static final class WrapLayout extends FlowLayout {

        private static final long serialVersionUID = 1L;

        WrapLayout(int align, int hgap, int vgap) {
            super(align, hgap, vgap);
        }

        @Override
        public Dimension preferredLayoutSize(Container target) {
            return layoutSize(target, true);
        }

        @Override
        public Dimension minimumLayoutSize(Container target) {
            Dimension d = layoutSize(target, false);
            d.width -= (getHgap() + 1);
            return d;
        }

        private Dimension layoutSize(Container target, boolean preferred) {
            synchronized (target.getTreeLock()) {
                int targetWidth = target.getSize().width;
                Container container = target;
                while (targetWidth == 0 && container.getParent() != null) {
                    container = container.getParent();
                    targetWidth = container.getSize().width;
                }
                if (targetWidth == 0) {
                    targetWidth = Integer.MAX_VALUE;
                }

                int hgap = getHgap();
                int vgap = getVgap();
                Insets insets = target.getInsets();
                int horizontalInsetsAndGap = insets.left + insets.right + hgap * 2;
                int maxWidth = targetWidth - horizontalInsetsAndGap;

                Dimension dim = new Dimension(0, 0);
                int rowWidth = 0;
                int rowHeight = 0;

                int nmembers = target.getComponentCount();
                for (int i = 0; i < nmembers; i++) {
                    Component m = target.getComponent(i);
                    if (!m.isVisible()) {
                        continue;
                    }
                    Dimension d = preferred ? m.getPreferredSize() : m.getMinimumSize();
                    if (rowWidth + d.width > maxWidth) {
                        addRow(dim, rowWidth, rowHeight);
                        rowWidth = 0;
                        rowHeight = 0;
                    }
                    if (rowWidth != 0) {
                        rowWidth += hgap;
                    }
                    rowWidth += d.width;
                    rowHeight = Math.max(rowHeight, d.height);
                }
                addRow(dim, rowWidth, rowHeight);

                dim.width += horizontalInsetsAndGap;
                dim.height += insets.top + insets.bottom + vgap * 2;

                Container scrollPane = SwingUtilities.getAncestorOfClass(JScrollPane.class, target);
                if (scrollPane != null && target.isValid()) {
                    dim.width -= (hgap + 1);
                }
                return dim;
            }
        }

        private void addRow(Dimension dim, int rowWidth, int rowHeight) {
            dim.width = Math.max(dim.width, rowWidth);
            if (dim.height > 0) {
                dim.height += getVgap();
            }
            dim.height += rowHeight;
        }
    }

    /** Thoát ký tự HTML cho tooltip. */
    private static String escape(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> TrangChu.TrangChu.main(new String[]{"0"}));
    }
}


