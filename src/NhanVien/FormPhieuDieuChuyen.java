package NhanVien;

import java.awt.*;
import java.math.BigDecimal;
import java.sql.*;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

import ClassChucNang.ClassChuoiKetNoi;

/**
 * Phiếu điều chuyển kho (dbo.PhieuDieuChuyen) - nhúng trong Trang Chủ.
 * - Thêm / Sửa / Xóa
 * - Chỉ sửa khi trạng thái CHỜ DUYỆT. Đã duyệt thì không được sửa.
 * - Hủy phải nhập lý do hủy.
 * - Chỉ ADMIN được duyệt; nhân viên không được duyệt.
 */
public class FormPhieuDieuChuyen extends JPanel {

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

    private static final SimpleDateFormat DF = new SimpleDateFormat("yyyy-MM-dd HH:mm");

    private final String username;
    private String maNV;
    private String displayName;
    private boolean isAdmin;
    private Runnable onClose;

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Mã ĐC","Kho gửi","Kho nhận","Mã VC","Mã vận đơn","Mã NV","Trạng thái","Ngày tạo","Ngày dự kiến nhận","Ngày nhận","Người tạo","Người duyệt","Người sửa","Ngày sửa","Ghi chú","Lý do hủy"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JLabel lblStatus = new JLabel("0 phiếu điều chuyển");

    private final java.awt.CardLayout rootCards = new java.awt.CardLayout();
    private final JPanel rootCardsPanel = new JPanel(rootCards);
    private final JPanel editorPanel = new JPanel(new BorderLayout());

    public FormPhieuDieuChuyen() { this("admin"); }
    public FormPhieuDieuChuyen(String username) {
        this.username = (username == null || username.isBlank()) ? "admin" : username;
        setLayout(new BorderLayout());
        setBackground(MOONLIGHT);
        resolveSession();
        buildUi();
        reload();
    }

    public void setOnClose(Runnable onClose) { this.onClose = onClose; }
    private void closeView() { if (onClose != null) onClose.run(); }

    private Frame ownerFrame() {
        Window w = SwingUtilities.getWindowAncestor(this);
        return (w instanceof Frame) ? (Frame) w : null;
    }

    private void resolveSession() {
        maNV = "";
        displayName = username;
        isAdmin = false;
        try (Connection con = ClassChuoiKetNoi.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement("SELECT TOP 1 MaAdmin, TenDangNhap, HoTen FROM dbo.TaiKhoanAD WHERE TenDangNhap = ?")) {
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
            try (PreparedStatement ps = con.prepareStatement("SELECT TOP 1 MaNV, TenDangNhap, HoTenNV FROM dbo.TaiKhoanNV WHERE TenDangNhap = ?")) {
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

    private void buildUi() {
        JPanel listPanel = new JPanel(new BorderLayout());
        listPanel.setBackground(MOONLIGHT);

        JPanel header = new JPanel(new BorderLayout(10,0));
        header.setBackground(MOONLIGHT);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0,0,1,0, LINE),
                BorderFactory.createEmptyBorder(12,18,12,18)));

        JPanel titles = new JPanel();
        titles.setOpaque(false); titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel h1 = new JLabel("Phiếu Điều Chuyển Kho");
        h1.setFont(new Font("SansSerif", Font.BOLD, 20)); h1.setForeground(OXFORD);
        JLabel h2 = new JLabel("dbo.PhieuDieuChuyen — " + (isAdmin ? "Quyền ADMIN: được duyệt/sửa/xóa" : "Quyền NHÂN VIÊN: không được duyệt"));
        h2.setFont(new Font("SansSerif", Font.PLAIN, 12)); h2.setForeground(STEEL);
        titles.add(h1); titles.add(Box.createVerticalStrut(3)); titles.add(h2);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton back = outlineBtn("← Quay lại");
        back.addActionListener(e -> closeView());
        JButton refresh = outlineBtn("Làm mới");
        refresh.addActionListener(e -> reload());
        JButton add = primaryBtn("+ Tạo phiếu điều chuyển");
        add.addActionListener(e -> openEditor(null));
        actions.add(back); actions.add(refresh); actions.add(add);
        header.add(titles, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        listPanel.add(header, BorderLayout.NORTH);

        styleTable(table);
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(WHITE);

        JPanel center = new JPanel(new BorderLayout(0,10));
        center.setOpaque(false);
        center.setBorder(BorderFactory.createEmptyBorder(12,14,12,14));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        JButton btnEdit = outlineBtn("Sửa");
        JButton btnDelete = dangerBtn("Xóa");
        JButton btnApprove = primaryBtn("Duyệt (Admin)");
        JButton btnCancel = dangerBtn("Hủy phiếu");
        btnEdit.addActionListener(e -> { String ma = selectedMaDC(); if (ma != null) openEditor(ma); });
        btnDelete.addActionListener(e -> deleteSelected());
        btnApprove.addActionListener(e -> approveSelected());
        btnCancel.addActionListener(e -> cancelSelected());
        toolbar.add(btnEdit); toolbar.add(btnDelete);
        if (isAdmin) toolbar.add(btnApprove); // nhân viên bị ẩn
        toolbar.add(btnCancel);
        center.add(toolbar, BorderLayout.NORTH);

        JPanel card = roundedPanel(CARD, LINE);
        card.setLayout(new BorderLayout());
        card.add(sp, BorderLayout.CENTER);
        center.add(card, BorderLayout.CENTER);
        listPanel.add(center, BorderLayout.CENTER);

        JPanel status = new JPanel(new BorderLayout());
        status.setBackground(OXFORD);
        status.setBorder(BorderFactory.createEmptyBorder(5,12,5,12));
        lblStatus.setForeground(FROST_BLUE); lblStatus.setFont(new Font("SansSerif", Font.BOLD, 11));
        JLabel right = new JLabel("Chỉ sửa khi Chờ duyệt · Hủy phải có lý do · Chỉ Admin được duyệt");
        right.setForeground(FROST_BLUE); right.setFont(new Font("SansSerif", Font.PLAIN, 11));
        status.add(lblStatus, BorderLayout.WEST); status.add(right, BorderLayout.EAST);
        listPanel.add(status, BorderLayout.SOUTH);

        rootCardsPanel.setOpaque(false);
        rootCardsPanel.add(listPanel, "list");
        editorPanel.setBackground(MOONLIGHT);
        rootCardsPanel.add(editorPanel, "editor");
        rootCards.show(rootCardsPanel, "list");
        add(rootCardsPanel, BorderLayout.CENTER);
    }

    private void styleTable(JTable t) {
        t.setRowHeight(28);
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
        t.setSelectionBackground(new Color(232,238,246));
        t.setSelectionForeground(OXFORD);
        t.setGridColor(LINE);
        t.setShowGrid(true);
        t.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] w = {110,90,90,100,120,90,100,140,140,140,120,120,120,140,180,180};
        for (int i = 0; i < w.length && i < t.getColumnModel().getColumnCount(); i++) t.getColumnModel().getColumn(i).setPreferredWidth(w[i]);
    }

