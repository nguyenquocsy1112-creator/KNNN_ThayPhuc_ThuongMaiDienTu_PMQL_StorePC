/*
 * From Uiverse.io by andrew-demchenk0 - https://uiverse.io/andrew-demchenk0/tasty-yak-79
 * MIT License, Copyright (c) andrew-demchenk0 (A)
 *
 * Chuyển thể nguyên mẫu HTML/CSS "Download button" sang Java Swing:
 * giữ nguyên màu (#209978 / #17795E / #146C54), kích thước 150x40, hiệu ứng
 * hover (chữ mờ dần, ô icon tải xuống mở rộng hết nút) và trạng thái nhấn.
 */
package ClassChucNang;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.JButton;
import javax.swing.Timer;

/**
 * Nút tải xuống / xuất file theo phong cách Uiverse.
 *
 * <p>Bề mặt xanh lá, chữ trắng, ô icon mũi tên tải xuống nằm sát phải. Khi rê
 * chuột, ô icon mở rộng dần cho tới khi phủ kín nút và chữ mờ dần (0.3s, ease-out);
 * khi nhấn, màu tối đi. Hoạt động như {@link JButton} bình thường nên dùng được
 * với {@code addActionListener(...)}.</p>
 */
public class DownloadButton extends JButton {

    private static final long serialVersionUID = 1L;

    // Bảng màu lấy đúng từ nguyên mẫu Uiverse.
    private static final Color GREEN = new Color(0x209978);
    private static final Color GREEN_HOVER = new Color(0x17795E);
    private static final Color GREEN_PRESSED = new Color(0x146C54);

    /** Bề rộng ô icon lúc chưa hover (px) — trùng với CSS gốc. */
    private static final int ICON_BOX = 39;
    /** Thời gian chuyển động (ms) — trùng {@code transition: all 0.3s}. */
    private static final int ANIM_MS = 300;
    private static final int FRAME_MS = 16;
    /** Kích thước icon mũi tên tải xuống (px). */
    private static final int ICON_SIZE = 20;

    private final Timer animator;
    private boolean hovering;
    /** Tiến trình hover 0..1 (chưa easing). */
    private float progress;

    public DownloadButton(String text) {
        this(text, 150, 38);
    }

    public DownloadButton(String text, int width, int height) {
        super(text);
        setFont(new Font("SansSerif", Font.BOLD, 12));
        setForeground(Color.WHITE);
        setMargin(new Insets(0, 0, 0, 0));
        setPreferredSize(new Dimension(width, height));
        setMinimumSize(new Dimension(width, height));
        setMaximumSize(new Dimension(width, height));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText(text);

        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { setHovering(true); }
            @Override public void mouseExited(MouseEvent e) { setHovering(false); }
        });
        getModel().addChangeListener(e -> repaint());

        animator = new Timer(FRAME_MS, e -> tick());
        animator.setCoalesce(true);
    }

    private void setHovering(boolean value) {
        if (hovering == value) return;
        hovering = value;
        if (!animator.isRunning()) animator.start();
    }

    private void tick() {
        float target = hovering ? 1f : 0f;
        float step = (float) FRAME_MS / ANIM_MS;
        if (progress < target) progress = Math.min(target, progress + step);
        else if (progress > target) progress = Math.max(target, progress - step);
        repaint();
        if (progress == target) animator.stop();
    }

    /** ease-out cubic — cảm giác mượt như CSS ease. */
    private static float ease(float t) {
        float inv = 1f - t;
        return 1f - inv * inv * inv;
    }

    private static Color mix(Color a, Color b, float t) {
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        int w = getWidth();
        int h = getHeight();
        boolean pressed = getModel().isPressed();
        float t = ease(Math.max(0f, Math.min(1f, progress)));

        // Nền nút: xanh cơ bản → xanh đậm khi hover.
        Color surface = pressed ? GREEN_PRESSED : mix(GREEN, GREEN_HOVER, t);
        g2.setColor(surface);
        g2.fillRect(0, 0, w, h);

        // Viền 1px.
        g2.setColor(pressed ? GREEN_PRESSED : GREEN_HOVER);
        g2.drawRect(0, 0, w - 1, h - 1);

        // Ô icon: rộng 39px sát phải → mở rộng phủ kín nút khi hover.
        int iconW = Math.round(ICON_BOX + (w - 2 - ICON_BOX) * t);
        int iconX = w - 1 - iconW;
        g2.setColor(pressed ? GREEN_PRESSED : mix(GREEN_HOVER, GREEN_PRESSED, t));
        g2.fillRect(iconX, 1, iconW, h - 2);

        // Chữ trắng: căn giữa vùng bên trái ô icon, mờ dần khi hover.
        String text = getText();
        if (text != null && !text.isEmpty() && t < 1f) {
            Composite old = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f - t));
            g2.setFont(getFont());
            g2.setColor(Color.WHITE);
            FontMetrics fm = g2.getFontMetrics();
            int areaW = Math.max(0, w - ICON_BOX);
            int tx = Math.max(8, (areaW - fm.stringWidth(text)) / 2);
            int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(text, tx, ty);
            g2.setComposite(old);
        }

        // Icon mũi tên tải xuống, căn giữa ô icon.
        AppIcons.download(ICON_SIZE, Color.WHITE)
                .paintIcon(this, g2, iconX + (iconW - ICON_SIZE) / 2, (h - ICON_SIZE) / 2);

        g2.dispose();
    }
}
