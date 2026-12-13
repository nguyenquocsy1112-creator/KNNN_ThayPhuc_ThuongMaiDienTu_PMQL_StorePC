package ClassChucNang;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.Icon;

/**
 * Bộ icon vector dùng chung cho toàn bộ giao diện: sidebar, thanh tiêu đề,
 * màn hình đăng nhập và nút tải xuống.
 *
 * <p>Tất cả icon được vẽ trên lưới thiết kế <b>24 x 24</b>, cùng một phong cách
 * <b>outline nét mảnh</b> (~1.8px ở kích thước 16px), đầu nét và góc bo tròn.
 * Nhờ vậy icon sắc nét ở kích thước nhỏ (12–16px), không bị “nét đôi”, không
 * lệch tâm và đồng bộ với bảng màu Moonlight / Frost Blue / Steel / Storm /
 * Oxford của ứng dụng.</p>
 *
 * <p>Không phụ thuộc file ảnh hay thư viện SVG bên ngoài — chỉ dùng Java2D.</p>
 */
public final class AppIcons {

    /** Lưới thiết kế của mọi icon. */
    private static final float GRID = 24f;

    /** Độ dày nét theo đơn vị lưới 24 (≈1.7px khi icon 16px, ≈1.4px khi icon 13px). */
    private static final float STROKE = 2.55f;

    private AppIcons() { }

    /** Hàm vẽ icon trong hệ toạ độ lưới 24 x 24. */
    @FunctionalInterface
    public interface Painter {
        void paint(Graphics2D g2);
    }

    /** Tạo icon vector từ hàm vẽ trên lưới 24 x 24, tự scale về {@code px}. */
    public static Icon of(final int px, final Color color, final Painter painter) {
        return new Icon() {
            @Override public int getIconWidth() { return px; }
            @Override public int getIconHeight() { return px; }

            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g2.translate(x, y);
                float s = px / GRID;
                g2.scale(s, s);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(STROKE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                painter.paint(g2);
                g2.dispose();
            }
        };
    }

    // =====================================================================
    //  Icon điều hướng
    // =====================================================================

    /** Ngôi nhà — nút "Trang chủ". */
    public static Icon home(int px, Color color) {
        return of(px, color, g2 -> {
            Path2D.Float roof = new Path2D.Float();
            roof.moveTo(3.4, 10.2);
            roof.lineTo(12.0, 3.4);
            roof.lineTo(20.6, 10.2);
            g2.draw(roof);

            Path2D.Float body = new Path2D.Float();
            body.moveTo(5.7, 9.4);
            body.lineTo(5.7, 18.4);
            body.quadTo(5.7, 20.6, 7.9, 20.6);
            body.lineTo(16.1, 20.6);
            body.quadTo(18.3, 20.6, 18.3, 18.4);
            body.lineTo(18.3, 9.4);
            g2.draw(body);

            Path2D.Float door = new Path2D.Float();
            door.moveTo(9.8, 20.6);
            door.lineTo(9.8, 13.8);
            door.lineTo(14.2, 13.8);
            door.lineTo(14.2, 20.6);
            g2.draw(door);
        });
    }

    /** Nhà kho (mái dốc + cửa cuốn) — nút "Quản Lý Kho". */
    public static Icon warehouse(int px, Color color) {
        return of(px, color, g2 -> {
            Path2D.Float body = new Path2D.Float();
            body.moveTo(3.3, 8.6);
            body.lineTo(12.0, 4.4);
            body.lineTo(20.7, 8.6);
            body.lineTo(20.7, 18.8);
            body.quadTo(20.7, 20.6, 18.9, 20.6);
            body.lineTo(5.1, 20.6);
            body.quadTo(3.3, 20.6, 3.3, 18.8);
            body.closePath();
            g2.draw(body);

            Path2D.Float door = new Path2D.Float();
            door.moveTo(7.1, 20.6);
            door.lineTo(7.1, 13.7);
            door.lineTo(16.9, 13.7);
            door.lineTo(16.9, 20.6);
            g2.draw(door);

            g2.draw(new Line2D.Float(7.1f, 17.15f, 16.9f, 17.15f));
        });
    }

    /** Xe đẩy hàng — nút "Bán hàng". */
    public static Icon cart(int px, Color color) {
        return of(px, color, g2 -> {
            Path2D.Float basket = new Path2D.Float();
            basket.moveTo(2.6, 3.4);
            basket.lineTo(4.9, 3.4);
            basket.lineTo(7.4, 15.4);
            basket.quadTo(7.6, 16.6, 8.8, 16.6);
            basket.lineTo(18.0, 16.6);
            basket.quadTo(19.2, 16.6, 19.4, 15.5);
            basket.lineTo(21.0, 8.2);
            basket.lineTo(6.2, 8.2);
            g2.draw(basket);

            g2.fill(new Ellipse2D.Float(8.4f, 18.4f, 2.4f, 2.4f));
            g2.fill(new Ellipse2D.Float(16.0f, 18.4f, 2.4f, 2.4f));
        });
    }

