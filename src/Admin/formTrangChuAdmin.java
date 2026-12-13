package Admin;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import ClassChucNang.sidebar;
import NhanVien.FormQLBanHang;
import NhanVien.FormBaoCao;
import NhanVien.FormNhapHang;
import NhanVien.FormQLKho;
import NhanVien.FormPhieuDieuChuyen;
import Admin.FormQLCaNV;
import TrangChu.TrangChu;

public class formTrangChuAdmin extends JFrame {

    private static final Color MOONLIGHT   = Color.decode("#F0ECDD");
    private static final Color FROST_BLUE  = Color.decode("#8BA3C5");
    private static final Color STEEL       = Color.decode("#495B7D");
    private static final Color STORM       = Color.decode("#23354D");
    private static final Color OXFORD_BLUE = Color.decode("#02122F");

    private static final int SIDEBAR_EXPANDED_W  = 215;
    private static final int SIDEBAR_COLLAPSED_W = 58;

    private final String username;

    private SmoothStagePanel stagePanel;
    private sidebar sideBar;
    private QuanLyNhanVien qlnvView;
    private FormQLKho qlKhoView;
    private FormPhieuDieuChuyen phieuDieuChuyenView;
    private FormQLCaNV qlCaNVView;
    private FormNhapHang nhapHangView;
    private FormQLBanHang banHangView;
    private FormBaoCao baoCaoView;

    public formTrangChuAdmin() {
        this("admin");
    }

    public formTrangChuAdmin(String username) {
        this.username = (username == null || username.isBlank()) ? "admin" : username;
        initUI();
    }