    private void reload() {
        model.setRowCount(0);
        String sql = "SELECT MaDC, MaKhoGui, MaKhoNhan, MaVC, MaVanDon, MaNV, TrangThai, NgayTao, NgayDuKienNhan, NgayNhan, NguoiTao, NguoiDuyet, NguoiSua, NgaySua, GhiChu, LyDoHuy " +
                "FROM dbo.PhieuDieuChuyen ORDER BY NgayTao DESC, MaDC DESC";
        int n = 0;
        try (Connection con = ClassChuoiKetNoi.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                n++;
                model.addRow(new Object[]{
                        safe(rs.getString("MaDC")), safe(rs.getString("MaKhoGui")), safe(rs.getString("MaKhoNhan")),
                        safe(rs.getString("MaVC")), safe(rs.getString("MaVanDon")), safe(rs.getString("MaNV")),
                        safe(rs.getString("TrangThai")), fmt(rs.getTimestamp("NgayTao")), fmt(rs.getTimestamp("NgayDuKienNhan")), fmt(rs.getTimestamp("NgayNhan")),
                        safe(rs.getString("NguoiTao")), safe(rs.getString("NguoiDuyet")), safe(rs.getString("NguoiSua")), fmt(rs.getTimestamp("NgaySua")),
                        safe(rs.getString("GhiChu")), safe(rs.getString("LyDoHuy"))
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Không tải được phiếu điều chuyển: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
        lblStatus.setText(n + " phiếu điều chuyển");
    }

    private String selectedMaDC() {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Chọn một phiếu điều chuyển trước."); return null; }
        return String.valueOf(model.getValueAt(row, 0));
    }

    private String selectedStatus() {
        int row = table.getSelectedRow();
        if (row < 0) return "";
        return String.valueOf(model.getValueAt(row, 6));
    }

    private boolean isPending(String status) {
        String s = safe(status).toLowerCase(Locale.ROOT).trim();
        return s.contains("chờ") || s.contains("cho duyet") || s.contains("chua duyet") || s.contains("chưa duyệt");
    }
    private boolean isApproved(String status) {
        String s = safe(status).toLowerCase(Locale.ROOT).trim();
        return s.contains("đã duyệt") || s.contains("da duyet") || s.equals("approved");
    }
    private boolean isCancelled(String status) {
        String s = safe(status).toLowerCase(Locale.ROOT).trim();
        return s.contains("hủy") || s.contains("huy") || s.equals("cancelled");
    }


    private static final class PickSP {
        String maSP, tenSP; int ton;
        PickSP(String maSP, String tenSP, int ton){ this.maSP=maSP; this.tenSP=tenSP; this.ton=ton; }
    }
    private static final class MoveItem {
        String maSP, tenSP; int sl;
        MoveItem(String maSP, String tenSP, int sl){ this.maSP=maSP; this.tenSP=tenSP; this.sl=sl; }
    }

    private List<PickSP> loadProductsByKho(String maKho, String keyword) {
        List<PickSP> list = new ArrayList<>();
        String sql = "SELECT t.MaSP, sp.TenSP, t.SoLuongTon FROM dbo.TonKho t LEFT JOIN dbo.SanPham sp ON sp.MaSP=t.MaSP WHERE t.MaKho=? AND t.SoLuongTon > 0" +
                (keyword==null||keyword.isBlank()?"":" AND (t.MaSP LIKE ? OR sp.TenSP LIKE ?)") +
                " ORDER BY sp.TenSP";
        try (Connection con = ClassChuoiKetNoi.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, maKho);
            if (keyword!=null && !keyword.isBlank()) { String k="%"+keyword.trim()+"%"; ps.setString(2,k); ps.setString(3,k); }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(new PickSP(safe(rs.getString(1)), safe(rs.getString(2)), rs.getInt(3)));
            }
        } catch (SQLException ignored) {}
        return list;
    }
    public void openEditorByMa(String maDC) {
        openEditor(maDC);
    }

    private void openEditor(String maDC) {
        boolean edit = maDC != null;
        String[] cur = null;
        if (edit) {
            try (Connection con = ClassChuoiKetNoi.getConnection();
                 PreparedStatement ps = con.prepareStatement("SELECT MaDC,MaKhoGui,MaKhoNhan,MaVC,MaVanDon,MaNV,TrangThai,NgayDuKienNhan,NgayNhan,GhiChu,LyDoHuy FROM dbo.PhieuDieuChuyen WHERE MaDC=?")) {
                ps.setString(1, maDC);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        cur = new String[]{
                                safe(rs.getString(1)), safe(rs.getString(2)), safe(rs.getString(3)), safe(rs.getString(4)),
                                safe(rs.getString(5)), safe(rs.getString(6)), safe(rs.getString(7)), fmt(rs.getTimestamp(8)),
                                fmt(rs.getTimestamp(9)), safe(rs.getString(10)), safe(rs.getString(11))
                        };
                    }
                }
            } catch (SQLException ex) { JOptionPane.showMessageDialog(this, ex.getMessage()); return; }
            if (cur == null) return;
            if (isApproved(cur[6])) { JOptionPane.showMessageDialog(this, "Phiếu đã duyệt nên không được sửa."); return; }
            if (isCancelled(cur[6])) { JOptionPane.showMessageDialog(this, "Phiếu đã hủy không được sửa."); return; }
        }