    /** Hai người — menu "Quản lý nhân viên". */
    public static Icon users(int px, Color color) {
        return of(px, color, g2 -> {
            g2.draw(new Ellipse2D.Float(5.9f, 3.3f, 7.0f, 7.0f));

            Path2D.Float shoulder = new Path2D.Float();
            shoulder.moveTo(2.6, 20.6);
            shoulder.lineTo(2.6, 19.3);
            shoulder.quadTo(2.8, 14.4, 8.2, 14.4);
            shoulder.lineTo(10.6, 14.4);
            shoulder.quadTo(16.0, 14.4, 16.2, 19.3);
            shoulder.lineTo(16.2, 20.6);
            g2.draw(shoulder);

            Path2D.Float head2 = new Path2D.Float();
            head2.moveTo(16.3, 4.4);
            head2.quadTo(19.9, 5.2, 19.9, 8.5);
            head2.quadTo(19.9, 11.8, 16.3, 12.6);
            g2.draw(head2);

            Path2D.Float shoulder2 = new Path2D.Float();
            shoulder2.moveTo(18.4, 15.0);
            shoulder2.quadTo(21.4, 15.9, 21.5, 19.4);
            shoulder2.lineTo(21.5, 20.6);
            g2.draw(shoulder2);
        });
    }

    /** Ổ khóa — nút "Đổi mật khẩu". */
    public static Icon lock(int px, Color color) {
        return of(px, color, g2 -> {
            g2.draw(new RoundRectangle2D.Float(4.4f, 10.2f, 15.2f, 10.4f, 3.2f, 3.2f));

            Path2D.Float shackle = new Path2D.Float();
            shackle.moveTo(7.8, 10.2);
            shackle.lineTo(7.8, 7.4);
            shackle.quadTo(7.8, 3.7, 12.0, 3.7);
            shackle.quadTo(16.2, 3.7, 16.2, 7.4);
            shackle.lineTo(16.2, 10.2);
            g2.draw(shackle);

            g2.fill(new Ellipse2D.Float(11.05f, 14.15f, 1.9f, 1.9f));
        });
    }

    /** Lịch — ca làm việc / lịch trực. */
    public static Icon calendar(int px, Color color) {
        return of(px, color, g2 -> {
            g2.draw(new RoundRectangle2D.Float(3.6f, 5.2f, 16.8f, 15.4f, 3.2f, 3.2f));
            g2.draw(new Line2D.Float(3.8f, 10.0f, 20.2f, 10.0f));
            g2.draw(new Line2D.Float(8.2f, 2.9f, 8.2f, 7.1f));
            g2.draw(new Line2D.Float(15.8f, 2.9f, 15.8f, 7.1f));

            g2.fill(new Ellipse2D.Float(7.3f, 12.9f, 1.8f, 1.8f));
            g2.fill(new Ellipse2D.Float(11.1f, 12.9f, 1.8f, 1.8f));
            g2.fill(new Ellipse2D.Float(14.9f, 12.9f, 1.8f, 1.8f));
            g2.fill(new Ellipse2D.Float(7.3f, 16.3f, 1.8f, 1.8f));
            g2.fill(new Ellipse2D.Float(11.1f, 16.3f, 1.8f, 1.8f));
        });
    }

    /** Tờ phiếu / chứng từ — menu "Nhập hàng mới". */
    public static Icon receipt(int px, Color color) {
        return of(px, color, g2 -> {
            Path2D.Float page = new Path2D.Float();
            page.moveTo(7.3, 3.2);
            page.lineTo(13.2, 3.2);
            page.lineTo(18.4, 8.4);
            page.lineTo(18.4, 19.0);
            page.quadTo(18.4, 20.8, 16.6, 20.8);
            page.lineTo(7.4, 20.8);
            page.quadTo(5.6, 20.8, 5.6, 19.0);
            page.lineTo(5.6, 5.0);
            page.quadTo(5.6, 3.2, 7.3, 3.2);
            page.closePath();
            g2.draw(page);

            Path2D.Float fold = new Path2D.Float();
            fold.moveTo(13.2, 3.2);
            fold.lineTo(13.2, 8.4);
            fold.lineTo(18.4, 8.4);
            g2.draw(fold);

            g2.draw(new Line2D.Float(8.5f, 12.4f, 15.5f, 12.4f));
            g2.draw(new Line2D.Float(8.5f, 15.4f, 15.5f, 15.4f));
            g2.draw(new Line2D.Float(8.5f, 18.2f, 12.4f, 18.2f));
        });
    }

