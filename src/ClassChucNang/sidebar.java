package ClassChucNang;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/**
 * Thanh điều hướng (sidebar) dùng chung — áp dụng cho màn hình ADMIN
 * (và màn hình Trang chủ khi quyền = 0). Màn hình Nhân viên dùng lớp con
 * {@link sidebarNV} (quyền = 1).
 *
 * <p><b>Color Palette:</b></p>
 * <ul>
 *   <li>{@code Moonlight  #F0ECDD} — nền chính toàn trang (nền stat, nền detail-strip).
 *       Trắng kem ấm nhẹ, không chói như #FFFFFF.</li>
 *   <li>{@code Frost Blue #8BA3C5} — màu phụ: <b>icon sidebar</b>, badge, vạch tỉ trọng,
 *       chữ sort. Dùng cho chỗ cần nổi nhẹ mà không muốn đậm.</li>
 *   <li>{@code Steel     #495B7D} — chữ phụ, địa chỉ, placeholder. Xanh xám trung gian,
 *       đọc rõ trên nền Moonlight hơn xám lạnh.</li>
 *   <li>{@code Storm     #23354D} — màu chính: header bảng, nút bấm chính, dòng đang chọn.
 *       Nút toggle của sidebar dùng Storm để cùng tầng với header.</li>
 *   <li>{@code Oxford Blue #02122F} — chỗ đậm nhất: <b>nền sidebar</b>, chữ tiêu đề,
 *       tiền, toast. Đậm hơn Storm 1 nấc để phân tầng sidebar vs header bảng.</li>
 * </ul>
 */
public class sidebar extends JPanel {

    // ===== Bảng màu chủ đạo =====
    private static final Color MOONLIGHT   = Color.decode("#F0ECDD");
    private static final Color FROST_BLUE  = Color.decode("#8BA3C5");
    private static final Color STEEL       = Color.decode("#495B7D");
    private static final Color STORM       = Color.decode("#23354D");
    private static final Color OXFORD_BLUE = Color.decode("#02122F");

    // ===== Kích thước sidebar =====
    public static final int SIDEBAR_EXPANDED_W  = 215;
    public static final int SIDEBAR_COLLAPSED_W  = 58;
    private static final int ANIM_DURATION_MS    = 220;

    // ===== Trạng thái =====
    private final int expandedWidth;
    private final int collapsedWidth;
    private final JLabel lblTitle;
    private final JButton btnToggle;
    private final JPanel navList;
    private final List<NavEntry> entries = new ArrayList<>();

    private boolean collapsed = false;
    private int currentWidth;
    private Timer animTimer;

    /** Một mục điều hướng: giữ nút + đầy đủ chữ để ẩn/ hiện khi thu gọn. */
    private static class NavEntry {
        final JButton button;
        final String fullText;

        NavEntry(JButton button, String fullText) {
            this.button = button;
            this.fullText = fullText;
        }
    }

    /** Sidebar mặc định: 215px khi mở, 58px khi thu gọn. */
    public sidebar() {
        this(SIDEBAR_EXPANDED_W, SIDEBAR_COLLAPSED_W);
    }

