package Admin;

import ClassChucNang.ClassChuoiKetNoi;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
/*
 * Nhóm hàm tạo giao diện dùng chung: bigStat(), roundedPanel(), primaryBtn(), outlineBtn(), accentBtn(), dangerBtn(), tabBtn(), styleTable(), addRow()
 * */
/**
 * FormQLCaNV - Quản lý ca làm việc & lịch trực (Admin).
 * Bảng: dbo.CaLamViec, dbo.DangKyLichTruc, dbo.CaCoDinhNV, dbo.TaiKhoanNV, dbo.Kho.
 */
public class FormQLCaNV extends JPanel {

    private static final Color MOONLIGHT = Color.decode("#F0ECDD");
    private static final Color FROST_BLUE = Color.decode("#8BA3C5");
    private static final Color STEEL = Color.decode("#495B7D");
    private static final Color STORM = Color.decode("#23354D");
    private static final Color OXFORD = Color.decode("#02122F");
    private static final Color CARD = Color.decode("#F7F4EA");
    private static final Color LINE = Color.decode("#D5CEBC");
    private static final Color WHITE = Color.WHITE;
    private static final Color SUCCESS_FG = Color.decode("#185E37");
    private static final Color WARN_FG = Color.decode("#9A5608");

    private final String username;
    private String maAdmin = "";
    private Runnable onClose;

    private int activeTab = 0; // 0=week grid,1=registrations,2=shift types
    private LocalDate weekStart = LocalDate.now().with(java.time.DayOfWeek.MONDAY);

    private final JLabel lblKpiTotal = bigStat();
    private final JLabel lblKpiPending = bigStat();
    private final JLabel lblKpiFixed = bigStat();
    private final JLabel lblKpiShiftTypes = bigStat();
    private final JLabel lblWeek = new JLabel();
    private final JLabel lblStatus = new JLabel("Sẵn sàng");

    private final JTextField txtSearch = new JTextField();
    private final JComboBox<String> cboKho = new JComboBox<>();
    private final JComboBox<String> cboCa = new JComboBox<>();
            private final JComboBox<String> cboTrangThai = new JComboBox<>(new String[]{"Tất cả", "Chờ duyệt", "Đã duyệt", "Từ chối", "Đã hủy", "Cố định"});

    private final CardLayout tabCards = new CardLayout();
    private final JPanel tabCardPanel = new JPanel(tabCards);

    private final DefaultTableModel regModel = new DefaultTableModel(new String[]{"Mã LT","Nhân viên","Ngày trực","Khung ca","Kho","Hình thức","Trạng thái","Admin duyệt","Ghi chú"},0){
        @Override public boolean isCellEditable(int r,int c){return false;}
    };
    
    // Tab 2: danh sách phiếu chờ duyệt (click để chọn nhanh)
    private final DefaultListModel<String> pendingModel = new DefaultListModel<>();
    private final JList<String> pendingList = new JList<>(pendingModel);
    private final java.util.List<Integer> pendingIds = new ArrayList<>();
    private final java.util.List<LocalDate> pendingDates = new ArrayList<>();
    private JPanel regPanel;
    private final JPanel pendingGridPanel = new JPanel(new BorderLayout());
    private int selectedPendingId = -1;
    private boolean needPendingWeekJump = false;
    private final JLabel lblPendingSelection = new JLabel("Chưa chọn phiếu. Bấm vào ô có phiếu chờ duyệt trong lưới.");
    private final JLabel lblBottomHint = new JLabel(" ");
    private final JTextArea txtPendingDetail = new JTextArea(8, 20);
    private final DefaultTableModel detailModel = new DefaultTableModel(new String[]{"Thông tin phiếu", "Giá trị"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable detailTable = new JTable(detailModel);

private final JTable regTable = new JTable(regModel);

    private final DefaultTableModel shiftModel = new DefaultTableModel(new String[]{"Mã ca","Tên ca","Giờ bắt đầu","Giờ kết thúc","Hệ số lương","Trạng thái"},0){
        @Override public boolean isCellEditable(int r,int c){return false;}
    };
    private final JTable shiftTable = new JTable(shiftModel);

    private final JPanel weekGridPanel = new JPanel(new BorderLayout());
    private final JPanel weekNavHolder = new JPanel(new FlowLayout(FlowLayout.RIGHT,6,0));

    public FormQLCaNV(String username) {
    	//Hàm khởi tạo (Constructor), chạy đầu tiên khi mở màn hình để nhận tên admin, vẽ giao diện và tải dữ liệu ban đầu.
        this.username = (username == null || username.isBlank()) ? "admin" : username;
        setLayout(new BorderLayout());
        setBackground(MOONLIGHT);
        resolveAdmin();
        buildUi();//Lắp ghép tất cả các khu vực (Header, KPI, Tabs, Nội dung chính, Thanh đáy, Thanh trạng thái) vào màn hình
        loadFilterCombos();
        reload();
    }

    public void setOnClose(Runnable onClose) { this.onClose = onClose; }//Gán và thực thi hành động khi bấm nút Quay lại.
    private void closeView() { if (onClose != null) onClose.run(); }
    private Frame ownerFrame() { Window w = SwingUtilities.getWindowAncestor(this); return (w instanceof Frame) ? (Frame) w : null; }

    private void resolveAdmin() {
    	//Truy vấn bảng TaiKhoanAD để lấy MaAdmin từ tên đăng nhập (dùng để lưu vết người duyệt phiếu).
        try (Connection con = ClassChuoiKetNoi.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT TOP 1 MaAdmin FROM dbo.TaiKhoanAD WHERE TenDangNhap=?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) maAdmin = safe(rs.getString(1)); }
        } catch (Exception ignored) {}
        if (maAdmin.isBlank()) maAdmin = username;
    }

    private void buildUi() {
        add(buildHeader(), BorderLayout.NORTH);
        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setBorder(BorderFactory.createEmptyBorder(10,14,10,14));

        center.add(buildKpis());
        center.add(Box.createVerticalStrut(10));
        center.add(buildTabsAndFilters());
        center.add(Box.createVerticalStrut(10));

        buildWeekGrid();
        buildRegTable();
        buildShiftTable();
        tabCardPanel.setOpaque(false);
        tabCardPanel.add(weekGridPanel, "week");
        tabCardPanel.add(regPanel, "reg");
        JScrollPane shSp = new JScrollPane(shiftTable); shSp.getViewport().setBackground(WHITE); shSp.setBorder(BorderFactory.createLineBorder(LINE));
        tabCardPanel.add(shSp, "shift");

        JPanel contentCard = roundedPanel(CARD, LINE);
        contentCard.setLayout(new BorderLayout());
        contentCard.add(tabCardPanel, BorderLayout.CENTER);
        contentCard.setAlignmentX(LEFT_ALIGNMENT);
        contentCard.setPreferredSize(new Dimension(100, 420));
        contentCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        center.add(contentCard);
        center.add(Box.createVerticalStrut(8));
        center.add(buildBottom());//Tạo thanh công cụ dưới cùng (chứa nút Thêm/Sửa/Xóa khung ca) và thanh báo trạng thái ở đáy màn hình.
        add(center, BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
        switchTab(0);
    }

    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout(10,0));
        header.setBackground(MOONLIGHT);
        header.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,0,1,0,LINE), BorderFactory.createEmptyBorder(12,18,12,18)));
        JPanel titles = new JPanel(); titles.setOpaque(false); titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel h1 = new JLabel("QUẢN LÝ CA LÀM VIỆC & LỊCH TRỰC"); h1.setFont(new Font("SansSerif", Font.BOLD, 20)); h1.setForeground(OXFORD);
        JLabel h2 = new JLabel("Phiên: " + username + " (" + maAdmin + ") · Phân ca cố định / duyệt đăng ký ca (dbo.DangKyLichTruc, dbo.CaCoDinhNV, dbo.CaLamViec)");
        h2.setFont(new Font("SansSerif", Font.PLAIN, 12)); h2.setForeground(STEEL);
        titles.add(h1); titles.add(Box.createVerticalStrut(3)); titles.add(h2);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0)); actions.setOpaque(false);
        JButton back = outlineBtn("← Quay lại"); back.addActionListener(e -> closeView());//Gán và thực thi hành động khi bấm nút Quay lại.
        JButton refresh = outlineBtn("Làm mới"); refresh.addActionListener(e -> reload());
        JButton addFixed = primaryBtn("📌 Phân ca cố định"); addFixed.addActionListener(e -> openFixedDialog());
        JButton approveBtn = accentBtn("✓ Duyệt ca"); approveBtn.addActionListener(e -> { switchTab(1); for (int i=0;i<cboTrangThai.getItemCount();i++){ String it=String.valueOf(cboTrangThai.getItemAt(i)); if (isPendingStatus(it) || it.toLowerCase().contains("ch")) { cboTrangThai.setSelectedIndex(i); break; } } reload(); });
        actions.add(back); actions.add(refresh); actions.add(addFixed); actions.add(approveBtn);
        header.add(titles, BorderLayout.WEST); header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JComponent buildKpis() {
        JPanel row = new JPanel(new GridLayout(1,4,10,0)); row.setOpaque(false); row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 92));
        row.add(kpiCard("TỔNG LỊCH TRỰC ĐÃ ĐĂNG KÝ", lblKpiTotal, "dbo.DangKyLichTruc", STORM));
        row.add(kpiCard("ĐANG CHỜ ADMIN DUYỆT", lblKpiPending, "Cần xử lý phê duyệt", WARN_FG));
        row.add(kpiCard("CA CỐ ĐỊNH ĐANG ÁP DỤNG", lblKpiFixed, "dbo.CaCoDinhNV", FROST_BLUE));
        row.add(kpiCard("KHUNG CA CHUẨN HOẠT ĐỘNG", lblKpiShiftTypes, "dbo.CaLamViec", SUCCESS_FG));
        return row;
    }

    private JComponent buildTabsAndFilters() {
        JPanel wrap = new JPanel(); wrap.setOpaque(false); wrap.setLayout(new BoxLayout(wrap, BoxLayout.Y_AXIS)); wrap.setAlignmentX(LEFT_ALIGNMENT);

        JPanel tabs = new JPanel(new BorderLayout(8,0)); tabs.setBackground(Color.decode("#E4DEC9"));
        tabs.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(6,8,6,8)));
        tabs.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        JPanel leftTabs = new JPanel(new FlowLayout(FlowLayout.LEFT,6,0)); leftTabs.setOpaque(false);
        JButton t0 = tabBtn("🗓️ 1. Thời khóa biểu tuần"); t0.addActionListener(e -> switchTab(0));
        JButton t1 = tabBtn("📋 2. Phiếu đăng ký"); t1.addActionListener(e -> switchTab(1));
        JButton t2 = tabBtn("⏱️ 3. Khung ca chuẩn"); t2.addActionListener(e -> switchTab(2));
        leftTabs.add(t0); leftTabs.add(t1); leftTabs.add(t2);
        tabs.add(leftTabs, BorderLayout.WEST);

        weekNavHolder.setOpaque(false);
        JButton prev = outlineBtn("◀ Tuần trước"); prev.addActionListener(e -> { weekStart = weekStart.minusWeeks(1); updateWeekLabel(); if (activeTab == 1) loadPendingGrid(); else loadWeekGrid(); });
        JButton next = outlineBtn("Tuần sau ▶"); next.addActionListener(e -> { weekStart = weekStart.plusWeeks(1); updateWeekLabel(); if (activeTab == 1) loadPendingGrid(); else loadWeekGrid(); });
        JButton now = accentBtn("Tuần này"); now.addActionListener(e -> { weekStart = LocalDate.now().with(java.time.DayOfWeek.MONDAY); updateWeekLabel(); if (activeTab == 1) loadPendingGrid(); else loadWeekGrid(); });
        lblWeek.setFont(new Font("SansSerif", Font.BOLD, 12)); lblWeek.setForeground(OXFORD);
        weekNavHolder.add(prev); weekNavHolder.add(lblWeek); weekNavHolder.add(next); weekNavHolder.add(now);
        tabs.add(weekNavHolder, BorderLayout.EAST);
        wrap.add(tabs);
        wrap.add(Box.createVerticalStrut(8));

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT,10,0)); filters.setBackground(Color.decode("#E4DEC9"));
        filters.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(8,8,8,8)));
        filters.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        txtSearch.setPreferredSize(new Dimension(180,30)); txtSearch.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(4,8,4,8)));

        txtSearch.addActionListener(e -> reload());
        cboKho.setPreferredSize(new Dimension(170,30)); cboCa.setPreferredSize(new Dimension(180,30)); cboTrangThai.setPreferredSize(new Dimension(140,30));
                JButton apply = primaryBtn("Lọc"); apply.addActionListener(e -> reload());
        JButton clear = outlineBtn("Bỏ lọc"); clear.addActionListener(e -> { txtSearch.setText(""); if (cboKho.getItemCount()>0) cboKho.setSelectedIndex(0); if (cboCa.getItemCount()>0) cboCa.setSelectedIndex(0); cboTrangThai.setSelectedIndex(0); reload(); });
        filters.add(new JLabel("Tìm NV:")); filters.add(txtSearch);
        filters.add(new JLabel("Kho:")); filters.add(cboKho);
        filters.add(new JLabel("Ca:")); filters.add(cboCa);
        filters.add(new JLabel("Trạng thái:")); filters.add(cboTrangThai);
        filters.add(apply);
        filters.add(clear);
        wrap.add(filters);
        return wrap;
    }

    private void buildWeekGrid() { weekGridPanel.setBackground(CARD); }
    private void buildShiftTable() {
        styleTable(shiftTable);
        shiftTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    }

    private void buildRegTable() {
        styleTable(regTable);
        regTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        regTable.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int row = regTable.getSelectedRow(); if (row < 0) return;
                String ma = String.valueOf(regModel.getValueAt(row,0));
                String st = String.valueOf(regModel.getValueAt(row,6));
                try { int id = Integer.parseInt(ma.trim()); selectedPendingId = id; showPendingDetail(id); updatePendingSelectionLabel(); } catch (Exception ignored) {}
                if (SwingUtilities.isRightMouseButton(e) || e.getClickCount() == 2) showRegActions(ma, st);
            }
        });

        // Panel chính Tab 2: lưới thời khóa biểu (phiếu chờ duyệt)
                // Panel chính Tab 2: bảng phiếu chờ duyệt (đơn giản)
        JPanel tableSide = new JPanel(new BorderLayout(0, 8));
        tableSide.setOpaque(false);

        JScrollPane regSp = new JScrollPane(regTable);
        regSp.getViewport().setBackground(WHITE);
        regSp.setBorder(BorderFactory.createLineBorder(LINE));

        styleTable(detailTable);
        detailTable.setRowHeight(24);
        JScrollPane detailSp2 = new JScrollPane(detailTable);
        detailSp2.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(LINE), "Chi tiết phiếu đăng ký (bấm phiếu để xem)"));
        detailSp2.getViewport().setBackground(WHITE);
        detailSp2.setPreferredSize(new Dimension(100, 180));

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, regSp, detailSp2);
        split.setResizeWeight(0.72);
        split.setBorder(null);
        split.setDividerSize(6);
        tableSide.add(split, BorderLayout.CENTER);
