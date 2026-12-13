package ClassChucNang;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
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
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.geom.Arc2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Form Đổi Mật Khẩu Tài Khoản (Swing) — chuyển thể từ mẫu HTML
 * "Đổi Mật Khẩu Tài Khoản" sang giao diện Swing của dự án KNNN_CK.
 *
 * <p><b>Chức năng:</b></p>
 * <ul>
 *   <li>Khóa theo phiên đăng nhập: vai trò / mã tài khoản / tên đăng nhập chỉ đọc —
 *       chỉ đổi được mật khẩu của chính tài khoản đang đăng nhập.</li>
 *   <li>Kiểm tra: nhập đủ · mật khẩu mới ≥ 6 ký tự · khác mật khẩu hiện tại ·
 *       xác nhận khớp.</li>
 *   <li>Thanh đo độ mạnh mật khẩu + 4 quy tắc (độ dài, khác hiện tại,
 *       hoa & thường, số & ký tự đặc biệt).</li>
 *   <li><b>Ghi vào SQL Server thật</b> qua {@link ClassChuoiKetNoi} bằng
 *       {@code PreparedStatement} (chống SQL Injection).</li>
 * </ul>
 *
 * <p><b>Color Palette (cùng dự án):</b></p>
 * <ul>
 *   <li>{@code Moonlight  #F0ECDD} — nền form.</li>
 *   <li>{@code Frost Blue #8BA3C5} — viền phụ, icon phụ.</li>
 *   <li>{@code Steel      #495B7D} — chữ phụ, placeholder.</li>
 *   <li>{@code Storm      #23354D} — header, nút chính.</li>
 *   <li>{@code Oxford Blue #02122F} — chỗ đậm nhất: chữ tiêu đề.</li>
 *   <li>{@code Gold Accent #D4A75F} — badge "Bảo mật tài khoản"
 *       (lấy từ mẫu HTML).</li>
 * </ul>
 *
 * <p><b>Cách mở:</b></p>
 * <pre>
 *   new formDoiMatKhau(formDoiMatKhau.SessionAccount.nhanVien("NV01", "nv_minh")).setVisible(true);
 *   new formDoiMatKhau(formDoiMatKhau.SessionAccount.admin("AD01", "admin_nam")).setVisible(true);
 * </pre>
 */
public class formDoiMatKhau extends JFrame {

    // ===== Bảng màu chủ đạo =====
    private static final Color MOONLIGHT    = Color.decode("#F0ECDD");
    private static final Color FROST_BLUE   = Color.decode("#8BA3C5");
    private static final Color STEEL        = Color.decode("#495B7D");
    private static final Color STORM        = Color.decode("#23354D");
    private static final Color OXFORD_BLUE  = Color.decode("#02122F");
    private static final Color GOLD_ACCENT  = Color.decode("#D4A75F");

    // ===== Màu trạng thái (thông báo + độ mạnh) =====
    private static final Color OK_BG        = Color.decode("#ECFDF5");
    private static final Color OK_FG        = Color.decode("#065F46");
    private static final Color OK_BORDER    = Color.decode("#A7F3D0");
    private static final Color ERR_BG       = Color.decode("#FFF1F2");
    private static final Color ERR_FG       = Color.decode("#9F1239");
    private static final Color ERR_BORDER   = Color.decode("#FECDD3");

    private static final Color STRENGTH_LOW   = Color.decode("#E11D48"); // Yếu
    private static final Color STRENGTH_MID   = Color.decode("#F59E0B"); // Trung bình
    private static final Color STRENGTH_HIGH  = Color.decode("#10B981"); // Mạnh
    private static final Color STRENGTH_EMPTY = Color.decode("#CBD5E1"); // Chưa nhập

    private static final Color CARD_BG      = Color.WHITE;
    private static final Color CARD_BORDER  = Color.decode("#D6DCE6");
    private static final Color FIELD_BORDER = Color.decode("#CBD5E1");

    // ===== Phiên đăng nhập (khóa cứng — không đổi được trên UI) =====
    public static class SessionAccount {
        public final String tableName;  // vd TaiKhoanNV
        public final String idCol;      // vd MaNV
        public final String idType;     // "varchar(20)" | "int" | ...
        public final String accountId;  // vd NV01
        public final String username;   // vd nv_minh
        public final String roleLabel;  // vd Nhân viên

        public SessionAccount(String tableName, String idCol, String idType,
                              String accountId, String username, String roleLabel) {
            this.tableName  = tableName;
            this.idCol      = idCol;
            this.idType     = idType;
            this.accountId  = accountId;
            this.username   = username;
            this.roleLabel  = roleLabel;
        }

        /** Phiên nhân viên → bảng {@code TaiKhoanNV(MaNV)}. */
        public static SessionAccount nhanVien(String maNV, String tenDangNhap) {
            return new SessionAccount("TaiKhoanNV", "MaNV", "varchar(20)",
                    maNV, tenDangNhap, "Nhân viên");
        }

        /** Phiên admin → bảng {@code TaiKhoanAD(MaAdmin)}. */
        public static SessionAccount admin(String maAdmin, String tenDangNhap) {
            return new SessionAccount("TaiKhoanAD", "MaAdmin", "varchar(20)",
                    maAdmin, tenDangNhap, "Quản trị viên");
        }


    }

    private final SessionAccount session;

    // ===== Thành phần giao diện =====
    private JTextField txtRole;         // Vai trò (chỉ đọc — KHÔNG lộ tên bảng/cột)
    private JTextField txtAccountId;
    private JTextField txtUsername;
    private JPasswordField txtCurrent;
    private JPasswordField txtNew;
    private JPasswordField txtConfirm;

    private JPanel msgPanel;
    private JLabel msgLabel;

    private StrengthBar strengthBar;
    private JLabel lblStrengthLabel;
    private JLabel ruleLength;
    private JLabel ruleDiff;
    private JLabel ruleUpperLower;
    private JLabel ruleNumSpecial;

    // =====================================================================
    //  Constructeur
    // =====================================================================

    /** Form demo (phiên NV01 · nv_minh) — dùng cho chạy thử standalone. */
    public formDoiMatKhau() {
        this(SessionAccount.nhanVien("NV01", "nv_minh"));
    }

    public formDoiMatKhau(SessionAccount session) {
        this.session = (session != null) ? session
                : SessionAccount.nhanVien("NV01", "nv_minh");
        initUI();
        applySessionToForm();
        evaluatePasswordStrength();
    }

    /** Chạy thử độc lập: {@code java -cp bin;lib\mssql-jdbc-*.jar ClassChucNang.formDoiMatKhau} */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new formDoiMatKhau().setVisible(true));
    }

    // =====================================================================
    //  Xây dựng giao diện
    // =====================================================================

    private void initUI() {
        setTitle("Đổi Mật Khẩu Tài Khoản — SVT STORE");
        setSize(620, 820);
        setMinimumSize(new Dimension(560, 700));
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(MOONLIGHT);

        add(buildHeader(), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(MOONLIGHT);
        center.setBorder(BorderFactory.createEmptyBorder(14, 18, 18, 18));
        center.add(buildSessionStrip(), BorderLayout.NORTH);
        center.add(buildFormScroll(), BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);
    }

    /** Header Storm: badge vàng + tiêu đề + icon khóa (theo mẫu HTML). */
    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(STORM);
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, OXFORD_BLUE),
            BorderFactory.createEmptyBorder(12, 18, 12, 18)
        ));

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new javax.swing.BoxLayout(titleBox, javax.swing.BoxLayout.Y_AXIS));

        JLabel lblBadge = new JLabel("BẢO MẬT TÀI KHOẢN");
        lblBadge.setOpaque(true);
        lblBadge.setBackground(GOLD_ACCENT);
        lblBadge.setForeground(OXFORD_BLUE);
        lblBadge.setFont(new Font("SansSerif", Font.BOLD, 10));
        lblBadge.setHorizontalAlignment(SwingConstants.CENTER);
        lblBadge.setBorder(BorderFactory.createEmptyBorder(2, 10, 2, 10));
        lblBadge.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblTitle = new JLabel("Đổi Mật Khẩu Tài Khoản");
        lblTitle.setForeground(Color.WHITE);
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 19));
        lblTitle.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        titleBox.add(lblBadge);
        titleBox.add(lblTitle);

        // Icon khóa trong ô bo góc mờ (như mẫu HTML)
        JPanel iconBox = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 28));     // nền trắng 10%
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                g2.dispose();
                lockIcon(getWidth(), GOLD_ACCENT).paintIcon(this, g,
                        (getWidth() - 24) / 2, (getHeight() - 24) / 2);
            }
        };
        iconBox.setPreferredSize(new Dimension(46, 46));
        iconBox.setOpaque(false);

        header.add(titleBox, BorderLayout.CENTER);
        header.add(iconBox, BorderLayout.EAST);
        return header;
    }

    /** Thanh phiên đăng nhập: chấm xanh + tài khoản hiện tại (chỉ đọc). */
    private JPanel buildSessionStrip() {
        JPanel strip = new JPanel(new BorderLayout());
        strip.setBackground(CARD_BG);
        strip.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(CARD_BORDER),
            BorderFactory.createEmptyBorder(8, 14, 8, 14)
        ));

        JLabel lblDot = new JLabel("  ");
        lblDot.setOpaque(true);
        lblDot.setBackground(Color.decode("#10B981"));
        lblDot.setDisabledIcon(null);

        JLabel lblSession = new JLabel("  ", SwingConstants.LEFT);
        lblSession.setName("sessionBadge");

        JPanel line1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        line1.setOpaque(false);
        line1.add(makeDot());
        line1.add(lblSession);

        JLabel lblHint = new JLabel(
            "Chỉ tài khoản đang đăng nhập mới có thể đổi mật khẩu của chính mình.");
        lblHint.setForeground(STEEL);
        lblHint.setFont(new Font("SansSerif", Font.PLAIN, 11));

        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new javax.swing.BoxLayout(box, javax.swing.BoxLayout.Y_AXIS));
        box.add(line1);
        box.add(lblHint);

        strip.add(box, BorderLayout.CENTER);
        lblSession.putClientProperty("sessionLabel", Boolean.TRUE);
        this.lblSession = lblSession;
        return strip;
    }

    private JLabel lblSession;   // hiển thị "NV01 · nv_minh"

    private JLabel makeDot() {
        JLabel dot = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.decode("#10B981"));
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        dot.setPreferredSize(new Dimension(9, 9));
        dot.setOpaque(false);
        return dot;
    }

    /** Cuộn toàn bộ khối form (card trắng). */
    private JScrollPane buildFormScroll() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(CARD_BORDER),
            BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.insets = new Insets(6, 0, 6, 0);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;

        // --- Hộp thông báo (ẩn ban đầu) ---
        msgPanel = new JPanel(new BorderLayout());
        msgPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(ERR_BORDER),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        msgLabel = new JLabel(" ");
        msgLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        msgPanel.add(msgLabel, BorderLayout.CENTER);
        msgPanel.setVisible(false);
        card.add(msgPanel, gbc);
        gbc.gridy++;

        // --- Vai trò (chỉ đọc — chỉ hiện vai trò, KHÔNG hiện tên bảng/cột) ---
        card.add(buildFieldLabel("Vai trò"), gbc);
        gbc.gridy++;

        txtRole = new JTextField();
        styleField(txtRole, true);
        card.add(txtRole, gbc);
        gbc.gridy++;

        JLabel roleHint = new JLabel("Ô chỉ đọc — vai trò lấy theo phiên đăng nhập hiện tại.");
        roleHint.setForeground(STEEL);
        roleHint.setFont(new Font("SansSerif", Font.PLAIN, 11));
        card.add(roleHint, gbc);
        gbc.gridy++;

        // --- Mã tài khoản | Tên đăng nhập (2 cột, chỉ đọc) ---
        JPanel idRow = new JPanel(new GridBagLayout());
        idRow.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(0, 0, 0, 8);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;

        c.gridx = 0; c.gridy = 0;
        idRow.add(buildFieldLabel("Mã tài khoản (theo phiên)"), c);
        c.gridx = 1; c.gridy = 0;
        idRow.add(buildFieldLabel("Tên đăng nhập (theo phiên)"), c);

        txtAccountId = new JTextField();
        txtUsername = new JTextField();
        styleField(txtAccountId, true);
        styleField(txtUsername, true);

        c.gridx = 0; c.gridy = 1;
        idRow.add(txtAccountId, c);
        c.gridx = 1; c.gridy = 1;
        c.insets = new Insets(0, 8, 0, 0);
        idRow.add(txtUsername, c);

        card.add(idRow, gbc);
        gbc.gridy++;

        // --- Mật khẩu hiện tại ---
        card.add(buildFieldLabel("Mật khẩu hiện tại"), gbc);
        gbc.gridy++;
        txtCurrent = buildPasswordField("Nhập mật khẩu hiện tại");
        card.add(withToggle(txtCurrent), gbc);
        gbc.gridy++;

        // --- Mật khẩu mới + độ mạnh ---
        card.add(buildFieldLabel("Mật khẩu mới"), gbc);
        gbc.gridy++;
        txtNew = buildPasswordField("Nhập mật khẩu mới (tối thiểu 6 ký tự)");
        card.add(withToggle(txtNew), gbc);
        gbc.gridy++;

        card.add(buildStrengthSection(), gbc);
        gbc.gridy++;

        // --- Xác nhận ---
        card.add(buildFieldLabel("Xác nhận mật khẩu mới"), gbc);
        gbc.gridy++;
        txtConfirm = buildPasswordField("Nhập lại mật khẩu mới");
        card.add(withToggle(txtConfirm), gbc);
        gbc.gridy++;

        // --- Nút hành động ---
        card.add(buildButtons(), gbc);
        gbc.gridy++;

        attachStrengthListeners();

        JScrollPane scroll = new JScrollPane(card);
        scroll.setBorder(BorderFactory.createLineBorder(CARD_BORDER));
        scroll.setBackground(MOONLIGHT);
        scroll.getViewport().setBackground(CARD_BG);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return scroll;
    }

    private JLabel buildFieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setForeground(OXFORD_BLUE);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        return lbl;
    }

    /** Ô nhập: viền bo nhẹ, font 13 — readonly = màu xám + không cursor text. */
    private void styleField(JTextField f, boolean readOnly) {
        f.setFont(new Font("SansSerif", Font.PLAIN, 13));
        f.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(readOnly ? CARD_BORDER : FIELD_BORDER),
            BorderFactory.createEmptyBorder(7, 10, 7, 10)
        ));
        f.setCaretColor(OXFORD_BLUE);
        f.setForeground(readOnly ? STEEL : OXFORD_BLUE);
        f.setBackground(readOnly ? Color.decode("#F1F5F9") : Color.WHITE);
        f.setEditable(!readOnly);
        if (readOnly) {
            f.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
        }
    }

    private JPasswordField buildPasswordField(String placeholder) {
        JPasswordField pf = new JPasswordField() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getPassword().length == 0 && (getEchoChar() != 0)) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setFont(getFont());
                    g2.setColor(new Color(148, 163, 184));      // placeholder slate-400
                    g2.drawString(placeholder, 10, getHeight() / 2 + 5);
                    g2.dispose();
                }
            }
        };
        styleField(pf, false);
        return pf;
    }

    /**
     * Ô mật khẩu + nút "Hiện/Ẩn" — nút được <b>đè lên mép phải</b> của ô
     * (ô luôn chiếm trọn chiều rộng, chừa sẵn lề 70px) nên không bao giờ bị
     * bóp mất chữ kể cả khi cửa sổ hẹp.
     */
    private JPanel withToggle(JPasswordField pf) {
        final int RIGHT_PAD = 70;                    // chừa chỗ cho nút trong viền ô

        pf.setColumns(18);                          // đủ rộng ngay cả khi chưa gõ gì
        pf.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(FIELD_BORDER),
            BorderFactory.createEmptyBorder(7, 10, 7, RIGHT_PAD)
        ));

        final JButton btnToggle = new JButton("Hiện");
        btnToggle.setFocusPainted(false);
        btnToggle.setFont(new Font("SansSerif", Font.BOLD, 11));
        btnToggle.setForeground(STORM);
        btnToggle.setBackground(Color.decode("#F1F5F9"));
        btnToggle.setBorder(BorderFactory.createLineBorder(FIELD_BORDER));
        btnToggle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        Dimension btnSize = new Dimension(56, 24);
        btnToggle.setPreferredSize(btnSize);
        btnToggle.setMinimumSize(btnSize);          // chặn BorderLayout bóp nhỏ
        btnToggle.setMaximumSize(btnSize);
        btnToggle.setMargin(new Insets(0, 0, 0, 0));
        btnToggle.addActionListener(e -> {
            boolean hidden = pf.getEchoChar() != 0;
            pf.setEchoChar(hidden ? (char) 0 : '\u2022');
            btnToggle.setText(hidden ? "Ẩn" : "Hiện");
        });

        JPanel wrap = new JPanel(null) {
            @Override
            public Dimension getPreferredSize() {
                Dimension d = pf.getPreferredSize();
                return new Dimension(Math.max(d.width, 200), Math.max(d.height, 34));
            }

            @Override
            public Dimension getMinimumSize() {
                return getPreferredSize();           // không cho GridBag nén xuống
            }

            @Override
            public void doLayout() {
                int w = getWidth(), h = getHeight();
                int bw = btnToggle.getPreferredSize().width;
                int bh = btnToggle.getPreferredSize().height;
                pf.setBounds(0, 0, w, h);
                btnToggle.setBounds(w - bw - 8, Math.max(0, (h - bh) / 2), bw, bh);
            }
        };
        wrap.setBackground(Color.WHITE);
        wrap.add(pf);
        wrap.add(btnToggle);
        return wrap;
    }

    /** Thanh độ mạnh + nhãn + 4 quy tắc (theo mẫu HTML). */
    private JPanel buildStrengthSection() {
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new javax.swing.BoxLayout(box, javax.swing.BoxLayout.Y_AXIS));

        // Dòng: nhãn độ mạnh
        JLabel lblCap = new JLabel("Độ mạnh mật khẩu:");
        lblCap.setForeground(STEEL);
        lblCap.setFont(new Font("SansSerif", Font.PLAIN, 11));

        lblStrengthLabel = new JLabel("Chưa nhập");
        lblStrengthLabel.setForeground(STEEL);
        lblStrengthLabel.setFont(new Font("SansSerif", Font.BOLD, 11));

        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.add(lblCap, BorderLayout.WEST);
        row.add(lblStrengthLabel, BorderLayout.EAST);

        strengthBar = new StrengthBar();
        strengthBar.setPreferredSize(new Dimension(0, 9));
        strengthBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 9));

        ruleLength      = ruleLabel("• Tối thiểu 6 ký tự");
        ruleDiff        = ruleLabel("• Khác mật khẩu hiện tại");
        ruleUpperLower  = ruleLabel("• Có cả chữ hoa & chữ thường");
        ruleNumSpecial  = ruleLabel("• Có chữ số & ký tự đặc biệt");

        JPanel rules1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        rules1.setOpaque(false);
        rules1.add(ruleLength);
        rules1.add(ruleDiff);

        JPanel rules2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        rules2.setOpaque(false);
        rules2.add(ruleUpperLower);
        rules2.add(ruleNumSpecial);

        box.add(row);
        box.add(Box(borders(strengthBar, 4, 6, 4, 2)));
        box.add(rules1);
        box.add(rules2);
        return box;
    }

    private JLabel ruleLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setForeground(STEEL);
        lbl.setFont(new Font("SansSerif", Font.PLAIN, 11));
        return lbl;
    }

    private JPanel borders(Component child, int t, int l, int b, int r) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(t, l, b, r));
        p.add(child);
        return p;
    }

    private JPanel Box(JPanel p) {           // helper đặt tên thân thiện với layout dọc
        return p;
    }

    private JPanel buildButtons() {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));

        JButton btnSubmit = new JButton("Xác nhận đổi mật khẩu");
        btnSubmit.setBackground(STORM);
        btnSubmit.setForeground(Color.WHITE);
        btnSubmit.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnSubmit.setFocusPainted(false);
        btnSubmit.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnSubmit.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
        btnSubmit.addActionListener(e -> doChangePassword());

        // --- Nút phụ: Quay lại (đóng form) + Làm mới ---
        JButton btnBack = new JButton("← Quay lại");
        btnBack.setBackground(Color.WHITE);
        btnBack.setForeground(STEEL);
        btnBack.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnBack.setFocusPainted(false);
        btnBack.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnBack.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(FIELD_BORDER),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        btnBack.setToolTipText("Đóng form đổi mật khẩu và quay lại");
        btnBack.addActionListener(e -> {
            dispose();                               // đóng form — quay lại màn hình chính
        });

        JButton btnReset = new JButton("Làm mới");
        btnReset.setBackground(Color.WHITE);
        btnReset.setForeground(OXFORD_BLUE);
        btnReset.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnReset.setFocusPainted(false);
        btnReset.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnReset.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(FIELD_BORDER),
            BorderFactory.createEmptyBorder(8, 14, 8, 14)
        ));
        btnReset.addActionListener(e -> resetForm());

        JPanel rightBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightBtns.setOpaque(false);
        rightBtns.add(btnBack);
        rightBtns.add(btnReset);

        row.add(btnSubmit, BorderLayout.CENTER);
        row.add(rightBtns, BorderLayout.EAST);
        return row;
    }

    // =====================================================================
    //  Ràng buộc & độ mạnh mật khẩu
    // =====================================================================

    private void attachStrengthListeners() {
        DocumentListener dl = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e)  { evaluatePasswordStrength(); }
            @Override public void removeUpdate(DocumentEvent e)  { evaluatePasswordStrength(); }
            @Override public void changedUpdate(DocumentEvent e) { evaluatePasswordStrength(); }
        };
        txtCurrent.getDocument().addDocumentListener(dl);
        txtNew.getDocument().addDocumentListener(dl);
    }

    /**
     * Cập nhật thanh đo độ mạnh + 4 quy tắc — công thức y như mẫu HTML:
     * ≥6 ký tự +25 · ≥10 ký tự +15 · hoa & thường +30 · số & ký tự đặc biệt +30.
     */
    private void evaluatePasswordStrength() {
        String currentPw = new String(txtCurrent.getPassword());
        String newPw = new String(txtNew.getPassword());

        boolean hasLength       = newPw.length() >= 6;
        boolean isDifferent     = newPw.length() > 0 && !newPw.equals(currentPw);
        boolean hasUpperLower   = !newPw.equals(newPw.toLowerCase()) && !newPw.equals(newPw.toUpperCase());
        boolean hasNumSpecial   = newPw.matches(".*\\d.*") && !newPw.matches("[A-Za-z0-9]*");

        setRule(ruleLength, hasLength);
        setRule(ruleDiff, isDifferent);
        setRule(ruleUpperLower, hasUpperLower);
        setRule(ruleNumSpecial, hasNumSpecial);

        int score = 0;
        if (newPw.length() >= 6)  score += 25;
        if (newPw.length() >= 10) score += 15;
        if (hasUpperLower)         score += 30;
        if (hasNumSpecial)         score += 30;
        if (newPw.isEmpty())       score = 0;

        Color color;
        String text;
        if (score == 0)          { color = STRENGTH_EMPTY; text = "Chưa nhập"; }
        else if (score < 50)     { color = STRENGTH_LOW;   text = "Yếu"; }
        else if (score < 80)     { color = STRENGTH_MID;   text = "Trung bình"; }
        else                     { color = STRENGTH_HIGH;  text = "Mạnh"; }

        strengthBar.setValue(Math.min(100, score), color);
        lblStrengthLabel.setText(text);
        lblStrengthLabel.setForeground(score == 0 ? STEEL : color);
    }

    private void setRule(JLabel lbl, boolean passed) {
        lbl.setForeground(passed ? Color.decode("#059669") : STEEL);
    }

    /** Thanh bo tròn — vẽ nền xám + vạch màu theo điểm. */
    private static class StrengthBar extends JPanel {
        private int value = 0;
        private Color fill = STRENGTH_EMPTY;

        void setValue(int value, Color fill) {
            this.value = value;
            this.fill = fill;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int h = getHeight() - 1;
            g2.setColor(new Color(226, 232, 240));
            g2.fill(new RoundRectangle2D.Float(0, 0.5f, getWidth() - 1, h, h, h));
            int w = (int) ((getWidth() - 1) * (value / 100.0));
            if (w > h) {
                g2.setColor(fill);
                g2.fill(new RoundRectangle2D.Float(0, 0.5f, w, h, h, h));
            }
            g2.dispose();
        }
    }

    // =====================================================================
    //  Logic nghiệp vụ
    // =====================================================================

    /** Đồng bộ form theo phiên đăng nhập (các ô định danh chỉ đọc). */
    private void applySessionToForm() {
        txtRole.setText(session.roleLabel);           // chỉ hiện vai trò — không lộ tên bảng
        txtAccountId.setText(session.accountId);
        txtUsername.setText(session.username);
        if (lblSession != null) {
            lblSession.setText(session.roleLabel + ":  " + session.accountId
                    + " · " + session.username);
        }
    }

    /** Hiển thị hộp thông báo (thay cho alert của HTML). */
    private void showMessage(boolean success, String text) {
        msgLabel.setText("<html><b>" + (success ? "✓ " : "✕ ") + "</b>" + text + "</html>");
        msgLabel.setForeground(success ? OK_FG : ERR_FG);
        msgPanel.setBackground(success ? OK_BG : ERR_BG);
        msgPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(success ? OK_BORDER : ERR_BORDER),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        msgPanel.setVisible(true);
        msgPanel.revalidate();
    }

    private void hideMessage() {
        msgPanel.setVisible(false);
    }

    /**
     * Kiểm tra hợp lệ rồi <b>UPDATE mật khẩu trong SQL Server</b>.
     *
     * <p>Câu lệnh (dùng PreparedStatement — giá trị do driver truyền, không nối chuỗi):</p>
     * <pre>
     * UPDATE dbo.{bảng theo phiên}
     * SET MatKhau = ?
     * WHERE {mã tài khoản} = ? AND TenDangNhap = ? AND MatKhau = ?
     * </pre>
     */
    private void doChangePassword() {
        hideMessage();

        // 1) Đối chiếu phiên — phòng trường hợp ô bị sửa bằng cách khác
        if (!session.roleLabel.equals(txtRole.getText().trim())
                || !session.accountId.equals(txtAccountId.getText().trim())
                || !session.username.equals(txtUsername.getText().trim())) {
            applySessionToForm();
            showMessage(false, "Từ chối thao tác: bạn chỉ được đổi mật khẩu của chính tài khoản "
                    + "đang đăng nhập (" + session.accountId + ").");
            return;
        }

        String accountId = txtAccountId.getText().trim();
        String username = txtUsername.getText().trim();
        String currentPw = new String(txtCurrent.getPassword());
        String newPw = new String(txtNew.getPassword());
        String confirmPw = new String(txtConfirm.getPassword());

        if (accountId.isEmpty()) {
            showMessage(false, "Không xác định được mã tài khoản đang đăng nhập.");
            return;
        }
        if ("int".equals(session.idType) && !accountId.matches("\\d+")) {
            showMessage(false, "Mã tài khoản hiện tại phải là số nguyên hợp lệ.");
            return;
        }
        if (username.isEmpty()) {
            showMessage(false, "Không xác định được tên đăng nhập đang đăng nhập.");
            return;
        }
        if (currentPw.isEmpty()) {
            showMessage(false, "Vui lòng nhập mật khẩu hiện tại.");
            txtCurrent.requestFocus();
            return;
        }
        if (newPw.length() < 6) {
            showMessage(false, "Mật khẩu mới phải có ít nhất 6 ký tự.");
            txtNew.requestFocus();
            return;
        }
        if (newPw.equals(currentPw)) {
            showMessage(false, "Mật khẩu mới không được trùng với mật khẩu hiện tại.");
            txtNew.requestFocus();
            return;
        }
        if (!newPw.equals(confirmPw)) {
            showMessage(false, "Xác nhận mật khẩu mới không khớp.");
            txtConfirm.requestFocus();
            return;
        }

        // 2) Ghi vào CSDL
        String sql = "UPDATE dbo." + session.tableName
                   + " SET MatKhau = ?"
                   + " WHERE " + session.idCol + " = ?"
                   + "   AND TenDangNhap = ?"
                   + "   AND MatKhau = ?";

        int rows;
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, newPw);
            if ("int".equals(session.idType)) {
                ps.setInt(2, Integer.parseInt(accountId));
            } else {
                ps.setString(2, accountId);
            }
            ps.setString(3, username);
            ps.setString(4, currentPw);

            rows = ps.executeUpdate();

        } catch (SQLException ex) {
            showMessage(false, "Không kết nối / cập nhật được cơ sở dữ liệu: " + ex.getMessage());
            return;
        }

        if (rows == 0) {
            showMessage(false, "Không tìm thấy tài khoản hoặc mật khẩu hiện tại không đúng — "
                    + "hãy kiểm tra lại.");
            return;
        }

        // 3) Thành công
        showMessage(true, "Đổi mật khẩu thành công cho tài khoản \"" + username
                + "\" (" + accountId + ").");
        txtCurrent.setText("");
        txtNew.setText("");
        txtConfirm.setText("");
        evaluatePasswordStrength();
        revalidate();
        repaint();
    }

    /** Làm mới form (giữ nguyên tài khoản phiên). */
    private void resetForm() {
        txtCurrent.setText("");
        txtNew.setText("");
        txtConfirm.setText("");
        hideMessage();
        applySessionToForm();
        evaluatePasswordStrength();
        txtCurrent.requestFocus();
        revalidate();
        repaint();
    }

    // =====================================================================
    //  Icon khóa (vẽ tay — tránh phụ thuộc SvgIcon copy ở 3 package)
    // =====================================================================

    /** Icon khóa size px, màu {@code c} — outline nét mảnh, đồng bộ với {@link AppIcons}. */
    public static Icon lockIcon(int px, Color c) {
        return AppIcons.lock(px, c);
    }
}