    /** Mũi tên tải xuống (khay + mũi tên) — nút "Xuất / Tải xuống". */
    public static Icon download(int px, Color color) {
        return of(px, color, g2 -> {
            Path2D.Float arrow = new Path2D.Float();
            arrow.moveTo(12.0, 3.3);
            arrow.lineTo(12.0, 15.3);
            arrow.moveTo(7.4, 10.8);
            arrow.lineTo(12.0, 15.4);
            arrow.lineTo(16.6, 10.8);
            g2.draw(arrow);

            Path2D.Float tray = new Path2D.Float();
            tray.moveTo(3.6, 16.4);
            tray.lineTo(3.6, 18.6);
            tray.quadTo(3.6, 20.6, 5.6, 20.6);
            tray.lineTo(18.4, 20.6);
            tray.quadTo(20.4, 20.6, 20.4, 18.6);
            tray.lineTo(20.4, 16.4);
            g2.draw(tray);
        });
    }

    /** Danh sách (chấm + dòng) — view "Danh sách kho hàng". */
    public static Icon list(int px, Color color) {
        return of(px, color, g2 -> {
            g2.draw(new Line2D.Float(9.4f, 6.4f, 20.2f, 6.4f));
            g2.draw(new Line2D.Float(9.4f, 12.0f, 20.2f, 12.0f));
            g2.draw(new Line2D.Float(9.4f, 17.6f, 20.2f, 17.6f));

            g2.fill(new Ellipse2D.Float(4.0f, 5.2f, 2.4f, 2.4f));
            g2.fill(new Ellipse2D.Float(4.0f, 10.8f, 2.4f, 2.4f));
            g2.fill(new Ellipse2D.Float(4.0f, 16.4f, 2.4f, 2.4f));
        });
    }

    /** Hai thùng xếp chồng — view "Tồn kho". */
    public static Icon boxes(int px, Color color) {
        return of(px, color, g2 -> {
            g2.draw(new RoundRectangle2D.Float(3.2f, 13.4f, 17.6f, 7.2f, 2.2f, 2.2f));
            g2.draw(new RoundRectangle2D.Float(6.6f, 4.4f, 10.8f, 6.9f, 2.2f, 2.2f));
            g2.draw(new Line2D.Float(7.4f, 17.0f, 16.6f, 17.0f));
        });
    }

    /** Hai mũi tên ngược chiều — view "Phiếu điều chuyển". */
    public static Icon transfer(int px, Color color) {
        return of(px, color, g2 -> {
            g2.draw(new Line2D.Float(4.2f, 8.4f, 18.4f, 8.4f));
            Path2D.Float headRight = new Path2D.Float();
            headRight.moveTo(15.0, 5.2);
            headRight.lineTo(19.4, 8.4);
            headRight.lineTo(15.0, 11.6);
            g2.draw(headRight);

            g2.draw(new Line2D.Float(19.8f, 15.6f, 5.6f, 15.6f));
            Path2D.Float headLeft = new Path2D.Float();
            headLeft.moveTo(9.0, 12.4);
            headLeft.lineTo(4.6, 15.6);
            headLeft.lineTo(9.0, 18.8);
            g2.draw(headLeft);
        });
    }

    /** Dấu cộng — nút thêm mới. */
    public static Icon plus(int px, Color color) {
        return of(px, color, g2 -> {
            g2.draw(new Line2D.Float(12.0f, 5.2f, 12.0f, 18.8f));
            g2.draw(new Line2D.Float(5.2f, 12.0f, 18.8f, 12.0f));
        });
    }

    /** Laptop — ảnh đại diện cho sản phẩm nhóm "Laptop". */
    public static Icon laptop(int px, Color color) {
        return of(px, color, g2 -> {
            g2.draw(new RoundRectangle2D.Float(4.2f, 4.6f, 15.6f, 11.0f, 2.4f, 2.4f));
            g2.draw(new Line2D.Float(2.4f, 18.6f, 21.6f, 18.6f));
            g2.draw(new Line2D.Float(4.2f, 15.6f, 3.0f, 18.6f));
            g2.draw(new Line2D.Float(19.8f, 15.6f, 21.0f, 18.6f));
        });
    }

    /** Điện thoại — ảnh đại diện cho sản phẩm nhóm "Điện thoại". */
    public static Icon phone(int px, Color color) {
        return of(px, color, g2 -> {
            g2.draw(new RoundRectangle2D.Float(7.0f, 2.8f, 10.0f, 18.4f, 2.8f, 2.8f));
            g2.draw(new Line2D.Float(10.4f, 17.6f, 13.6f, 17.6f));
            g2.fill(new Ellipse2D.Float(11.1f, 5.0f, 1.8f, 1.8f));
        });
    }