    public sidebar(int expandedWidth, int collapsedWidth) {
        this.expandedWidth = expandedWidth;
        this.collapsedWidth = collapsedWidth;
        this.currentWidth = expandedWidth;

        setLayout(new BorderLayout());
        setBackground(OXFORD_BLUE);                       // Oxford Blue — nền sidebar (đậm nhất)
        setPreferredSize(new Dimension(currentWidth, 0));
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, STORM));

        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setBackground(OXFORD_BLUE);
        headerRow.setBorder(BorderFactory.createEmptyBorder(14, 12, 10, 10));

        lblTitle = new JLabel(getNavTitle());              // Frost Blue — chữ/ icon trên nền Oxford
        lblTitle.setForeground(FROST_BLUE);
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 12));

        btnToggle = new JButton(collapseIcon(16, FROST_BLUE));   // icon sidebar = Frost Blue
        btnToggle.setToolTipText("Thu gọn / Mở rộng thanh điều hướng (Ctrl + B)");
        btnToggle.setPreferredSize(new Dimension(28, 28));
        btnToggle.setBackground(STORM);                    // Storm — nút toggle cùng tầng header
        btnToggle.setFocusPainted(false);
        btnToggle.setBorder(BorderFactory.createLineBorder(FROST_BLUE, 1));
        btnToggle.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnToggle.addActionListener(e -> toggle());

        headerRow.add(lblTitle, BorderLayout.WEST);
        headerRow.add(btnToggle, BorderLayout.EAST);

        navList = new JPanel();
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBackground(OXFORD_BLUE);
        navList.setBorder(BorderFactory.createEmptyBorder(6, 10, 14, 10));

        add(headerRow, BorderLayout.NORTH);
        add(navList, BorderLayout.CENTER);
    }

    /**
     * Tiêu đề header của sidebar. Lớp con (vd. {@link sidebarNV}) đổi lại để
     * phân biệt quyền hiển thị.
     */
    protected String getNavTitle() {
        return "ĐIỀU HƯỚNG";
    }

    /** Thêm một nút điều hướng (kèm nhãn đầy đủ dùng khi thu gọn). */
    public void addNavButton(JButton button, String labelText) {
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        if (navList.getComponentCount() > 0) {
            navList.add(Box.createVerticalStrut(8));
        }
        navList.add(button);
        entries.add(new NavEntry(button, labelText));
        syncLabels();
    }

    // ===== Phiên đăng nhập — dùng cho nút "Đổi mật khẩu" =====

    /** Tên đăng nhập của phiên hiện tại (do form gọi sau khi đăng nhập). */
    protected String sessionUsername;
    /** Mã tài khoản — tra từ CSDL theo {@link #sessionUsername} nếu chưa có. */
    private String sessionAccountId;
    /** Form đổi mật khẩu đang mở (giữ 1 instance — bấm lại chỉ đưa ra trước). */
    private formDoiMatKhau doiMatKhauFrame;

    /**
     * Ghi tên đăng nhập của phiên hiện tại — gọi từ form sau khi người dùng đăng nhập
     * thành công để nút "Đổi mật khẩu" biết đổi cho tài khoản nào.
     *
     * @param username tên đăng nhập (cột {@code TenDangNhap})
     */
    public void setLoggedInUser(String username) {
        this.sessionUsername = (username == null) ? "" : username.trim();
        this.sessionAccountId = null;          // buộc tra lại mã tài khoản theo tên
    }

    /**
     * Thêm nút <b>"Đổi mật khẩu"</b> vào sidebar (đặt <b>sau</b> nút Trang chủ).
     * Bấm → mở {@link formDoiMatKhau} khóa theo phiên đăng nhập hiện tại
     * (Admin → {@code TaiKhoanAD}, Nhân viên → {@code TaiKhoanNV} nhờ lớp con
     * {@link sidebarNV} override {@link #makeSession(String)}).
     */
    public void addChangePasswordButton() {
        JButton btn = navActionButton("Đổi mật khẩu", lockNavIcon(16, MOONLIGHT),
            e -> openDoiMatKhau());
        addNavButton(btn, "Đổi mật khẩu");
    }

    /** Nút điều hướng cùng phong cách: nền Storm, viền Frost Blue, chữ Moonlight. */
    private JButton navActionButton(String text, Icon icon,
                                    java.awt.event.ActionListener action) {
        JButton btn = new JButton(text, icon);
        btn.setIconTextGap(8);
        btn.setFocusPainted(false);
        btn.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btn.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12));
        btn.setBackground(STORM);
        btn.setForeground(MOONLIGHT);
        btn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(FROST_BLUE, 1),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
        btn.addActionListener(action);
        return btn;
    }

    // ===== Nút "Quản Lý Kho" (dropdown: QLKho / Nhập hàng mới) =====

    /** Callback mở màn hình Quản lý kho <b>lồng trong</b> khung Trang Chủ. */
    private Runnable quanLyKhoHandler;
    private Runnable quanLyCaTrucHandler;
    /** Callback mở màn hình Bán hàng (POS) lồng trong khung chủ. */
    private Runnable banHangHandler;
    /** Callback mo man hinh Bao cao long trong khung chua. */
    private Runnable baoCaoHandler;
    /** Callback mở màn hình <b>Nhập hàng mới</b> (Phiếu nhập kho) lồng trong khung chủ. */
    private Runnable nhapHangHandler;

    /** Gắn callback để mục "QLKho" chuyển view Quản lý kho trong khung chủ. */
    public void setQuanLyKhoHandler(Runnable handler) {
        this.quanLyKhoHandler = handler;
    }

    /** Gắn callback để mục "Nhập hàng mới" chuyển view Nhập hàng trong khung chủ. */
    public void setNhapHangHandler(Runnable handler) {
        this.nhapHangHandler = handler;
    }

    public void setQuanLyCaTrucHandler(Runnable handler) {
        this.quanLyCaTrucHandler = (handler != null) ? handler : () -> {};
    }

    public void addQuanLyCaTrucButton() {
        JButton btn = navActionButton("Quản Lý Ca Trực", calendarIcon(16, MOONLIGHT), e -> openQuanLyCaTruc());
        btn.setToolTipText("Quản Lý Ca Trực - xem ca, đăng ký/hủy ca, tính lương");
        addNavButton(btn, "Quản Lý Ca Trực");
    }

    protected void openQuanLyCaTruc() {
        if (quanLyCaTrucHandler != null) { quanLyCaTrucHandler.run(); return; }
        JOptionPane.showMessageDialog(this,
                "Chức năng Quản Lý Ca Trực chưa được gắn handler.\n"
                        + "Gọi sidebar.setQuanLyCaTrucHandler(...) từ form Trang chủ.",
                "Quản Lý Ca Trực", JOptionPane.INFORMATION_MESSAGE);
    }

    // ===== Nút "Bán hàng" (POS) =====

    /** Gắn callback để mục "Bán hàng" chuyển view bán hàng trong khung chủ. */
    public void setBanHangHandler(Runnable handler) {
        this.banHangHandler = (handler != null) ? handler : () -> {};
    }

    /**
     * Thêm nút <b>"Bán hàng"</b> vào sidebar (sau nút Trang chủ / Quản Lý Kho).
     * Bấm → {@link #openBanHang()} (handler {@link #setBanHangHandler(Runnable)}),
     * màn hình bán hàng mở <b>lồng trong</b> khung Trang Chủ.
     */
    public void addBanHangButton() {
        JButton btn = navActionButton("Bán hàng", cartIcon(16, MOONLIGHT), e -> openBanHang());
        btn.setToolTipText("Bán hàng — lập hóa đơn, tính tiền, in hóa đơn");
        addNavButton(btn, "Bán hàng");
    }

    /** Mở màn hình Bán hàng (nếu khung chủ đã gắn handler). */
    protected void openBanHang() {
        if (banHangHandler != null) { banHangHandler.run(); return; }
        JOptionPane.showMessageDialog(this,
                "Chức năng Bán hàng chưa được gắn vào khung hiện tại.\n"
                        + "Gọi sidebar.setBanHangHandler(...) từ form Trang chủ để mở màn hình bán hàng.",
                "Bán hàng", JOptionPane.INFORMATION_MESSAGE);
    }


    // ===== Nut "Bao cao" =====

    /** Gan callback de muc "Bao cao" chuyen view bao cao trong khung chua. */
    public void setBaoCaoHandler(Runnable handler) {
        this.baoCaoHandler = (handler != null) ? handler : () -> {};
    }

    /**
     * Them nut <b>"Bao cao"</b> vao sidebar.
     * Bam -> {@link #openBaoCao()} (handler {@link #setBaoCaoHandler(Runnable)}),
     * man hinh bao cao mo <b>long trong</b> khung Trang Chu.
     */
    public void addBaoCaoButton() {
        JButton btn = navActionButton("B\u00e1o c\u00e1o", reportIcon(16, MOONLIGHT), e -> openBaoCao());
        btn.setToolTipText("B\u00e1o c\u00e1o - th\u1ed1ng k\u00ea doanh thu, h\u00f3a \u0111\u01a1n, s\u1ea3n ph\u1ea9m");
        addNavButton(btn, "B\u00e1o c\u00e1o");
    }

    /** Mo man hinh Bao cao (neu khung chu da gan handler). */
    protected void openBaoCao() {
        if (baoCaoHandler != null) { baoCaoHandler.run(); return; }
        JOptionPane.showMessageDialog(this,
                "Ch\u1ee9c n\u0103ng B\u00e1o c\u00e1o ch\u01b0a \u0111\u01b0\u1ee3c g\u1eafn v\u00e0o khung hi\u1ec3n t\u1ea1i.\n"
                        + "G\u1ecdi sidebar.setBaoCaoHandler(...) t\u1eeb form Trang ch\u1ee7 \u0111\u1ec3 m\u1edf m\u00e0n h\u00ecnh b\u00e1o c\u00e1o.",
                "B\u00e1o c\u00e1o", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Thêm nút <b>"Quản Lý Kho"</b> kiểu <b>sổ xuống (dropdown)</b> vào sidebar (sau nút Trang chủ).
     * Bấm nút → bung menu; chọn:
     * <ul>
     *   <li><b>QLKho</b> → {@link #openQuanLyKho()} (handler {@link #setQuanLyKhoHandler(Runnable)})</li>
     *   <li><b>Nhập hàng mới</b> → {@link #openNhapHang()} (handler {@link #setNhapHangHandler(Runnable)})</li>
     * </ul>
     */
    public void addQuanLyKhoButton() {
        JButton btn = navActionButton("Quản Lý Kho  ▾", warehouseIcon(16, MOONLIGHT), e -> { });
        btn.setToolTipText("Quản Lý Kho — sổ xuống chọn QLKho / Nhập hàng mới");

        JPopupMenu menu = new JPopupMenu();
        menu.setBorder(BorderFactory.createLineBorder(FROST_BLUE, 1));

        JMenuItem miKho = dropdownItem("QLKho", warehouseIcon(13, MOONLIGHT));
        JMenuItem miNhap = dropdownItem("Nhập hàng mới", receiptIcon(13, MOONLIGHT));
        miKho.addActionListener(e -> openQuanLyKho());
        miNhap.addActionListener(e -> openNhapHang());
        menu.add(miKho);
        menu.addSeparator();
        menu.add(miNhap);

        btn.addActionListener(e -> menu.show(btn, 0, btn.getHeight()));
        addNavButton(btn, "Quản Lý Kho ▾");
    }

    /** Phần tử menu sổ xuống, cùng bảng màu sidebar. */
    private JMenuItem dropdownItem(String text, Icon icon) {
        JMenuItem mi = new JMenuItem(text, icon);
        mi.setBackground(OXFORD_BLUE);
        mi.setForeground(MOONLIGHT);
        mi.setFont(new Font("SansSerif", Font.PLAIN, 12));
        mi.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        return mi;
    }

    /** Mở màn hình Quản lý kho (nếu khung chủ đã gắn handler). */
    protected void openQuanLyKho() {
        if (quanLyKhoHandler != null) {
            quanLyKhoHandler.run();
            return;
        }
        JOptionPane.showMessageDialog(this,
            "Chức năng Quản lý kho chưa được gắn vào khung hiện tại.\n"
            + "Gọi sidebar.setQuanLyKhoHandler(...) từ form Trang chủ để mở màn hình kho.",
            "Quản lý kho", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Mở màn hình Nhập hàng mới (nếu khung chủ đã gắn handler). */
    protected void openNhapHang() {
        if (nhapHangHandler != null) {
            nhapHangHandler.run();
            return;
        }
        JOptionPane.showMessageDialog(this,
            "Chức năng Nhập hàng mới chưa được gắn vào khung hiện tại.\n"
            + "Gọi sidebar.setNhapHangHandler(...) từ form Trang chủ để mở form nhập hàng.",
            "Nhập hàng mới", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Icon phiếu nhập (tờ chứng từ + dòng chữ) cho mục "Nhập hàng mới". */
    static Icon receiptIcon(int size, Color color) {
        return AppIcons.receipt(size, color);
    }

    /** Icon lịch cho nút "Quản Lý Ca Trực". */
    static Icon calendarIcon(int size, Color color) {
        return AppIcons.calendar(size, color);
    }

    // ===== Menu nhóm (mở rộng / thu gọn các nút con) =====

    /** Một nhóm menu: nút tiêu đề + chevron + panel chứa các nút con. */
    protected final class MenuGroup {
        final JButton trigger;
        final JLabel chevron;
        final JPanel subPanel;
        final List<JButton> subButtons = new ArrayList<>();
        boolean expanded;

        MenuGroup(JButton trigger, JLabel chevron, JPanel subPanel) {
            this.trigger = trigger;
            this.chevron = chevron;
            this.subPanel = subPanel;
        }
    }

    /** Các nhóm menu đã thêm — để đồng bộ khi thu gọn sidebar. */
    private final List<MenuGroup> menuGroups = new ArrayList<>();
    /** Callback mở màn hình Quản lý nhân viên <b>lồng trong</b> khung Trang Chủ Admin. */
    private java.util.function.Consumer<String> quanLyNhanVienHandler;
    private java.util.function.Consumer<String> quanLyCaNhanVienHandler;

    /**
     * Thêm một mục menu <b>có thể mở rộng</b> (nút tiêu đề + danh sách nút con).
     * Panel nút con do người gọi bổ sung bằng {@link #addSubMenuButton}.
     *
     * @param title tiêu đề nhóm, ví dụ "Quản lý nhân viên"
     * @param icon  icon 16px bên trái tiêu đề
     * @return panel chứa các nút con (ẩn khi sidebar thu gọn hoặc khi chưa bấm mở)
     */
    public JPanel addMenuGroup(String title, Icon icon) {
        JButton trigger = new JButton(title, icon);
        trigger.setIconTextGap(8);
        trigger.setFocusPainted(false);
        trigger.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        trigger.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12));
        trigger.setBackground(STORM);
        trigger.setForeground(MOONLIGHT);
        trigger.setHorizontalAlignment(SwingConstants.LEFT);
        trigger.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(FROST_BLUE, 1),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        trigger.setToolTipText(title + " — bấm để xem các chức năng con");

        JLabel chevron = new JLabel(chevronRightIcon(12, FROST_BLUE));
        chevron.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 4));

        JPanel sub = new JPanel();
        sub.setLayout(new BoxLayout(sub, BoxLayout.Y_AXIS));
        sub.setBackground(OXFORD_BLUE);
        sub.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, STORM),
            BorderFactory.createEmptyBorder(4, 16, 6, 8)));
        sub.setAlignmentX(LEFT_ALIGNMENT);

        JPanel head = new JPanel(new BorderLayout());
        head.setBackground(OXFORD_BLUE);
        head.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        head.setMinimumSize(new Dimension(Integer.MAX_VALUE, 36));
        head.setAlignmentX(LEFT_ALIGNMENT);
        head.add(trigger, BorderLayout.CENTER);
        head.add(chevron, BorderLayout.EAST);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(OXFORD_BLUE);
        wrap.setAlignmentX(LEFT_ALIGNMENT);
        wrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        wrap.add(head, BorderLayout.CENTER);

        if (navList.getComponentCount() > 0) {
            navList.add(Box.createVerticalStrut(8));
        }
        navList.add(wrap);
        navList.add(sub);
        sub.setVisible(false);

        MenuGroup group = new MenuGroup(trigger, chevron, sub);
        menuGroups.add(group);
        entries.add(new NavEntry(trigger, title));

        trigger.addActionListener(e -> {
            if (collapsed) {          // sidebar đang thu gọn → mở rộng trước
                toggle();
                return;
            }
            group.expanded = !group.expanded;
            syncLabels();
        });

        syncLabels();
        return sub;
    }

    /**
     * Thêm một nút con vào panel của {@link #addMenuGroup}.
     *
     * @param subPanel panel trả về từ {@link #addMenuGroup}
     * @param text     nhãn nút con
     * @param icon     icon 13px (cũng làm tooltip khi sidebar thu gọn)
     * @param action   xử lý khi bấm — mở form chức năng tương ứng
     */
    public void addSubMenuButton(JPanel subPanel, String text, Icon icon,
                                 java.awt.event.ActionListener action) {
        JButton b = new JButton(text, icon);
        b.setIconTextGap(8);
        b.setFocusPainted(false);
        b.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        b.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 12));
        b.setBackground(OXFORD_BLUE);
        b.setForeground(MOONLIGHT);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 0, 2, FROST_BLUE),
            BorderFactory.createEmptyBorder(6, 8, 6, 6)));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        b.setAlignmentX(LEFT_ALIGNMENT);
        b.setToolTipText(text);
        b.addActionListener(action);
        subPanel.add(b);

        // Gắn vào nhóm chứa nút này (để còn đóng khi thu gọn)
        for (MenuGroup g : menuGroups) {
            if (g.subPanel == subPanel) {
                g.subButtons.add(b);
                break;
            }
        }
        subPanel.revalidate();
    }

    /**
     * Thêm nút <b>"Quản lý nhân viên"</b> kiểu <b>sổ xuống (dropdown)</b> vào sidebar,
     * cùng phong cách với nút "Quản Lý Kho ▾". Bấm nút → bung menu; chọn
     * <b>"Danh sách &amp; phân quyền"</b> để mở màn hình Quản lý nhân viên.
     *
     * @param adminUser tên đăng nhập của Admin đang dùng (gửi vào form để hiển thị)
     */
    public void addQuanLyNhanVienMenu(String adminUser) {
        JButton btn = navActionButton("Quản lý nhân viên  ▾", peopleIcon(16, MOONLIGHT), e -> { });
        btn.setToolTipText("Quản lý nhân viên — sổ xuống chọn chức năng");

        JPopupMenu menu = new JPopupMenu();
        menu.setBorder(BorderFactory.createLineBorder(FROST_BLUE, 1));

        JMenuItem miDs = dropdownItem("Danh sách & phân quyền", peopleIcon(13, MOONLIGHT));
        miDs.addActionListener(e -> openQuanLyNhanVien(adminUser));
        menu.add(miDs);

        JMenuItem miCa = dropdownItem("Sắp xếp ca làm cho nhân viên", peopleIcon(13, MOONLIGHT));
        miCa.addActionListener(e -> openQuanLyCaNhanVien(adminUser));
        menu.add(miCa);

        btn.addActionListener(e -> menu.show(btn, 0, btn.getHeight()));
        addNavButton(btn, "Quản lý nhân viên ▾");
    }

    /** Gắn callback để mục "Danh sách & phân quyền" chuyển view trong khung chủ. */
    public void setQuanLyNhanVienHandler(java.util.function.Consumer<String> handler) {
        this.quanLyNhanVienHandler = handler;
    }

    /** Mở màn hình Quản lý nhân viên (lồng trong khung Trang Chủ Admin). */
    protected void openQuanLyNhanVien(String adminUser) {
        String user = (adminUser == null || adminUser.trim().isEmpty())
                ? sessionUsername : adminUser;
        if (quanLyNhanVienHandler != null) {
            quanLyNhanVienHandler.accept(user);
        }
    }

    /** Gắn callback mở màn Sắp xếp ca làm cho nhân viên. */
    public void setQuanLyCaNhanVienHandler(java.util.function.Consumer<String> handler) {
        this.quanLyCaNhanVienHandler = handler;
    }

    protected void openQuanLyCaNhanVien(String adminUser) {
        String user = (adminUser == null || adminUser.trim().isEmpty())
                ? sessionUsername : adminUser;
        if (quanLyCaNhanVienHandler != null) {
            quanLyCaNhanVienHandler.accept(user);
        }
    }

    /**
     * Mở form Đổi Mật Khẩu cho phiên hiện tại. Nếu chưa có mã tài khoản thì
     * truy vấn {@code SELECT {mã} FROM {bảng} WHERE TenDangNhap = ?} trước.
     */
    protected void openDoiMatKhau() {
        if (sessionUsername == null || sessionUsername.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Chưa đăng nhập — không xác định được tài khoản để đổi mật khẩu!",
                "Đổi mật khẩu", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Form đang mở → đưa ra trước, không mở trùng
        if (doiMatKhauFrame != null && doiMatKhauFrame.isDisplayable()) {
            doiMatKhauFrame.toFront();
            doiMatKhauFrame.requestFocus();
            return;
        }

        if (sessionAccountId == null || sessionAccountId.isEmpty()) {
            sessionAccountId = lookupAccountId();
            if (sessionAccountId == null) {
                JOptionPane.showMessageDialog(this,
                    "Không tra được mã tài khoản của \"" + sessionUsername
                    + "\" từ cơ sở dữ liệu!\nKiểm tra lại kết nối CSDL.",
                    "Đổi mật khẩu", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }

        doiMatKhauFrame = new formDoiMatKhau(makeSession(sessionAccountId));
        doiMatKhauFrame.setVisible(true);
    }

    /**
     * Tạo phiên cho form đổi mật khẩu — <b>lớp con override để đổi bảng</b>:
     * sidebar mặc định = Admin ({@code TaiKhoanAD}), {@link sidebarNV} = Nhân viên
     * ({@code TaiKhoanNV}).
     *
     * @param accountId mã tài khoản đã tra được từ CSDL
     */
    protected formDoiMatKhau.SessionAccount makeSession(String accountId) {
        return new formDoiMatKhau.SessionAccount(
            "TaiKhoanAD", "MaAdmin", "varchar(20)",
            accountId, sessionUsername, "Quản trị viên");
    }

    /** Tra mã tài khoản từ CSDL theo tên đăng nhập của phiên. */
    private String lookupAccountId() {
        formDoiMatKhau.SessionAccount probe = makeSession("");
        String sql = "SELECT " + probe.idCol + " FROM " + probe.tableName
                   + " WHERE TenDangNhap = ?";
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, sessionUsername);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        } catch (SQLException ex) {
            System.err.println("[sidebar] Không tra được mã tài khoản: " + ex.getMessage());
            return null;
        }
    }

    /** Icon khóa cho nút Đổi mật khẩu (tái dùng bộ vẽ của {@link formDoiMatKhau}). */
    private static Icon lockNavIcon(int size, Color color) {
        return formDoiMatKhau.lockIcon(size, color);
    }

    /** Thu gọn / mở rộng sidebar có animation (220ms, easeOutCubic). */
    public void toggle() {
        boolean targetCollapsed = !collapsed;
        int startW = currentWidth;
        int endW = targetCollapsed ? collapsedWidth : expandedWidth;

        if (animTimer != null && animTimer.isRunning()) {
            animTimer.stop();
        }

        if (!targetCollapsed) {
            collapsed = false;
            lblTitle.setVisible(true);
            syncLabels();
        }

        long startTime = System.currentTimeMillis();

        animTimer = new Timer(16, e -> {
            double progress = (System.currentTimeMillis() - startTime) / (double) ANIM_DURATION_MS;
            double eased = easeOutCubic(progress);
            currentWidth = (int) Math.round(startW + (endW - startW) * eased);
            setPreferredSize(new Dimension(currentWidth, getHeight()));
            revalidate();
            repaint();

            if (progress >= 1.0) {
                animTimer.stop();
                currentWidth = endW;
                collapsed = targetCollapsed;
                lblTitle.setVisible(!collapsed);
                btnToggle.setIcon(collapsed
                    ? expandIcon(16, FROST_BLUE)
                    : collapseIcon(16, FROST_BLUE));
                syncLabels();
                setPreferredSize(new Dimension(currentWidth, getHeight()));
                revalidate();
            }
        });
        animTimer.start();
    }

    /** Ẩn chữ (chỉ giữ icon) khi sidebar thu gọn hoặc quá hẹp. */
    private void syncLabels() {
        boolean hideText = collapsed || currentWidth < 120;
        for (NavEntry entry : entries) {
            entry.button.setText(hideText ? "" : entry.fullText);
            entry.button.setHorizontalAlignment(hideText ? SwingConstants.CENTER : SwingConstants.LEFT);
            entry.button.setToolTipText(entry.fullText);
        }
        // Menu nhóm: hiện nút con chỉ khi sidebar đang mở + nhóm đang bung
        for (MenuGroup g : menuGroups) {
            boolean showSub = !collapsed && !hideText && g.expanded;
            if (g.subPanel.isVisible() != showSub) {
                g.subPanel.setVisible(showSub);
            }
            g.chevron.setIcon(showSub
                    ? chevronDownIcon(12, FROST_BLUE)
                    : chevronRightIcon(12, FROST_BLUE));
        }
    }

    private static double easeOutCubic(double t) {
        double clamped = Math.max(0.0, Math.min(1.0, t));
        double inv = 1.0 - clamped;
        return 1.0 - inv * inv * inv;
    }

    // ===== Icon vector dùng chung (lưới 24x24, nét mảnh, bo tròn) =====

    static Icon collapseIcon(int size, Color color) {
        return AppIcons.collapse(size, color);
    }

    static Icon expandIcon(int size, Color color) {
        return AppIcons.expand(size, color);
    }

    /** Chevron phải — menu nhóm đang đóng. */
    static Icon chevronRightIcon(int size, Color color) {
        return AppIcons.chevronRight(size, color);
    }

    /** Chevron xuống — menu nhóm đang mở. */
    static Icon chevronDownIcon(int size, Color color) {
        return AppIcons.chevronDown(size, color);
    }

    /** Icon người — menu "Quản lý nhân viên". */
    static Icon peopleIcon(int size, Color color) {
        return AppIcons.users(size, color);
    }

    /** Icon xe đẩy hàng — nút "Bán hàng". */
    static Icon cartIcon(int size, Color color) {
        return AppIcons.cart(size, color);
    }

    /** Icon bieu do cot - nut "Bao cao". */
    private static Icon reportIcon(int size, Color color) {
        return AppIcons.report(size, color);
    }

    /** Icon nhà kho — nút "Quản Lý Kho". */
    static Icon warehouseIcon(int size, Color color) {
        return AppIcons.warehouse(size, color);
    }
}
