package ClassChucNang;

import ClassChucNang.formDoiMatKhau.SessionAccount;

/**
 * Sidebar dùng chung cho màn hình NHÂN VIÊN
 * (và màn hình Trang chủ khi quyền = 1).
 *
 * <p>Kế thừa toàn bộ hành vi từ {@link sidebar} (thu/ mở có animation, ẩn chữ,
 * phím tắt Ctrl + B, bảng màu Oxford Blue / Storm / Frost Blue..., nút
 * <b>Đổi mật khẩu</b>, nút <b>Quản Lý Kho</b>) — chỉ khác tiêu đề header và phiên
 * đổi mật khẩu trỏ vào bảng {@code TaiKhoanNV} thay vì {@code TaiKhoanAD}.
 * Các file Java khác dùng chung {@code sidebar.java} (quyền = 0).</p>
 */
public class sidebarNV extends sidebar {

    public sidebarNV() {
        super();
    }

    public sidebarNV(int expandedWidth, int collapsedWidth) {
        super(expandedWidth, collapsedWidth);
    }

    @Override
    protected String getNavTitle() {
        return "ĐIỀU HƯỚNG (NV)";
    }

    /**
     * Nút <b>"Quản Lý Kho"</b> cho phiên Nhân viên — cùng icon thùng hàng, cùng
     * vị trí (sau nút Trang chủ) và cùng handler với bản Admin.
     */
    @Override
    public void addQuanLyKhoButton() {
        super.addQuanLyKhoButton();
    }

    /**
     * Nút <b>"Bán hàng"</b> cho phiên Nhân viên — kế thừa nguyên hành vi/icon của
     * {@link sidebar#addBanHangButton()} (bán hàng là nghiệp vụ của nhân viên).
     */
    @Override
    public void addBanHangButton() {
        super.addBanHangButton();
    }

    /** Phiên Nhân viên → form đổi mật khẩu sẽ UPDATE bảng {@code TaiKhoanNV(MaNV)}. */
    @Override
    protected SessionAccount makeSession(String accountId) {
        return new SessionAccount(
            "TaiKhoanNV", "MaNV", "varchar(20)",
            accountId, sessionUsername, "Nhân viên");
    }
}
