package NhanVien;

import ClassChucNang.ClassChuoiKetNoi;
import ClassChucNang.DownloadButton;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

/**
 * Form ca trực cho Nhân viên: xem ca, đăng ký ca, hủy ca, tính lương.
 * Bảng: dbo.DangKyLichTruc, dbo.CaLamViec, dbo.CaCoDinhNV, dbo.TaiKhoanNV.
 */
public class FormCaTrucNhanVien extends JPanel {

    private static final Color MOONLIGHT = Color.decode("#F0ECDD");
    private static final Color FROST_BLUE = Color.decode("#8BA3C5");
    private static final Color STEEL = Color.decode("#495B7D");
    private static final Color STORM = Color.decode("#23354D");
    private static final Color OXFORD = Color.decode("#02122F");
    private static final Color CARD = Color.decode("#F7F4EA");
    private static final Color LINE = Color.decode("#D5CEBC");
    private static final Color WHITE = Color.WHITE;

    private final String username;
    private String maNV = "";
    private String hoTen = "";
    private Runnable onClose;
    private LocalDate weekStart = LocalDate.now().with(java.time.DayOfWeek.MONDAY);
    private final JPanel weekGridPanel = new JPanel(new BorderLayout());
    private final JLabel lblWeek = new JLabel();

    private final JLabel lblStatus = new JLabel(" ");
    private final JLabel lblSalary = new JLabel("Chưa tính lương");

    private final DefaultTableModel regModel = new DefaultTableModel(new String[]{"Mã LT","Ngày trực","Ca","Kho","Hình thức","Trạng thái","Ghi chú"},0){
        @Override public boolean isCellEditable(int r,int c){return false;}
    };
    private final JTable regTable = new JTable(regModel);

    private final DefaultTableModel fixedModel = new DefaultTableModel(new String[]{"Mã CĐ","Thứ","Ca","Kho","Ngày bắt đầu","Trạng thái"},0){
        @Override public boolean isCellEditable(int r,int c){return false;}
    };
    private final JTable fixedTable = new JTable(fixedModel);

    private final CardLayout rootCards = new CardLayout();
    private final JPanel rootCardsPanel = new JPanel(rootCards);
    private final JPanel salaryPanel = new JPanel(new BorderLayout());

    public FormCaTrucNhanVien(String username) {
        this.username = (username == null || username.isBlank()) ? "" : username;
        setLayout(new BorderLayout());
        setBackground(MOONLIGHT);
        resolveNhanVien();
        buildUi();
        reload();
    }

    public void setOnClose(Runnable onClose) { this.onClose = onClose; }
    private void closeView() { if (onClose != null) onClose.run(); }
    private Frame ownerFrame() { Window w = SwingUtilities.getWindowAncestor(this); return (w instanceof Frame) ? (Frame) w : null; }

