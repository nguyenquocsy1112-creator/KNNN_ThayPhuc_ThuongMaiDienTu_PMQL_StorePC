USE HeThongThuongMaiDienTuKNNN;
GO

-- =========================================================================
-- 1. TÀI KHOẢN & PHÂN QUYỀN
-- =========================================================================

INSERT INTO TaiKhoanNhaPhatHanh (MaNPH, TenDangNhap, MatKhau, QuyenNV)
VALUES
(1, 'nph_techshop', '123456', 0),
(2, 'nph_global', '123456', 0);
GO

INSERT INTO TaiKhoanNV (MaNV, TenDangNhap, MatKhau, HoTenNV, GioiTinhNV, SDTNV, QuyenNV, LuongNV, CaTrucNV, TinhTrangNV, HinhAnhNV)
VALUES
('NV01', 'nv_minh', '123456', N'Nguyễn Văn Minh', N'Nam', '0901112233', 1, 12000000, N'Ca sáng', N'Đang làm việc', N'/images/nv01.jpg'),
('NV02', 'nv_lan', '123456', N'Trần Thị Lan', N'Nữ', '0904445566', 1, 12500000, N'Ca chiều', N'Đang làm việc', N'/images/nv02.jpg'),
('NV03', 'nv_huy', '123456', N'Lê Quang Huy', N'Nam', '0907778899', 1, 11500000, N'Ca tối', N'Đang làm việc', NULL);
GO

INSERT INTO YCCapLaiMatKhau (MaYeuCau, MaNPH, TenDangNhap, MatKhau, QuyenNV, LyDoYeuCau, TinhTrang)
VALUES
(1, 1, 'nph_techshop', 'newpass123', 0, N'Quên mật khẩu quản trị hệ thống', N'DaDuyet'),
(2, 2, 'nph_global', 'newpass456', 0, N'Đổi mật khẩu định kỳ bảo mật', N'ChoDuyet');
GO

INSERT INTO TaiKhoanAD (MaAdmin, TenDangNhap, MatKhau, HoTen, GioiTinh, SDT, Quyen, Luong, CaTruc, TinhTrang, HinhAnh, MaNV, MaNPH)
VALUES
('AD01', 'admin_nam', '123456', N'Phạm Hoài Nam', N'Nam', '0912345678', 2, 22000000, N'Hành chính', N'Hoạt động', N'/images/ad01.jpg', 'NV01', 1),
('AD02', 'admin_thu', '123456', N'Đỗ Anh Thư', N'Nữ', '0918765432', 2, 24000000, N'Hành chính', N'Hoạt động', N'/images/ad02.jpg', 'NV02', 2);
GO

-- =========================================================================
-- 2. KHÁCH HÀNG & KHUYẾN MÃI
-- =========================================================================

INSERT INTO KhachHang (MaKH, TenKH, SDT, Email, DiaChi, MatKhau, QuyenKH)
VALUES
('KH001', N'Vũ Đức Anh', '0981111222', 'ducanh.vu@gmail.com', N'123 Nguyễn Văn Cừ, Ninh Kiều, Cần Thơ', '123456', 3),
('KH002', N'Ngô Thị Mai', '0983333444', 'mai.ngo@gmail.com', N'456 Trần Hưng Đạo, Quận 1, TP.HCM', '123456', 3),
('KH003', N'Bùi Minh Khôi', '0985555666', 'khoi.bui@gmail.com', N'789 Lê Lợi, Hải Châu, Đà Nẵng', '123456', 3);
GO

INSERT INTO KhuyenMai (MaKM, MaAdmin, TenKM, NgayTao, NgayBatDau, NgayKetThuc, TrangThai)
VALUES
('KM_TET2026', 'AD01', N'Siêu Sale Công Nghệ Đầu Năm', '2026-01-10 08:00:00', '2026-01-15 00:00:00', '2026-02-28 23:59:59', N'Đang áp dụng'),
('KM_LAPTOP', 'AD02', N'Ưu Đãi Laptop & Phụ Kiện', '2026-03-01 09:00:00', '2026-03-05 00:00:00', '2026-04-30 23:59:59', N'Đang áp dụng');
GO

INSERT INTO ChiTietKH (MaChiTietKH, MaKH, SoLuongHangDaMua, SoLuongDonHoanTra, SLDanhGia, SLMatHangDaThich, MaKhuyenMai, NgayTaoTaiKhoan)
VALUES
('CTKH001', 'KH001', 5, 0, 3, 8, 'KM_TET2026', '2026-01-05 10:15:00'),
('CTKH002', 'KH002', 2, 1, 1, 4, 'KM_LAPTOP', '2026-02-14 14:30:00'),
('CTKH003', 'KH003', 8, 0, 6, 12, 'KM_TET2026', '2025-12-20 19:45:00');
GO