    private void initUI() {
        setTitle("Trang Chủ Admin");
        applyResponsiveSize();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(MOONLIGHT);

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(STORM);
        topBar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, OXFORD_BLUE),
            BorderFactory.createEmptyBorder(6, 14, 6, 14)
        ));

        JLabel lblHeaderInfo = new JLabel("QUẢN TRỊ VIÊN (ADMIN)  •  " + username, SvgIcon.shieldIcon(15, MOONLIGHT), SwingConstants.LEFT);
        lblHeaderInfo.setIconTextGap(8);
        lblHeaderInfo.setForeground(MOONLIGHT);
        lblHeaderInfo.setFont(new Font("SansSerif", Font.BOLD, 12));

        JButton btnLogout = new JButton("Đăng xuất", SvgIcon.exitIcon(14, OXFORD_BLUE));
        btnLogout.setIconTextGap(6);
        btnLogout.setBackground(FROST_BLUE);
        btnLogout.setForeground(OXFORD_BLUE);
        btnLogout.setFont(new Font("SansSerif", Font.BOLD, 11));
        btnLogout.setFocusPainted(false);
        btnLogout.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnLogout.addActionListener(e -> logoutToHome());

        topBar.add(lblHeaderInfo, BorderLayout.WEST);
        topBar.add(btnLogout, BorderLayout.EAST);

        stagePanel = new SmoothStagePanel(MOONLIGHT);
        stagePanel.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JPanel homePanel = createCard(
            "TRANG CHỦ ADMIN",
            "Xin chào " + username + " — Chào mừng bạn đến giao diện quản trị hệ thống."
        );

        stagePanel.registerView("home", homePanel);
        stagePanel.showViewInstant("home");

        sideBar = new sidebar(SIDEBAR_EXPANDED_W, SIDEBAR_COLLAPSED_W);

        JButton btnHome = new JButton("Trang chủ", SvgIcon.homeIcon(16, MOONLIGHT));
        btnHome.setIconTextGap(8);
        btnHome.setFocusPainted(false);
        btnHome.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnHome.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnHome.setBackground(STORM);
        btnHome.setForeground(MOONLIGHT);
        btnHome.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(FROST_BLUE, 1),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
        btnHome.addActionListener(e -> stagePanel.transitionTo("home"));

        sideBar.addNavButton(btnHome, "Trang chủ");

        // Nút "Quản Lý Kho" sổ xuống (QLKho / Nhập hàng mới) → màn hình lồng trong khung
        sideBar.setQuanLyKhoHandler(this::showQuanLyKho);
        sideBar.setNhapHangHandler(this::showNhapHang);
        sideBar.addQuanLyKhoButton();

        // Nút "Bán hàng" → màn hình bán hàng (POS) lồng trong khung
        sideBar.setBanHangHandler(this::showBanHang);
        sideBar.addBanHangButton();

        // "Báo cáo" mở lồng trong khung Trang Chủ Admin.
        sideBar.setBaoCaoHandler(this::showBaoCao);
        sideBar.addBaoCaoButton();

        // Menu nhóm "Quản lý nhân viên" (mở rộng → danh sách & phân quyền)
        sideBar.setQuanLyNhanVienHandler(this::showQuanLyNhanVien);
        sideBar.setQuanLyCaNhanVienHandler(username -> showQuanLyCaNhanVien(username));
        sideBar.addQuanLyNhanVienMenu(username);

        // Phiên đăng nhập → nút Đổi mật khẩu (mở formDoiMatKhau khóa theo Admin)
        sideBar.setLoggedInUser(username);
        sideBar.addChangePasswordButton();

        JPanel statusStrip = new JPanel(new BorderLayout());
        statusStrip.setBackground(MOONLIGHT);
        statusStrip.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, FROST_BLUE),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));

        JLabel lblStatus = new JLabel("Quyền đăng nhập: Admin (" + username + ")");
        lblStatus.setForeground(OXFORD_BLUE);
        lblStatus.setFont(new Font("SansSerif", Font.BOLD, 13));

        JLabel lblHint = new JLabel("Phím tắt: Ctrl + B để thu/mở thanh điều hướng");
        lblHint.setForeground(STEEL);
        lblHint.setFont(new Font("SansSerif", Font.PLAIN, 12));

        statusStrip.add(lblStatus, BorderLayout.WEST);
        statusStrip.add(lblHint, BorderLayout.EAST);

        JPanel centerWrapper = new JPanel(new BorderLayout());
        centerWrapper.setBackground(MOONLIGHT);
        centerWrapper.add(stagePanel, BorderLayout.CENTER);
        centerWrapper.add(statusStrip, BorderLayout.SOUTH);

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_B, KeyEvent.CTRL_DOWN_MASK), "toggleSidebar");
        getRootPane().getActionMap().put("toggleSidebar", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                sideBar.toggle();
            }
        });

        add(topBar, BorderLayout.NORTH);
        add(sideBar, BorderLayout.WEST);
        add(centerWrapper, BorderLayout.CENTER);
    }

    /** Kích thước bám màn hình, đủ chỗ cho màn hình "Quản lý nhân viên" lồng bên trong. */
    private void applyResponsiveSize() {
        Dimension scr = Toolkit.getDefaultToolkit().getScreenSize();
        setMinimumSize(new Dimension(1000, 640));
        setSize(
            Math.max(1000, Math.min(1380, scr.width - 40)),
            Math.max(640, Math.min(860, scr.height - 40))
        );
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
    }

    /** Đăng ký một màn hình để hiển thị lồng trong khung (dùng chung cơ chế với Trang Chủ Nhân viên). */
    public void registerView(String key, JComponent view) {
        stagePanel.registerView(key, view);
    }

    /** Chuyển sang màn hình đã đăng ký — có hiệu ứng trượt mượt. */
    public void showView(String key) {
        stagePanel.transitionTo(key);
    }

    /** Quay về Trang chủ Admin (dùng cho nút ✕ của màn hình con). */
    public void backHome() {
        stagePanel.transitionTo("home");
    }

    /** Màn hình Quản lý kho lồng trong khung (tạo 1 lần, giữ trạng thái). */
    private void showQuanLyKho() {
        if (qlKhoView == null) {
            qlKhoView = new FormQLKho(username);
            qlKhoView.setOnClose(this::backHome);
            qlKhoView.setOnOpenNhapHang(this::showNhapHang);
            qlKhoView.setOnOpenPhieuDieuChuyen(this::showPhieuDieuChuyen);
            qlKhoView.setOnEditPhieuDieuChuyen(this::showPhieuDieuChuyenForEdit);
            registerView("kho", qlKhoView);
        }
        showView("kho");
    }

    private void showPhieuDieuChuyen() {
        phieuDieuChuyenView = new FormPhieuDieuChuyen(username);
        phieuDieuChuyenView.setOnClose(this::showQuanLyKho);
        registerView("phieudieuchuyen", phieuDieuChuyenView);
        showView("phieudieuchuyen");
    }

    private void showPhieuDieuChuyenForEdit(String maDC) {
        phieuDieuChuyenView = new FormPhieuDieuChuyen(username);
        phieuDieuChuyenView.setOnClose(this::showQuanLyKho);
        registerView("phieudieuchuyen", phieuDieuChuyenView);
        showView("phieudieuchuyen");
        phieuDieuChuyenView.openEditorByMa(maDC);
    }

    /** Màn hình Nhập hàng mới (Phiếu nhập kho) lồng trong khung (tạo 1 lần, giữ trạng thái). */
    private void showNhapHang() {
        if (nhapHangView == null) {
            nhapHangView = new FormNhapHang(username);
            nhapHangView.setOnClose(this::backHome);
            registerView("nhaphang", nhapHangView);
        }
        showView("nhaphang");
    }

    /** Màn hình Bán hàng (POS) lồng trong khung (tạo 1 lần, giữ trạng thái). */
    private void showBanHang() {
        if (banHangView == null) {
            banHangView = new FormQLBanHang(username);
            banHangView.setOnClose(this::backHome);
            registerView("banhang", banHangView);
        }
        showView("banhang");
    }

    private void showBaoCao() {
        if (baoCaoView == null) {
            baoCaoView = new FormBaoCao(username);
            baoCaoView.setOnClose(this::backHome);
            registerView("baocao", baoCaoView);
        }
        showView("baocao");
    }

    /** Hiển thị màn hình Quản lý nhân viên lồng trong khung (tạo 1 lần, giữ trạng thái). */
    private void showQuanLyNhanVien(String user) {
        if (qlnvView == null) {
            qlnvView = new QuanLyNhanVien(user);
            qlnvView.setOnClose(this::backHome);
            registerView("qlnv", qlnvView);
        }
        showView("qlnv");
    }

    private void showQuanLyCaNhanVien(String username) {
        if (qlCaNVView == null) {
            qlCaNVView = new FormQLCaNV(username);
            qlCaNVView.setOnClose(this::backHome);
            registerView("qlcanv", qlCaNVView);
        } else {
            qlCaNVView.reload();
        }
        showView("qlcanv");
    }

    private JPanel createCard(String title, String subtitle) {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(MOONLIGHT);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(FROST_BLUE, 1),
            BorderFactory.createEmptyBorder(28, 32, 28, 32)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.insets = new Insets(6, 6, 6, 6);

        JLabel lblBadge = new JLabel("ADMIN", SvgIcon.shieldIcon(14, MOONLIGHT), SwingConstants.CENTER);
        lblBadge.setIconTextGap(6);
        lblBadge.setOpaque(true);
        lblBadge.setBackground(STORM);
        lblBadge.setForeground(MOONLIGHT);
        lblBadge.setFont(new Font("SansSerif", Font.BOLD, 11));
        lblBadge.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        gbc.gridy = 0;
        card.add(lblBadge, gbc);

        JLabel lblTitle = new JLabel(title, SwingConstants.CENTER);
        lblTitle.setForeground(OXFORD_BLUE);
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 24));
        gbc.gridy = 1;
        card.add(lblTitle, gbc);

        JLabel lblSub = new JLabel(subtitle, SwingConstants.CENTER);
        lblSub.setForeground(STEEL);
        lblSub.setFont(new Font("SansSerif", Font.PLAIN, 14));
        gbc.gridy = 2;
        card.add(lblSub, gbc);

        return card;
    }

    private void logoutToHome() {
        dispose();
        SwingUtilities.invokeLater(() -> TrangChu.main(new String[] { "0" })); // Quyền 0: quay về Trang chủ dùng sidebar.java
    }

    private static double easeOutCubic(double t) {
        double clamped = Math.max(0.0, Math.min(1.0, t));
        double inv = 1.0 - clamped;
        return 1.0 - inv * inv * inv;
    }

    private static class SmoothStagePanel extends JPanel {
        private final Color bgColor;
        private final CardLayout cardLayout = new CardLayout();
        private final JPanel cardContainer = new JPanel(cardLayout);

        private Timer animTimer;
        private float transitionAlpha = 1.0f;
        private int slideOffsetY = 0;

        SmoothStagePanel(Color bgColor) {
            this.bgColor = bgColor;
            setBackground(bgColor);
            setLayout(new GridBagLayout());

            cardContainer.setOpaque(false);
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.weightx = 1.0;
            gbc.weighty = 1.0;
            gbc.fill = GridBagConstraints.BOTH;
            add(cardContainer, gbc);
        }

        void registerView(String key, JComponent view) {
            cardContainer.add(view, key);
        }

        void showViewInstant(String key) {
            cardLayout.show(cardContainer, key);
            transitionAlpha = 1.0f;
            slideOffsetY = 0;
            repaint();
        }

        void transitionTo(String key) {
            cardLayout.show(cardContainer, key);

            if (animTimer != null && animTimer.isRunning()) {
                animTimer.stop();
            }

            long startTime = System.currentTimeMillis();
            int durationMs = 260;

            animTimer = new Timer(16, e -> {
                double progress = (System.currentTimeMillis() - startTime) / (double) durationMs;
                double eased = easeOutCubic(progress);
                transitionAlpha = (float) eased;
                slideOffsetY = (int) Math.round((1.0 - eased) * 14.0);
                repaint();

                if (progress >= 1.0) {
                    animTimer.stop();
                    transitionAlpha = 1.0f;
                    slideOffsetY = 0;
                    repaint();
                }
            });
            animTimer.start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            g.setColor(bgColor);
            g.fillRect(0, 0, getWidth(), getHeight());
        }

        @Override
        protected void paintChildren(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, transitionAlpha));
            g2.translate(0, slideOffsetY);
            super.paintChildren(g2);
            g2.dispose();
        }
    }

    @FunctionalInterface
    private interface VectorPainter {
        void paint(Graphics2D g2, int s);
    }

    private static class SvgIcon implements Icon {
        private final int size;
        private final Color color;
        private final VectorPainter painter;

        private SvgIcon(int size, Color color, VectorPainter painter) {
            this.size = size;
            this.color = color;
            this.painter = painter;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.translate(x, y);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(Math.max(1.4f, size / 8.5f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            painter.paint(g2, size);
            g2.dispose();
        }

        @Override
        public int getIconWidth() { return size; }

        @Override
        public int getIconHeight() { return size; }

        static Icon homeIcon(int size, Color color) {
            return ClassChucNang.AppIcons.home(size, color);
        }

        static Icon shieldIcon(int size, Color color) {
            return new SvgIcon(size, color, (g2, s) -> {
                int cx = s / 2;
                int topY = Math.round(s * 0.15f);
                int midY = Math.round(s * 0.52f);
                int botY = Math.round(s * 0.86f);
                int leftX = Math.round(s * 0.22f);
                int rightX = Math.round(s * 0.78f);
                g2.drawLine(cx, topY, rightX, Math.round(s * 0.25f));
                g2.drawLine(rightX, Math.round(s * 0.25f), rightX, midY);
                g2.drawLine(rightX, midY, cx, botY);
                g2.drawLine(cx, botY, leftX, midY);
                g2.drawLine(leftX, midY, leftX, Math.round(s * 0.25f));
                g2.drawLine(leftX, Math.round(s * 0.25f), cx, topY);
            });
        }

        static Icon exitIcon(int size, Color color) {
            return new SvgIcon(size, color, (g2, s) -> {
                int p1 = Math.round(s * 0.24f);
                int p2 = Math.round(s * 0.76f);
                g2.drawLine(p1, p1, p2, p2);
                g2.drawLine(p2, p1, p1, p2);
            });
        }
    }
}
