package TrangChu;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import javax.imageio.ImageIO;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;

import Admin.formTrangChuAdmin;
import ClassChucNang.ClassChuoiKetNoi;
import ClassChucNang.sidebar;
import ClassChucNang.sidebarNV;
import NhanVien.formTrangChuNhanVien;

public class TrangChu {

    // Bảng màu chủ đạo
    private static final Color MOONLIGHT   = Color.decode("#F0ECDD");
    private static final Color FROST_BLUE  = Color.decode("#8BA3C5");
    private static final Color STEEL       = Color.decode("#495B7D");
    private static final Color STORM       = Color.decode("#23354D");
    private static final Color OXFORD_BLUE = Color.decode("#02122F");

    private static final int SIDEBAR_EXPANDED_W  = 215;
    private static final int SIDEBAR_COLLAPSED_W = 58;

    private static final String BACKGROUND_IMAGE_PATH = "C:\\JavaProjectKnnn\\Gemini_Generated_Image_hw91pxhw91pxhw91.jpg";

    private static JLabel lblTrangThai;

    /**
     * Điểm vào chương trình.
     * args[0] là quyền hiển thị sidebar:
     * 0 = Admin  -> dùng ClassChucNang.sidebar
     * 1 = Nhân viên -> dùng ClassChucNang.sidebarNV
     */
    public static void main(String[] args) {
        int quyen = 0;
        if (args != null && args.length > 0) {
            try {
                quyen = Integer.parseInt(args[0].trim());
            } catch (NumberFormatException ex) {
                quyen = 0;
            }
        }
        final int quyenHienTai = quyen;

        // Bắt mọi lỗi văng ra EDT (kể cả java.lang.Error do Eclipse sinh class stub
        // "Unresolved compilation problem...") để hiện thông báo rõ ràng thay vì im lặng.
        Thread.setDefaultUncaughtExceptionHandler((t, ex) -> showStartupError(ex));
        System.setProperty("sun.awt.exception.handler", AwtErrorHandler.class.getName());

        SwingUtilities.invokeLater(() -> {
            try {
                createAndShow(quyenHienTai);
            } catch (Throwable ex) {
                showStartupError(ex);
            }
        });
    }

    /** Handler cho AWT (một số JDK gọi qua property này). */
    public static final class AwtErrorHandler {
        public void handle(Throwable ex) {
            showStartupError(ex);
        }
    }

    /** Hiện lỗi khởi động với hướng dẫn sửa (đặc biệt cho lỗi stub của Eclipse). */
    private static void showStartupError(Throwable ex) {
        if (ex == null) {
            return;
        }
        ex.printStackTrace();
        String msg = String.valueOf(ex.getMessage());
        boolean unresolved = msg.contains("Unresolved compilation problem")
                || msg.contains("cannot be resolved");
        String hint = unresolved
                ? "ĐÂY LÀ LỖI DO ECLIPSE TỰ BIÊN DỊCH CLASS LỖI (class stub) — KHÔNG PHẢI LỖI CODE.\n\n"
                    + "Cách sửa chắc chắn:\n"
                    + "  1) Đóng Eclipse.\n"
                    + "  2) Chạy file: C:\\JavaProjectKnnn\\clean.bat  (hoặc xoá thư mục bin và out)\n"
                    + "  3) Mở Eclipse → bấm F5 vào project KNNN_CK → Project > Clean...\n"
                    + "  4) Run lại.\n\n"
                    + "Hoặc chạy trực tiếp (không qua Eclipse): nhấp đúp run.bat\n"
                    + "  (run.bat biên dịch vào out\\ và chạy từ out\\ nên luôn sạch)."
                : "Hãy thử chạy run.bat để build sạch rồi chạy lại.\n"
                    + "Nếu chạy trong Eclipse: F5 (Refresh) project rồi Project > Clean...";
        Runnable show = () -> {
            try {
                JOptionPane.showMessageDialog(null,
                        "Không mở được ứng dụng!\n\n"
                                + ex.getClass().getName() + ":\n" + msg + "\n\n" + hint,
                        "Lỗi khởi động - KNNN",
                        JOptionPane.ERROR_MESSAGE);
            } catch (Throwable ignored) {
                // Không còn cách nào hiển thị — stack trace đã in ở trên.
            }
        };
        if (SwingUtilities.isEventDispatchThread()) {
            show.run();
        } else {
            try {
                SwingUtilities.invokeAndWait(show);
            } catch (Throwable ignored) {
                show.run();
            }
        }
    }