-- =========================================================================
-- 3. DANH MỤC & THƯƠNG HIỆU (N-N)
-- =========================================================================

INSERT INTO DanhMuc (MaDanhMuc, MaNV, TenDanhMuc, MaNVTao, MaNVSua, NgaySua, NgayTao)
VALUES
(1, 'NV01', N'Laptop & PC', 'NV01', NULL, NULL, '2026-01-02 08:30:00'),
(2, 'NV01', N'Điện Thoại & Tablet', 'NV01', 'NV02', '2026-01-08 11:00:00', '2026-01-02 09:00:00'),
(3, 'NV02', N'Phụ Kiện Công Nghệ', 'NV02', NULL, NULL, '2026-01-03 10:00:00');
GO

INSERT INTO ThuongHieu (MaTH, MaNV, TenTH, MaNVTao, MaNVSua, NgayTao, NgaySua)
VALUES
('TH_APPLE', 'NV01', N'Apple', 'NV01', NULL, '2026-01-02 09:15:00', NULL),
('TH_ASUS', 'NV02', N'ASUS', 'NV02', NULL, '2026-01-02 09:30:00', NULL),
('TH_SAMSUNG', 'NV01', N'Samsung', 'NV01', 'NV01', '2026-01-02 09:45:00', '2026-01-05 15:20:00');
GO

INSERT INTO DanhMuc_ThuongHieu (MaDanhMuc, MaTH)
VALUES
(1, 'TH_APPLE'),
(1, 'TH_ASUS'),
(2, 'TH_APPLE'),
(2, 'TH_SAMSUNG'),
(3, 'TH_SAMSUNG');
GO

-- =========================================================================
-- 4. SẢN PHẨM, MÔ TẢ & CHI TIẾT KHUYẾN MÃI
-- =========================================================================

INSERT INTO SanPham (MaSP, MaNV, MaTH, MaDanhMuc, MaGG, TenSP, Gia, GiaNhap, TinhTrang, HinhAnh, NgayTao, NgaySua, NguoiTao, NguoiSua, BaoHanh, GiamGia, TrangThai, SoLuong)
VALUES
('SP001', 'NV01', 'TH_APPLE', 1, 'GG_TET10', N'MacBook Air M3 13 inch 16GB 256GB', 27990000, 24500000, N'Mới 100%', N'/img/macbook-air-m3.jpg', '2026-01-04 10:00:00', NULL, 'NV01', NULL, 12, 10.0, 'Active', 25),
('SP002', 'NV02', 'TH_ASUS', 1, 'GG_LAP15', N'ASUS ROG Zephyrus G14', 36500000, 32000000, N'Mới 100%', N'/img/asus-g14.jpg', '2026-01-04 10:30:00', NULL, 'NV02', NULL, 24, 5.0, 'Active', 15),
('SP003', 'NV01', 'TH_SAMSUNG', 2, 'GG_TET10', N'Samsung Galaxy S25 Ultra 256GB', 31990000, 28000000, N'Mới 100%', N'/img/s25-ultra.jpg', '2026-01-05 13:00:00', NULL, 'NV01', NULL, 12, 8.0, 'Active', 30);
GO

INSERT INTO ChiTietSanPham (MaCTSP, MaSP, TenMoTa, MoTa)
VALUES
('CTSP001', 'SP001', N'Hiệu năng & Pin', N'Chip Apple M3 8-core CPU, 10-core GPU, thời lượng pin lên đến 18 giờ.'),
('CTSP002', 'SP002', N'Cấu hình Gaming mỏng nhẹ', N'Màn hình OLED 14 inch 120Hz, trọng lượng gọn nhẹ, tản nhiệt tối ưu.'),
('CTSP003', 'SP003', N'Camera & AI', N'Camera chính 200MP, tích hợp Galaxy AI hỗ trợ dịch thuật và chỉnh sửa ảnh thông minh.');
GO

INSERT INTO ChiTietKhuyenMai (MaCTKM, MaKM, MaDanhMuc, MaTH, MaSP, PhanTramKhuyenMai, GiamToiDa)
VALUES
('CTKM001', 'KM_TET2026', 1, 'TH_APPLE', 'SP001', 10, 3000000),
('CTKM002', 'KM_LAPTOP', 1, 'TH_ASUS', 'SP002', 5, 2000000),
('CTKM003', 'KM_TET2026', 2, 'TH_SAMSUNG', 'SP003', 8, 2500000);
GO

-- =========================================================================
-- 5. KHO, TỒN KHO & NHẬP HÀNG
-- =========================================================================