    private void resolveNhanVien() {
        try (Connection c = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT TOP 1 MaNV, HoTenNV FROM dbo.TaiKhoanNV WHERE TenDangNhap=?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) { maNV = safe(rs.getString(1)); hoTen = safe(rs.getString(2)); }
            }
        } catch (Exception ignored) {}
        if (maNV.isBlank()) maNV = username;
        if (hoTen.isBlank()) hoTen = username;
    }

    private void buildUi() {
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(MOONLIGHT);

        JPanel header = new JPanel(new BorderLayout(10,0));
        header.setBackground(MOONLIGHT);
        header.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,0,1,0,LINE), BorderFactory.createEmptyBorder(12,18,12,18)));
        JPanel titles = new JPanel(); titles.setOpaque(false); titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel h1 = new JLabel("QUẢN LÝ CA TRỰC CỦA TÔI"); h1.setFont(new Font("SansSerif", Font.BOLD, 20)); h1.setForeground(OXFORD);
        JLabel h2 = new JLabel("Nhân viên: " + hoTen + " (" + maNV + ") · Bấm vào lịch tuần để đăng ký/hủy ca (ưu tiên click chuột)");
        h2.setFont(new Font("SansSerif", Font.PLAIN, 12)); h2.setForeground(STEEL);
        titles.add(h1); titles.add(Box.createVerticalStrut(3)); titles.add(h2);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0)); actions.setOpaque(false);
        JButton back = outline("← Quay lại"); back.addActionListener(e -> closeView());
        JButton refresh = outline("Làm mới"); refresh.addActionListener(e -> reload());
        actions.add(back); actions.add(refresh);
        header.add(titles, BorderLayout.WEST); header.add(actions, BorderLayout.EAST);
        mainPanel.add(header, BorderLayout.NORTH);

        JPanel center = new JPanel(); center.setOpaque(false); center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setBorder(BorderFactory.createEmptyBorder(10,14,10,14));

        // action bar
        JPanel bar = new JPanel(new BorderLayout(8,0)); bar.setOpaque(false); bar.setAlignmentX(LEFT_ALIGNMENT);
        JPanel leftBar = new JPanel(new FlowLayout(FlowLayout.LEFT,8,0)); leftBar.setOpaque(false);
        JButton btnDangKy = primary("+ Đăng ký ca trực"); btnDangKy.addActionListener(e -> openRegisterDialog(null));
        JButton btnHuy = danger("Hủy ca trực"); btnHuy.addActionListener(e -> cancelSelected());
        JButton btnTinhLuong = accent("Tính lương"); btnTinhLuong.addActionListener(e -> calcSalary());
        leftBar.add(btnDangKy); leftBar.add(btnHuy); leftBar.add(btnTinhLuong);

        JPanel weekNav = new JPanel(new FlowLayout(FlowLayout.RIGHT,6,0)); weekNav.setOpaque(false);
        JButton prev = outline("◀"); prev.addActionListener(e -> { weekStart = weekStart.minusWeeks(1); loadWeekGrid(); });
        JButton next = outline("▶"); next.addActionListener(e -> { weekStart = weekStart.plusWeeks(1); loadWeekGrid(); });
        JButton now = accent("Tuần này"); now.addActionListener(e -> { weekStart = LocalDate.now().with(java.time.DayOfWeek.MONDAY); loadWeekGrid(); });
        lblWeek.setFont(new Font("SansSerif", Font.BOLD, 12)); lblWeek.setForeground(OXFORD);
        weekNav.add(prev); weekNav.add(lblWeek); weekNav.add(next); weekNav.add(now);
        bar.add(leftBar, BorderLayout.WEST); bar.add(weekNav, BorderLayout.EAST);
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        center.add(bar);
        center.add(Box.createVerticalStrut(10));

        // week grid (click to register/cancel)
        JPanel weekCard = rounded(CARD, LINE); weekCard.setLayout(new BorderLayout()); weekCard.setAlignmentX(LEFT_ALIGNMENT);
        weekCard.add(sectionTitle("Lịch tuần của tôi — bấm ô trống để đăng ký, bấm ca Chờ duyệt để hủy (click chuột)"), BorderLayout.NORTH);
        weekGridPanel.setBackground(CARD);
        weekCard.add(weekGridPanel, BorderLayout.CENTER);
        center.add(weekCard);
        center.add(Box.createVerticalStrut(10));

        // registrations
        JPanel regCard = rounded(CARD, LINE); regCard.setLayout(new BorderLayout()); regCard.setAlignmentX(LEFT_ALIGNMENT);
        regCard.add(sectionTitle("Danh sách đăng ký ca trực (dbo.DangKyLichTruc)"), BorderLayout.NORTH);
        styleTable(regTable);
        JScrollPane sp1 = new JScrollPane(regTable); sp1.getViewport().setBackground(WHITE); sp1.setBorder(BorderFactory.createEmptyBorder());
        sp1.setPreferredSize(new Dimension(100, 180));
        regCard.add(sp1, BorderLayout.CENTER);
        center.add(regCard);
        center.add(Box.createVerticalStrut(10));

        // fixed shifts
        JPanel fixedCard = rounded(CARD, LINE); fixedCard.setLayout(new BorderLayout()); fixedCard.setAlignmentX(LEFT_ALIGNMENT);
        fixedCard.add(sectionTitle("Ca cố định của tôi (dbo.CaCoDinhNV)"), BorderLayout.NORTH);
        styleTable(fixedTable);
        JScrollPane sp2 = new JScrollPane(fixedTable); sp2.getViewport().setBackground(WHITE); sp2.setBorder(BorderFactory.createEmptyBorder());
        sp2.setPreferredSize(new Dimension(100, 140));
        fixedCard.add(sp2, BorderLayout.CENTER);
        center.add(fixedCard);
        center.add(Box.createVerticalStrut(10));

        // salary box
        JPanel sal = rounded(CARD, LINE); sal.setLayout(new BorderLayout()); sal.setAlignmentX(LEFT_ALIGNMENT);
        sal.add(sectionTitle("Kết quả tính lương"), BorderLayout.NORTH);
        lblSalary.setFont(new Font("SansSerif", Font.PLAIN, 13)); lblSalary.setForeground(OXFORD);
        lblSalary.setBorder(BorderFactory.createEmptyBorder(10,12,10,12));
        sal.add(lblSalary, BorderLayout.CENTER);
        center.add(sal);

        JScrollPane mainScroll = new JScrollPane(center);
        mainScroll.setBorder(BorderFactory.createEmptyBorder());
        mainScroll.getViewport().setBackground(MOONLIGHT);
        mainScroll.getVerticalScrollBar().setUnitIncrement(16);
        mainPanel.add(mainScroll, BorderLayout.CENTER);

        JPanel status = new JPanel(new BorderLayout()); status.setBackground(OXFORD); status.setBorder(BorderFactory.createEmptyBorder(5,12,5,12));
        lblStatus.setForeground(FROST_BLUE); lblStatus.setFont(new Font("SansSerif", Font.BOLD, 11)); status.add(lblStatus, BorderLayout.WEST);
        mainPanel.add(status, BorderLayout.SOUTH);

        rootCardsPanel.setOpaque(false);
        rootCardsPanel.add(mainPanel, "main");
        salaryPanel.setBackground(MOONLIGHT);
        rootCardsPanel.add(salaryPanel, "salary");
        rootCards.show(rootCardsPanel, "main");
        add(rootCardsPanel, BorderLayout.CENTER);
    }

    private JComponent sectionTitle(String text) {
        JPanel p = new JPanel(new BorderLayout()); p.setBackground(STORM); p.setBorder(BorderFactory.createEmptyBorder(8,12,8,12));
        JLabel l = new JLabel(text); l.setForeground(MOONLIGHT); l.setFont(new Font("SansSerif", Font.BOLD, 12)); p.add(l, BorderLayout.WEST);
        return p;
    }

    public void reload() {
        loadRegs(); loadFixed(); loadWeekGrid();
        lblStatus.setText("Đã tải ca trực cho " + maNV + " — bấm ô trên lịch để đăng ký nhanh.");
    }

    private void loadRegs() {
        regModel.setRowCount(0);
        String sql = "SELECT d.MaLichTruc, d.NgayTruc, d.MaCa, cl.TenCa, CONVERT(varchar(5),cl.GioBatDau,108), CONVERT(varchar(5),cl.GioKetThuc,108), d.MaKho, d.HinhThuc, d.TrangThai, d.GhiChu " +
                "FROM dbo.DangKyLichTruc d LEFT JOIN dbo.CaLamViec cl ON cl.MaCa=d.MaCa WHERE d.MaNV=? ORDER BY d.NgayTruc DESC, d.MaLichTruc DESC";
        try (Connection c = ClassChuoiKetNoi.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maNV);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String ca = safe(rs.getString("MaCa")) + " — " + safe(rs.getString("TenCa")) + " (" + safe(rs.getString(5)) + "-" + safe(rs.getString(6)) + ")";
                    regModel.addRow(new Object[]{rs.getInt("MaLichTruc"), String.valueOf(rs.getDate("NgayTruc")), ca, safe(rs.getString("MaKho")), safe(rs.getString("HinhThuc")), safe(rs.getString("TrangThai")), safe(rs.getString("GhiChu"))});
                }
            }
        } catch (Exception ex) { lblStatus.setText("Lỗi tải lịch đăng ký: " + ex.getMessage()); }
    }

    private void loadFixed() {
        fixedModel.setRowCount(0);
        String sql = "SELECT c.MaCaCoDinh, c.ThuTrongTuan, c.MaCa, cl.TenCa, c.MaKho, c.NgayBatDau, c.TrangThai " +
                "FROM dbo.CaCoDinhNV c LEFT JOIN dbo.CaLamViec cl ON cl.MaCa=c.MaCa WHERE c.MaNV=? ORDER BY c.ThuTrongTuan, c.MaCa";
        try (Connection c = ClassChuoiKetNoi.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maNV);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    fixedModel.addRow(new Object[]{rs.getInt("MaCaCoDinh"), thuName(rs.getInt("ThuTrongTuan")), safe(rs.getString("MaCa")) + " — " + safe(rs.getString("TenCa")), safe(rs.getString("MaKho")), String.valueOf(rs.getDate("NgayBatDau")), safe(rs.getString("TrangThai"))});
                }
            }
        } catch (Exception ex) { lblStatus.setText("Lỗi tải ca cố định: " + ex.getMessage()); }
    }

    private void loadWeekGrid() { //table hiển thị datagridview 
        weekGridPanel.removeAll();
        LocalDate[] days = new LocalDate[7];
        for (int i=0;i<7;i++) days[i] = weekStart.plusDays(i);
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM");
        DateTimeFormatter full = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        lblWeek.setText("Tuần: " + days[0].format(full) + " - " + days[6].format(full));

        String[] dayNames = {"Thứ 2","Thứ 3","Thứ 4","Thứ 5","Thứ 6","Thứ 7","Chủ nhật"};
        JPanel grid = new JPanel(new GridLayout(1,7,8,0));
        grid.setOpaque(false);
        grid.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));

        for (int i=0;i<7;i++) {
            final LocalDate day = days[i];
            final int thu = i + 2; // 2..8
            JPanel col = new JPanel();
            col.setOpaque(true);
            col.setBackground(WHITE);
            col.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(8,8,8,8)));
            col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));

            JLabel head = new JLabel("<html><b>" + dayNames[i] + "</b><br><span style='color:#495B7D'>" + day.format(f) + "</span></html>");
            head.setFont(new Font("SansSerif", Font.PLAIN, 12));
            head.setAlignmentX(LEFT_ALIGNMENT);
            col.add(head);
            col.add(Box.createVerticalStrut(6));

            // fixed shifts
            String fixedSql = "SELECT c.MaCa, cl.TenCa, CONVERT(varchar(5),cl.GioBatDau,108), CONVERT(varchar(5),cl.GioKetThuc,108), c.MaKho FROM dbo.CaCoDinhNV c LEFT JOIN dbo.CaLamViec cl ON cl.MaCa=c.MaCa WHERE c.MaNV=? AND c.ThuTrongTuan=? AND (c.TrangThai=N'Đang áp dụng' OR c.TrangThai=N'Hoạt động')";
            try (Connection c = ClassChuoiKetNoi.getConnection(); PreparedStatement ps = c.prepareStatement(fixedSql)) {
                ps.setString(1, maNV); ps.setInt(2, thu);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        col.add(makeShiftChip("📌 " + safe(rs.getString("TenCa")) + " (" + safe(rs.getString(3)) + "-" + safe(rs.getString(4)) + ")", new Color(0xDC,0xE4,0xF0), "Cố định - " + safe(rs.getString(5)), null));
                        col.add(Box.createVerticalStrut(4));
                    }
                }
            } catch (Exception ignored) {}

            // registered shifts
            final java.util.List<Integer> pendingIdsForDay = new java.util.ArrayList<>();
            final java.util.List<String> pendingLabelsForDay = new java.util.ArrayList<>();
            String regSql = "SELECT d.MaLichTruc,d.MaCa,cl.TenCa,CONVERT(varchar(5),cl.GioBatDau,108),CONVERT(varchar(5),cl.GioKetThuc,108),d.MaKho,d.TrangThai FROM dbo.DangKyLichTruc d LEFT JOIN dbo.CaLamViec cl ON cl.MaCa=d.MaCa WHERE d.MaNV=? AND d.NgayTruc=? ORDER BY cl.GioBatDau";
            try (Connection c = ClassChuoiKetNoi.getConnection(); PreparedStatement ps = c.prepareStatement(regSql)) {
                ps.setString(1, maNV); ps.setDate(2, java.sql.Date.valueOf(day));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int maLT = rs.getInt("MaLichTruc");
                        String st = safe(rs.getString("TrangThai"));
                        Color bg = "Đã duyệt".equalsIgnoreCase(st) ? new Color(0xDC,0xF1,0xE4) : ("Chờ duyệt".equalsIgnoreCase(st) ? new Color(0xFA,0xEC,0xD6) : new Color(0xF8,0xDF,0xDF));
                        String icon = "Đã duyệt".equalsIgnoreCase(st) ? "✓ " : ("Chờ duyệt".equalsIgnoreCase(st) ? "⏳ " : "✕ ");
                        String text = icon + safe(rs.getString("TenCa")) + " (" + safe(rs.getString(4)) + "-" + safe(rs.getString(5)) + ")";
                        if ("Chờ duyệt".equalsIgnoreCase(st)) {
                            pendingIdsForDay.add(maLT);
                            pendingLabelsForDay.add("#" + maLT + " - " + safe(rs.getString("TenCa")) + " (" + safe(rs.getString(4)) + "-" + safe(rs.getString(5)) + ")");
                        }
                        col.add(makeShiftChip(text, bg, st + " - " + safe(rs.getString("MaKho")), null));
                        col.add(Box.createVerticalStrut(4));
                    }
                }
            } catch (Exception ignored) {}

            JButton addBtn = new JButton("+ Đăng ký");
            addBtn.setAlignmentX(LEFT_ALIGNMENT);
            addBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
            addBtn.setBackground(new Color(0xFA,0xF8,0xF2));
            addBtn.setForeground(OXFORD);
            addBtn.setFocusPainted(false);
            addBtn.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(4,6,4,6)));
            addBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addBtn.addActionListener(e -> openRegisterDialog(day));

            JButton cancelBtn = new JButton("Hủy đăng ký");
            cancelBtn.setAlignmentX(LEFT_ALIGNMENT);
            cancelBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
            cancelBtn.setBackground(new Color(0xF8,0xDF,0xDF));
            cancelBtn.setForeground(Color.decode("#9F1239"));
            cancelBtn.setFocusPainted(false);
            cancelBtn.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xE8,0xB4,0xB4)), BorderFactory.createEmptyBorder(4,6,4,6)));
            cancelBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            final LocalDate dayFinal = day;
            cancelBtn.addActionListener(e -> cancelPendingForDay(dayFinal, pendingIdsForDay, pendingLabelsForDay));

            col.add(Box.createVerticalGlue());
            col.add(addBtn);
            col.add(Box.createVerticalStrut(4));
            col.add(cancelBtn);

            grid.add(col);
        }

        weekGridPanel.add(grid, BorderLayout.CENTER);
        weekGridPanel.revalidate(); weekGridPanel.repaint();
    }

    private JComponent makeShiftChip(String title, Color bg, String sub, Runnable onClick) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(bg);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(4,5,4,5)));
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        JLabel l1 = new JLabel("<html><b>" + esc(title) + "</b></html>"); l1.setFont(new Font("SansSerif", Font.PLAIN, 10));
        JLabel l2 = new JLabel("<html><span style='color:#495B7D'>" + esc(sub) + "</span></html>"); l2.setFont(new Font("SansSerif", Font.PLAIN, 10));
        p.add(l1); p.add(l2);
        if (onClick != null) {
            p.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            p.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { onClick.run(); } });
        }
        return p;
    }

    private void cancelPendingForDay(LocalDate day, java.util.List<Integer> ids, java.util.List<String> labels) {
        // refresh actual pending list from DB for that day to be safe
        java.util.List<Integer> realIds = new java.util.ArrayList<>();
        java.util.List<String> realLabels = new java.util.ArrayList<>();
        String sql = "SELECT d.MaLichTruc, cl.TenCa, CONVERT(varchar(5),cl.GioBatDau,108), CONVERT(varchar(5),cl.GioKetThuc,108) " +
                "FROM dbo.DangKyLichTruc d LEFT JOIN dbo.CaLamViec cl ON cl.MaCa=d.MaCa " +
                "WHERE d.MaNV=? AND d.NgayTruc=? AND d.TrangThai=N'Chờ duyệt' ORDER BY cl.GioBatDau, d.MaLichTruc";
        try (Connection c = ClassChuoiKetNoi.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maNV); ps.setDate(2, java.sql.Date.valueOf(day));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("MaLichTruc");
                    realIds.add(id);
                    realLabels.add("#" + id + " - " + safe(rs.getString("TenCa")) + " (" + safe(rs.getString(3)) + "-" + safe(rs.getString(4)) + ")");
                }
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Lỗi tải phiếu chờ duyệt: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (realIds.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Không có phiếu CHỜ DUYỆT nào trong ngày " + day + " để hủy.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Object pick = realLabels.size() == 1 ? realLabels.get(0)
                : JOptionPane.showInputDialog(this, "Chọn phiếu đăng ký cần hủy (ngày " + day + "):", "Hủy đăng ký ca",
                        JOptionPane.QUESTION_MESSAGE, null, realLabels.toArray(), realLabels.get(0));
        if (pick == null) return;
        int idx = realLabels.indexOf(String.valueOf(pick));
        if (idx < 0) return;
        int maLT = realIds.get(idx);
        int ok = JOptionPane.showConfirmDialog(this, "Hủy đăng ký ca #" + maLT + " ngày " + day + "?\n(Chỉ hủy được phiếu Chờ duyệt)", "Xác nhận hủy", JOptionPane.YES_NO_OPTION);
        if (ok == JOptionPane.YES_OPTION) cancelById(maLT);
    }

    private void cancelById(int id) {
        try (Connection c = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE dbo.DangKyLichTruc SET TrangThai=N'Đã hủy', NgaySua=GETDATE() WHERE MaLichTruc=? AND MaNV=? AND TrangThai=N'Chờ duyệt'")) {
            ps.setInt(1, id); ps.setString(2, maNV); ps.executeUpdate();
            reload();
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Lỗi hủy: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE); }
    }

    private void openRegisterDialog() { openRegisterDialog(null); }
    private void openRegisterDialog(LocalDate presetDate) {
        JDialog dlg = new JDialog(ownerFrame(), "Đăng ký ca trực", true);
        dlg.setLayout(new BorderLayout()); dlg.getContentPane().setBackground(MOONLIGHT);
        JPanel form = new JPanel(new GridBagLayout()); form.setBackground(CARD); form.setBorder(BorderFactory.createEmptyBorder(14,16,14,16));
        GridBagConstraints gc = new GridBagConstraints(); gc.insets = new Insets(5,6,5,6); gc.fill = GridBagConstraints.HORIZONTAL; gc.anchor = GridBagConstraints.WEST;

        JComboBox<String> cbCa = new JComboBox<>(); loadCombo(cbCa, "SELECT MaCa, TenCa + ' (' + CONVERT(varchar(5),GioBatDau,108)+'-'+CONVERT(varchar(5),GioKetThuc,108)+')' FROM dbo.CaLamViec WHERE TrangThai=N'Hoạt động' OR TrangThai IS NULL ORDER BY MaCa");
        JComboBox<String> cbKho = new JComboBox<>(); loadCombo(cbKho, "SELECT MaKho, TenKho FROM dbo.Kho ORDER BY MaKho");
        JTextField txtNgay = new JTextField((presetDate != null ? presetDate : LocalDate.now().plusDays(1)).toString());
        JComboBox<String> cbHinhThuc = new JComboBox<>(new String[]{"Part-time","Tăng ca","Cố định"});
        JTextField txtGhiChu = new JTextField();
        int r=0;
        addRow(form,gc,r++,"Khung ca *", cbCa);
        addRow(form,gc,r++,"Kho *", cbKho);
        addRow(form,gc,r++,"Ngày trực (yyyy-MM-dd) *", txtNgay);
        addRow(form,gc,r++,"Hình thức", cbHinhThuc);
        addRow(form,gc,r++,"Ghi chú", txtGhiChu);
        JLabel err = new JLabel(" "); err.setForeground(Color.decode("#BE123C")); err.setFont(new Font("SansSerif", Font.BOLD, 11));
        gc.gridx=0; gc.gridy=r; gc.gridwidth=2; form.add(err,gc);

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT,10,10)); foot.setBackground(MOONLIGHT); foot.setBorder(BorderFactory.createMatteBorder(1,0,0,0,LINE));
        JButton cancel = outline("Hủy"); cancel.addActionListener(e -> dlg.dispose());
        JButton save = primary("Gửi đăng ký");
        save.addActionListener(e -> {
            String maCa = comboCode(cbCa), maKho = comboCode(cbKho), ngay = txtNgay.getText().trim();
            if (maCa.isEmpty()||maKho.isEmpty()||ngay.isEmpty()) { err.setText("Vui lòng chọn ca, kho, ngày trực."); return; }
            try (Connection c = ClassChuoiKetNoi.getConnection()) {
                // duplicate check
                try (PreparedStatement chk = c.prepareStatement("SELECT COUNT(*) FROM dbo.DangKyLichTruc WHERE MaNV=? AND NgayTruc=? AND MaCa=? AND TrangThai IN (N'Chờ duyệt',N'Đã duyệt')")) {
                    chk.setString(1, maNV); chk.setDate(2, java.sql.Date.valueOf(LocalDate.parse(ngay))); chk.setString(3, maCa);
                    try (ResultSet rs = chk.executeQuery()) { if (rs.next() && rs.getInt(1)>0) { err.setText("Bạn đã đăng ký ca này trong ngày đó."); return; } }
                }
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO dbo.DangKyLichTruc (MaNV,MaCa,MaKho,NgayTruc,HinhThuc,TrangThai,GhiChu,NgayTao) VALUES (?,?,?,?,?,N'Chờ duyệt',?,GETDATE())")) {
                    ps.setString(1, maNV); ps.setString(2, maCa); ps.setString(3, maKho);
                    ps.setDate(4, java.sql.Date.valueOf(LocalDate.parse(ngay)));
                    ps.setNString(5, String.valueOf(cbHinhThuc.getSelectedItem()));
                    String gcmt = txtGhiChu.getText().trim(); ps.setNString(6, gcmt.isEmpty()?null:gcmt);
                    ps.executeUpdate();
                }
                dlg.dispose(); reload();
                JOptionPane.showMessageDialog(this, "Đã gửi đăng ký ca (Chờ duyệt).");
            } catch (Exception ex) { err.setText("Lỗi: " + ex.getMessage()); }
        });
        foot.add(cancel); foot.add(save);
        dlg.add(form, BorderLayout.CENTER); dlg.add(foot, BorderLayout.SOUTH);
        dlg.pack(); dlg.setMinimumSize(new Dimension(520,340)); dlg.setLocationRelativeTo(ownerFrame()); dlg.setVisible(true);
    }

    private void cancelSelected() {
        int row = regTable.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Chọn một phiếu đăng ký để hủy."); return; }
        int id = Integer.parseInt(String.valueOf(regModel.getValueAt(row,0)));
        String st = String.valueOf(regModel.getValueAt(row,5));
        if ("Đã duyệt".equalsIgnoreCase(st)) { JOptionPane.showMessageDialog(this, "Ca đã được duyệt, không thể tự hủy."); return; }
        if ("Đã hủy".equalsIgnoreCase(st)) { JOptionPane.showMessageDialog(this, "Phiếu này đã hủy."); return; }
        int ok = JOptionPane.showConfirmDialog(this, "Hủy đăng ký ca #" + id + "?", "Xác nhận", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;
        try (Connection c = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE dbo.DangKyLichTruc SET TrangThai=N'Đã hủy', NgaySua=GETDATE() WHERE MaLichTruc=? AND MaNV=?")) {
            ps.setInt(1, id); ps.setString(2, maNV); ps.executeUpdate();
            reload();
            JOptionPane.showMessageDialog(this, "Đã hủy ca #" + id);
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Lỗi hủy: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE); }
    }

    private void calcSalary() {
        openSalaryForm();
    }

    private void openSalaryForm() {
        salaryPanel.removeAll();
        salaryPanel.setLayout(new BorderLayout());
        salaryPanel.setBackground(MOONLIGHT);

        JPanel top = new JPanel(new BorderLayout(10,0));
        top.setBackground(MOONLIGHT);
        top.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,0,1,0,LINE), BorderFactory.createEmptyBorder(10,14,10,14)));
        JButton backBtn = outline("← Quay lại");
        backBtn.addActionListener(e -> rootCards.show(rootCardsPanel, "main"));
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT,10,0)); left.setOpaque(false);
        JLabel title = new JLabel("PHIẾU TÍNH LƯƠNG — " + hoTen + " (" + maNV + ")");
        title.setFont(new Font("SansSerif", Font.BOLD, 18)); title.setForeground(OXFORD);
        left.add(backBtn); left.add(title);
        top.add(left, BorderLayout.WEST);
        salaryPanel.add(top, BorderLayout.NORTH);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT,10,8));
        filters.setBackground(CARD);
        filters.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,0,1,0,LINE), BorderFactory.createEmptyBorder(8,10,8,10)));

        LocalDate defaultFrom = LocalDate.now().with(java.time.DayOfWeek.MONDAY);
        LocalDate defaultTo = defaultFrom.plusDays(6);

        JPanel fromPicker = datePicker(defaultFrom);
        JPanel toPicker = datePicker(defaultTo);
        JTextField txtRate = new JTextField("30000", 8);
        txtRate.setEditable(false);
        txtRate.setEnabled(false);
        txtRate.setBackground(new Color(235,232,222));
        txtRate.setToolTipText("Đơn giá do hệ thống quy định (nhân viên chỉ xem)");

        JButton btnWeek = outline("Tuần này");
        JButton btnMonth = outline("Tháng này");
        JButton btnCalc = primary("Xem lương");
        DownloadButton btnPdf = new DownloadButton("Xuất PDF", 150, 34);
        btnPdf.setToolTipText("Xuất phiếu lương PDF (mã hóa bằng mật khẩu tài khoản)");
        filters.add(new JLabel("Từ ngày:")); filters.add(fromPicker);
        filters.add(new JLabel("Đến ngày:")); filters.add(toPicker);
        filters.add(btnWeek); filters.add(btnMonth);
        filters.add(new JLabel("Đơn giá/giờ:")); filters.add(txtRate);
        filters.add(btnCalc); filters.add(btnPdf);

        String[] cols = {"Ngày làm","Loại ca","Mã ca","Tên ca","Kho","Giờ vào","Giờ ra","Số giờ","Hệ số","Đơn giá","Thành tiền","Ghi chú"};
        DefaultTableModel m = new DefaultTableModel(cols,0){ @Override public boolean isCellEditable(int r,int c){return false;} };
        JTable table = new JTable(m); styleTable(table);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] w = {95,110,90,140,90,70,70,70,60,100,110,220};
        for (int i=0;i<w.length;i++) table.getColumnModel().getColumn(i).setPreferredWidth(w[i]);
        JScrollPane sp = new JScrollPane(table); sp.getViewport().setBackground(WHITE); sp.setBorder(BorderFactory.createEmptyBorder());

        JPanel summary = new JPanel(new GridLayout(1,3,10,0));
        summary.setBackground(MOONLIGHT);
        summary.setBorder(BorderFactory.createEmptyBorder(10,14,10,14));
        JLabel lblFixed = new JLabel(); JLabel lblPart = new JLabel(); JLabel lblTotal = new JLabel();
        for (JLabel l : new JLabel[]{lblFixed,lblPart,lblTotal}) { l.setFont(new Font("SansSerif", Font.PLAIN, 12)); l.setForeground(OXFORD); }
        summary.add(cardBox("Ca cố định", lblFixed));
        summary.add(cardBox("Ca đăng ký đã duyệt", lblPart));
        summary.add(cardBox("Tổng cộng", lblTotal));

        final SalaryResult[] last = {null};

        btnWeek.addActionListener(e -> {
            LocalDate now = LocalDate.now();
            setDatePicker(fromPicker, now.with(java.time.DayOfWeek.MONDAY));
            setDatePicker(toPicker, now.with(java.time.DayOfWeek.MONDAY).plusDays(6));
            btnCalc.doClick();
        });
        btnMonth.addActionListener(e -> {
            java.time.YearMonth ym = java.time.YearMonth.now();
            setDatePicker(fromPicker, ym.atDay(1));
            setDatePicker(toPicker, ym.atEndOfMonth());
            btnCalc.doClick();
        });

        btnCalc.addActionListener(e -> {
            try {
                LocalDate from = getDatePicker(fromPicker);
                LocalDate to = getDatePicker(toPicker);
                BigDecimal rate = new BigDecimal(txtRate.getText().trim());
                if (to.isBefore(from)) { JOptionPane.showMessageDialog(FormCaTrucNhanVien.this, "Đến ngày phải >= Từ ngày."); return; }
                SalaryResult r = computeSalary(from, to, rate);
                last[0] = r;
                m.setRowCount(0);
                for (SalaryRow sr : r.rows) {
                    m.addRow(new Object[]{sr.ngay, sr.loai, sr.maCa, sr.tenCa, sr.maKho, sr.gioVao, sr.gioRa,
                            String.format("%.2f", sr.gio), String.format("%.2f", sr.heSo), String.format("%,.0f", sr.donGia), String.format("%,.0f", sr.tien), sr.ghiChu});
                }
                lblFixed.setText("<html><b>Số ca:</b> " + r.fixedCount + "<br><b>Tổng giờ:</b> " + String.format("%.2f", r.fixedHours) + "<br><b>Tổng lương:</b> " + String.format("%,.0f", r.fixedMoney) + " đ</html>");
                lblPart.setText("<html><b>Số ca:</b> " + r.partCount + "<br><b>Tổng giờ:</b> " + String.format("%.2f", r.partHours) + "<br><b>Tổng lương:</b> " + String.format("%,.0f", r.partMoney) + " đ</html>");
                lblTotal.setText("<html><b>Tổng ca:</b> " + (r.fixedCount+r.partCount) + "<br><b>Tổng giờ:</b> " + String.format("%.2f", r.fixedHours+r.partHours) + "<br><b>TỔNG LƯƠNG:</b> " + String.format("%,.0f", r.fixedMoney+r.partMoney) + " đ</html>");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(FormCaTrucNhanVien.this, "Lỗi tính lương: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnPdf.addActionListener(e -> {
            if (last[0] == null) { JOptionPane.showMessageDialog(FormCaTrucNhanVien.this, "Hãy bấm Xem lương trước."); return; }
            try {
                JFileChooser fc = new JFileChooser();
                fc.setSelectedFile(new java.io.File("PhieuLuong_" + maNV + "_" + getDatePicker(fromPicker) + "_" + getDatePicker(toPicker) + ".pdf"));
                if (fc.showSaveDialog(FormCaTrucNhanVien.this) != JFileChooser.APPROVE_OPTION) return;
                java.io.File f = fc.getSelectedFile();
                if (!f.getName().toLowerCase().endsWith(".pdf")) f = new java.io.File(f.getParentFile(), f.getName() + ".pdf");
                String pdfPass = loadEmployeePassword();
                exportSalaryPdf(last[0], f, pdfPass);
                JOptionPane.showMessageDialog(FormCaTrucNhanVien.this, "Đã xuất PDF: " + f.getAbsolutePath() + "\nMật khẩu mở file PDF là mật khẩu tài khoản nhân viên.\nFile đã được mã hóa và hạn chế chỉnh sửa.");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(FormCaTrucNhanVien.this, "Lỗi xuất PDF: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.add(filters, BorderLayout.NORTH);
        center.add(sp, BorderLayout.CENTER);
        center.add(summary, BorderLayout.SOUTH);

        salaryPanel.add(center, BorderLayout.CENTER);
        salaryPanel.revalidate(); salaryPanel.repaint();
        rootCards.show(rootCardsPanel, "salary");
        btnCalc.doClick();
    }

    private JPanel datePicker(LocalDate d) {
        JComboBox<Integer> cbDay = new JComboBox<>();
        JComboBox<Integer> cbMonth = new JComboBox<>();
        JComboBox<Integer> cbYear = new JComboBox<>();
        for (int i=1;i<=31;i++) cbDay.addItem(i);
        for (int i=1;i<=12;i++) cbMonth.addItem(i);
        int yNow = LocalDate.now().getYear();
        for (int i=yNow-2;i<=yNow+2;i++) cbYear.addItem(i);
        cbDay.setSelectedItem(d.getDayOfMonth());
        cbMonth.setSelectedItem(d.getMonthValue());
        cbYear.setSelectedItem(d.getYear());
        cbDay.setPreferredSize(new Dimension(60,30));
        cbMonth.setPreferredSize(new Dimension(60,30));
        cbYear.setPreferredSize(new Dimension(80,30));
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT,4,0)); p.setOpaque(false);
        p.add(cbDay); p.add(new JLabel("/")); p.add(cbMonth); p.add(new JLabel("/")); p.add(cbYear);
        p.putClientProperty("day", cbDay); p.putClientProperty("month", cbMonth); p.putClientProperty("year", cbYear);
        return p;
    }
    @SuppressWarnings("unchecked")
    private void setDatePicker(JPanel p, LocalDate d) {
        ((JComboBox<Integer>)p.getClientProperty("day")).setSelectedItem(d.getDayOfMonth());
        ((JComboBox<Integer>)p.getClientProperty("month")).setSelectedItem(d.getMonthValue());
        ((JComboBox<Integer>)p.getClientProperty("year")).setSelectedItem(d.getYear());
    }
    @SuppressWarnings("unchecked")
    private LocalDate getDatePicker(JPanel p) {
        int day = (Integer)((JComboBox<Integer>)p.getClientProperty("day")).getSelectedItem();
        int month = (Integer)((JComboBox<Integer>)p.getClientProperty("month")).getSelectedItem();
        int year = (Integer)((JComboBox<Integer>)p.getClientProperty("year")).getSelectedItem();
        int max = java.time.YearMonth.of(year, month).lengthOfMonth();
        if (day > max) day = max;
        return LocalDate.of(year, month, day);
    }

    private String loadEmployeePassword() {
        try (Connection c = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT TOP 1 MatKhau FROM dbo.TaiKhoanNV WHERE MaNV=?")) {
            ps.setString(1, maNV);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String pw = safe(rs.getString(1));
                    if (!pw.isBlank()) return pw;
                }
            }
        } catch (Exception ignored) {}
        // fallback
        try (Connection c = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT TOP 1 MatKhau FROM dbo.TaiKhoanNV WHERE TenDangNhap=?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String pw = safe(rs.getString(1));
                    if (!pw.isBlank()) return pw;
                }
            }
        } catch (Exception ignored) {}
        return "123456";
    }

    private JPanel cardBox(String title, JLabel value) {
        JPanel p = rounded(CARD, LINE); p.setLayout(new BorderLayout());
        p.add(sectionTitle(title), BorderLayout.NORTH);
        value.setBorder(BorderFactory.createEmptyBorder(10,12,10,12));
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    private static class SalaryRow {
        String ngay, loai, maCa, tenCa, maKho, gioVao, gioRa, ghiChu;
        double gio, heSo, donGia, tien;
    }
    private static class SalaryResult {
        LocalDate from,to; BigDecimal rate;
        int fixedCount, partCount; double fixedHours, partHours, fixedMoney, partMoney;
        java.util.List<SalaryRow> rows = new java.util.ArrayList<>();
    }

    private SalaryResult computeSalary(LocalDate from, LocalDate to, BigDecimal rate) throws Exception {
        SalaryResult r = new SalaryResult(); r.from = from; r.to = to; r.rate = rate;
        double heSoNV = 1.0;
        try (Connection c = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT TOP 1 HeSoLuong FROM dbo.TaiKhoanNV WHERE MaNV=?")) {
            ps.setString(1, maNV);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getBigDecimal(1) != null) heSoNV = rs.getBigDecimal(1).doubleValue();
            }
        } catch (Exception ignored) {}

        String fixedSql = "SELECT c.MaCa, cl.TenCa, cl.GioBatDau, cl.GioKetThuc, ISNULL(cl.HeSoLuong,1) AS HeSo, c.ThuTrongTuan, c.MaKho, c.NgayBatDau, c.NgayKetThuc " +
                "FROM dbo.CaCoDinhNV c JOIN dbo.CaLamViec cl ON cl.MaCa=c.MaCa " +
                "WHERE c.MaNV=? AND (c.TrangThai=N'Đang áp dụng' OR c.TrangThai=N'Hoạt động')";
        try (Connection c = ClassChuoiKetNoi.getConnection(); PreparedStatement ps = c.prepareStatement(fixedSql)) {
            ps.setString(1, maNV);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int thu = rs.getInt("ThuTrongTuan");
                    Time bd = rs.getTime("GioBatDau"); Time kt = rs.getTime("GioKetThuc");
                    double hours = 0; if (bd != null && kt != null) hours = Math.max(0, (kt.getTime() - bd.getTime()) / 3600000.0);
                    double hs = rs.getBigDecimal("HeSo").doubleValue();
                    java.sql.Date nbd = rs.getDate("NgayBatDau"); java.sql.Date nkt = rs.getDate("NgayKetThuc");
                    for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
                        int dow = d.getDayOfWeek().getValue();
                        int thuOfDay = (dow == 7) ? 8 : (dow + 1);
                        if (thuOfDay != thu) continue;
                        if (nbd != null && d.isBefore(nbd.toLocalDate())) continue;
                        if (nkt != null && d.isAfter(nkt.toLocalDate())) continue;
                        SalaryRow sr = new SalaryRow();
                        sr.ngay = d.toString(); sr.loai = "Ca cố định"; sr.maCa = safe(rs.getString("MaCa")); sr.tenCa = safe(rs.getString("TenCa"));
                        sr.maKho = safe(rs.getString("MaKho")); sr.gioVao = bd==null?"":bd.toString().substring(0,5); sr.gioRa = kt==null?"":kt.toString().substring(0,5);
                        sr.gio = hours; sr.heSo = hs * heSoNV; sr.donGia = rate.doubleValue(); sr.tien = hours * hs * heSoNV * rate.doubleValue();
                        sr.ghiChu = thuName(thu);
                        r.rows.add(sr); r.fixedCount++; r.fixedHours += sr.gio; r.fixedMoney += sr.tien;
                    }
                }
            }
        }

        String regSql = "SELECT d.MaLichTruc, d.NgayTruc, d.MaCa, cl.TenCa, cl.GioBatDau, cl.GioKetThuc, ISNULL(cl.HeSoLuong,1) AS HeSo, d.HinhThuc, d.TrangThai, d.MaKho " +
                "FROM dbo.DangKyLichTruc d JOIN dbo.CaLamViec cl ON cl.MaCa=d.MaCa " +
                "WHERE d.MaNV=? AND d.NgayTruc BETWEEN ? AND ? AND d.TrangThai=N'Đã duyệt' ORDER BY d.NgayTruc, cl.GioBatDau";
        try (Connection c = ClassChuoiKetNoi.getConnection(); PreparedStatement ps = c.prepareStatement(regSql)) {
            ps.setString(1, maNV); ps.setDate(2, java.sql.Date.valueOf(from)); ps.setDate(3, java.sql.Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Time bd = rs.getTime("GioBatDau"); Time kt = rs.getTime("GioKetThuc");
                    double hours = 0; if (bd != null && kt != null) hours = Math.max(0, (kt.getTime() - bd.getTime()) / 3600000.0);
                    double hs = rs.getBigDecimal("HeSo").doubleValue();
                    SalaryRow sr = new SalaryRow();
                    sr.ngay = String.valueOf(rs.getDate("NgayTruc")); sr.loai = safe(rs.getString("HinhThuc")); if (sr.loai.isEmpty()) sr.loai = "Đăng ký";
                    sr.maCa = safe(rs.getString("MaCa")); sr.tenCa = safe(rs.getString("TenCa")); sr.maKho = safe(rs.getString("MaKho"));
                    sr.gioVao = bd==null?"":bd.toString().substring(0,5); sr.gioRa = kt==null?"":kt.toString().substring(0,5);
                    sr.gio = hours; sr.heSo = hs * heSoNV; sr.donGia = rate.doubleValue(); sr.tien = hours * hs * heSoNV * rate.doubleValue();
                    sr.ghiChu = "Đã duyệt #" + rs.getInt("MaLichTruc");
                    r.rows.add(sr); r.partCount++; r.partHours += sr.gio; r.partMoney += sr.tien;
                }
            }
        }
        r.rows.sort((a,b) -> { int c = a.ngay.compareTo(b.ngay); if (c!=0) return c; return a.loai.compareTo(b.loai); });
        return r;
    }

    private void exportSalaryPdf(SalaryResult r, java.io.File outFile, String userPassword) throws Exception {
        // Render payslip to image (Vietnamese-safe), then embed in encrypted PDF.
        java.awt.image.BufferedImage img = renderSalaryImage(r);
        java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(img, "png", baos);
        byte[] png = baos.toByteArray();

        // build PDF objects
        java.util.ArrayList<byte[]> objects = new java.util.ArrayList<>();
        objects.add(null); // index 0 unused
        String kids = "3 0 R";
        objects.add(("<< /Type /Catalog /Pages 2 0 R >>").getBytes(java.nio.charset.StandardCharsets.ISO_8859_1)); //1
        objects.add(("<< /Type /Pages /Kids ["+kids+"] /Count 1 >>").getBytes(java.nio.charset.StandardCharsets.ISO_8859_1)); //2
        int imgW = img.getWidth(); int imgH = img.getHeight();
        // fit to A4 landscape/portrait
        int pageW = 842; int pageH = 595; // A4 landscape
        double scale = Math.min((pageW-40.0)/imgW, (pageH-40.0)/imgH);
        int drawW = (int)(imgW*scale); int drawH = (int)(imgH*scale);
        int x = (pageW-drawW)/2; int y = (pageH-drawH)/2;
        String content = "q " + drawW + " 0 0 " + drawH + " " + x + " " + y + " cm /Im0 Do Q";
        byte[] contentBytes = content.getBytes(java.nio.charset.StandardCharsets.ISO_8859_1);
        objects.add(("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 "+pageW+" "+pageH+"] /Resources << /XObject << /Im0 4 0 R >> >> /Contents 5 0 R >>").getBytes(java.nio.charset.StandardCharsets.ISO_8859_1)); //3
        // image object 4
        java.io.ByteArrayOutputStream imgObj = new java.io.ByteArrayOutputStream();
        String imgHead = "<< /Type /XObject /Subtype /Image /Width "+imgW+" /Height "+imgH+" /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /FlateDecode /Length "+0+" >>\nstream\n";
        // We need raw RGB + flate. Simpler: use DCTDecode JPEG.
        java.io.ByteArrayOutputStream jpgBaos = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(img, "jpg", jpgBaos);
        byte[] jpg = jpgBaos.toByteArray();
        byte[] imgDict = ("<< /Type /XObject /Subtype /Image /Width "+imgW+" /Height "+imgH+" /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length "+jpg.length+" >>\nstream\n").getBytes(java.nio.charset.StandardCharsets.ISO_8859_1);
        java.io.ByteArrayOutputStream img4 = new java.io.ByteArrayOutputStream(); img4.write(imgDict); img4.write(jpg); img4.write("\nendstream".getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));
        objects.add(img4.toByteArray()); //4
        objects.add(("<< /Length "+contentBytes.length+" >>\nstream\n"+content+"\nendstream").getBytes(java.nio.charset.StandardCharsets.ISO_8859_1)); //5

        // encryption: mật khẩu mở file = mật khẩu nhân viên; owner password ngẫu nhiên để hạn chế chỉnh sửa
        String ownerPass = java.util.UUID.randomUUID().toString() + System.nanoTime();
        String userPass = (userPassword == null || userPassword.isBlank()) ? "123456" : userPassword;
        byte[] fileId = java.security.MessageDigest.getInstance("MD5").digest((outFile.getName()+System.currentTimeMillis()+ownerPass).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        PdfEnc enc = new PdfEnc(ownerPass.getBytes(java.nio.charset.StandardCharsets.ISO_8859_1), userPass.getBytes(java.nio.charset.StandardCharsets.ISO_8859_1), fileId);

        java.io.ByteArrayOutputStream pdf = new java.io.ByteArrayOutputStream();
        pdf.write("%PDF-1.4\n%\u00E2\u00E3\u00CF\u00D3\n".getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));
        int[] offsets = new int[objects.size()+2];
        for (int i=1;i<objects.size();i++) {
            offsets[i] = pdf.size();
            pdf.write((i+" 0 obj\n").getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));
            byte[] obj = objects.get(i);
            byte[] encObj = enc.encryptObject(i, 0, obj);
            pdf.write(encObj);
            pdf.write("\nendobj\n".getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));
        }
        // encrypt dict object
        int encObjNum = objects.size();
        offsets = java.util.Arrays.copyOf(offsets, encObjNum+1);
        offsets[encObjNum] = pdf.size();
        pdf.write((encObjNum+" 0 obj\n").getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));
        pdf.write(enc.encryptDict().getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));
        pdf.write("\nendobj\n".getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));

        int xrefPos = pdf.size();
        pdf.write(("xref\n0 "+(encObjNum+1)+"\n").getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));
        pdf.write(("0000000000 65535 f \n").getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));
        for (int i=1;i<=encObjNum;i++) {
            pdf.write(String.format("%010d 00000 n \n", offsets[i]).getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));
        }
        String trailer = "<< /Size "+(encObjNum+1)+" /Root 1 0 R /Encrypt "+encObjNum+" 0 R /ID [<"+hex(fileId)+"><"+hex(fileId)+">] >>";
        pdf.write(("trailer\n"+trailer+"\nstartxref\n"+xrefPos+"\n%%EOF\n").getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));

        try (java.io.FileOutputStream fos = new java.io.FileOutputStream(outFile)) { fos.write(pdf.toByteArray()); }
    }

    private static String hex(byte[] b){ StringBuilder sb=new StringBuilder(); for(byte x:b) sb.append(String.format("%02X", x)); return sb.toString(); }

    static class PdfEnc {
        final byte[] key; final byte[] O; final byte[] U; final int P; final byte[] fileId;
        PdfEnc(byte[] owner, byte[] user, byte[] fileId) throws Exception {
            this.fileId = fileId;
            // P: restrict print/modify/copy/annotate etc. (bit flags). -3904 is common restrictive value.
            this.P = -3904;
            byte[] paddedOwner = pad(owner);
            byte[] paddedUser = pad(user);

            java.security.MessageDigest md5 = java.security.MessageDigest.getInstance("MD5");
            byte[] ownerHash = md5.digest(paddedOwner); // RC4-40 key from owner
            byte[] ownerKey = java.util.Arrays.copyOf(ownerHash, 5);

            // O = RC4(ownerKey, paddedUser)
            this.O = rc4(ownerKey, paddedUser);

            // encryption key = MD5(paddedUser + O + P + fileId) truncated to 5 bytes (40-bit, R2)
            md5 = java.security.MessageDigest.getInstance("MD5");
            md5.update(paddedUser);
            md5.update(O);
            md5.update(intToBytesLE(P));
            md5.update(fileId);
            this.key = java.util.Arrays.copyOf(md5.digest(), 5);

            // U = RC4(key, padding constant)
            this.U = rc4(key, pad(new byte[0]));
        }

        String encryptDict() {
            return "<< /Filter /Standard /V 1 /R 2 /Length 40 /P " + P + " /O <" + hex(O) + "> /U <" + hex(U) + "> >>";
        }

        byte[] encryptObject(int objNum, int gen, byte[] objBytes) throws Exception {
            String s = new String(objBytes, java.nio.charset.StandardCharsets.ISO_8859_1);
            int si = s.indexOf("stream\n");
            int ei = s.indexOf("\nendstream");
            if (si < 0 || ei < 0) return objBytes;
            si += 7;
            byte[] plain = java.util.Arrays.copyOfRange(objBytes, si, ei);
            byte[] encd = rc4(objKey(objNum, gen), plain);
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            out.write(java.util.Arrays.copyOfRange(objBytes, 0, si));
            out.write(encd);
            out.write(java.util.Arrays.copyOfRange(objBytes, ei, objBytes.length));
            byte[] res = out.toByteArray();
            String rs = new String(res, java.nio.charset.StandardCharsets.ISO_8859_1);
            rs = rs.replaceFirst("/Length\\s+\\d+", "/Length " + encd.length);
            return rs.getBytes(java.nio.charset.StandardCharsets.ISO_8859_1);
        }

        private byte[] objKey(int objNum, int gen) throws Exception {
            java.security.MessageDigest md5 = java.security.MessageDigest.getInstance("MD5");
            md5.update(key);
            md5.update(new byte[]{(byte) (objNum & 0xFF), (byte) ((objNum >> 8) & 0xFF), (byte) ((objNum >> 16) & 0xFF)});
            md5.update(new byte[]{(byte) (gen & 0xFF), (byte) ((gen >> 8) & 0xFF)});
            byte[] h = md5.digest();
            return java.util.Arrays.copyOf(h, Math.min(10, key.length + 5));
        }

        private static byte[] rc4(byte[] key, byte[] data) throws Exception {
            javax.crypto.Cipher rc4 = javax.crypto.Cipher.getInstance("ARCFOUR");
            rc4.init(javax.crypto.Cipher.ENCRYPT_MODE, new javax.crypto.spec.SecretKeySpec(key, "RC4"));
            return rc4.doFinal(data);
        }

        private static byte[] pad(byte[] in) {
            byte[] padding = new byte[]{(byte) 0x28, (byte) 0xBF, 0x4E, 0x5E, 0x4E, 0x75, (byte) 0x8A, 0x41, 0x64, 0x00, 0x4E, 0x56, (byte) 0xFF, (byte) 0xFA, 0x01, 0x08, 0x2E, 0x2E, 0x00, (byte) 0xB6, (byte) 0xD0, 0x68, 0x3E, (byte) 0x80, 0x2F, 0x0C, (byte) 0xA9, (byte) 0xFE, 0x64, 0x53, 0x69, 0x7A};
            byte[] out = new byte[32];
            int n = Math.min(in.length, 32);
            System.arraycopy(in, 0, out, 0, n);
            System.arraycopy(padding, 0, out, n, 32 - n);
            return out;
        }

        private static byte[] intToBytesLE(int v) {
            return new byte[]{(byte) (v & 0xFF), (byte) ((v >> 8) & 0xFF), (byte) ((v >> 16) & 0xFF), (byte) ((v >> 24) & 0xFF)};
        }
    }

    private java.awt.image.BufferedImage renderSalaryImage(SalaryResult r) {
        int w = 1400; int rowH = 22; int headerH = 220; int footerH = 160;
        int h = headerH + (r.rows.size()+2)*rowH + footerH;
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE); g.fillRect(0,0,w,h);
        g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0x02,0x11,0x2F)); g.setFont(new Font("SansSerif", Font.BOLD, 24));
        g.drawString("PHIEU LUONG NHAN VIEN", 30, 40);
        g.setFont(new Font("SansSerif", Font.PLAIN, 14)); g.setColor(new Color(0x23,0x35,0x4D));
        g.drawString("Nhan vien: " + hoTen + " (" + maNV + ")", 30, 70);
        g.drawString("Ky tinh: " + r.from + " den " + r.to + "   |   Don gia: " + String.format("%,.0f", r.rate) + " d/gio", 30, 92);
        g.drawString("Ngay xuat: " + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), 30, 114);
        g.drawString("TAI LIEU MAT: da ma hoa/quyen han che chinh sua (PDF encrypted, restricted permissions)", 30, 136);

        int y = 160;
        String[] cols = {"Ngay","Loai ca","Ma ca","Ten ca","Kho","Vao","Ra","Gio","HS","Thanh tien","Ghi chu"};
        int[] xs = {30,130,240,320,500,580,640,700,760,830,980};
        g.setColor(new Color(0x23,0x35,0x4D)); g.fillRect(30,y,w-60,rowH);
        g.setColor(new Color(0xF0,0xEC,0xDD)); g.setFont(new Font("SansSerif", Font.BOLD, 12));
        for(int i=0;i<cols.length;i++) g.drawString(cols[i], xs[i], y+15);
        y += rowH;
        g.setFont(new Font("SansSerif", Font.PLAIN, 11));
        for (SalaryRow sr : r.rows) {
            g.setColor(y/rowH%2==0 ? new Color(0xF7,0xF4,0xEA) : Color.WHITE); g.fillRect(30,y,w-60,rowH);
            g.setColor(new Color(0x02,0x11,0x2F));
            String[] vals = {sr.ngay,sr.loai,sr.maCa,sr.tenCa,sr.maKho,sr.gioVao,sr.gioRa,String.format("%.2f",sr.gio),String.format("%.2f",sr.heSo),String.format("%,.0f d",sr.tien),sr.ghiChu};
            for(int i=0;i<vals.length;i++) g.drawString(trimTo(vals[i], i==10?28:12), xs[i], y+15);
            y += rowH;
        }
        y += 20;
        g.setColor(new Color(0x23,0x35,0x4D)); g.setFont(new Font("SansSerif", Font.BOLD, 13));
        g.drawString("CA CO DINH: " + r.fixedCount + " ca | " + String.format("%.2f", r.fixedHours) + " gio | " + String.format("%,.0f", r.fixedMoney) + " d", 30, y); y+=22;
        g.drawString("CA DANG KY DA DUYET: " + r.partCount + " ca | " + String.format("%.2f", r.partHours) + " gio | " + String.format("%,.0f", r.partMoney) + " d", 30, y); y+=22;
        g.setFont(new Font("SansSerif", Font.BOLD, 16)); g.setColor(new Color(0x02,0x11,0x2F));
        g.drawString("TONG CONG: " + (r.fixedCount+r.partCount) + " ca | " + String.format("%.2f", r.fixedHours+r.partHours) + " gio | " + String.format("%,.0f", r.fixedMoney+r.partMoney) + " d", 30, y);
        g.dispose();
        return img;
    }

    private static String trimTo(String s, int max){ if(s==null) return ""; s=s.replace("\n"," "); return s.length()<=max?s:s.substring(0,max-1)+"…"; }

    private void loadCombo(JComboBox<String> cb, String sql) {
        cb.removeAllItems();
        try (Connection c = ClassChuoiKetNoi.getConnection(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) cb.addItem(safe(rs.getString(1)) + " — " + safe(rs.getString(2)));
        } catch (Exception ignored) {}
    }
    private String comboCode(JComboBox<String> cb) {
        Object v = cb.getSelectedItem(); if (v == null) return "";
        String s = String.valueOf(v).trim(); int i = s.indexOf(" — "); if (i>0) return s.substring(0,i).trim(); int j = s.indexOf(" - "); return j>0?s.substring(0,j).trim():s;
    }
    private void addRow(JPanel form, GridBagConstraints gc, int r, String label, JComponent field) {
        gc.gridx=0; gc.gridy=r; gc.weightx=0; JLabel l = new JLabel(label); l.setFont(new Font("SansSerif", Font.BOLD, 12)); l.setForeground(OXFORD); form.add(l,gc);
        gc.gridx=1; gc.weightx=1; form.add(field,gc);
    }
    private static String thuName(int t) { return switch (t) { case 2 -> "Thứ 2"; case 3 -> "Thứ 3"; case 4 -> "Thứ 4"; case 5 -> "Thứ 5"; case 6 -> "Thứ 6"; case 7 -> "Thứ 7"; case 8 -> "Chủ nhật"; default -> "Thứ " + t; }; }
    private static String safe(String s){ return s==null?"":s; }
    private static String esc(String s){ if(s==null) return ""; return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;"); }
    private static JPanel rounded(Color bg, Color border){ JPanel p=new JPanel(); p.setBackground(bg); p.setBorder(BorderFactory.createLineBorder(border)); return p; }
    private static JButton primary(String t){ JButton b=new JButton(t); b.setBackground(STORM); b.setForeground(MOONLIGHT); b.setFocusPainted(false); b.setBorder(BorderFactory.createEmptyBorder(8,12,8,12)); b.setFont(new Font("SansSerif", Font.BOLD, 12)); return b; }
    private static JButton outline(String t){ JButton b=new JButton(t); b.setBackground(WHITE); b.setForeground(OXFORD); b.setFocusPainted(false); b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(8,12,8,12))); b.setFont(new Font("SansSerif", Font.BOLD, 12)); return b; }
    private static JButton accent(String t){ JButton b=new JButton(t); b.setBackground(FROST_BLUE); b.setForeground(OXFORD); b.setFocusPainted(false); b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(STORM), BorderFactory.createEmptyBorder(8,12,8,12))); b.setFont(new Font("SansSerif", Font.BOLD, 12)); return b; }
    private static JButton danger(String t){ JButton b=new JButton(t); b.setBackground(Color.decode("#E3516A")); b.setForeground(Color.WHITE); b.setFocusPainted(false); b.setBorder(BorderFactory.createEmptyBorder(8,12,8,12)); b.setFont(new Font("SansSerif", Font.BOLD, 12)); return b; }
    private static void styleTable(JTable table){ table.setRowHeight(26); table.setFillsViewportHeight(true); table.setFont(new Font("SansSerif", Font.PLAIN, 12)); table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12)); table.getTableHeader().setBackground(STORM); table.getTableHeader().setForeground(MOONLIGHT); table.setSelectionBackground(new Color(220,228,240)); table.setSelectionForeground(OXFORD); table.setGridColor(LINE); table.setShowGrid(true); }
}