    private static void createAndShow(int quyenHienTai) {
            JFrame frame = new JFrame("Trang Chủ - Cửa Hàng Thương Mại SVT");
            frame.setSize(1060, 650);
            frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLayout(new BorderLayout());
            frame.getContentPane().setBackground(MOONLIGHT);

            // 1. Thanh header phía trên màu Storm (#23354D)
            JPanel topBar = new JPanel(new BorderLayout());
            topBar.setBackground(STORM);
            topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, OXFORD_BLUE),
                BorderFactory.createEmptyBorder(6, 14, 6, 14)
            ));

            JButton btnDangNhap = createTopButton("ĐĂNG NHẬP", SvgIcon.loginIcon(15, MOONLIGHT));
            JLabel lblBrandTop = new JLabel("SVT STORE  •  HỆ THỐNG QUẢN LÝ BÁN HÀNG", SwingConstants.RIGHT);
            lblBrandTop.setForeground(FROST_BLUE);
            lblBrandTop.setFont(new Font("SansSerif", Font.BOLD, 11));

            topBar.add(btnDangNhap, BorderLayout.WEST);
            topBar.add(lblBrandTop, BorderLayout.EAST);

            // 2. Vùng sân khấu chuyển cảnh mượt kiểu macOS
            SmoothStagePanel stagePanel = new SmoothStagePanel(MOONLIGHT);
            stagePanel.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

            JPanel homeView = createHomeSplitView(stagePanel);
            JPanel loginView = createEmbeddedLoginCard(frame, stagePanel);

            stagePanel.registerView("home", homeView);
            stagePanel.registerView("login", loginView);
            stagePanel.showViewInstant("home");

            btnDangNhap.addActionListener(e -> stagePanel.transitionTo("login"));

            // Thanh trạng thái dưới cùng
                        JPanel statusStrip = new JPanel(new BorderLayout());
            statusStrip.setBackground(new Color(0xEAE7DD));
            statusStrip.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0xD6D1C4)),
                BorderFactory.createEmptyBorder(8, 14, 8, 14)
            ));

            JPanel statusLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            statusLeft.setOpaque(false);
            JLabel dot = new JLabel("●");
            dot.setForeground(new Color(0x2EAD66));
            dot.setFont(new Font("SansSerif", Font.BOLD, 12));
            lblTrangThai = new JLabel("Trạng thái: Đang kết nối cơ sở dữ liệu...");
            lblTrangThai.setForeground(OXFORD_BLUE);
            lblTrangThai.setFont(new Font("SansSerif", Font.BOLD, 12));
            statusLeft.add(dot);
            statusLeft.add(lblTrangThai);

            // Kiểm tra kết nối CSDL ở chế độ nền — không chặn giao diện
            new SwingWorker<Boolean, Void>() {
                @Override
                protected Boolean doInBackground() {
                    return ClassChuoiKetNoi.testConnection();
                }

                @Override
                protected void done() {
                    try {
                        lblTrangThai.setText(get()
                            ? "Trạng thái: Đã kết nối cơ sở dữ liệu"
                            : "Trạng thái: CHƯA kết nối được cơ sở dữ liệu");
                    } catch (Exception ex) {
                        lblTrangThai.setText("Trạng thái: CHƯA kết nối được cơ sở dữ liệu");
                    }
                }
            }.execute();

            JLabel lblHint = new JLabel("Phím tắt: Ctrl + B để thu/mở thanh điều hướng");
            lblHint.setForeground(STEEL);
            lblHint.setFont(new Font("SansSerif", Font.PLAIN, 12));

            statusStrip.add(statusLeft, BorderLayout.WEST);
            statusStrip.add(lblHint, BorderLayout.EAST);

            JPanel centerWrapper = new JPanel(new BorderLayout());
            centerWrapper.setBackground(MOONLIGHT);
            centerWrapper.add(stagePanel, BorderLayout.CENTER);
            centerWrapper.add(statusStrip, BorderLayout.SOUTH);

            // 3. Sidebar bên trái thu gọn / mở rộng mượt mà
            //    Quyền 0 -> ClassChucNang.sidebar (Admin), Quyền 1 -> ClassChucNang.sidebarNV (Nhân viên)
            sidebar sideBar = (quyenHienTai == 1)
                ? new sidebarNV(SIDEBAR_EXPANDED_W, SIDEBAR_COLLAPSED_W)
                : new sidebar(SIDEBAR_EXPANDED_W, SIDEBAR_COLLAPSED_W);

            JButton btnSideHome = new JButton("Trang chủ", SvgIcon.homeIcon(16, MOONLIGHT));
            btnSideHome.setIconTextGap(8);
            btnSideHome.setFocusPainted(false);
            btnSideHome.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnSideHome.setFont(new Font("SansSerif", Font.BOLD, 12));
            btnSideHome.setBackground(STORM);
            btnSideHome.setForeground(MOONLIGHT);
            btnSideHome.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(FROST_BLUE, 1),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)
            ));
            btnSideHome.addActionListener(e -> stagePanel.transitionTo("home"));

            sideBar.addNavButton(btnSideHome, "Trang chủ");

            frame.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_B, KeyEvent.CTRL_DOWN_MASK), "toggleSidebar");
            frame.getRootPane().getActionMap().put("toggleSidebar", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    sideBar.toggle();
                }
            });

            frame.add(topBar, BorderLayout.NORTH);
            frame.add(sideBar, BorderLayout.WEST);
            frame.add(centerWrapper, BorderLayout.CENTER);

            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
    }

    // Dải CỔNG ĐĂNG NHẬP HỆ THỐNG SVT nằm Ở TRÊN (NORTH), hình banner SVT nằm Ở DƯỚI (CENTER)
    // Form trang chủ: hiển thị ngay khi mở app (portal + banner SVT giữ nguyên ảnh gốc)
    private static JPanel createHomeSplitView(SmoothStagePanel stagePanel) {
        JPanel container = new JPanel(new BorderLayout(0, 16));
        container.setBackground(MOONLIGHT);

        // 1) Cổng đăng nhập hệ thống SVT (trên)
        JPanel actionBarCard = new JPanel(new BorderLayout(16, 0));
        actionBarCard.setBackground(new Color(0xFAF8F2));
        actionBarCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xDCD7C9), 1),
                BorderFactory.createMatteBorder(0, 5, 0, 0, new Color(0xD4A75F))
            ),
            BorderFactory.createEmptyBorder(16, 20, 16, 20)
        ));

        JPanel leftInfo = new JPanel();
        leftInfo.setLayout(new BoxLayout(leftInfo, BoxLayout.Y_AXIS));
        leftInfo.setOpaque(false);

        JLabel lblBadge = new JLabel("HỆ THỐNG QUẢN LÝ NỘI BỘ", SvgIcon.shieldIcon(13, new Color(0xE2C06A)), SwingConstants.LEFT);
        lblBadge.setIconTextGap(6);
        lblBadge.setOpaque(true);
        lblBadge.setBackground(STORM);
        lblBadge.setForeground(MOONLIGHT);
        lblBadge.setFont(new Font("SansSerif", Font.BOLD, 10));
        lblBadge.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        lblBadge.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblTitle = new JLabel("CỔNG ĐĂNG NHẬP HỆ THỐNG SVT");
        lblTitle.setForeground(OXFORD_BLUE);
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 22));
        lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel subLine = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        subLine.setOpaque(false);
        subLine.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel sub1 = new JLabel("Đăng nhập bằng tài khoản");
        sub1.setForeground(STEEL);
        sub1.setFont(new Font("SansSerif", Font.PLAIN, 13));
        JLabel pillAdmin = makePill("Admin", new Color(0xFFF8E7), new Color(0x8A5A12), new Color(0xE8D3A3));
        JLabel sub2 = new JLabel("hoặc");
        sub2.setForeground(STEEL);
        sub2.setFont(new Font("SansSerif", Font.PLAIN, 13));
        JLabel pillNv = makePill("Nhân viên", new Color(0xEAF1FB), new Color(0x1E4F91), new Color(0xC9D8EE));
        JLabel sub3 = new JLabel("để bắt đầu làm việc.");
        sub3.setForeground(STEEL);
        sub3.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subLine.add(sub1); subLine.add(pillAdmin); subLine.add(sub2); subLine.add(pillNv); subLine.add(sub3);

        leftInfo.add(lblBadge);
        leftInfo.add(Box.createVerticalStrut(10));
        leftInfo.add(lblTitle);
        leftInfo.add(Box.createVerticalStrut(8));
        leftInfo.add(subLine);

        JPanel rightAction = new JPanel(new GridBagLayout());
        rightAction.setOpaque(false);
        JButton btnQuickLogin = new JButton("Mở form đăng nhập", SvgIcon.loginIcon(15, new Color(0xE2C06A)));
        btnQuickLogin.setIconTextGap(8);
        btnQuickLogin.setPreferredSize(new Dimension(200, 44));
        btnQuickLogin.setBackground(STORM);
        btnQuickLogin.setForeground(MOONLIGHT);
        btnQuickLogin.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnQuickLogin.setFocusPainted(false);
        btnQuickLogin.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnQuickLogin.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(0xD4A75F), 1),
            BorderFactory.createEmptyBorder(8, 14, 8, 14)
        ));
        btnQuickLogin.addActionListener(e -> stagePanel.transitionTo("login"));
        rightAction.add(btnQuickLogin);

        actionBarCard.add(leftInfo, BorderLayout.CENTER);
        actionBarCard.add(rightAction, BorderLayout.EAST);

        // 2) Banner SVT (giữ nguyên hình ảnh sản phẩm chính hãng)
        BannerCanvasPanel bannerFrame = new BannerCanvasPanel(loadBackgroundImage());
        bannerFrame.setBorder(BorderFactory.createLineBorder(new Color(0xDCD7C9), 1));

        container.add(actionBarCard, BorderLayout.NORTH);
        container.add(bannerFrame, BorderLayout.CENTER);
        return container;
    }

    private static JLabel makePill(String text, Color bg, Color fg, Color border) {
        JLabel l = new JLabel(text);
        l.setOpaque(true);
        l.setBackground(bg);
        l.setForeground(fg);
        l.setFont(new Font("SansSerif", Font.BOLD, 12));
        l.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(border, 1),
            BorderFactory.createEmptyBorder(2, 8, 2, 8)
        ));
        return l;
    }

    // Form Đăng nhập lồng trực tiếp vào khung Moonlight lớn
    private static JPanel createEmbeddedLoginCard(JFrame parentFrame, SmoothStagePanel stagePanel) {
        JPanel loginCard = new JPanel(new BorderLayout());
        loginCard.setBackground(MOONLIGHT);
        loginCard.setBorder(BorderFactory.createLineBorder(FROST_BLUE, 1));

        JPanel boxHeader = new JPanel(new BorderLayout());
        boxHeader.setBackground(STORM);
        boxHeader.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));

        JLabel lblBoxTitle = new JLabel("ĐĂNG NHẬP HỆ THỐNG", SvgIcon.shieldIcon(16, MOONLIGHT), SwingConstants.LEFT);
        lblBoxTitle.setIconTextGap(10);
        lblBoxTitle.setForeground(MOONLIGHT);
        lblBoxTitle.setFont(new Font("SansSerif", Font.BOLD, 14));
        boxHeader.add(lblBoxTitle, BorderLayout.WEST);

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(MOONLIGHT);
        formPanel.setBorder(BorderFactory.createEmptyBorder(20, 60, 20, 60));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 8, 10, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        Font labelFont = new Font("SansSerif", Font.BOLD, 13);
        Font inputFont = new Font("SansSerif", Font.PLAIN, 13);
        Dimension inputSize = new Dimension(290, 34);

        JLabel lblUser = new JLabel("Tài khoản:", SvgIcon.userIcon(16, OXFORD_BLUE), SwingConstants.LEFT);
        lblUser.setIconTextGap(8);
        lblUser.setForeground(OXFORD_BLUE);
        lblUser.setFont(labelFont);

        JTextField txtUser = new JTextField();
        txtUser.setPreferredSize(inputSize);
        txtUser.setFont(inputFont);
        txtUser.setBackground(Color.WHITE);
        txtUser.setForeground(OXFORD_BLUE);
        txtUser.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(FROST_BLUE, 1),
            BorderFactory.createEmptyBorder(4, 10, 4, 10)
        ));

        JLabel lblPass = new JLabel("Mật khẩu:", SvgIcon.lockIcon(16, OXFORD_BLUE), SwingConstants.LEFT);
        lblPass.setIconTextGap(8);
        lblPass.setForeground(OXFORD_BLUE);
        lblPass.setFont(labelFont);

        JPasswordField txtPass = new JPasswordField();
        txtPass.setPreferredSize(inputSize);
        txtPass.setFont(inputFont);
        txtPass.setBackground(Color.WHITE);
        txtPass.setForeground(OXFORD_BLUE);
        txtPass.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(FROST_BLUE, 1),
            BorderFactory.createEmptyBorder(4, 10, 4, 10)
        ));

        JLabel lblRole = new JLabel("Quyền:", SvgIcon.shieldIcon(16, OXFORD_BLUE), SwingConstants.LEFT);
        lblRole.setIconTextGap(8);
        lblRole.setForeground(OXFORD_BLUE);
        lblRole.setFont(labelFont);

        JComboBox<String> cboRole = new JComboBox<>(new String[] { "Admin", "Nhân viên" });
        cboRole.setPreferredSize(inputSize);
        cboRole.setFont(inputFont);
        cboRole.setBackground(Color.WHITE);
        cboRole.setForeground(OXFORD_BLUE);

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        formPanel.add(lblUser, gbc);
        gbc.gridx = 1; gbc.gridy = 0; gbc.weightx = 1;
        formPanel.add(txtUser, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        formPanel.add(lblPass, gbc);
        gbc.gridx = 1; gbc.gridy = 1; gbc.weightx = 1;
        formPanel.add(txtPass, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0;
        formPanel.add(lblRole, gbc);
        gbc.gridx = 1; gbc.gridy = 2; gbc.weightx = 1;
        formPanel.add(cboRole, gbc);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonPanel.setBackground(MOONLIGHT);
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));

        JButton btnLoginSubmit = new JButton("Đăng nhập", SvgIcon.loginIcon(15, MOONLIGHT));
        btnLoginSubmit.setIconTextGap(6);
        btnLoginSubmit.setPreferredSize(new Dimension(125, 36));
        btnLoginSubmit.setBackground(STORM);
        btnLoginSubmit.setForeground(MOONLIGHT);
        btnLoginSubmit.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnLoginSubmit.setFocusPainted(false);
        btnLoginSubmit.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JButton btnExit = new JButton("Thoát", SvgIcon.exitIcon(15, OXFORD_BLUE));
        btnExit.setIconTextGap(6);
        btnExit.setPreferredSize(new Dimension(105, 36));
        btnExit.setBackground(FROST_BLUE);
        btnExit.setForeground(OXFORD_BLUE);
        btnExit.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnExit.setFocusPainted(false);
        btnExit.setCursor(new Cursor(Cursor.HAND_CURSOR));

        buttonPanel.add(btnLoginSubmit);
        buttonPanel.add(btnExit);

        gbc.gridx = 1; gbc.gridy = 3; gbc.weightx = 1;
        formPanel.add(buttonPanel, gbc);

        Runnable handleLogin = () -> {
            String username = txtUser.getText().trim();
            String password = new String(txtPass.getPassword());
            String selectedRole = (String) cboRole.getSelectedItem();

            if (username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(
                    parentFrame,
                    "Vui lòng nhập đầy đủ tài khoản và mật khẩu!",
                    "Thiếu thông tin",
                    JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            // ===== Xác thực với cơ sở dữ liệu HeThongThuongMaiDienTuKNNN =====
            // Admin       -> bảng TaiKhoanAD
            // Nhân viên   -> bảng TaiKhoanNV
            boolean loginOK;
            try {
                loginOK = kiemTraTaiKhoan(username, password, selectedRole);
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(
                    parentFrame,
                    "Không kết nối được cơ sở dữ liệu!\n" + ex.getMessage(),
                    "Lỗi cơ sở dữ liệu",
                    JOptionPane.ERROR_MESSAGE
                );
                return;
            }

            if (loginOK) {
                JOptionPane.showMessageDialog(parentFrame,
                    "Đăng nhập thành công với quyền " + selectedRole + "!");
                txtUser.setText("");
                txtPass.setText("");
                stagePanel.showViewInstant("home");
                parentFrame.setVisible(false);
                parentFrame.dispose();

                try {
                    if ("Admin".equals(selectedRole)) {
                        formTrangChuAdmin adminForm = new formTrangChuAdmin(username);
                        adminForm.setVisible(true);
                    } else {
                        formTrangChuNhanVien nhanVienForm = new formTrangChuNhanVien(username);
                        nhanVienForm.setVisible(true);
                    }
                } catch (Throwable ex) {
                    // Tránh trường hợp app "tắt luôn" không rõ lý do: hiện lỗi rồi mở lại đăng nhập.
                    ex.printStackTrace();
                    String chiTiet = String.valueOf(ex.getMessage());
                    JOptionPane.showMessageDialog(null,
                        "Không mở được màn hình chính sau khi đăng nhập!\n\n"
                            + ex.getClass().getSimpleName() + ": " + chiTiet + "\n\n"
                            + "Nếu thấy \"Unresolved compilation problems\" → trong Eclipse bấm F5 (Refresh) "
                            + "rồi Project > Clean… và chạy lại (hoặc dùng run.bat).",
                        "Lỗi khởi động màn hình chính",
                        JOptionPane.ERROR_MESSAGE);
                    String quyen = "Admin".equals(selectedRole) ? "0" : "1";
                    SwingUtilities.invokeLater(() -> TrangChu.main(new String[]{quyen}));
                }
            } else {
                String bang = "Admin".equals(selectedRole) ? "TaiKhoanAD" : "TaiKhoanNV";
                JOptionPane.showMessageDialog(
                    parentFrame,
                    "Sai tài khoản, mật khẩu hoặc sai quyền!\n"
                        + "Tài khoản phải có trong bảng " + bang + " (vd: admin_nam / 123456).",
                    "Đăng nhập thất bại",
                    JOptionPane.ERROR_MESSAGE
                );
            }
        };

        btnLoginSubmit.addActionListener(e -> handleLogin.run());
        txtPass.addActionListener(e -> handleLogin.run());

        btnExit.addActionListener(e -> {
            txtUser.setText("");
            txtPass.setText("");
            stagePanel.transitionTo("home");
        });

        JPanel centerHolder = new JPanel(new GridBagLayout());
        centerHolder.setBackground(MOONLIGHT);
        centerHolder.add(formPanel);

        loginCard.add(boxHeader, BorderLayout.NORTH);
        loginCard.add(centerHolder, BorderLayout.CENTER);

        return loginCard;
    }

    /**
     * Kiểm tra tài khoản trên cơ sở dữ liệu SQL Server (HeThongThuongMaiDienTuKNNN).
     * Dùng PreparedStatement với tham số nên an toàn chống SQL Injection.
     *
     * @param tenDangNhap  tài khoản người dùng nhập
     * @param matKhau      mật khẩu người dùng nhập
     * @param selectedRole "Admin" → bảng {@code TaiKhoanAD},
     *                     "Nhân viên" → bảng {@code TaiKhoanNV}
     * @return {@code true} nếu tồn tại đúng cặp TenDangNhap + MatKhau
     * @throws SQLException nếu không kết nối / truy vấn được cơ sở dữ liệu
     */
    private static boolean kiemTraTaiKhoan(String tenDangNhap, String matKhau, String selectedRole)
            throws SQLException {

        String sql = "Admin".equals(selectedRole)
            ? "SELECT 1 FROM TaiKhoanAD WHERE TenDangNhap = ? AND MatKhau = ?"
            : "SELECT 1 FROM TaiKhoanNV WHERE TenDangNhap = ? AND MatKhau = ?";

        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, tenDangNhap);
            ps.setString(2, matKhau);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next(); // có dòng trả về → khớp tài khoản
            }
        }
    }

    private static Image loadBackgroundImage() {
        File imgFile = new File(BACKGROUND_IMAGE_PATH);
        if (!imgFile.exists() || !imgFile.isFile()) {
            System.err.println("Không tìm thấy file ảnh nền tại: " + imgFile.getAbsolutePath());
            return null;
        }
        try {
            return ImageIO.read(imgFile);
        } catch (IOException e) {
            System.err.println("Lỗi đọc ảnh nền: " + e.getMessage());
            return null;
        }
    }

    private static JButton createTopButton(String text, Icon icon) {
        JButton btn = new JButton(text, icon);
        btn.setIconTextGap(6);
        btn.setFont(new Font("SansSerif", Font.BOLD, 11));
        btn.setForeground(MOONLIGHT);
        btn.setBackground(STORM);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private static double easeOutCubic(double t) {
        double clamped = Math.max(0.0, Math.min(1.0, t));
        double inv = 1.0 - clamped;
        return 1.0 - inv * inv * inv;
    }

    private static class BannerCanvasPanel extends JPanel {
        private final Image bannerImg;

        BannerCanvasPanel(Image bannerImg) {
            this.bannerImg = bannerImg;
            setBackground(OXFORD_BLUE);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            int panelW = getWidth();
            int panelH = getHeight();

            if (bannerImg != null && panelW > 0 && panelH > 0) {
                int imgW = bannerImg.getWidth(this);
                int imgH = bannerImg.getHeight(this);
                if (imgW > 0 && imgH > 0) {
                    double scale = Math.max((double) panelW / imgW, (double) panelH / imgH);
                    int drawW = (int) Math.round(imgW * scale);
                    int drawH = (int) Math.round(imgH * scale);
                    int drawX = (panelW - drawW) / 2;
                    int drawY = (panelH - drawH) / 2;
                    g2.drawImage(bannerImg, drawX, drawY, drawW, drawH, this);
                }
            } else {
                g2.setColor(STORM);
                g2.fillRect(0, 0, panelW, panelH);
            }
            g2.dispose();
        }
    }

    private static class SmoothStagePanel extends JPanel {
        private final Color bgColor;
        private final CardLayout cardLayout = new CardLayout();
        private final JPanel cardContainer = new JPanel(cardLayout);

        private String currentKey;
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
            currentKey = key;
            cardLayout.show(cardContainer, key);
            transitionAlpha = 1.0f;
            slideOffsetY = 0;
            repaint();
        }

        void transitionTo(String key) {
            if (key.equals(currentKey) && transitionAlpha >= 0.99f) {
                return;
            }
            currentKey = key;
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

        static Icon loginIcon(int size, Color color) {
            return new SvgIcon(size, color, (g2, s) -> {
                int doorX = Math.round(s * 0.52f);
                int doorW = Math.round(s * 0.34f);
                int doorY = Math.round(s * 0.16f);
                int doorH = Math.round(s * 0.68f);
                g2.drawRoundRect(doorX, doorY, doorW, doorH, 3, 3);

                int midY = s / 2;
                int arrowStartX = Math.round(s * 0.14f);
                int arrowEndX = Math.round(s * 0.66f);
                g2.drawLine(arrowStartX, midY, arrowEndX, midY);
                g2.drawLine(arrowEndX - Math.round(s * 0.16f), midY - Math.round(s * 0.16f), arrowEndX, midY);
                g2.drawLine(arrowEndX - Math.round(s * 0.16f), midY + Math.round(s * 0.16f), arrowEndX, midY);
            });
        }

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

        static Icon userIcon(int size, Color color) {
            return new SvgIcon(size, color, (g2, s) -> {
                int headD = Math.round(s * 0.34f);
                g2.drawOval((s - headD) / 2, Math.round(s * 0.16f), headD, headD);
                int arcW = Math.round(s * 0.64f);
                int arcH = Math.round(s * 0.34f);
                g2.drawArc((s - arcW) / 2, Math.round(s * 0.54f), arcW, arcH, 0, 180);
            });
        }

        static Icon lockIcon(int size, Color color) {
            return new SvgIcon(size, color, (g2, s) -> {
                int bodyX = Math.round(s * 0.24f);
                int bodyY = Math.round(s * 0.45f);
                int bodyW = Math.round(s * 0.52f);
                int bodyH = Math.round(s * 0.40f);
                g2.drawRoundRect(bodyX, bodyY, bodyW, bodyH, 3, 3);
                int arcW = Math.round(s * 0.32f);
                int arcH = Math.round(s * 0.34f);
                g2.drawArc((s - arcW) / 2, Math.round(s * 0.16f), arcW, arcH, 0, 180);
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