INSERT INTO Kho (MaKho, MaAdmin, TenKho, DiaChi, SoDienThoai, NguoiTao, NguoiSua, NgayTao, NgaySua)
VALUES
('KHO_CT', 'AD01', N'Kho Tổng Cần Thơ', N'Số 10 Võ Văn Kiệt, Bình Thủy, Cần Thơ', '02923888999', N'Phạm Hoài Nam', NULL, '2026-01-01 08:00:00', NULL),
('KHO_HCM', 'AD02', N'Kho Trung Chuyển TP.HCM', N'Số 88 Cộng Hòa, Tân Bình, TP.HCM', '02838111222', N'Đỗ Anh Thư', NULL, '2026-01-01 08:30:00', NULL);
GO

INSERT INTO TonKho (MaTonKho, MaKho, MaSP, SoLuongTon)
VALUES
('TK001', 'KHO_CT', 'SP001', 15),
('TK002', 'KHO_HCM', 'SP001', 10),
('TK003', 'KHO_CT', 'SP002', 15),
('TK004', 'KHO_HCM', 'SP003', 30);
GO

INSERT INTO PhieuNhap (MaPN, MaKho, MaNV, NgayNhap, TongTien, NguoiTao, NguoiSua, NgayTao, NgaySua, GhiChu)
VALUES
('PN2026001', 'KHO_CT', 'NV01', '2026-01-04 09:00:00', 1092500000, N'Nguyễn Văn Minh', NULL, '2026-01-04 09:00:00', NULL, N'Nhập lô hàng đầu năm tại Cần Thơ'),
('PN2026002', 'KHO_HCM', 'NV02', '2026-01-05 11:30:00', 1085000000, N'Trần Thị Lan', NULL, '2026-01-05 11:30:00', NULL, N'Nhập hàng điện thoại và laptop về kho HCM');
GO

INSERT INTO ChiTietPhieuNhap (MaCTPN, MaPN, MaSP, SoLuongNhap, DonGiaNhap, ThanhTien)
VALUES
(1, 'PN2026001', 'SP001', 25, 24500000, 612500000),
(2, 'PN2026001', 'SP002', 15, 32000000, 480000000),
(3, 'PN2026002', 'SP003', 30, 28000000, 840000000),
(4, 'PN2026002', 'SP001', 10, 24500000, 245000000);
GO

-- =========================================================================
-- 6. VẬN CHUYỂN & ĐIỀU CHUYỂN
-- =========================================================================

INSERT INTO DonViVanChuyenKH (MaVC, TenDVVC, SDT, NgayGuiHang, TrangThaiGiaoHang, PhiCoBan, KhuVuc, TrangThaiHoatDong, DiaChi, NgayTao, NguoiTao, NgaySua, NguoiSua)
VALUES
('VC_GHN', N'Giao Hàng Nhanh (GHN)', '1900636677', '2026-01-06 14:00:00', N'Đang giao hàng', 35000, N'Toàn quốc', N'Đang hoạt động', N'7/1 Thành Thái, Quận 10, TP.HCM', '2026-01-02 10:00:00', N'Phạm Hoài Nam', NULL, NULL),
('VC_VTP', N'Viettel Post', '19008095', '2026-01-07 09:30:00', N'Đã giao hàng', 30000, N'Miền Tây & Đông Nam Bộ', N'Đang hoạt động', N'Số 1 Giang Văn Minh, Ba Đình, Hà Nội', '2026-01-02 10:15:00', N'Đỗ Anh Thư', NULL, NULL);
GO

INSERT INTO PhieuDieuChuyen (MaDC, MaKhoGui, MaKhoNhan, MaVC, MaVanDon, MaNV, TrangThai, NgayTao, NgayDuKienNhan, NgayNhan, NguoiTao, NguoiDuyet, NguoiSua, NgaySua, GhiChu, LyDoHuy)
VALUES
('DC2026001', 'KHO_HCM', 'KHO_CT', 'VC_GHN', 'GHN889911', 'NV01', N'Hoàn tất', '2026-01-06 13:00:00', '2026-01-08 17:00:00', '2026-01-08 15:20:00', N'Nguyễn Văn Minh', N'Phạm Hoài Nam', NULL, NULL, N'Điều chuyển bổ sung tồn kho Cần Thơ', NULL),
('DC2026002', 'KHO_CT', 'KHO_HCM', 'VC_VTP', 'VTP556677', 'NV02', N'Đang vận chuyển', '2026-01-07 08:45:00', '2026-01-09 17:00:00', NULL, N'Trần Thị Lan', N'Đỗ Anh Thư', NULL, NULL, N'Điều chuyển hàng phục vụ chiến dịch khuyến mãi', NULL);
GO