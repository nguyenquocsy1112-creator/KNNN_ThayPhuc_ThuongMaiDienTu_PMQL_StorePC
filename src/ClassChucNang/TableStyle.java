package ClassChucNang;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/**
 * Chuẩn hoá phần khung bảng (JTable) dùng chung cho toàn bộ ứng dụng.
 *
 * <p>Vì sao cần: Look&amp;Feel mặc định trên Windows vẽ {@link JTableHeader} bằng
 * màu riêng của nó, <b>bỏ qua</b> {@code setBackground/setForeground} trần → header
 * thành nền trắng, chữ Moonlight trên nền trắng gần như vô hình. Hàm
 * {@link #header(JTable)} gắn một renderer tự vẽ (nền Storm, chữ Moonlight, cao
 * 32px, kẻ dọc mảnh) nên tiêu đề cột luôn đọc được và đồng bộ với bảng màu
 * Moonlight / Frost Blue / Steel / Storm / Oxford.</p>
 */
public final class TableStyle {

    /** Nền header — Storm. */
    private static final Color STORM       = Color.decode("#23354D");
    /** Chữ header — Moonlight. */
    private static final Color MOONLIGHT   = Color.decode("#F0ECDD");
    /** Đường kẻ header — Oxford Blue. */
    private static final Color OXFORD_BLUE = Color.decode("#02122F");

    /** Chiều cao cố định của header (px). */
    private static final int HEADER_H = 32;

    private TableStyle() { }

    /** Gắn header renderer Storm/Moonlight cho {@code table} (gọi sau khi tạo JTable). */
    public static void header(JTable table) {
        if (table == null) {
            return;
        }
        JTableHeader th = table.getTableHeader();
        if (th == null) {
            return;
        }
        th.setReorderingAllowed(false);
        th.setPreferredSize(new Dimension(120, HEADER_H));
        th.setDefaultRenderer(new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object value, boolean isSelected, boolean hasFocus,
                    int row, int column) {
                super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
                setOpaque(true);
                setBackground(STORM);
                setForeground(MOONLIGHT);
                setFont(new Font("SansSerif", Font.BOLD, 11));
                setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 1, OXFORD_BLUE),
                    BorderFactory.createEmptyBorder(0, 10, 0, 10)));
                setHorizontalAlignment(SwingConstants.LEFT);
                return this;
            }
        });
    }
}