        editorPanel.removeAll();
        editorPanel.setLayout(new BorderLayout());
        editorPanel.setBackground(MOONLIGHT);

        JPanel head = new JPanel(new BorderLayout(10,0)); head.setBackground(MOONLIGHT);
        head.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,0,1,0,LINE), BorderFactory.createEmptyBorder(12,18,12,18)));
        JButton back = outlineBtn("← Quay lại danh sách");
        back.addActionListener(e -> { rootCards.show(rootCardsPanel, "list"); });
        JPanel titles = new JPanel(); titles.setOpaque(false); titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel h1 = new JLabel(edit ? "Sửa phiếu điều chuyển" : "Tạo phiếu điều chuyển");
        h1.setFont(new Font("SansSerif", Font.BOLD, 20)); h1.setForeground(OXFORD);
        JLabel h2 = new JLabel("Form lồng form — nhập thông tin phiếu điều chuyển");
        h2.setFont(new Font("SansSerif", Font.PLAIN, 12)); h2.setForeground(STEEL);
        titles.add(h1); titles.add(Box.createVerticalStrut(3)); titles.add(h2);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT,10,0)); left.setOpaque(false); left.add(back); left.add(titles);
        head.add(left, BorderLayout.WEST);
        editorPanel.add(head, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout()); form.setBackground(CARD); form.setBorder(BorderFactory.createEmptyBorder(12,14,8,14));
        GridBagConstraints gc = new GridBagConstraints(); gc.insets = new Insets(4,6,4,6); gc.fill = GridBagConstraints.HORIZONTAL; gc.anchor = GridBagConstraints.WEST;

        JTextField fMa = field(edit ? cur[0] : suggestMaDC());
        fMa.setEditable(false); fMa.setBackground(new Color(245,242,232));
        DefaultListModel<String> khoGuiModel = new DefaultListModel<>();
        JList<String> listKhoGui = new JList<>(khoGuiModel);
        listKhoGui.setVisibleRowCount(4);
        listKhoGui.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listKhoGui.setFont(new Font("SansSerif", Font.PLAIN, 12));
        JScrollPane spKhoGui = new JScrollPane(listKhoGui);
        spKhoGui.setPreferredSize(new Dimension(260, 80));
        spKhoGui.setBorder(BorderFactory.createLineBorder(LINE));

        JComboBox<String> fKhoNhan = new JComboBox<>();
        JComboBox<String> fVC = new JComboBox<>(); JTextField fVanDon = field(edit ? cur[4] : suggestMaVanDon());
        fVanDon.setEditable(false); fVanDon.setBackground(new Color(245,242,232));
        JTextField fMaNVField = field(edit ? cur[5] : maNV);
        JComboBox<String> fTrangThai = new JComboBox<>(new String[]{"Chờ duyệt", "Đã duyệt", "Đã hủy"});
        JTextField fGhiChu = field(edit ? cur[9] : ""); JTextField fLyDoHuy = field(edit ? cur[10] : "");

        loadKhoList(khoGuiModel); loadKhoCombo(fKhoNhan); loadVCCombo(fVC);
        if (edit) { selectListValue(listKhoGui, cur[1]); selectCombo(fKhoNhan, cur[2]); selectCombo(fVC, cur[3]); fTrangThai.setSelectedItem(normalizeStatus(cur[6])); }
        else { fTrangThai.setSelectedItem("Chờ duyệt"); if (khoGuiModel.size() > 0) listKhoGui.setSelectedIndex(0); }
        // Trạng thái mặc định Chờ duyệt khi tạo, không cho sửa tại form này (duyệt ở form riêng của admin)
        fTrangThai.setEnabled(false);

        int r = 0;
        addRow(form,gc,r++,"Mã ĐC * (tự tạo)", fMa);
        addRow(form,gc,r++,"Kho gửi * (chọn kho)", spKhoGui);
        addRow(form,gc,r++,"Kho nhận *", fKhoNhan);
        addRow(form,gc,r++,"Đơn vị vận chuyển", fVC);
        addRow(form,gc,r++,"Mã vận đơn (tự tạo)", fVanDon);
        addRow(form,gc,r++,"Mã NV", fMaNVField);
        addRow(form,gc,r++,"Trạng thái", fTrangThai);
        addRow(form,gc,r++,"Ghi chú", fGhiChu);
        addRow(form,gc,r++,"Lý do hủy (bắt buộc nếu hủy)", fLyDoHuy);

        // ===== Product picker =====
        JPanel pickPanel = new JPanel(new BorderLayout(8,8));
        pickPanel.setBackground(MOONLIGHT);
        pickPanel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1,0,0,0,LINE), BorderFactory.createEmptyBorder(10,14,10,14)));

        JLabel pickTitle = new JLabel("Chọn sản phẩm điều chuyển (từ kho gửi)");
        pickTitle.setFont(new Font("SansSerif", Font.BOLD, 13)); pickTitle.setForeground(OXFORD);

        JPanel searchRow = new JPanel(new BorderLayout(8,0)); searchRow.setOpaque(false);
        JTextField txtSearchSP = field("");
        txtSearchSP.setToolTipText("Tìm theo mã SP hoặc tên SP...");
        JButton btnSearchSP = outlineBtn("Tìm SP");
        searchRow.add(new JLabel("Tìm sản phẩm: "), BorderLayout.WEST);
        searchRow.add(txtSearchSP, BorderLayout.CENTER);
        searchRow.add(btnSearchSP, BorderLayout.EAST);

        DefaultTableModel availModel = new DefaultTableModel(new String[]{"Mã SP","Tên sản phẩm","Tồn kho"},0){ @Override public boolean isCellEditable(int r2,int c2){return false;} };
        JTable availTable = new JTable(availModel); styleTable(availTable);
        availTable.getColumnModel().getColumn(0).setPreferredWidth(120); availTable.getColumnModel().getColumn(1).setPreferredWidth(260); availTable.getColumnModel().getColumn(2).setPreferredWidth(80);
        JScrollPane spAvail = new JScrollPane(availTable); spAvail.setPreferredSize(new Dimension(420,180)); spAvail.getViewport().setBackground(WHITE);

        DefaultTableModel pickModel = new DefaultTableModel(new String[]{"Mã SP","Tên sản phẩm","SL chuyển"},0){ @Override public boolean isCellEditable(int r2,int c2){return c2==2;} };
        JTable pickTable = new JTable(pickModel); styleTable(pickTable);
        pickTable.getColumnModel().getColumn(0).setPreferredWidth(120); pickTable.getColumnModel().getColumn(1).setPreferredWidth(260); pickTable.getColumnModel().getColumn(2).setPreferredWidth(80);
        JScrollPane spPick = new JScrollPane(pickTable); spPick.setPreferredSize(new Dimension(420,180)); spPick.getViewport().setBackground(WHITE);

        JButton btnAddSP = primaryBtn("Thêm >>");
        JButton btnRemoveSP = dangerBtn("<< Bỏ");

        JPanel leftBox = new JPanel(new BorderLayout(0,4)); leftBox.setOpaque(false);
        leftBox.add(new JLabel("Sản phẩm trong kho gửi (bấm chọn)"), BorderLayout.NORTH);
        leftBox.add(spAvail, BorderLayout.CENTER);
        JPanel leftBtns = new JPanel(new FlowLayout(FlowLayout.LEFT,8,6)); leftBtns.setOpaque(false); leftBtns.add(btnAddSP);
        leftBox.add(leftBtns, BorderLayout.SOUTH);

        JPanel rightBox = new JPanel(new BorderLayout(0,4)); rightBox.setOpaque(false);
        rightBox.add(new JLabel("Danh sách sản phẩm điều chuyển"), BorderLayout.NORTH);
        rightBox.add(spPick, BorderLayout.CENTER);
        JPanel rightBtns = new JPanel(new FlowLayout(FlowLayout.LEFT,8,6)); rightBtns.setOpaque(false); rightBtns.add(btnRemoveSP);
        rightBox.add(rightBtns, BorderLayout.SOUTH);

        JPanel lists = new JPanel(new GridLayout(1,2,10,0)); lists.setOpaque(false);
        lists.add(leftBox); lists.add(rightBox);

        JPanel topPick = new JPanel(); topPick.setOpaque(false); topPick.setLayout(new BoxLayout(topPick, BoxLayout.Y_AXIS));
        pickTitle.setAlignmentX(LEFT_ALIGNMENT); searchRow.setAlignmentX(LEFT_ALIGNMENT);
        topPick.add(pickTitle); topPick.add(Box.createVerticalStrut(6)); topPick.add(searchRow); topPick.add(Box.createVerticalStrut(6));
        pickPanel.add(topPick, BorderLayout.NORTH);
        pickPanel.add(lists, BorderLayout.CENTER);

        Runnable reloadAvail = () -> {
            availModel.setRowCount(0);
            String maKho = comboMaStr(listKhoGui.getSelectedValue());
            if (maKho.isEmpty()) return;
            for (PickSP p : loadProductsByKho(maKho, txtSearchSP.getText())) {
                availModel.addRow(new Object[]{p.maSP, p.tenSP, p.ton});
            }
        };
        Runnable syncKhoNhan = () -> {
            String maGui = comboMaStr(listKhoGui.getSelectedValue());
            Object selectedNhan = fKhoNhan.getSelectedItem();
            String maNhanDangChon = comboMaStr(selectedNhan);
            loadKhoCombo(fKhoNhan);
            // loại kho gửi khỏi kho nhận
            for (int i = fKhoNhan.getItemCount() - 1; i >= 0; i--) {
                String it = String.valueOf(fKhoNhan.getItemAt(i));
                if (comboMaStr(it).equalsIgnoreCase(maGui) && !maGui.isEmpty()) {
                    fKhoNhan.removeItemAt(i);
                }
            }
            // giữ lại lựa chọn cũ nếu còn hợp lệ và khác kho gửi
            if (!maNhanDangChon.isEmpty() && !maNhanDangChon.equalsIgnoreCase(maGui)) {
                selectCombo(fKhoNhan, maNhanDangChon);
            }
            if (fKhoNhan.getItemCount() > 0 && fKhoNhan.getSelectedIndex() < 0) fKhoNhan.setSelectedIndex(0);
        };
        listKhoGui.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) { syncKhoNhan.run(); reloadAvail.run(); } });
        btnSearchSP.addActionListener(e -> reloadAvail.run());
        txtSearchSP.addActionListener(e -> reloadAvail.run());
        syncKhoNhan.run();
        reloadAvail.run();

        btnAddSP.addActionListener(e -> {
            int row = availTable.getSelectedRow(); if (row < 0) return;
            String maSP = String.valueOf(availModel.getValueAt(row,0));
            String ten = String.valueOf(availModel.getValueAt(row,1));
            int ton = Integer.parseInt(String.valueOf(availModel.getValueAt(row,2)));
            // if exists increase
            for (int i=0;i<pickModel.getRowCount();i++) {
                if (maSP.equalsIgnoreCase(String.valueOf(pickModel.getValueAt(i,0)))) {
                    int curSl = Integer.parseInt(String.valueOf(pickModel.getValueAt(i,2)));
                    if (curSl < ton) pickModel.setValueAt(curSl+1, i, 2);
                    return;
                }
            }
            pickModel.addRow(new Object[]{maSP, ten, Math.min(1, ton)});
        });
        btnRemoveSP.addActionListener(e -> {
            int row = pickTable.getSelectedRow(); if (row >= 0) pickModel.removeRow(row);
        });

        JLabel err = new JLabel(" "); err.setForeground(ROSE_LINE); err.setFont(new Font("SansSerif", Font.BOLD, 11));
        gc.gridx=0; gc.gridy=r; gc.gridwidth=2; form.add(err,gc);

        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.add(form, BorderLayout.NORTH);
        center.add(pickPanel, BorderLayout.CENTER);

        JScrollPane scrollAll = new JScrollPane(center);
        scrollAll.setBorder(BorderFactory.createEmptyBorder());
        scrollAll.getViewport().setBackground(MOONLIGHT);
        scrollAll.getVerticalScrollBar().setUnitIncrement(16);
        editorPanel.add(scrollAll, BorderLayout.CENTER);

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT,10,10)); foot.setBackground(MOONLIGHT); foot.setBorder(BorderFactory.createMatteBorder(1,0,0,0,LINE));
        JButton cancel = outlineBtn("Hủy bỏ"); cancel.addActionListener(e -> rootCards.show(rootCardsPanel, "list"));
        JButton save = primaryBtn(edit ? "Lưu thay đổi" : "Tạo phiếu");
        save.addActionListener(e -> {
            String ma = fMa.getText().trim();
            String khoGui = comboMaStr(listKhoGui.getSelectedValue()); String khoNhan = comboMa(fKhoNhan); String maVC = comboMa(fVC);
            String vanDon = fVanDon.getText().trim(); String nv = fMaNVField.getText().trim();
            String trangThai = String.valueOf(fTrangThai.getSelectedItem());
            if (!edit) trangThai = "Chờ duyệt"; // mặc định khi tạo
            String ghiChu = fGhiChu.getText().trim(); String lyDoHuy = fLyDoHuy.getText().trim();
            if (ma.isEmpty()) { err.setText("Mã phiếu điều chuyển không được trống."); return; }
            if (khoGui.isEmpty() || khoNhan.isEmpty()) { err.setText("Chọn kho gửi và kho nhận."); return; }
            if (maVC.isEmpty()) { err.setText("Chọn đơn vị vận chuyển (MaVC)."); return; }
            if (khoGui.equalsIgnoreCase(khoNhan)) { err.setText("Kho gửi và kho nhận phải khác nhau."); return; }
            if (isCancelled(trangThai) && lyDoHuy.isEmpty()) { err.setText("Hủy phiếu phải nhập lý do hủy."); return; }
            if (isApproved(trangThai) && !isAdmin) { err.setText("Chỉ admin mới được duyệt phiếu."); return; }

            // build items text
            StringBuilder items = new StringBuilder();
            for (int i=0;i<pickModel.getRowCount();i++) {
                String maSP = String.valueOf(pickModel.getValueAt(i,0)).trim();
                String ten = String.valueOf(pickModel.getValueAt(i,1)).trim();
                int sl = 0; try { sl = Integer.parseInt(String.valueOf(pickModel.getValueAt(i,2)).trim()); } catch (Exception ignored) {}
                if (maSP.isEmpty() || sl <= 0) continue;
                if (items.length() > 0) items.append("; ");
                items.append(maSP).append(" x").append(sl).append(" (").append(ten).append(")");
            }
            String ghiChuFinal = ghiChu;
            if (items.length() > 0) {
                String block = "[SP điều chuyển: " + items + "]";
                ghiChuFinal = ghiChuFinal.isEmpty() ? block : (ghiChuFinal + "\n" + block);
            }

            try (Connection con = ClassChuoiKetNoi.getConnection()) {
                if (!edit) {
                    String sql = "INSERT INTO dbo.PhieuDieuChuyen (MaDC,MaKhoGui,MaKhoNhan,MaVC,MaVanDon,MaNV,TrangThai,NgayTao,NgayDuKienNhan,NgayNhan,NguoiTao,NguoiDuyet,NguoiSua,NgaySua,GhiChu,LyDoHuy) VALUES (?,?,?,?,?,?,?,GETDATE(),NULL,NULL,?, ?,NULL,GETDATE(),?,?)";
                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                        ps.setString(1, ma); ps.setString(2, khoGui); ps.setString(3, khoNhan); ps.setString(4, maVC.isEmpty()?null:maVC); ps.setString(5, vanDon.isEmpty()?null:vanDon);
                        ps.setString(6, nv.isEmpty()?null:nv); ps.setNString(7, trangThai);
                        ps.setNString(8, displayName);
                        ps.setNString(9, isApproved(trangThai) ? displayName : null);
                        ps.setNString(10, ghiChuFinal.isEmpty()?null:ghiChuFinal); ps.setNString(11, lyDoHuy.isEmpty()?null:lyDoHuy);
                        ps.executeUpdate();
                    }
                } else {
                    String sql = "UPDATE dbo.PhieuDieuChuyen SET MaKhoGui=?,MaKhoNhan=?,MaVC=?,MaVanDon=?,MaNV=?,TrangThai=?,NguoiDuyet=?,NguoiSua=?,NgaySua=GETDATE(),GhiChu=?,LyDoHuy=? WHERE MaDC=?";
                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                        ps.setString(1, khoGui); ps.setString(2, khoNhan); ps.setString(3, maVC.isEmpty()?null:maVC); ps.setString(4, vanDon.isEmpty()?null:vanDon);
                        ps.setString(5, nv.isEmpty()?null:nv); ps.setNString(6, trangThai);
                        ps.setNString(7, isApproved(trangThai) ? displayName : null);
                        ps.setNString(8, displayName);
                        ps.setNString(9, ghiChuFinal.isEmpty()?null:ghiChuFinal); ps.setNString(10, lyDoHuy.isEmpty()?null:lyDoHuy);
                        ps.setString(11, ma);
                        ps.executeUpdate();
                    }
                }
                reload();
                rootCards.show(rootCardsPanel, "list");
                JOptionPane.showMessageDialog(this, edit ? "Đã cập nhật phiếu điều chuyển." : "Đã tạo phiếu điều chuyển.");
            } catch (Exception ex) {
                err.setText("Lỗi lưu: " + ex.getMessage());
            }
        });
        foot.add(cancel); foot.add(save);
        editorPanel.add(foot, BorderLayout.SOUTH);
        editorPanel.revalidate();
        editorPanel.repaint();
        rootCards.show(rootCardsPanel, "editor");
    }

    private void deleteSelected() {
        String ma = selectedMaDC(); if (ma == null) return;
        String stt = selectedStatus();
        if (isApproved(stt)) { JOptionPane.showMessageDialog(this, "Phiếu đã duyệt không được xóa."); return; }
        int ok = JOptionPane.showConfirmDialog(this, "Xóa phiếu điều chuyển " + ma + "?", "Xác nhận", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;
        try (Connection con = ClassChuoiKetNoi.getConnection(); PreparedStatement ps = con.prepareStatement("DELETE FROM dbo.PhieuDieuChuyen WHERE MaDC=?")) {
            ps.setString(1, ma); ps.executeUpdate(); reload();
        } catch (SQLException ex) { JOptionPane.showMessageDialog(this, "Không xóa được: " + ex.getMessage()); }
    }

    private void approveSelected() {
        String ma = selectedMaDC(); if (ma == null) return;
        if (!isAdmin) { JOptionPane.showMessageDialog(this, "Chỉ admin mới được duyệt phiếu điều chuyển."); return; }
        String stt = selectedStatus();
        if (isApproved(stt)) { JOptionPane.showMessageDialog(this, "Phiếu này đã được duyệt."); return; }
        if (isCancelled(stt)) { JOptionPane.showMessageDialog(this, "Phiếu đã hủy không thể duyệt."); return; }
        int ok = JOptionPane.showConfirmDialog(this, "Duyệt phiếu " + ma + "?", "Xác nhận duyệt", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE dbo.PhieuDieuChuyen SET TrangThai=N'Đã duyệt', NguoiDuyet=?, NguoiSua=?, NgaySua=GETDATE() WHERE MaDC=?")) {
            ps.setNString(1, displayName); ps.setNString(2, displayName); ps.setString(3, ma); ps.executeUpdate(); reload();
        } catch (SQLException ex) { JOptionPane.showMessageDialog(this, "Không duyệt được: " + ex.getMessage()); }
    }

    private void cancelSelected() {
        String ma = selectedMaDC(); if (ma == null) return;
        String stt = selectedStatus();
        if (isApproved(stt)) { JOptionPane.showMessageDialog(this, "Phiếu đã duyệt không thể hủy."); return; }
        String reason = JOptionPane.showInputDialog(this, "Nhập lý do hủy phiếu " + ma + ":", "Hủy phiếu", JOptionPane.WARNING_MESSAGE);
        if (reason == null) return;
        reason = reason.trim();
        if (reason.isEmpty()) { JOptionPane.showMessageDialog(this, "Hủy phiếu phải nhập lý do hủy."); return; }
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE dbo.PhieuDieuChuyen SET TrangThai=N'Đã hủy', LyDoHuy=?, NguoiSua=?, NgaySua=GETDATE() WHERE MaDC=?")) {
            ps.setNString(1, reason); ps.setNString(2, displayName); ps.setString(3, ma); ps.executeUpdate(); reload();
        } catch (SQLException ex) { JOptionPane.showMessageDialog(this, "Không hủy được: " + ex.getMessage()); }
    }

    private void loadKhoCombo(JComboBox<String> cbo) {
        cbo.removeAllItems();
        try (Connection con = ClassChuoiKetNoi.getConnection(); Statement st = con.createStatement(); ResultSet rs = st.executeQuery("SELECT MaKho, TenKho FROM dbo.Kho ORDER BY MaKho")) {
            while (rs.next()) cbo.addItem(safe(rs.getString("MaKho")) + " — " + safe(rs.getString("TenKho")));
        } catch (SQLException ignored) {}
    }
    private void loadKhoList(DefaultListModel<String> model) {
        model.clear();
        try (Connection con = ClassChuoiKetNoi.getConnection(); Statement st = con.createStatement(); ResultSet rs = st.executeQuery("SELECT MaKho, TenKho FROM dbo.Kho ORDER BY MaKho")) {
            while (rs.next()) model.addElement(safe(rs.getString("MaKho")) + " — " + safe(rs.getString("TenKho")));
        } catch (SQLException ignored) {}
    }
    private void selectListValue(JList<String> list, String ma) {
        for (int i=0;i<list.getModel().getSize();i++){ String it=String.valueOf(list.getModel().getElementAt(i)); if (it.equals(ma) || it.startsWith(ma+" — ") || it.startsWith(ma+" - ")) { list.setSelectedIndex(i); return; } }
    }
    private String comboMaStr(Object v) {
        if (v == null) return ""; String s = String.valueOf(v).trim(); int i = s.indexOf(" — "); if (i>0) return s.substring(0,i).trim(); int j = s.indexOf(" - "); return j>0 ? s.substring(0,j).trim() : s;
    }
    private void loadVCCombo(JComboBox<String> cbo) {
        cbo.removeAllItems(); cbo.addItem("");
        try (Connection con = ClassChuoiKetNoi.getConnection(); Statement st = con.createStatement(); ResultSet rs = st.executeQuery("SELECT MaVC, TenDVVC FROM dbo.DonViVanChuyenKH ORDER BY MaVC")) {
            while (rs.next()) cbo.addItem(safe(rs.getString("MaVC")) + " — " + safe(rs.getString("TenDVVC")));
        } catch (SQLException ignored) {}
    }

    private void addRow(JPanel form, GridBagConstraints gc, int r, String label, JComponent field) {
        gc.gridx=0; gc.gridy=r; gc.weightx=0; JLabel l = new JLabel(label); l.setFont(new Font("SansSerif", Font.BOLD, 12)); l.setForeground(OXFORD); form.add(l,gc);
        gc.gridx=1; gc.weightx=1; form.add(field,gc);
    }

    private void selectCombo(JComboBox<String> cbo, String ma) {
        for (int i=0;i<cbo.getItemCount();i++){ String it=String.valueOf(cbo.getItemAt(i)); if (it.equals(ma) || it.startsWith(ma+" — ") || it.startsWith(ma+" - ")) { cbo.setSelectedIndex(i); return; } }
    }
    private String comboMa(JComboBox<String> cbo) {
        Object v = cbo.getSelectedItem(); if (v == null) return ""; String s = String.valueOf(v).trim(); int i = s.indexOf(" — "); if (i>0) return s.substring(0,i).trim(); int j = s.indexOf(" - "); return j>0 ? s.substring(0,j).trim() : s;
    }

    private void setTs(PreparedStatement ps, int idx, String text) throws Exception {
        if (text == null || text.isBlank()) { ps.setNull(idx, Types.TIMESTAMP); return; }
        Date d;
        try { d = DF.parse(text.trim()); } catch (Exception e) { d = new SimpleDateFormat("yyyy-MM-dd").parse(text.trim()); }
        ps.setTimestamp(idx, new Timestamp(d.getTime()));
    }

    private String suggestMaDC() {
        String prefix = "DC" + new SimpleDateFormat("yyyyMMdd").format(new Date()) + "_";
        int n = 1;
        try (Connection con = ClassChuoiKetNoi.getConnection(); PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM dbo.PhieuDieuChuyen WHERE MaDC LIKE ?")) {
            ps.setString(1, prefix + "%"); try (ResultSet rs = ps.executeQuery()) { if (rs.next()) n = rs.getInt(1) + 1; }
        } catch (SQLException ignored) {}
        return prefix + String.format(Locale.ROOT, "%02d", n);
    }

    private String suggestMaVanDon() {
        String prefix = "VD" + new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        String candidate = prefix + String.format(Locale.ROOT, "%03d", (int)(Math.random() * 1000));
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT 1 FROM dbo.PhieuDieuChuyen WHERE MaVanDon = ?")) {
            for (int i = 0; i < 20; i++) {
                ps.setString(1, candidate);
                try (ResultSet rs = ps.executeQuery()) { if (!rs.next()) return candidate; }
                candidate = prefix + String.format(Locale.ROOT, "%03d", (int)(Math.random() * 1000));
            }
        } catch (SQLException ignored) {}
        return candidate;
    }

    private String normalizeStatus(String s) {
        if (isApproved(s)) return "Đã duyệt";
        if (isCancelled(s)) return "Đã hủy";
        return "Chờ duyệt";
    }

    private static String safe(String s) { return s == null ? "" : s; }
    private static String fmt(Timestamp ts) { return ts == null ? "" : DF.format(ts); }
    private static String esc(String s) { if (s == null) return ""; return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;"); }

    private static JTextField field(String v) { JTextField f = new JTextField(v == null ? "" : v); f.setFont(new Font("SansSerif", Font.PLAIN, 12)); f.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(6,8,6,8))); return f; }
    private static JButton primaryBtn(String t) { JButton b = new JButton(t); b.setBackground(STORM); b.setForeground(MOONLIGHT); b.setFocusPainted(false); b.setBorder(BorderFactory.createEmptyBorder(8,12,8,12)); b.setFont(new Font("SansSerif", Font.BOLD, 12)); return b; }
    private static JButton outlineBtn(String t) { JButton b = new JButton(t); b.setBackground(WHITE); b.setForeground(OXFORD); b.setFocusPainted(false); b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(8,12,8,12))); b.setFont(new Font("SansSerif", Font.BOLD, 12)); return b; }
    private static JButton dangerBtn(String t) { JButton b = new JButton(t); b.setBackground(ROSE); b.setForeground(WHITE); b.setFocusPainted(false); b.setBorder(BorderFactory.createEmptyBorder(8,12,8,12)); b.setFont(new Font("SansSerif", Font.BOLD, 12)); return b; }
    private static JPanel roundedPanel(Color bg, Color border) { JPanel p = new JPanel(); p.setBackground(bg); p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(border), BorderFactory.createEmptyBorder(0,0,0,0))); return p; }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> TrangChu.TrangChu.main(new String[]{"0"}));
    }
}