JPanel actionBar = new JPanel(new BorderLayout(8, 0));
        actionBar.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        JLabel hint = new JLabel("Chọn phiếu CHỜ DUYỆT trong bảng/list rồi bấm Duyệt hoặc Từ chối:");
        hint.setFont(new Font("SansSerif", Font.PLAIN, 12));
        hint.setForeground(STEEL);
        JButton btnApprove = primaryBtn("✓ Duyệt phiếu");
        JButton btnReject = dangerBtn("✕ Từ chối");
        JButton btnPendingOnly = outlineBtn("Chỉ hiện Chờ duyệt");
        JButton btnWeekDialog = outlineBtn("Mở lịch duyệt (cửa sổ)");
        btnApprove.addActionListener(e -> approveSelectedRegistration());
        btnReject.addActionListener(e -> rejectSelectedRegistration());
        btnPendingOnly.addActionListener(e -> {
            for (int i=0;i<cboTrangThai.getItemCount();i++){ String it=String.valueOf(cboTrangThai.getItemAt(i)); if (isPendingStatus(it) || it.toLowerCase().contains("ch")) { cboTrangThai.setSelectedIndex(i); break; } }
            reload();
        });

        left.add(hint);
        left.add(btnApprove);
        left.add(btnReject);
        left.add(btnPendingOnly);

        lblPendingSelection.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblPendingSelection.setForeground(OXFORD);
        actionBar.add(left, BorderLayout.CENTER);
        actionBar.add(lblPendingSelection, BorderLayout.EAST);
        tableSide.add(actionBar, BorderLayout.SOUTH);

        // Panel trái: danh sách phiếu chờ duyệt hiện tại (nhấn để nhảy tới ô)
        JPanel pendingSide = new JPanel(new BorderLayout(0, 6));
        pendingSide.setBackground(CARD);
        pendingSide.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0,0,0,1,LINE),
                BorderFactory.createEmptyBorder(8,8,8,8)));
        pendingSide.setPreferredSize(new Dimension(290, 100));
        JLabel pTitle = new JLabel("PHIẾU CHỜ DUYỆT HIỆN TẠI");
        pTitle.setFont(new Font("SansSerif", Font.BOLD, 12));
        pTitle.setForeground(OXFORD);
        JLabel pSub = new JLabel("Dạng lưới tuần (TKB) ở bên phải. Bấm phiếu để chọn nhanh.");
        pSub.setFont(new Font("SansSerif", Font.PLAIN, 11));
        pSub.setForeground(STEEL);
        JPanel pHead = new JPanel(); pHead.setOpaque(false); pHead.setLayout(new BoxLayout(pHead, BoxLayout.Y_AXIS));
        pTitle.setAlignmentX(LEFT_ALIGNMENT); pSub.setAlignmentX(LEFT_ALIGNMENT);
        pHead.add(pTitle); pHead.add(Box.createVerticalStrut(2)); pHead.add(pSub);
        pendingSide.add(pHead, BorderLayout.NORTH);

        pendingList.setFont(new Font("SansSerif", Font.PLAIN, 12));
        pendingList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        pendingList.setBackground(WHITE);
        pendingList.setFixedCellHeight(46);
        pendingList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                l.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0,0,1,0,Color.decode("#ECE7D8")),
                        BorderFactory.createEmptyBorder(6,8,6,8)));
                if (isSelected) { l.setBackground(Color.decode("#E8EEF6")); l.setForeground(OXFORD); }
                else { l.setBackground(index % 2 == 0 ? WHITE : Color.decode("#FBF8F1")); l.setForeground(OXFORD); }
                return l;
            }
        });
        pendingList.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int idx = pendingList.getSelectedIndex();
            if (idx < 0 || idx >= pendingIds.size()) return;
            int id = pendingIds.get(idx);
            LocalDate d = (idx < pendingDates.size()) ? pendingDates.get(idx) : null;
            if (d != null) {
                weekStart = d.with(java.time.DayOfWeek.MONDAY);
                updateWeekLabel();
            }
            showPendingDetail(id);
            selectPendingById(id);
        });
        JScrollPane pendingSp = new JScrollPane(pendingList);
        pendingSp.setBorder(BorderFactory.createLineBorder(LINE));
        pendingSp.getViewport().setBackground(WHITE);
        pendingSide.add(pendingSp, BorderLayout.CENTER);

        styleTable(detailTable);
        detailTable.setRowHeight(24);


        regPanel = new JPanel(new BorderLayout(0,0));
        regPanel.setOpaque(false);
        regPanel.add(pendingSide, BorderLayout.WEST);
        regPanel.add(tableSide, BorderLayout.CENTER);
    }


    private void loadKpis() {
        int fixed = 0, week = 0, pending = 0, shiftTypes = 0;
        LocalDate start = weekStart;
        LocalDate end = weekStart.plusDays(6);
        try (Connection c = ClassChuoiKetNoi.getConnection()) {
            try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM dbo.CaCoDinhNV WHERE TrangThai=N'Đang áp dụng' OR TrangThai=N'Hoạt động'")) {
                if (rs.next()) fixed = rs.getInt(1);
            } catch (Exception ignored) {}
            try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM dbo.DangKyLichTruc WHERE NgayTruc BETWEEN ? AND ?")) {
                ps.setDate(1, java.sql.Date.valueOf(start)); ps.setDate(2, java.sql.Date.valueOf(end));
                try (ResultSet rs = ps.executeQuery()) { if (rs.next()) week = rs.getInt(1); }
            } catch (Exception ignored) {}
            try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM dbo.DangKyLichTruc WHERE TrangThai=N'Chờ duyệt'")) {
                if (rs.next()) pending = rs.getInt(1);
            } catch (Exception ignored) {}
            try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM dbo.CaLamViec WHERE TrangThai=N'Hoạt động' OR TrangThai IS NULL")) {
                if (rs.next()) shiftTypes = rs.getInt(1);
            } catch (Exception ignored) {}
        } catch (Exception ignored) {}
        lblKpiFixed.setText(String.valueOf(fixed));
        lblKpiTotal.setText(String.valueOf(week));
        lblKpiPending.setText(String.valueOf(pending));
        lblKpiShiftTypes.setText(String.valueOf(shiftTypes));
    }
    private void loadRegistrations() {
        regModel.setRowCount(0);
        pendingModel.clear();
        pendingIds.clear();
        pendingDates.clear();
        String kw = txtSearch.getText().trim().toLowerCase();
        String maKho = comboCode(cboKho); String maCa = comboCode(cboCa); String stt = String.valueOf(cboTrangThai.getSelectedItem());
        String sql = "SELECT d.MaLichTruc, d.MaNV, nv.HoTenNV, d.NgayTruc, d.MaCa, cl.TenCa, d.MaKho, d.HinhThuc, d.TrangThai, d.MaAdminDuyet, d.GhiChu " +
                "FROM dbo.DangKyLichTruc d LEFT JOIN dbo.TaiKhoanNV nv ON nv.MaNV=d.MaNV LEFT JOIN dbo.CaLamViec cl ON cl.MaCa=d.MaCa " +
                "ORDER BY d.NgayTruc DESC, d.MaLichTruc DESC";
        java.util.List<String[]> pendingRows = new ArrayList<>();
        java.util.List<LocalDate> pendingRowDates = new ArrayList<>();
        try (Connection c = ClassChuoiKetNoi.getConnection(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String rowMaNV = safe(rs.getString("MaNV"));
                String ten = safe(rs.getString("HoTenNV"));
                String rowKho = safe(rs.getString("MaKho"));
                String rowCa = safe(rs.getString("MaCa"));
                String rowSt = safe(rs.getString("TrangThai"));
                java.sql.Date dNgay = rs.getDate("NgayTruc");
                String tenCa = safe(rs.getString("TenCa"));
                int maLich = rs.getInt("MaLichTruc");
                boolean isPending = isPendingStatus(rowSt);
                // luôn thu thập phiếu chờ duyệt cho list bên trái (không phụ thuộc filter trạng thái)
                if (isPending) {
                    pendingRows.add(new String[]{String.valueOf(maLich), rowMaNV, ten, String.valueOf(dNgay), rowCa, tenCa});
                    pendingRowDates.add(dNgay == null ? null : dNgay.toLocalDate());
                }
                if (!kw.isEmpty() && !(rowMaNV.toLowerCase().contains(kw) || ten.toLowerCase().contains(kw))) continue;
                if (!maKho.isEmpty() && !maKho.equalsIgnoreCase(rowKho)) continue;
                if (!maCa.isEmpty() && !maCa.equalsIgnoreCase(rowCa)) continue;
                if (stt != null && !isAllFilter(stt) && !stt.equalsIgnoreCase(rowSt)) continue;
                regModel.addRow(new Object[]{
                        maLich,
                        rowMaNV + " — " + ten,
                        String.valueOf(dNgay),
                        rowCa + " — " + tenCa,
                        rowKho,
                        safe(rs.getString("HinhThuc")),
                        rowSt,
                        safe(rs.getString("MaAdminDuyet")),
                        safe(rs.getString("GhiChu"))
                });
            }
        } catch (Exception ex) {
            lblStatus.setText("Lỗi tải phiếu đăng ký: " + ex.getMessage());
        }
        // Đổ danh sách "phiếu chờ duyệt hiện tại" ở cột trái
        for (int pi = 0; pi < pendingRows.size(); pi++) {
            String[] pRow = pendingRows.get(pi);
            LocalDate pDate = pendingRowDates.get(pi);
            try { pendingIds.add(Integer.parseInt(pRow[0])); pendingDates.add(pDate); } catch (Exception ex) { continue; }
            String label = "<html><b>#" + esc(pRow[0]) + "</b> — " + esc(pRow[1]) + " " + esc(pRow[2])
                    + "<br><span style='color:#495B7D'>" + esc(pRow[3]) + " • " + esc(pRow[4]) + " (" + esc(pRow[5]) + ")</span></html>";
            pendingModel.addElement(label);
        }
        if (pendingModel.isEmpty()) {
            pendingModel.addElement("<html><span style='color:#6B7280'>Không có phiếu chờ duyệt</span></html>");
        }
    }

    private void loadShiftTypes() {
        shiftModel.setRowCount(0);
        String sql = "SELECT MaCa, TenCa, CONVERT(varchar(5),GioBatDau,108), CONVERT(varchar(5),GioKetThuc,108), HeSoLuong, TrangThai FROM dbo.CaLamViec ORDER BY MaCa";
        try (Connection c = ClassChuoiKetNoi.getConnection(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                shiftModel.addRow(new Object[]{safe(rs.getString(1)), safe(rs.getString(2)), safe(rs.getString(3)), safe(rs.getString(4)), String.valueOf(rs.getBigDecimal(5)), safe(rs.getString(6))});
            }
        } catch (Exception ex) {
            lblStatus.setText("Lỗi tải ca làm việc: " + ex.getMessage());
        }
    }

    private void loadWeekGrid() {
        weekGridPanel.removeAll();
        List<String[]> rows = new ArrayList<>(); // MaNV, HoTenNV, ChucVu
        String kw = txtSearch.getText().trim().toLowerCase();
        try (Connection c = ClassChuoiKetNoi.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT MaNV, HoTenNV, ISNULL(TinhTrangNV,N'') FROM dbo.TaiKhoanNV ORDER BY MaNV")) {
            while (rs.next()) {
                String ma = safe(rs.getString(1)), ten = safe(rs.getString(2)), tt = safe(rs.getString(3));
                if (!kw.isEmpty() && !(ma.toLowerCase().contains(kw) || ten.toLowerCase().contains(kw))) continue;
                rows.add(new String[]{ma, ten, tt});
            }
        } catch (Exception ignored) {}

        String[] dayNames = {"Thứ 2","Thứ 3","Thứ 4","Thứ 5","Thứ 6","Thứ 7","Chủ nhật"};
        LocalDate[] days = new LocalDate[7];
        for (int i=0;i<7;i++) days[i] = weekStart.plusDays(i);
        DateTimeFormatter dFmt = DateTimeFormatter.ofPattern("dd/MM");

        String[] cols = new String[8];
        cols[0] = "Nhân viên / Chi nhánh";
        for (int i=0;i<7;i++) cols[i+1] = dayNames[i] + " (" + days[i].format(dFmt) + ")";
        DefaultTableModel m = new DefaultTableModel(cols, 0) { @Override public boolean isCellEditable(int r,int c){return false;} };
        JTable t = new JTable(m);
        t.setRowHeight(72);
        t.setFont(new Font("SansSerif", Font.PLAIN, 11));
        t.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 11));
        t.getTableHeader().setBackground(STORM); t.getTableHeader().setForeground(MOONLIGHT);
        t.setGridColor(LINE); t.setShowGrid(true); t.setFillsViewportHeight(true);
        t.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                c.setBackground(column == 0 ? Color.decode("#F4F0E4") : CARD);
                if (isSelected) c.setBackground(new Color(220,228,240));
                setBorder(BorderFactory.createEmptyBorder(4,6,4,6));
                setVerticalAlignment(TOP);
                return c;
            }
        });

        String maKhoFilter = comboCode(cboKho); String maCaFilter = comboCode(cboCa); String stFilter = String.valueOf(cboTrangThai.getSelectedItem());
        for (String[] nv : rows) {
            Object[] row = new Object[8];
            row[0] = "<html><b>" + esc(nv[0]) + " — " + esc(nv[1]) + "</b><br><span style='color:#495B7D'>" + esc(nv[2]) + "</span></html>";
            for (int i=0;i<7;i++) {
                row[i+1] = buildCellHtml(nv[0], days[i], i+2, maKhoFilter, maCaFilter, stFilter); // ThuTrongTuan: Mon=2..Sun=8
            }
            m.addRow(row);
        }
        t.getColumnModel().getColumn(0).setPreferredWidth(220);
        for (int i=1;i<8;i++) t.getColumnModel().getColumn(i).setPreferredWidth(150);
        t.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        JScrollPane sp = new JScrollPane(t);
        sp.getViewport().setBackground(WHITE);
        sp.setBorder(BorderFactory.createEmptyBorder());
        weekGridPanel.add(sp, BorderLayout.CENTER);
        weekGridPanel.revalidate(); weekGridPanel.repaint();
    }

    private String buildCellHtml(String maNV, LocalDate day, int thu, String maKhoFilter, String maCaFilter, String stFilter) {
        StringBuilder sb = new StringBuilder("<html>");
        // fixed shifts
        String fixedSql = "SELECT c.MaCa, cl.TenCa, CONVERT(varchar(5),cl.GioBatDau,108), CONVERT(varchar(5),cl.GioKetThuc,108), c.MaKho " +
                "FROM dbo.CaCoDinhNV c LEFT JOIN dbo.CaLamViec cl ON cl.MaCa=c.MaCa WHERE c.MaNV=? AND c.ThuTrongTuan=? AND (c.TrangThai=N'Đang áp dụng' OR c.TrangThai=N'Hoạt động')";
        try (Connection c = ClassChuoiKetNoi.getConnection(); PreparedStatement ps = c.prepareStatement(fixedSql)) {
            ps.setString(1, maNV); ps.setInt(2, thu);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String maCa = safe(rs.getString(1)); String tenCa = safe(rs.getString(2)); String kho = safe(rs.getString(5));
                    if (!maKhoFilter.isEmpty() && !maKhoFilter.equalsIgnoreCase(kho)) continue;
                    if (!maCaFilter.isEmpty() && !maCaFilter.equalsIgnoreCase(maCa)) continue;
                    if (stFilter != null && !"Tất cả".equals(stFilter) && !"Cố định".equals(stFilter)) continue;
                    sb.append("<div style='background:#DCE4F0;border:1px solid #8BA3C5;padding:2px 3px;margin:1px 0;'>")
                      .append("📌 <b>").append(esc(tenCa)).append("</b><br>")
                      .append("<span style='color:#495B7D'>").append(esc(safe(rs.getString(3)))).append("-").append(esc(safe(rs.getString(4))))
                      .append(" • ").append(esc(kho)).append(" • Cố định</span></div>");
                }
            }
        } catch (Exception ignored) {}

        String regSql = "SELECT d.MaLichTruc,d.MaCa,cl.TenCa,CONVERT(varchar(5),cl.GioBatDau,108),CONVERT(varchar(5),cl.GioKetThuc,108),d.MaKho,d.TrangThai,d.HinhThuc " +
                "FROM dbo.DangKyLichTruc d LEFT JOIN dbo.CaLamViec cl ON cl.MaCa=d.MaCa WHERE d.MaNV=? AND d.NgayTruc=?";
        try (Connection c = ClassChuoiKetNoi.getConnection(); PreparedStatement ps = c.prepareStatement(regSql)) {
            ps.setString(1, maNV); ps.setDate(2, java.sql.Date.valueOf(day));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String maCa = safe(rs.getString("MaCa")); String kho = safe(rs.getString("MaKho")); String st = safe(rs.getString("TrangThai"));
                    if (!maKhoFilter.isEmpty() && !maKhoFilter.equalsIgnoreCase(kho)) continue;
                    if (!maCaFilter.isEmpty() && !maCaFilter.equalsIgnoreCase(maCa)) continue;
                    if (stFilter != null && !isAllFilter(stFilter) && !"Cố định".equals(stFilter) && !stFilter.equalsIgnoreCase(st)) continue;
                    if (stFilter != null && stFilter.toLowerCase().contains("cố định")) continue;
                    String bg = isApprovedStatus(st) ? "#DCF1E4" : (isPendingStatus(st) ? "#FAECD6" : "#F8DFDF");
                    String icon = isApprovedStatus(st) ? "✓" : (isPendingStatus(st) ? "⏳" : "✕");
                    sb.append("<div style='background:").append(bg).append(";border:1px solid #D5CEB8;padding:2px 3px;margin:1px 0;'>")
                      .append(icon).append(" <b>").append(esc(safe(rs.getString("TenCa")))).append("</b><br>")
                      .append("<span style='color:#495B7D'>").append(esc(safe(rs.getString(4)))).append("-").append(esc(safe(rs.getString(5))))
                      .append(" • ").append(esc(kho)).append(" • ").append(esc(st)).append("</span></div>");
                }
            }
        } catch (Exception ignored) {}

        String out = sb.toString();
        if ("<html>".equals(out)) return "";
        return out + "</html>";
    }

    private void loadPendingGrid() {
        // Nếu tuần hiện tại không có phiếu chờ nào nhưng có phiếu chờ ở tuần khác -> tự nhảy tới tuần gần nhất
        if (needPendingWeekJump && !pendingDates.isEmpty() && selectedPendingId <= 0) {
            needPendingWeekJump = false;
            boolean hasInWeek = false;
            for (LocalDate d : pendingDates) {
                if (d != null && !d.isBefore(weekStart) && !d.isAfter(weekStart.plusDays(6))) { hasInWeek = true; break; }
            }
            if (!hasInWeek) {
                LocalDate today = LocalDate.now();
                LocalDate pick = pendingDates.get(0);
                for (LocalDate d : pendingDates) {
                    if (d == null) continue;
                    if (!d.isBefore(today)) { pick = d; break; }
                }
                weekStart = pick.with(java.time.DayOfWeek.MONDAY);
                updateWeekLabel();
            }
        } else {
            needPendingWeekJump = false;
        }
        pendingGridPanel.removeAll();
        List<String[]> rows = new ArrayList<>();
        String kw = txtSearch.getText().trim().toLowerCase();
        String sqlNv = "SELECT MaNV, HoTenNV, ISNULL(TinhTrangNV,N'') FROM dbo.TaiKhoanNV ORDER BY MaNV";
        try (Connection c = ClassChuoiKetNoi.getConnection(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sqlNv)) {
            while (rs.next()) {
                String ma = safe(rs.getString(1)), ten = safe(rs.getString(2)), cv = safe(rs.getString(3));
                if (!kw.isEmpty() && !(ma.toLowerCase().contains(kw) || ten.toLowerCase().contains(kw))) continue;
                rows.add(new String[]{ma, ten, cv});
            }
        } catch (Exception ignored) {}

        LocalDate[] days = new LocalDate[7];
        for (int i = 0; i < 7; i++) days[i] = weekStart.plusDays(i);
        DateTimeFormatter dFmt = DateTimeFormatter.ofPattern("dd/MM");
        String[] dayNames = {"Thứ 2","Thứ 3","Thứ 4","Thứ 5","Thứ 6","Thứ 7","Chủ nhật"};

        String[] cols = new String[8];
        cols[0] = "Nhân viên";
        for (int i = 0; i < 7; i++) cols[i+1] = dayNames[i] + " (" + days[i].format(dFmt) + ")";
        DefaultTableModel m = new DefaultTableModel(cols, 0) { @Override public boolean isCellEditable(int r,int c){ return false; } };
        JTable t = new JTable(m);
        t.setRowHeight(78);
        t.setFont(new Font("SansSerif", Font.PLAIN, 11));
        t.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 11));
        t.getTableHeader().setBackground(STORM); t.getTableHeader().setForeground(MOONLIGHT);
        t.setGridColor(LINE); t.setShowGrid(true); t.setFillsViewportHeight(true);
        t.setSelectionBackground(new Color(220,228,240));
        t.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        final java.util.Map<String, java.util.List<Integer>> cellIds = new java.util.HashMap<>();
        String maKhoFilter = comboCode(cboKho); String maCaFilter = comboCode(cboCa);

        for (String[] nv : rows) {
            Object[] row = new Object[8];
            row[0] = "<html><b>" + esc(nv[0]) + " — " + esc(nv[1]) + "</b><br><span style='color:#495B7D'>" + esc(nv[2]) + "</span></html>";
            boolean hasAny = false;
            for (int i = 0; i < 7; i++) {
                StringBuilder sb = new StringBuilder("<html>");
                String key = nv[0] + "#" + i;
                java.util.List<Integer> ids = new ArrayList<>();
                String sql = "SELECT d.MaLichTruc, d.MaCa, cl.TenCa, CONVERT(varchar(5),cl.GioBatDau,108), CONVERT(varchar(5),cl.GioKetThuc,108), d.MaKho, d.TrangThai " +
                        "FROM dbo.DangKyLichTruc d LEFT JOIN dbo.CaLamViec cl ON cl.MaCa=d.MaCa WHERE d.MaNV=? AND d.NgayTruc=? ORDER BY cl.GioBatDau, d.MaLichTruc";
                try (Connection c = ClassChuoiKetNoi.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setString(1, nv[0]); ps.setDate(2, java.sql.Date.valueOf(days[i]));
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            String maCa = safe(rs.getString("MaCa")); String kho = safe(rs.getString("MaKho")); String st = safe(rs.getString("TrangThai"));
                            int maLich = rs.getInt("MaLichTruc");
                            if (!maKhoFilter.isEmpty() && !maKhoFilter.equalsIgnoreCase(kho)) continue;
                            if (!maCaFilter.isEmpty() && !maCaFilter.equalsIgnoreCase(maCa)) continue;
                            // CHỈ HIỆN PHIẾU CHỜ DUYỆT. Duyệt xong sẽ ẩn.
                            if (!isPendingStatus(st)) continue;
                            String selMark = (maLich == selectedPendingId) ? "  ◀ ĐANG CHỌN" : "";
                            sb.append("<div style='background:#FAECD6;border:1px solid #D5CEB8;padding:2px 3px;margin:1px 0;'>")
                              .append("⏳ <b>#").append(maLich).append(" ").append(esc(safe(rs.getString("TenCa")))).append("</b>")
                              .append("<span style='color:#8B1E3F'>").append(esc(selMark)).append("</span><br>")
                              .append("<span style='color:#495B7D'>").append(esc(safe(rs.getString(4)))).append("-").append(esc(safe(rs.getString(5))))
                              .append(" • ").append(esc(kho)).append(" • Chờ duyệt</span></div>");
                            ids.add(maLich);
                            hasAny = true;
                        }
                    }
                } catch (Exception ignored) {}
                cellIds.put(key, ids);
                row[i+1] = "<html>".equals(sb.toString()) ? "" : sb + "</html>";
            }
            if (hasAny) m.addRow(row);
        }
        if (m.getRowCount() == 0) {
            Object[] empty = new Object[8];
            empty[0] = "<html><i>Không có phiếu CHỜ DUYỆT trong tuần này.</i></html>";
            for (int i=1;i<8;i++) empty[i] = "";
            m.addRow(empty);
        }

        t.getColumnModel().getColumn(0).setPreferredWidth(220);
        for (int i=1;i<8;i++) t.getColumnModel().getColumn(i).setPreferredWidth(175);
        t.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                c.setBackground(column == 0 ? Color.decode("#F4F0E4") : CARD);
                if (isSelected) c.setBackground(new Color(220,228,240));
                setBorder(BorderFactory.createEmptyBorder(4,6,4,6));
                setVerticalAlignment(TOP);
                return c;
            }
        });

        t.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int row = t.getSelectedRow();
                int col = t.getSelectedColumn();
                if (row < 0 || col <= 0) return;
                Object v0 = m.getValueAt(row, 0);
                String maNV = extractMaNV(String.valueOf(v0));
                if (maNV == null) return;
                java.util.List<Integer> ids = cellIds.get(maNV + "#" + (col-1));
                if (ids == null || ids.isEmpty()) return;
                if (ids.size() == 1) {
                    selectPendingById(ids.get(0));
                } else {
                    Object[] choices = ids.stream().map(x -> "Phiếu #" + x).toArray();
                    Object pick = JOptionPane.showInputDialog(FormQLCaNV.this, "Ô này có nhiều phiếu. Chọn phiếu cần xử lý:",
                            "Chọn phiếu", JOptionPane.QUESTION_MESSAGE, null, choices, choices[0]);
                    if (pick != null) {
                        try { selectPendingById(Integer.parseInt(String.valueOf(pick).replace("Phiếu #","").trim())); } catch (Exception ignored) {}
                    }
                }
                if (e.getClickCount() == 2 && selectedPendingId > 0) {
                    showRegActions(String.valueOf(selectedPendingId), "Chờ duyệt");
                }
            }
        });

        JScrollPane sp = new JScrollPane(t);
        sp.getViewport().setBackground(WHITE);
        sp.setBorder(BorderFactory.createEmptyBorder());
        pendingGridPanel.add(sp, BorderLayout.CENTER);
        pendingGridPanel.revalidate(); pendingGridPanel.repaint();
        updatePendingSelectionLabel();
    }

    private String extractMaNV(String html) {
        if (html == null) return null;
        String s = html.replaceAll("<[^>]*>", " ").replace("&nbsp;", " ").trim();
        // format: "MA — TEN" or "MA - TEN"
        int p = s.indexOf('—');
        if (p < 0) p = s.indexOf('-');
        if (p < 0) return s.isEmpty() ? null : s.split("\\s+")[0];
        return s.substring(0, p).trim();
    }


    private void showPendingDetail(int maLichTruc) {
        detailModel.setRowCount(0);
        String sql = "SELECT d.MaLichTruc, d.MaNV, nv.HoTenNV, d.NgayTruc, d.MaCa, cl.TenCa, " +
                "CONVERT(varchar(5),cl.GioBatDau,108) AS GioBD, CONVERT(varchar(5),cl.GioKetThuc,108) AS GioKT, " +
                "d.MaKho, d.HinhThuc, d.TrangThai, d.MaAdminDuyet, d.GhiChu, d.NgayTao, d.NgaySua " +
                "FROM dbo.DangKyLichTruc d " +
                "LEFT JOIN dbo.TaiKhoanNV nv ON nv.MaNV=d.MaNV " +
                "LEFT JOIN dbo.CaLamViec cl ON cl.MaCa=d.MaCa " +
                "WHERE d.MaLichTruc=?";
        try (Connection c = ClassChuoiKetNoi.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, maLichTruc);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    detailModel.addRow(new Object[]{"Mã phiếu", "#" + rs.getInt("MaLichTruc")});
                    detailModel.addRow(new Object[]{"Mã NV", safe(rs.getString("MaNV"))});
                    detailModel.addRow(new Object[]{"Tên nhân viên", safe(rs.getString("HoTenNV"))});
                    detailModel.addRow(new Object[]{"Ngày trực", String.valueOf(rs.getDate("NgayTruc"))});
                    detailModel.addRow(new Object[]{"Mã ca", safe(rs.getString("MaCa"))});
                    detailModel.addRow(new Object[]{"Tên ca", safe(rs.getString("TenCa"))});
                    detailModel.addRow(new Object[]{"Giờ làm", safe(rs.getString("GioBD")) + " - " + safe(rs.getString("GioKT"))});
                    detailModel.addRow(new Object[]{"Kho", safe(rs.getString("MaKho"))});
                    detailModel.addRow(new Object[]{"Hình thức", safe(rs.getString("HinhThuc"))});
                    detailModel.addRow(new Object[]{"Trạng thái", safe(rs.getString("TrangThai"))});
                    detailModel.addRow(new Object[]{"Admin duyệt", safe(rs.getString("MaAdminDuyet"))});
                    detailModel.addRow(new Object[]{"Ghi chú", safe(rs.getString("GhiChu"))});
                    detailModel.addRow(new Object[]{"Ngày tạo", String.valueOf(rs.getTimestamp("NgayTao"))});
                    detailModel.addRow(new Object[]{"Ngày sửa", String.valueOf(rs.getTimestamp("NgaySua"))});
                    return;
                }
            }
        } catch (Exception ex) {
            detailModel.addRow(new Object[]{"Lỗi", ex.getMessage()});
            return;
        }
        detailModel.addRow(new Object[]{"Thông báo", "Không tìm thấy phiếu #" + maLichTruc});
    }
    private void selectPendingById(int maLichTruc) {
        selectedPendingId = maLichTruc;
        updatePendingSelectionLabel();
        // refresh grid to show "ĐANG CHỌN" marker
        loadPendingGrid();
        lblStatus.setText("Đã chọn phiếu #" + maLichTruc + " — bấm Duyệt hoặc Từ chối.");
    }

    private void updatePendingSelectionLabel() {
        if (selectedPendingId > 0) {
            lblPendingSelection.setText("Đang chọn phiếu #" + selectedPendingId + "  ");
        } else {
            lblPendingSelection.setText("Chưa chọn phiếu  ");
        }
    }

    private void selectRegRowById(int maLichTruc) {
        for (int i = 0; i < regModel.getRowCount(); i++) {
            Object v = regModel.getValueAt(i, 0);
            int id;
            try { id = Integer.parseInt(String.valueOf(v)); } catch (Exception ex) { continue; }
            if (id == maLichTruc) {
                regTable.setRowSelectionInterval(i, i);
                regTable.scrollRectToVisible(regTable.getCellRect(i, 0, true));
                // nếu đang lọc trạng thái khác làm phiếu không có trong bảng, thông báo nhẹ
                lblStatus.setText("Đã chọn phiếu #" + maLichTruc + " — bấm Duyệt hoặc Từ chối.");
                return;
            }
        }
        // phiếu chờ duyệt có thể không nằm trong bảng do đang lọc
        cboTrangThai.setSelectedItem("Chờ duyệt");
        reload();
        for (int i = 0; i < regModel.getRowCount(); i++) {
            Object v = regModel.getValueAt(i, 0);
            try {
                if (Integer.parseInt(String.valueOf(v)) == maLichTruc) {
                    regTable.setRowSelectionInterval(i, i);
                    regTable.scrollRectToVisible(regTable.getCellRect(i, 0, true));
                    lblStatus.setText("Đã chọn phiếu #" + maLichTruc + " — bấm Duyệt hoặc Từ chối.");
                    return;
                }
            } catch (Exception ignored) {}
        }
    }

        private void approveSelectedRegistration() {
        int maId = selectedPendingId;
        String st = "Chờ duyệt";
        if (maId <= 0) {
            int row = regTable.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Hãy bấm chọn 1 phiếu CHỜ DUYỆT trong lưới thời khóa biểu (hoặc bấm vào danh sách bên trái).", "Chưa chọn phiếu", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            maId = Integer.parseInt(String.valueOf(regModel.getValueAt(row, 0)).trim());
            st = String.valueOf(regModel.getValueAt(row, 6));
        } else {
            // lấy trạng thái thực tế
            try (Connection c = ClassChuoiKetNoi.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT TrangThai FROM dbo.DangKyLichTruc WHERE MaLichTruc=?")) {
                ps.setInt(1, maId); try (ResultSet rs = ps.executeQuery()) { if (rs.next()) st = safe(rs.getString(1)); }
            } catch (Exception ignored) {}
        }
        if (!isPendingStatus(st)) {
            JOptionPane.showMessageDialog(this, "Phiếu #" + maId + " đang ở trạng thái '" + st + "', chỉ phiếu 'Chờ duyệt' mới được duyệt.", "Không thể duyệt", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int ok = JOptionPane.showConfirmDialog(this, "Duyệt phiếu đăng ký ca #" + maId + "?", "Xác nhận duyệt", JOptionPane.YES_NO_OPTION);
        if (ok == JOptionPane.YES_OPTION) { updateRegStatus(String.valueOf(maId), "Đã duyệt"); selectedPendingId = -1; updatePendingSelectionLabel(); }
    }

    private void rejectSelectedRegistration() {
        int maId = selectedPendingId;
        String st = "Chờ duyệt";
        if (maId <= 0) {
            int row = regTable.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Hãy bấm chọn 1 phiếu CHỜ DUYỆT trong lưới thời khóa biểu (hoặc bấm vào danh sách bên trái).", "Chưa chọn phiếu", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            maId = Integer.parseInt(String.valueOf(regModel.getValueAt(row, 0)).trim());
            st = String.valueOf(regModel.getValueAt(row, 6));
        } else {
            try (Connection c = ClassChuoiKetNoi.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT TrangThai FROM dbo.DangKyLichTruc WHERE MaLichTruc=?")) {
                ps.setInt(1, maId); try (ResultSet rs = ps.executeQuery()) { if (rs.next()) st = safe(rs.getString(1)); }
            } catch (Exception ignored) {}
        }
        if (!isPendingStatus(st)) {
            JOptionPane.showMessageDialog(this, "Phiếu #" + maId + " đang ở trạng thái '" + st + "', chỉ phiếu 'Chờ duyệt' mới được từ chối.", "Không thể từ chối", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int ok = JOptionPane.showConfirmDialog(this, "Từ chối phiếu đăng ký ca #" + maId + "?", "Xác nhận từ chối", JOptionPane.YES_NO_OPTION);
        if (ok == JOptionPane.YES_OPTION) { updateRegStatus(String.valueOf(maId), "Từ chối"); selectedPendingId = -1; updatePendingSelectionLabel(); }
    }

private void showRegActions(String maLichTruc, String trangThai) {
        if (maLichTruc == null) return;
        if (!isPendingStatus(trangThai)) {
            JOptionPane.showMessageDialog(this, "Phiếu #" + maLichTruc + " trạng thái: " + trangThai);
            return;
        }
        Object[] options = {"✓ Duyệt", "✕ Từ chối", "Đóng"};
        int ch = JOptionPane.showOptionDialog(this, "Xử lý phiếu đăng ký ca #" + maLichTruc + "?", "Duyệt ca",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
        if (ch == 0) updateRegStatus(maLichTruc, "Đã duyệt");
        else if (ch == 1) updateRegStatus(maLichTruc, "Từ chối");
    }

    private void updateRegStatus(String maLichTruc, String newStatus) {
        String sql = "UPDATE dbo.DangKyLichTruc SET TrangThai=?, MaAdminDuyet=?, NgaySua=GETDATE() WHERE MaLichTruc=?";
        try (Connection c = ClassChuoiKetNoi.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setNString(1, newStatus);
            ps.setString(2, maAdmin);
            ps.setInt(3, Integer.parseInt(maLichTruc.trim()));
            ps.executeUpdate();
            reload();
            JOptionPane.showMessageDialog(this, "Đã cập nhật phiếu #" + maLichTruc + " -> " + newStatus);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Lỗi cập nhật: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }


    private void updateWeekLabel() {
        DateTimeFormatter full = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        lblWeek.setText(weekStart.format(full) + " - " + weekStart.plusDays(6).format(full));
    }

    private void switchTab(int idx) {
    	//Xử lý chuyển đổi qua lại giữa 3 tab (0: Thời khóa biểu tuần, 1: Phiếu đăng ký, 2: Khung ca chuẩn), đồng thời tự chỉnh lại bộ lọc trạng thái cho khớp với từng tab.
        activeTab = idx;
        if (idx == 0) {
            // Tab lịch tuần: mặc định hiện tất cả để thấy cả phiếu đã duyệt
            for (int i=0;i<cboTrangThai.getItemCount();i++){ String it=String.valueOf(cboTrangThai.getItemAt(i)); if (isAllFilter(it)) { cboTrangThai.setSelectedIndex(i); break; } }
            tabCards.show(tabCardPanel, "week"); loadWeekGrid();
        }
        else if (idx == 1) {
            for (int i=0;i<cboTrangThai.getItemCount();i++){ String it=String.valueOf(cboTrangThai.getItemAt(i)); if (isPendingStatus(it) || it.toLowerCase().contains("ch")) { cboTrangThai.setSelectedIndex(i); break; } }
            tabCards.show(tabCardPanel, "reg"); loadRegistrations(); loadPendingGrid();
        }
        else tabCards.show(tabCardPanel, "shift");
        weekNavHolder.setVisible(idx == 0);
        updateWeekLabel();
        if (idx == 0) lblBottomHint.setText("Tab 1: xem lịch trực tuần (cố định + đăng ký).");
        else if (idx == 1) lblBottomHint.setText("Tab 2: chọn phiếu CHỜ DUYỆT trong danh sách/bảng rồi bấm ✓ Duyệt phiếu / ✕ Từ chối.");
        else lblBottomHint.setText("Tab 3: chọn khung ca để Thêm / Sửa / Xóa.");
    }
    private void openApproveDialog() {
        JDialog dlg = new JDialog(ownerFrame(), "Duyệt ca trực (phiếu Chờ duyệt)", true);
        dlg.setLayout(new BorderLayout());
        dlg.getContentPane().setBackground(MOONLIGHT);

        JPanel head = new JPanel(new BorderLayout(10,0));
        head.setBackground(MOONLIGHT);
        head.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,0,1,0,LINE), BorderFactory.createEmptyBorder(10,14,10,14)));
        JLabel title = new JLabel("Duyệt phiếu đăng ký ca trực — bấm đúp vào ca Chờ duyệt để Duyệt/Từ chối");
        title.setFont(new Font("SansSerif", Font.BOLD, 15)); title.setForeground(OXFORD);
        head.add(title, BorderLayout.WEST);
        JPanel nav = new JPanel(new FlowLayout(FlowLayout.RIGHT,6,0)); nav.setOpaque(false);
        JLabel lblW = new JLabel(); lblW.setFont(new Font("SansSerif", Font.BOLD, 12)); lblW.setForeground(OXFORD);
        JButton prev = outlineBtn("◀"); JButton next = outlineBtn("▶"); JButton now = accentBtn("Tuần này");
        nav.add(prev); nav.add(lblW); nav.add(next); nav.add(now);
        head.add(nav, BorderLayout.EAST);
        dlg.add(head, BorderLayout.NORTH);

        DefaultTableModel m = new DefaultTableModel() { @Override public boolean isCellEditable(int r,int c){ return false; } };
        JTable table = new JTable(m);
        table.setRowHeight(68);
        table.setFont(new Font("SansSerif", Font.PLAIN, 11));
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 11));
        table.getTableHeader().setBackground(STORM); table.getTableHeader().setForeground(MOONLIGHT);
        table.setGridColor(LINE); table.setShowGrid(true); table.setFillsViewportHeight(true);
        table.setSelectionBackground(new Color(220,228,240));
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                c.setBackground(column == 0 ? Color.decode("#F4F0E4") : CARD);
                if (isSelected) c.setBackground(new Color(220,228,240));
                setBorder(BorderFactory.createEmptyBorder(4,6,4,6));
                setVerticalAlignment(TOP);
                return c;
            }
        });

        final LocalDate[] week = { weekStart };
        Runnable load = () -> {
            m.setRowCount(0); m.setColumnCount(0);
            LocalDate[] days = new LocalDate[7]; for (int i=0;i<7;i++) days[i] = week[0].plusDays(i);
            DateTimeFormatter dFmt = DateTimeFormatter.ofPattern("dd/MM");
            DateTimeFormatter full = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            lblW.setText(days[0].format(full) + " - " + days[6].format(full));
            String[] dayNames = {"Thứ 2","Thứ 3","Thứ 4","Thứ 5","Thứ 6","Thứ 7","Chủ nhật"};
            m.addColumn("Nhân viên");
            for (int i=0;i<7;i++) m.addColumn(dayNames[i] + " (" + days[i].format(dFmt) + ")");

            java.util.List<String[]> staffRows = new ArrayList<>();
            try (Connection c = ClassChuoiKetNoi.getConnection(); Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT MaNV, HoTenNV FROM dbo.TaiKhoanNV ORDER BY MaNV")) {
                while (rs.next()) staffRows.add(new String[]{safe(rs.getString(1)), safe(rs.getString(2))});
            } catch (Exception ignored) {}

            for (String[] nv : staffRows) {
                Object[] row = new Object[8];
                row[0] = "<html><b>" + esc(nv[0]) + "</b><br><span style='color:#495B7D'>" + esc(nv[1]) + "</span></html>";
                boolean any = false;
                for (int i=0;i<7;i++) {
                    StringBuilder sb = new StringBuilder("<html>");
                    String sql = "SELECT d.MaLichTruc, d.MaCa, cl.TenCa, CONVERT(varchar(5),cl.GioBatDau,108), CONVERT(varchar(5),cl.GioKetThuc,108), d.MaKho " +
                            "FROM dbo.DangKyLichTruc d LEFT JOIN dbo.CaLamViec cl ON cl.MaCa=d.MaCa WHERE d.MaNV=? AND d.NgayTruc=? AND d.TrangThai=N'Chờ duyệt' ORDER BY cl.GioBatDau";
                    try (Connection c = ClassChuoiKetNoi.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                        ps.setString(1, nv[0]); ps.setDate(2, java.sql.Date.valueOf(days[i]));
                        try (ResultSet rs = ps.executeQuery()) {
                            while (rs.next()) {
                                any = true;
                                sb.append("<div style='background:#FAECD6;border:1px solid #D5CEB8;padding:2px;margin:1px 0;'>")
                                  .append("⏳ <b>#").append(rs.getInt("MaLichTruc")).append(" ").append(esc(safe(rs.getString("TenCa")))).append("</b><br>")
                                  .append("<span style='color:#495B7D'>").append(esc(safe(rs.getString(4)))).append("-").append(esc(safe(rs.getString(5))))
                                  .append(" · ").append(esc(safe(rs.getString("MaKho")))).append("</span></div>");
                            }
                        }
                    } catch (Exception ignored) {}
                    row[i+1] = "<html>".equals(sb.toString()) ? "" : sb + "</html>";
                }
                if (any) m.addRow(row); // chỉ hiện NV có ca chờ duyệt trong tuần
            }
            if (m.getRowCount() == 0) {
                m.addRow(new Object[]{"<html><i>Không có phiếu Chờ duyệt trong tuần này</i></html>","","","","","","",""});
            }
            if (table.getColumnModel().getColumnCount() > 0) {
                table.getColumnModel().getColumn(0).setPreferredWidth(180);
                for (int i=1;i<table.getColumnModel().getColumnCount();i++) table.getColumnModel().getColumn(i).setPreferredWidth(150);
            }
        };

        prev.addActionListener(e -> { week[0] = week[0].minusWeeks(1); load.run(); });
        next.addActionListener(e -> { week[0] = week[0].plusWeeks(1); load.run(); });
        now.addActionListener(e -> { week[0] = LocalDate.now().with(java.time.DayOfWeek.MONDAY); load.run(); });

        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() != 2) return;
                int row = table.getSelectedRow(); int col = table.getSelectedColumn();
                if (row < 0 || col <= 0) return;
                Object val = m.getValueAt(row, col);
                String text = String.valueOf(val);
                java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("#(\\d+)").matcher(text);
                java.util.List<String> ids = new ArrayList<>();
                while (matcher.find()) ids.add(matcher.group(1));
                if (ids.isEmpty()) return;
                String pick = ids.get(0);
                if (ids.size() > 1) {
                    Object sel = JOptionPane.showInputDialog(dlg, "Chọn mã phiếu cần xử lý:", "Chọn phiếu", JOptionPane.QUESTION_MESSAGE, null, ids.toArray(), ids.get(0));
                    if (sel == null) return; pick = String.valueOf(sel);
                }
                Object[] options = {"✓ Duyệt", "✕ Từ chối", "Đóng"};
                int ch = JOptionPane.showOptionDialog(dlg, "Xử lý phiếu #" + pick + "?", "Duyệt ca", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
                if (ch == 0) { updateRegStatus(pick, "Đã duyệt"); load.run(); reload(); }//Hàm "tổng chỉ huy" tải lại toàn bộ dữ liệu (KPI, danh sách phiếu, khung ca, lưới tuần). Mọi thao tác Thêm/Sửa/Xóa/Duyệt/Lọc đều gọi hàm này ở bước cuối.
                else if (ch == 1) { updateRegStatus(pick, "Từ chối"); load.run(); reload(); }
            }
        });

        load.run();
        JScrollPane sp = new JScrollPane(table); sp.getViewport().setBackground(WHITE); sp.setBorder(BorderFactory.createEmptyBorder());
        dlg.add(sp, BorderLayout.CENTER);
        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT,10,10)); foot.setBackground(MOONLIGHT); foot.setBorder(BorderFactory.createMatteBorder(1,0,0,0,LINE));
        JButton close = outlineBtn("Đóng"); close.addActionListener(e -> dlg.dispose());
        foot.add(close); dlg.add(foot, BorderLayout.SOUTH);

        dlg.setSize(1200, 620); dlg.setLocationRelativeTo(ownerFrame()); dlg.setVisible(true);
    }

    private void approveAllPending() {
        int ok = JOptionPane.showConfirmDialog(this, "Duyệt tất cả phiếu đang Chờ duyệt?", "Xác nhận", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;
        try (Connection c = ClassChuoiKetNoi.getConnection(); PreparedStatement ps = c.prepareStatement("UPDATE dbo.DangKyLichTruc SET TrangThai=N'Đã duyệt', MaAdminDuyet=?, NgaySua=GETDATE() WHERE TrangThai=N'Chờ duyệt'")) {
            ps.setString(1, maAdmin);
            int n = ps.executeUpdate();
            reload();
            JOptionPane.showMessageDialog(this, "Đã duyệt " + n + " phiếu.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Lỗi: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openFixedDialog() {
        JDialog dlg = new JDialog(ownerFrame(), "Phân ca cố định (dbo.CaCoDinhNV)", true);
        dlg.setLayout(new BorderLayout());
        dlg.getContentPane().setBackground(MOONLIGHT);

        JPanel form = new JPanel(new GridBagLayout()); form.setBackground(CARD); form.setBorder(BorderFactory.createEmptyBorder(14,16,14,16));
        GridBagConstraints gc = new GridBagConstraints(); gc.insets = new Insets(5,6,5,6); gc.fill = GridBagConstraints.HORIZONTAL; gc.anchor = GridBagConstraints.WEST;

        JComboBox<String> cbNV = new JComboBox<>();
        JComboBox<String> cbCa = new JComboBox<>();
        JComboBox<String> cbKho = new JComboBox<>();
        JComboBox<String> cbThu = new JComboBox<>(new String[]{"2 - Thứ 2","3 - Thứ 3","4 - Thứ 4","5 - Thứ 5","6 - Thứ 6","7 - Thứ 7","8 - Chủ nhật"});
        JTextField txtNgayBD = new JTextField(LocalDate.now().toString());

        loadCombo(cbNV, "SELECT MaNV, HoTenNV FROM dbo.TaiKhoanNV ORDER BY MaNV", true);
        loadCombo(cbCa, "SELECT MaCa, TenCa FROM dbo.CaLamViec ORDER BY MaCa", true);
        loadCombo(cbKho, "SELECT MaKho, TenKho FROM dbo.Kho ORDER BY MaKho", true);

        int r = 0;
        addRow(form,gc,r++,"Nhân viên *", cbNV);
        addRow(form,gc,r++,"Khung ca *", cbCa);
        addRow(form,gc,r++,"Kho *", cbKho);
        addRow(form,gc,r++,"Thứ trong tuần *", cbThu);
        addRow(form,gc,r++,"Ngày bắt đầu (yyyy-MM-dd)", txtNgayBD);
        JLabel err = new JLabel(" "); err.setForeground(Color.decode("#BE123C")); err.setFont(new Font("SansSerif", Font.BOLD, 11));
        gc.gridx=0; gc.gridy=r; gc.gridwidth=2; form.add(err,gc);

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT,10,10)); foot.setBackground(MOONLIGHT); foot.setBorder(BorderFactory.createMatteBorder(1,0,0,0,LINE));
        JButton cancel = outlineBtn("Hủy"); cancel.addActionListener(e -> dlg.dispose());
        JButton save = primaryBtn("Lưu phân ca cố định");
        save.addActionListener(e -> {
            String maNV = comboCode(cbNV); String maCa = comboCode(cbCa); String maKho = comboCode(cbKho);
            int thu = Integer.parseInt(String.valueOf(cbThu.getSelectedItem()).substring(0,1));
            String ngayBD = txtNgayBD.getText().trim();
            if (maNV.isEmpty() || maCa.isEmpty() || maKho.isEmpty()) { err.setText("Vui lòng chọn NV, ca, kho."); return; }
            // duplicate check
            try (Connection c = ClassChuoiKetNoi.getConnection();
                 PreparedStatement chk = c.prepareStatement("SELECT COUNT(*) FROM dbo.CaCoDinhNV WHERE MaNV=? AND ThuTrongTuan=? AND MaCa=? AND (TrangThai=N'Đang áp dụng' OR TrangThai=N'Hoạt động')")) {
                chk.setString(1, maNV); chk.setInt(2, thu); chk.setString(3, maCa);
                try (ResultSet rs = chk.executeQuery()) { if (rs.next() && rs.getInt(1) > 0) { err.setText("NV đã có ca cố định này vào thứ đã chọn."); return; } }
            } catch (Exception ex) { err.setText("Lỗi kiểm tra: " + ex.getMessage()); return; }
            try (Connection c = ClassChuoiKetNoi.getConnection();
                 PreparedStatement ps = c.prepareStatement("INSERT INTO dbo.CaCoDinhNV (MaNV,MaCa,MaKho,ThuTrongTuan,NgayBatDau,TrangThai) VALUES (?,?,?,?,?,N'Đang áp dụng')")) {
                ps.setString(1, maNV); ps.setString(2, maCa); ps.setString(3, maKho); ps.setInt(4, thu);
                if (ngayBD.isEmpty()) ps.setNull(5, Types.DATE); else ps.setDate(5, java.sql.Date.valueOf(LocalDate.parse(ngayBD)));
                ps.executeUpdate();
                dlg.dispose(); reload();
                JOptionPane.showMessageDialog(this, "Đã phân ca cố định.");
            } catch (Exception ex) { err.setText("Lỗi lưu: " + ex.getMessage()); }
        });
        foot.add(cancel); foot.add(save);
        dlg.add(form, BorderLayout.CENTER); dlg.add(foot, BorderLayout.SOUTH);
        dlg.pack(); dlg.setMinimumSize(new Dimension(520,340)); dlg.setLocationRelativeTo(ownerFrame()); dlg.setVisible(true);
    }

    private String selectedShiftCode() {
        int row = shiftTable.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Chọn một khung ca ở tab 3 (Khung ca chuẩn) trước."); return null; }
        String ma = String.valueOf(shiftModel.getValueAt(row,0)).trim();
        return ma.isEmpty() ? null : ma;
    }

    private void openShiftDialog(String maCaEdit) {
        boolean edit = maCaEdit != null;
        String[] cur = null;
        if (edit) {
            try (Connection c = ClassChuoiKetNoi.getConnection();
                 PreparedStatement ps = c.prepareStatement("SELECT MaCa,TenCa,CONVERT(varchar(5),GioBatDau,108),CONVERT(varchar(5),GioKetThuc,108),HeSoLuong,TrangThai FROM dbo.CaLamViec WHERE MaCa=?")) {
                ps.setString(1, maCaEdit);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) cur = new String[]{safe(rs.getString(1)), safe(rs.getString(2)), safe(rs.getString(3)), safe(rs.getString(4)), String.valueOf(rs.getBigDecimal(5)), safe(rs.getString(6))};
                }
            } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Lỗi đọc ca: " + ex.getMessage()); return; }
            if (cur == null) return;
        }

        JDialog dlg = new JDialog(ownerFrame(), edit ? "Sửa khung ca" : "Thêm khung ca", true);
        dlg.setLayout(new BorderLayout()); dlg.getContentPane().setBackground(MOONLIGHT);
        JPanel form = new JPanel(new GridBagLayout()); form.setBackground(CARD); form.setBorder(BorderFactory.createEmptyBorder(14,16,14,16));
        GridBagConstraints gc = new GridBagConstraints(); gc.insets = new Insets(5,6,5,6); gc.fill = GridBagConstraints.HORIZONTAL; gc.anchor = GridBagConstraints.WEST;

        JTextField txtMa = new JTextField(edit ? cur[0] : "");
        JTextField txtTen = new JTextField(edit ? cur[1] : "");
        JTextField txtBD = new JTextField(edit ? cur[2] : "07:30");
        JTextField txtKT = new JTextField(edit ? cur[3] : "11:30");
        JTextField txtHeSo = new JTextField(edit ? cur[4] : "1.00");
        JComboBox<String> cbTT = new JComboBox<>(new String[]{"Hoạt động", "Ngừng hoạt động"});
        if (edit) { txtMa.setEditable(false); txtMa.setBackground(new Color(245,242,232)); cbTT.setSelectedItem(cur[5].isEmpty()?"Hoạt động":cur[5]); }

        int r=0;
        addRow(form,gc,r++,"Mã ca *", txtMa);
        addRow(form,gc,r++,"Tên ca *", txtTen);
        addRow(form,gc,r++,"Giờ bắt đầu (HH:mm) *", txtBD);
        addRow(form,gc,r++,"Giờ kết thúc (HH:mm) *", txtKT);
        addRow(form,gc,r++,"Hệ số lương *", txtHeSo);
        addRow(form,gc,r++,"Trạng thái", cbTT);
        JLabel err = new JLabel(" "); err.setForeground(Color.decode("#BE123C")); err.setFont(new Font("SansSerif", Font.BOLD, 11));
        gc.gridx=0; gc.gridy=r; gc.gridwidth=2; form.add(err,gc);

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT,10,10)); foot.setBackground(MOONLIGHT); foot.setBorder(BorderFactory.createMatteBorder(1,0,0,0,LINE));
        JButton cancel = outlineBtn("Hủy"); cancel.addActionListener(e -> dlg.dispose());
        JButton save = primaryBtn(edit ? "Lưu thay đổi" : "Thêm khung ca");
        save.addActionListener(e -> {
            String ma = txtMa.getText().trim();
            String ten = txtTen.getText().trim();
            String bd = txtBD.getText().trim();
            String kt = txtKT.getText().trim();
            String hs = txtHeSo.getText().trim();
            String tt = String.valueOf(cbTT.getSelectedItem());
            if (ma.isEmpty()||ten.isEmpty()||bd.isEmpty()||kt.isEmpty()||hs.isEmpty()) { err.setText("Vui lòng nhập đủ thông tin."); return; }
            try (Connection c = ClassChuoiKetNoi.getConnection()) {
                if (!edit) {
                    try (PreparedStatement ps = c.prepareStatement("INSERT INTO dbo.CaLamViec (MaCa,TenCa,GioBatDau,GioKetThuc,HeSoLuong,TrangThai) VALUES (?,?,CAST(? AS time),CAST(? AS time),?,?)")) {
                        ps.setString(1, ma); ps.setNString(2, ten); ps.setString(3, bd); ps.setString(4, kt);
                        ps.setBigDecimal(5, new java.math.BigDecimal(hs)); ps.setNString(6, tt);
                        ps.executeUpdate();
                    }
                } else {
                    try (PreparedStatement ps = c.prepareStatement("UPDATE dbo.CaLamViec SET TenCa=?,GioBatDau=CAST(? AS time),GioKetThuc=CAST(? AS time),HeSoLuong=?,TrangThai=? WHERE MaCa=?")) {
                        ps.setNString(1, ten); ps.setString(2, bd); ps.setString(3, kt);
                        ps.setBigDecimal(4, new java.math.BigDecimal(hs)); ps.setNString(5, tt); ps.setString(6, ma);
                        ps.executeUpdate();
                    }
                }
                dlg.dispose(); reload();
                JOptionPane.showMessageDialog(this, edit ? "Đã cập nhật khung ca." : "Đã thêm khung ca.");
            } catch (Exception ex) { err.setText("Lỗi lưu: " + ex.getMessage()); }
        });
        foot.add(cancel); foot.add(save);
        dlg.add(form, BorderLayout.CENTER); dlg.add(foot, BorderLayout.SOUTH);
        dlg.pack(); dlg.setMinimumSize(new Dimension(500,360)); dlg.setLocationRelativeTo(ownerFrame()); dlg.setVisible(true);
    }

    private void deleteSelectedShift() {
        String ma = selectedShiftCode(); if (ma == null) return;
        int ok = JOptionPane.showConfirmDialog(this, "Xóa khung ca " + ma + "?\n(Nếu ca đã được dùng ở lịch trực/ca cố định có thể bị lỗi khóa ngoại.)", "Xác nhận", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;
        try (Connection c = ClassChuoiKetNoi.getConnection(); PreparedStatement ps = c.prepareStatement("DELETE FROM dbo.CaLamViec WHERE MaCa=?")) {
            ps.setString(1, ma); ps.executeUpdate(); reload();
            JOptionPane.showMessageDialog(this, "Đã xóa khung ca " + ma);
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Không xóa được: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE); }
    }

    private Integer selectedRegId() {
        int row = regTable.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Chọn một phiếu đăng ký ở tab 2 trước."); return null; }
        try { return Integer.parseInt(String.valueOf(regModel.getValueAt(row,0)).trim()); } catch (Exception e) { return null; }
    }

    private JComponent buildBottom() {
        JPanel p = new JPanel(new BorderLayout(10,0)); p.setBackground(Color.decode("#E4DEC9"));
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(8,10,8,10)));
        p.setAlignmentX(LEFT_ALIGNMENT); p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        lblBottomHint.setFont(new Font("SansSerif", Font.PLAIN, 12)); lblBottomHint.setForeground(OXFORD);
        JPanel acts = new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0)); acts.setOpaque(false);
        JButton add = primaryBtn("+ Thêm khung ca"); add.addActionListener(e -> openShiftDialog(null));
        JButton edit = outlineBtn("Sửa khung ca"); edit.addActionListener(e -> { String ma = selectedShiftCode(); if (ma != null) openShiftDialog(ma); });
        JButton del = dangerBtn("Xóa khung ca"); del.addActionListener(e -> deleteSelectedShift());
        acts.add(add); acts.add(edit); acts.add(del);
        p.add(lblBottomHint, BorderLayout.WEST); p.add(acts, BorderLayout.EAST); return p;
    }

    private JComponent buildStatusBar() {//Tạo thanh công cụ dưới cùng (chứa nút Thêm/Sửa/Xóa khung ca) và thanh báo trạng thái ở đáy màn hình.
        JPanel p = new JPanel(new BorderLayout()); p.setBackground(WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1,0,0,0,LINE), BorderFactory.createEmptyBorder(6,12,6,12)));
        lblStatus.setFont(new Font("SansSerif", Font.PLAIN, 12)); lblStatus.setForeground(STEEL);
        p.add(lblStatus, BorderLayout.WEST);
        return p;
    }

    private void openRegDialog(Integer maLichTruc) {
        boolean edit = maLichTruc != null;
        String[] cur = null;
        if (edit) {
            try (Connection c = ClassChuoiKetNoi.getConnection();
                 PreparedStatement ps = c.prepareStatement("SELECT MaLichTruc,MaNV,MaCa,MaKho,NgayTruc,HinhThuc,TrangThai,MaAdminDuyet,GhiChu FROM dbo.DangKyLichTruc WHERE MaLichTruc=?")) {
                ps.setInt(1, maLichTruc);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) cur = new String[]{String.valueOf(rs.getInt(1)), safe(rs.getString(2)), safe(rs.getString(3)), safe(rs.getString(4)), String.valueOf(rs.getDate(5)), safe(rs.getString(6)), safe(rs.getString(7)), safe(rs.getString(8)), safe(rs.getString(9))};
                }
            } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Lỗi đọc phiếu: " + ex.getMessage()); return; }
            if (cur == null) return;
        }

        JDialog dlg = new JDialog(ownerFrame(), edit ? "Sửa ca trực #" + maLichTruc : "Thêm ca trực", true);
        dlg.setLayout(new BorderLayout()); dlg.getContentPane().setBackground(MOONLIGHT);
        JPanel form = new JPanel(new GridBagLayout()); form.setBackground(CARD); form.setBorder(BorderFactory.createEmptyBorder(14,16,14,16));
        GridBagConstraints gc = new GridBagConstraints(); gc.insets = new Insets(5,6,5,6); gc.fill = GridBagConstraints.HORIZONTAL; gc.anchor = GridBagConstraints.WEST;

        JComboBox<String> cbNV = new JComboBox<>(); loadCombo(cbNV, "SELECT MaNV, HoTenNV FROM dbo.TaiKhoanNV ORDER BY MaNV", true);
        JComboBox<String> cbCa = new JComboBox<>(); loadCombo(cbCa, "SELECT MaCa, TenCa FROM dbo.CaLamViec ORDER BY MaCa", true);
        JComboBox<String> cbKho = new JComboBox<>(); loadCombo(cbKho, "SELECT MaKho, TenKho FROM dbo.Kho ORDER BY MaKho", true);
        JTextField txtNgay = new JTextField(edit ? cur[4] : LocalDate.now().toString());
        JComboBox<String> cbHinhThuc = new JComboBox<>(new String[]{"Part-time","Tăng ca","Cố định"});
        JComboBox<String> cbTrangThai = new JComboBox<>(new String[]{"Chờ duyệt","Đã duyệt","Từ chối","Đã hủy"});
        JTextField txtGhiChu = new JTextField(edit ? cur[8] : "");

        if (edit) {
            setComboCode(cbNV, cur[1]); setComboCode(cbCa, cur[2]); setComboCode(cbKho, cur[3]);
            cbHinhThuc.setSelectedItem(cur[5].isEmpty()?"Part-time":cur[5]);
            cbTrangThai.setSelectedItem(cur[6].isEmpty()?"Chờ duyệt":cur[6]);
        }

        int r=0;
        addRow(form,gc,r++,"Nhân viên *", cbNV);
        addRow(form,gc,r++,"Khung ca *", cbCa);
        addRow(form,gc,r++,"Kho *", cbKho);
        addRow(form,gc,r++,"Ngày trực (yyyy-MM-dd) *", txtNgay);
        addRow(form,gc,r++,"Hình thức", cbHinhThuc);
        addRow(form,gc,r++,"Trạng thái", cbTrangThai);
        addRow(form,gc,r++,"Ghi chú", txtGhiChu);
        JLabel err = new JLabel(" "); err.setForeground(Color.decode("#BE123C")); err.setFont(new Font("SansSerif", Font.BOLD, 11));
        gc.gridx=0; gc.gridy=r; gc.gridwidth=2; form.add(err,gc);

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT,10,10)); foot.setBackground(MOONLIGHT); foot.setBorder(BorderFactory.createMatteBorder(1,0,0,0,LINE));
        JButton cancel = outlineBtn("Hủy"); cancel.addActionListener(e -> dlg.dispose());
        JButton save = primaryBtn(edit ? "Lưu thay đổi" : "Thêm ca trực");
        save.addActionListener(e -> {
            String maNV = comboCode(cbNV), maCa = comboCode(cbCa), maKho = comboCode(cbKho);
            String ngay = txtNgay.getText().trim();
            String hinhThuc = String.valueOf(cbHinhThuc.getSelectedItem());
            String trangThai = String.valueOf(cbTrangThai.getSelectedItem());
            String ghiChu = txtGhiChu.getText().trim();
            if (maNV.isEmpty()||maCa.isEmpty()||maKho.isEmpty()||ngay.isEmpty()) { err.setText("Vui lòng nhập đủ NV, ca, kho, ngày trực."); return; }
            try (Connection c = ClassChuoiKetNoi.getConnection()) {
                if (!edit) {
                    String sql = "INSERT INTO dbo.DangKyLichTruc (MaNV,MaCa,MaKho,NgayTruc,HinhThuc,TrangThai,MaAdminDuyet,GhiChu,NgayTao) VALUES (?,?,?,?,?,?,?,?,GETDATE())";
                    try (PreparedStatement ps = c.prepareStatement(sql)) {
                        ps.setString(1, maNV); ps.setString(2, maCa); ps.setString(3, maKho);
                        ps.setDate(4, java.sql.Date.valueOf(LocalDate.parse(ngay)));
                        ps.setNString(5, hinhThuc); ps.setNString(6, trangThai);
                        if ("Đã duyệt".equals(trangThai)) ps.setString(7, maAdmin); else ps.setNull(7, Types.VARCHAR);
                        ps.setNString(8, ghiChu.isEmpty()?null:ghiChu);
                        ps.executeUpdate();
                    }
                } else {
                    String sql = "UPDATE dbo.DangKyLichTruc SET MaNV=?,MaCa=?,MaKho=?,NgayTruc=?,HinhThuc=?,TrangThai=?,MaAdminDuyet=?,GhiChu=?,NgaySua=GETDATE() WHERE MaLichTruc=?";
                    try (PreparedStatement ps = c.prepareStatement(sql)) {
                        ps.setString(1, maNV); ps.setString(2, maCa); ps.setString(3, maKho);
                        ps.setDate(4, java.sql.Date.valueOf(LocalDate.parse(ngay)));
                        ps.setNString(5, hinhThuc); ps.setNString(6, trangThai);
                        if ("Đã duyệt".equals(trangThai)) ps.setString(7, maAdmin); else ps.setNull(7, Types.VARCHAR);
                        ps.setNString(8, ghiChu.isEmpty()?null:ghiChu);
                        ps.setInt(9, maLichTruc);
                        ps.executeUpdate();
                    }
                }
                dlg.dispose(); reload();
                JOptionPane.showMessageDialog(this, edit ? "Đã cập nhật ca trực." : "Đã thêm ca trực.");
            } catch (Exception ex) { err.setText("Lỗi lưu: " + ex.getMessage()); }
        });
        foot.add(cancel); foot.add(save);
        dlg.add(form, BorderLayout.CENTER); dlg.add(foot, BorderLayout.SOUTH);
        dlg.pack(); dlg.setMinimumSize(new Dimension(560,420)); dlg.setLocationRelativeTo(ownerFrame()); dlg.setVisible(true);
    }

    private void deleteSelectedReg() {
        Integer id = selectedRegId(); if (id == null) return;
        int ok = JOptionPane.showConfirmDialog(this, "Xóa phiếu ca trực #" + id + "?", "Xác nhận", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;
        try (Connection c = ClassChuoiKetNoi.getConnection(); PreparedStatement ps = c.prepareStatement("DELETE FROM dbo.DangKyLichTruc WHERE MaLichTruc=?")) {
            ps.setInt(1, id); ps.executeUpdate(); reload();
            JOptionPane.showMessageDialog(this, "Đã xóa phiếu #" + id);
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Lỗi xóa: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE); }
    }

    private void setComboCode(JComboBox<String> cb, String code) {
        if (code == null) return;
        for (int i=0;i<cb.getItemCount();i++) {
            String it = String.valueOf(cb.getItemAt(i));
            if (it.equalsIgnoreCase(code) || it.startsWith(code+" — ") || it.startsWith(code+" - ")) { cb.setSelectedIndex(i); return; }
        }
    }

    // ===== helpers =====
    private void loadFilterCombos() {
        cboKho.removeAllItems();
        cboKho.addItem("Tất cả kho");
        try (Connection c = ClassChuoiKetNoi.getConnection(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT MaKho, TenKho FROM dbo.Kho ORDER BY MaKho")) {
            while (rs.next()) cboKho.addItem(safe(rs.getString(1)) + " - " + safe(rs.getString(2)));
        } catch (Exception ignored) {}

        cboCa.removeAllItems();
        cboCa.addItem("Tất cả ca");
        try (Connection c = ClassChuoiKetNoi.getConnection(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT MaCa, TenCa FROM dbo.CaLamViec ORDER BY MaCa")) {
            while (rs.next()) cboCa.addItem(safe(rs.getString(1)) + " - " + safe(rs.getString(2)));
        } catch (Exception ignored) {}
    }

    private void loadCombo(JComboBox<String> cb, String sql, boolean pair) {
        cb.removeAllItems();
        try (Connection c = ClassChuoiKetNoi.getConnection(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) cb.addItem(safe(rs.getString(1)) + " — " + safe(rs.getString(2)));
        } catch (Exception ignored) {}
    }
    private void addRow(JPanel form, GridBagConstraints gc, int r, String label, JComponent field) {
        gc.gridx=0; gc.gridy=r; gc.weightx=0; JLabel l = new JLabel(label); l.setFont(new Font("SansSerif", Font.BOLD, 12)); l.setForeground(OXFORD); form.add(l,gc);
        gc.gridx=1; gc.weightx=1; form.add(field,gc);
    }
        private String comboCode(JComboBox<String> cb) {
        Object v = cb.getSelectedItem(); if (v == null) return "";
        String s = String.valueOf(v).trim();
        if (isAllFilter(s)) return "";
        int i = s.indexOf(" — "); if (i>0) return s.substring(0,i).trim();
        int j = s.indexOf(" - "); return j>0 ? s.substring(0,j).trim() : s;
    }

private void setCombo(JComboBox<String> cb, String val) {
        if (val == null) return;
        for (int i=0;i<cb.getItemCount();i++) if (String.valueOf(cb.getItemAt(i)).equals(val)) { cb.setSelectedIndex(i); return; }
    }

    private static boolean isAllFilter(String s) {
        if (s == null) return true;
        String t = s.trim().toLowerCase();
        return t.isEmpty() || t.contains("tất") || t.contains("tat") || t.contains("t?c") || t.equals("all");
    }
    private static boolean isPendingStatus(String s) {
        if (s == null) return false;
        String t = s.trim().toLowerCase();
        // "Chờ duyệt" / "Cho duyet" / mojibake "Ch? duy?t" -> có "ch" và "duy"
        return t.contains("ch") && t.contains("duy");
    }
    private static boolean isApprovedStatus(String s) {
        if (s == null) return false;
        String t = s.trim().toLowerCase();
        // "Đã duyệt" / "Da duyet" -> có "duy" nhưng KHÔNG phải chờ duyệt
        return t.contains("duy") && !isPendingStatus(s);
    }
    private static String safe(String s){ return s==null?"":s.trim(); }
    private static String esc(String s){ if(s==null) return ""; return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;"); }

    private static JLabel bigStat() { JLabel l = new JLabel("0"); l.setFont(new Font("SansSerif", Font.BOLD, 24)); l.setForeground(OXFORD); return l; }

    private JPanel kpiCard(String title, JLabel value, String sub, Color accent) {
        JPanel p = roundedPanel(CARD, LINE); p.setLayout(new BorderLayout()); p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(10,12,10,12)));
        JPanel leftBar = new JPanel(); leftBar.setBackground(accent); leftBar.setPreferredSize(new Dimension(4,1));
        JPanel inner = new JPanel(); inner.setOpaque(false); inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title); t.setFont(new Font("SansSerif", Font.BOLD, 10)); t.setForeground(STEEL);
        JLabel s = new JLabel(sub); s.setFont(new Font("SansSerif", Font.PLAIN, 11)); s.setForeground(STEEL);
        value.setAlignmentX(LEFT_ALIGNMENT); t.setAlignmentX(LEFT_ALIGNMENT); s.setAlignmentX(LEFT_ALIGNMENT);
        inner.add(t); inner.add(Box.createVerticalStrut(4)); inner.add(value); inner.add(Box.createVerticalStrut(4)); inner.add(s);
        p.add(leftBar, BorderLayout.WEST);
        JPanel pad = new JPanel(new BorderLayout()); pad.setOpaque(false); pad.setBorder(BorderFactory.createEmptyBorder(0,8,0,0)); pad.add(inner, BorderLayout.CENTER);
        p.add(pad, BorderLayout.CENTER);
        return p;
    }

    private static JPanel roundedPanel(Color bg, Color border) { JPanel p = new JPanel(); p.setBackground(bg); p.setBorder(BorderFactory.createLineBorder(border)); return p; }
    private static JButton primaryBtn(String t) { JButton b=new JButton(t); b.setBackground(STORM); b.setForeground(MOONLIGHT); b.setFocusPainted(false); b.setBorder(BorderFactory.createEmptyBorder(8,12,8,12)); b.setFont(new Font("SansSerif", Font.BOLD, 12)); return b; }
    private static JButton outlineBtn(String t) { JButton b=new JButton(t); b.setBackground(WHITE); b.setForeground(OXFORD); b.setFocusPainted(false); b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(8,12,8,12))); b.setFont(new Font("SansSerif", Font.BOLD, 12)); return b; }
    private static JButton accentBtn(String t) { JButton b=new JButton(t); b.setBackground(FROST_BLUE); b.setForeground(OXFORD); b.setFocusPainted(false); b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(STORM), BorderFactory.createEmptyBorder(8,12,8,12))); b.setFont(new Font("SansSerif", Font.BOLD, 12)); return b; }
    private static JButton dangerBtn(String t) { JButton b=new JButton(t); b.setBackground(Color.decode("#E3516A")); b.setForeground(Color.WHITE); b.setFocusPainted(false); b.setBorder(BorderFactory.createEmptyBorder(8,12,8,12)); b.setFont(new Font("SansSerif", Font.BOLD, 12)); return b; }
    private static JButton tabBtn(String t) { JButton b=new JButton(t); b.setBackground(WHITE); b.setForeground(OXFORD); b.setFocusPainted(false); b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(7,10,7,10))); b.setFont(new Font("SansSerif", Font.BOLD, 12)); return b; }
    private static void styleTable(JTable table) {
        table.setRowHeight(28); table.setFillsViewportHeight(true); table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12)); table.getTableHeader().setBackground(STORM); table.getTableHeader().setForeground(MOONLIGHT);
        table.setSelectionBackground(new Color(220,228,240)); table.setSelectionForeground(OXFORD); table.setGridColor(LINE); table.setShowGrid(true);
    }

    void reload() {
        loadKpis();
        loadRegistrations();
        loadShiftTypes();
        if (activeTab == 0) loadWeekGrid();
        if (activeTab == 1) loadPendingGrid();
        lblStatus.setText("Dữ liệu đã được làm mới lúc " + java.time.LocalTime.now().withNano(0));
    }
}