    /** Tai nghe — ảnh đại diện cho sản phẩm nhóm "Phụ kiện". */
    public static Icon headphones(int px, Color color) {
        return of(px, color, g2 -> {
            Path2D.Float band = new Path2D.Float();
            band.moveTo(4.4, 15.0);
            band.lineTo(4.4, 12.0);
            band.quadTo(4.4, 4.2, 12.0, 4.2);
            band.quadTo(19.6, 4.2, 19.6, 12.0);
            band.lineTo(19.6, 15.0);
            g2.draw(band);

            g2.draw(new RoundRectangle2D.Float(2.6f, 13.9f, 3.8f, 6.4f, 1.8f, 1.8f));
            g2.draw(new RoundRectangle2D.Float(17.6f, 13.9f, 3.8f, 6.4f, 1.8f, 1.8f));
        });
    }

    /** Báo cáo / biểu đồ cột — dùng cho nút "Báo cáo" trên sidebar. */
    public static Icon report(int px, Color color) {
        return of(px, color, g2 -> {
            g2.draw(new RoundRectangle2D.Float(2.8f, 14.6f, 4.0f, 6.4f, 1.2f, 1.2f));
            g2.draw(new RoundRectangle2D.Float(10.0f, 8.6f, 4.0f, 12.4f, 1.2f, 1.2f));
            g2.draw(new RoundRectangle2D.Float(17.2f, 4.4f, 4.0f, 16.6f, 1.2f, 1.2f));
            g2.draw(new Line2D.Float(1.8f, 21.2f, 22.2f, 21.2f));
        });
    }

    // =====================================================================
    //  Nút cửa sổ (thu nhỏ / phóng to / đóng)
    // =====================================================================

    /** Thu nhỏ cửa sổ — một gạch ngang. */
    public static Icon minimize(int px, Color color) {
        return of(px, color, g2 -> g2.draw(new Line2D.Float(5.4f, 12.0f, 18.6f, 12.0f)));
    }

    /** Phóng to cửa sổ — khung vuông bo góc. */
    public static Icon maximize(int px, Color color) {
        return of(px, color, g2 -> g2.draw(new RoundRectangle2D.Float(5.4f, 5.4f, 13.2f, 13.2f, 2.6f, 2.6f)));
    }

    /** Đóng cửa sổ — dấu nhân. */
    public static Icon close(int px, Color color) {
        return of(px, color, g2 -> {
            g2.draw(new Line2D.Float(6.4f, 6.4f, 17.6f, 17.6f));
            g2.draw(new Line2D.Float(17.6f, 6.4f, 6.4f, 17.6f));
        });
    }

    // =====================================================================
    //  Chevron / thu gọn sidebar
    // =====================================================================

    /** Chevron phải — menu nhóm đang đóng. */
    public static Icon chevronRight(int px, Color color) {
        return of(px, color, g2 -> {
            Path2D.Float p = new Path2D.Float();
            p.moveTo(9.2, 5.6);
            p.lineTo(15.6, 12.0);
            p.lineTo(9.2, 18.4);
            g2.draw(p);
        });
    }

    /** Chevron xuống — menu nhóm đang mở. */
    public static Icon chevronDown(int px, Color color) {
        return of(px, color, g2 -> {
            Path2D.Float p = new Path2D.Float();
            p.moveTo(5.6, 9.2);
            p.lineTo(12.0, 15.6);
            p.lineTo(18.4, 9.2);
            g2.draw(p);
        });
    }

    /** Thu gọn sidebar (khung + mũi tên sang trái). */
    public static Icon collapse(int px, Color color) {
        return of(px, color, g2 -> {
            g2.draw(new RoundRectangle2D.Float(3.4f, 4.4f, 17.2f, 15.2f, 3.2f, 3.2f));
            g2.draw(new Line2D.Float(9.4f, 4.6f, 9.4f, 19.4f));
            Path2D.Float p = new Path2D.Float();
            p.moveTo(17.2, 9.0);
            p.lineTo(13.6, 12.0);
            p.lineTo(17.2, 15.0);
            g2.draw(p);
        });
    }

    /** Mở rộng sidebar (khung + mũi tên sang phải). */
    public static Icon expand(int px, Color color) {
        return of(px, color, g2 -> {
            g2.draw(new RoundRectangle2D.Float(3.4f, 4.4f, 17.2f, 15.2f, 3.2f, 3.2f));
            g2.draw(new Line2D.Float(9.4f, 4.6f, 9.4f, 19.4f));
            Path2D.Float p = new Path2D.Float();
            p.moveTo(13.6, 9.0);
            p.lineTo(17.2, 12.0);
            p.lineTo(13.6, 15.0);
            g2.draw(p);
        });
    }
}
