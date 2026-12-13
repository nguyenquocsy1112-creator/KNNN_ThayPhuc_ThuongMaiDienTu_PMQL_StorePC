/* ==========================================================
   HeThongThuongMaiDienTuKNNN - FULL SCHEMA (hiện tại)
   Tạo DB + tất cả bảng nghiệp vụ (không gồm bảng backup TaiKhoanNV_BAK_HD)
   Cập nhật: 2026-12-14
   Lưu ý: chỉ tạo schema. Dữ liệu mẫu thêm riêng nếu cần.
   ========================================================== */

IF DB_ID(N'HeThongThuongMaiDienTuKNNN') IS NULL
BEGIN
    CREATE DATABASE HeThongThuongMaiDienTuKNNN;
END
GO
USE HeThongThuongMaiDienTuKNNN;
GO

-- ===================== TaiKhoanAD =====================
IF OBJECT_ID(N'dbo.TaiKhoanAD', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.TaiKhoanAD (
        [MaAdmin] VARCHAR(20) NOT NULL,
        [TenDangNhap] VARCHAR(50) NOT NULL,
        [MatKhau] VARCHAR(50) NOT NULL,
        [HoTen] NVARCHAR(100) NULL,
        [GioiTinh] NVARCHAR(10) NULL,
        [SDT] VARCHAR(20) NULL,
        [Quyen] INT NULL,
        [Luong] DECIMAL(18,0) NULL,
        [CaTruc] NVARCHAR(50) NULL,
        [TinhTrang] NVARCHAR(50) NULL,
        [HinhAnh] NVARCHAR(MAX) NULL,
        [MaNV] VARCHAR(20) NOT NULL,
        CONSTRAINT [PK_TaiKhoanAD] PRIMARY KEY ([MaAdmin])
    );
END
GO

-- ===================== TaiKhoanNV =====================
IF OBJECT_ID(N'dbo.TaiKhoanNV', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.TaiKhoanNV (
        [MaNV] VARCHAR(20) NOT NULL,
        [TenDangNhap] VARCHAR(50) NOT NULL,
        [MatKhau] VARCHAR(50) NOT NULL,
        [HoTenNV] NVARCHAR(100) NULL,
        [GioiTinhNV] NVARCHAR(10) NULL,
        [SDTNV] VARCHAR(20) NULL,
        [QuyenNV] INT NOT NULL,
        [LuongNV] DECIMAL(18,0) NULL,
        [CaTrucNV] NVARCHAR(50) NULL,
        [TinhTrangNV] NVARCHAR(50) NULL,
        [HinhAnhNV] NVARCHAR(MAX) NULL,
        [HeSoLuong] DECIMAL(5,2) NOT NULL DEFAULT ((1.00)),
        CONSTRAINT [PK_TaiKhoanNV] PRIMARY KEY ([MaNV])
    );
END
GO

-- ===================== Kho =====================
IF OBJECT_ID(N'dbo.Kho', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Kho (
        [MaKho] VARCHAR(50) NOT NULL,
        [MaAdmin] VARCHAR(20) NOT NULL,
        [TenKho] NVARCHAR(100) NOT NULL,
        [DiaChi] NVARCHAR(200) NOT NULL,
        [SoDienThoai] VARCHAR(20) NOT NULL,
        [NguoiTao] NVARCHAR(200) NOT NULL,
        [NguoiSua] NVARCHAR(200) NULL,
        [NgayTao] DATETIME NOT NULL,
        [NgaySua] DATETIME NULL,
        CONSTRAINT [PK_Kho] PRIMARY KEY ([MaKho])
    );
END
GO

-- ===================== DanhMuc =====================
IF OBJECT_ID(N'dbo.DanhMuc', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.DanhMuc (
        [MaDanhMuc] INT NOT NULL,
        [MaNV] VARCHAR(20) NOT NULL,
        [TenDanhMuc] NVARCHAR(200) NOT NULL,
        [MaNVTao] VARCHAR(20) NULL,
        [MaNVSua] VARCHAR(20) NULL,
        [NgaySua] DATETIME NULL,
        [NgayTao] DATETIME NOT NULL,
        CONSTRAINT [PK_DanhMuc] PRIMARY KEY ([MaDanhMuc])
    );
END
GO

-- ===================== ThuongHieu =====================
IF OBJECT_ID(N'dbo.ThuongHieu', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.ThuongHieu (
        [MaTH] VARCHAR(50) NOT NULL,
        [MaNV] VARCHAR(20) NOT NULL,
        [TenTH] NVARCHAR(200) NULL,
        [MaNVTao] VARCHAR(20) NULL,
        [MaNVSua] VARCHAR(20) NULL,
        [NgayTao] DATETIME NULL,
        [NgaySua] DATETIME NULL,
        CONSTRAINT [PK_ThuongHieu] PRIMARY KEY ([MaTH])
    );
END
GO

-- ===================== DanhMuc_ThuongHieu =====================
IF OBJECT_ID(N'dbo.DanhMuc_ThuongHieu', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.DanhMuc_ThuongHieu (
        [MaDanhMuc] INT NOT NULL,
        [MaTH] VARCHAR(50) NOT NULL,
        CONSTRAINT [PK_DanhMuc_ThuongHieu] PRIMARY KEY ([MaDanhMuc], [MaTH])
    );
END
GO

-- ===================== SanPham =====================
IF OBJECT_ID(N'dbo.SanPham', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.SanPham (
        [MaSP] VARCHAR(50) NOT NULL,
        [MaNV] VARCHAR(20) NOT NULL,
        [MaTH] VARCHAR(50) NOT NULL,
        [MaDanhMuc] INT NOT NULL,
        [MaGG] VARCHAR(200) NOT NULL,
        [TenSP] NVARCHAR(200) NULL,
        [Gia] DECIMAL(18,0) NULL,
        [GiaNhap] DECIMAL(18,0) NOT NULL,
        [TinhTrang] NVARCHAR(50) NULL,
        [HinhAnh] NVARCHAR(MAX) NULL,
        [NgayTao] DATETIME NULL,
        [NgaySua] DATETIME NULL,
        [NguoiTao] VARCHAR(20) NULL,
        [NguoiSua] VARCHAR(20) NULL,
        [BaoHanh] INT NULL,
        [GiamGia] FLOAT NULL,
        [TrangThai] VARCHAR(50) NULL,
        [SoLuong] INT NOT NULL,
        CONSTRAINT [PK_SanPham] PRIMARY KEY ([MaSP])
    );
END
GO

-- ===================== ChiTietSanPham =====================
IF OBJECT_ID(N'dbo.ChiTietSanPham', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.ChiTietSanPham (
        [MaCTSP] VARCHAR(50) NOT NULL,
        [MaSP] VARCHAR(50) NOT NULL,
        [TenMoTa] NVARCHAR(MAX) NULL,
        [MoTa] NVARCHAR(MAX) NULL,
        CONSTRAINT [PK_ChiTietSanPham] PRIMARY KEY ([MaCTSP])
    );
END
GO

-- ===================== TonKho =====================
IF OBJECT_ID(N'dbo.TonKho', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.TonKho (
        [MaTonKho] VARCHAR(50) NOT NULL,
        [MaKho] VARCHAR(50) NOT NULL,
        [MaSP] VARCHAR(50) NOT NULL,
        [SoLuongTon] INT NULL,
        CONSTRAINT [PK_TonKho] PRIMARY KEY ([MaTonKho])
    );
END
GO

-- ===================== PhieuNhap =====================
IF OBJECT_ID(N'dbo.PhieuNhap', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.PhieuNhap (
        [MaPN] VARCHAR(50) NOT NULL,
        [MaKho] VARCHAR(50) NOT NULL,
        [MaNV] VARCHAR(20) NOT NULL,
        [NgayNhap] DATETIME NOT NULL,
        [TongTien] DECIMAL(18,0) NOT NULL,
        [NguoiTao] NVARCHAR(200) NOT NULL,
        [NguoiSua] NVARCHAR(200) NULL,
        [NgayTao] DATETIME NOT NULL,
        [NgaySua] DATETIME NULL,
        [GhiChu] NVARCHAR(MAX) NULL,
        CONSTRAINT [PK_PhieuNhap] PRIMARY KEY ([MaPN])
    );
END
GO

-- ===================== ChiTietPhieuNhap =====================
IF OBJECT_ID(N'dbo.ChiTietPhieuNhap', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.ChiTietPhieuNhap (
        [MaCTPN] INT NOT NULL,
        [MaPN] VARCHAR(50) NOT NULL,
        [MaSP] VARCHAR(50) NOT NULL,
        [SoLuongNhap] INT NOT NULL,
        [DonGiaNhap] DECIMAL(18,0) NOT NULL,
        [ThanhTien] DECIMAL(18,0) NOT NULL,
        CONSTRAINT [PK_ChiTietPhieuNhap] PRIMARY KEY ([MaCTPN])
    );
END
GO

-- ===================== DonViVanChuyenKH =====================
IF OBJECT_ID(N'dbo.DonViVanChuyenKH', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.DonViVanChuyenKH (
        [MaVC] VARCHAR(200) NOT NULL,
        [TenDVVC] NVARCHAR(200) NOT NULL,
        [SDT] VARCHAR(20) NULL,
        [NgayGuiHang] DATETIME NOT NULL,
        [TrangThaiGiaoHang] NVARCHAR(200) NULL,
        [PhiCoBan] DECIMAL(18,0) NOT NULL,
        [KhuVuc] NVARCHAR(100) NOT NULL,
        [TrangThaiHoatDong] NVARCHAR(100) NOT NULL,
        [DiaChi] NVARCHAR(255) NOT NULL,
        [NgayTao] DATETIME NOT NULL,
        [NguoiTao] NVARCHAR(200) NULL,
        [NgaySua] DATETIME NULL,
        [NguoiSua] NVARCHAR(200) NULL,
        CONSTRAINT [PK_DonViVanChuyenKH] PRIMARY KEY ([MaVC])
    );
END
GO

-- ===================== PhieuDieuChuyen =====================
IF OBJECT_ID(N'dbo.PhieuDieuChuyen', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.PhieuDieuChuyen (
        [MaDC] VARCHAR(50) NOT NULL,
        [MaKhoGui] VARCHAR(50) NOT NULL,
        [MaKhoNhan] VARCHAR(50) NOT NULL,
        [MaVC] VARCHAR(200) NOT NULL,
        [MaVanDon] VARCHAR(100) NULL,
        [MaNV] VARCHAR(20) NOT NULL,
        [TrangThai] NVARCHAR(50) NOT NULL,
        [NgayTao] DATETIME NOT NULL,
        [NgayDuKienNhan] DATETIME NULL,
        [NgayNhan] DATETIME NULL,
        [NguoiTao] NVARCHAR(200) NULL,
        [NguoiDuyet] NVARCHAR(200) NULL,
        [NguoiSua] NVARCHAR(200) NULL,
        [NgaySua] DATETIME NULL,
        [GhiChu] NVARCHAR(MAX) NULL,
        [LyDoHuy] NVARCHAR(500) NULL,
        CONSTRAINT [PK_PhieuDieuChuyen] PRIMARY KEY ([MaDC])
    );
END
GO

-- ===================== HoaDon =====================
IF OBJECT_ID(N'dbo.HoaDon', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.HoaDon (
        [MaHD] VARCHAR(50) NOT NULL,
        [MaNV] VARCHAR(20) NOT NULL,
        [MaKho] VARCHAR(50) NOT NULL,
        [MaKH] VARCHAR(200) NULL,
        [TenKH] NVARCHAR(200) NULL,
        [SoDienThoai] VARCHAR(20) NULL,
        [NgayTao] DATETIME NOT NULL DEFAULT (getdate()),
        [TongTien] DECIMAL(18,2) NOT NULL DEFAULT ((0)),
        [GiamGia] DECIMAL(18,2) NOT NULL DEFAULT ((0)),
        [ThanhTien] DECIMAL(18,2) NOT NULL DEFAULT ((0)),
        [PhuongThucTT] NVARCHAR(50) NULL,
        [TrangThai] NVARCHAR(50) NOT NULL DEFAULT (N'Da thanh toan'),
        [GhiChu] NVARCHAR(500) NULL,
        CONSTRAINT [PK_HoaDon] PRIMARY KEY ([MaHD])
    );
END
GO

-- ===================== ChiTietHoaDon =====================
IF OBJECT_ID(N'dbo.ChiTietHoaDon', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.ChiTietHoaDon (
        [MaCTHD] INT IDENTITY(1,1) NOT NULL,
        [MaHD] VARCHAR(50) NOT NULL,
        [MaSP] VARCHAR(50) NOT NULL,
        [SoLuong] INT NOT NULL,
        [DonGia] DECIMAL(18,2) NOT NULL,
        [GiamGia] FLOAT NOT NULL DEFAULT ((0)),
        [ThanhTien] DECIMAL(18,2) NOT NULL,
        CONSTRAINT [PK_ChiTietHoaDon] PRIMARY KEY ([MaCTHD])
    );
END
GO

-- ===================== CaLamViec =====================
IF OBJECT_ID(N'dbo.CaLamViec', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.CaLamViec (
        [MaCa] VARCHAR(20) NOT NULL,
        [TenCa] NVARCHAR(100) NOT NULL,
        [GioBatDau] TIME NOT NULL,
        [GioKetThuc] TIME NOT NULL,
        [HeSoLuong] DECIMAL(4,2) NOT NULL DEFAULT ((1.00)),
        [TrangThai] NVARCHAR(50) NOT NULL DEFAULT (N'Hoạt động'),
        CONSTRAINT [PK_CaLamViec] PRIMARY KEY ([MaCa]),
        CONSTRAINT [UQ_CaLamViec_TenCa] UNIQUE ([TenCa]),
        CONSTRAINT [CK_CaLamViec_Gio] CHECK ([GioKetThuc]>[GioBatDau]),
        CONSTRAINT [CK_CaLamViec_TrangThai] CHECK ([TrangThai]=N'Tạm ngưng' OR [TrangThai]=N'Hoạt động')
    );
END
GO

-- ===================== CaCoDinhNV =====================
IF OBJECT_ID(N'dbo.CaCoDinhNV', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.CaCoDinhNV (
        [MaCaCoDinh] INT IDENTITY(1,1) NOT NULL,
        [MaNV] VARCHAR(20) NOT NULL,
        [MaCa] VARCHAR(20) NOT NULL,
        [MaKho] VARCHAR(50) NULL,
        [ThuTrongTuan] TINYINT NOT NULL,
        [NgayBatDau] DATE NOT NULL DEFAULT (CONVERT([date],getdate())),
        [NgayKetThuc] DATE NULL,
        [TrangThai] NVARCHAR(50) NOT NULL DEFAULT (N'Đang áp dụng'),
        CONSTRAINT [PK_CaCoDinhNV] PRIMARY KEY ([MaCaCoDinh]),
        CONSTRAINT [CK_CaCoDinhNV_Ngay] CHECK ([NgayKetThuc] IS NULL OR [NgayKetThuc]>=[NgayBatDau]),
        CONSTRAINT [CK_CaCoDinhNV_Thu] CHECK ([ThuTrongTuan]>=(2) AND [ThuTrongTuan]<=(8)),
        CONSTRAINT [CK_CaCoDinhNV_TrangThai] CHECK ([TrangThai]=N'Tạm ngưng' OR [TrangThai]=N'Đang áp dụng')
    );
END
GO

-- ===================== DangKyLichTruc =====================
IF OBJECT_ID(N'dbo.DangKyLichTruc', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.DangKyLichTruc (
        [MaLichTruc] INT IDENTITY(1,1) NOT NULL,
        [MaNV] VARCHAR(20) NOT NULL,
        [MaCa] VARCHAR(20) NOT NULL,
        [MaKho] VARCHAR(50) NULL,
        [NgayTruc] DATE NOT NULL,
        [HinhThuc] NVARCHAR(30) NOT NULL DEFAULT (N'Part-time'),
        [TrangThai] NVARCHAR(50) NOT NULL DEFAULT (N'Chờ duyệt'),
        [MaAdminDuyet] VARCHAR(20) NULL,
        [GhiChu] NVARCHAR(255) NULL,
        [NgayTao] DATETIME2 NOT NULL DEFAULT (sysdatetime()),
        [NgaySua] DATETIME2 NULL,
        CONSTRAINT [PK_DangKyLichTruc] PRIMARY KEY ([MaLichTruc]),
        CONSTRAINT [CK_DangKyLichTruc_HinhThuc] CHECK ([HinhThuc]=N'Tăng ca' OR [HinhThuc]=N'Part-time' OR [HinhThuc]=N'Cố định'),
        CONSTRAINT [CK_DangKyLichTruc_TrangThai] CHECK ([TrangThai]=N'Đã hủy' OR [TrangThai]=N'Từ chối' OR [TrangThai]=N'Đã duyệt' OR [TrangThai]=N'Chờ duyệt')
    );
END
GO

-- ===================== FOREIGN KEYS =====================
IF OBJECT_ID(N'dbo.FK_TaiKhoanAD_NV', N'F') IS NULL AND OBJECT_ID(N'dbo.TaiKhoanAD', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.TaiKhoanNV', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[TaiKhoanAD] ADD CONSTRAINT [FK_TaiKhoanAD_NV] FOREIGN KEY ([MaNV]) REFERENCES dbo.[TaiKhoanNV] ([MaNV]);
END
GO

IF OBJECT_ID(N'dbo.FK_DMTH_DanhMuc', N'F') IS NULL AND OBJECT_ID(N'dbo.DanhMuc_ThuongHieu', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.DanhMuc', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[DanhMuc_ThuongHieu] ADD CONSTRAINT [FK_DMTH_DanhMuc] FOREIGN KEY ([MaDanhMuc]) REFERENCES dbo.[DanhMuc] ([MaDanhMuc]);
END
GO

IF OBJECT_ID(N'dbo.FK_DMTH_ThuongHieu', N'F') IS NULL AND OBJECT_ID(N'dbo.DanhMuc_ThuongHieu', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.ThuongHieu', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[DanhMuc_ThuongHieu] ADD CONSTRAINT [FK_DMTH_ThuongHieu] FOREIGN KEY ([MaTH]) REFERENCES dbo.[ThuongHieu] ([MaTH]);
END
GO

IF OBJECT_ID(N'dbo.FK_SanPham_DanhMuc', N'F') IS NULL AND OBJECT_ID(N'dbo.SanPham', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.DanhMuc', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[SanPham] ADD CONSTRAINT [FK_SanPham_DanhMuc] FOREIGN KEY ([MaDanhMuc]) REFERENCES dbo.[DanhMuc] ([MaDanhMuc]);
END
GO

IF OBJECT_ID(N'dbo.FK_SanPham_DMTH', N'F') IS NULL AND OBJECT_ID(N'dbo.SanPham', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.DanhMuc_ThuongHieu', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[SanPham] ADD CONSTRAINT [FK_SanPham_DMTH] FOREIGN KEY ([MaDanhMuc], [MaTH]) REFERENCES dbo.[DanhMuc_ThuongHieu] ([MaDanhMuc], [MaTH]);
END
GO

IF OBJECT_ID(N'dbo.FK_SanPham_ThuongHieu', N'F') IS NULL AND OBJECT_ID(N'dbo.SanPham', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.ThuongHieu', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[SanPham] ADD CONSTRAINT [FK_SanPham_ThuongHieu] FOREIGN KEY ([MaTH]) REFERENCES dbo.[ThuongHieu] ([MaTH]);
END
GO

IF OBJECT_ID(N'dbo.FK_ChiTietSanPham_SanPham', N'F') IS NULL AND OBJECT_ID(N'dbo.ChiTietSanPham', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.SanPham', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[ChiTietSanPham] ADD CONSTRAINT [FK_ChiTietSanPham_SanPham] FOREIGN KEY ([MaSP]) REFERENCES dbo.[SanPham] ([MaSP]);
END
GO

IF OBJECT_ID(N'dbo.FK_TonKho_Kho', N'F') IS NULL AND OBJECT_ID(N'dbo.TonKho', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.Kho', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[TonKho] ADD CONSTRAINT [FK_TonKho_Kho] FOREIGN KEY ([MaKho]) REFERENCES dbo.[Kho] ([MaKho]);
END
GO

IF OBJECT_ID(N'dbo.FK_TonKho_SanPham', N'F') IS NULL AND OBJECT_ID(N'dbo.TonKho', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.SanPham', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[TonKho] ADD CONSTRAINT [FK_TonKho_SanPham] FOREIGN KEY ([MaSP]) REFERENCES dbo.[SanPham] ([MaSP]);
END
GO

IF OBJECT_ID(N'dbo.FK_PhieuNhap_Kho', N'F') IS NULL AND OBJECT_ID(N'dbo.PhieuNhap', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.Kho', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[PhieuNhap] ADD CONSTRAINT [FK_PhieuNhap_Kho] FOREIGN KEY ([MaKho]) REFERENCES dbo.[Kho] ([MaKho]);
END
GO

IF OBJECT_ID(N'dbo.FK_CTPN_PhieuNhap', N'F') IS NULL AND OBJECT_ID(N'dbo.ChiTietPhieuNhap', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.PhieuNhap', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[ChiTietPhieuNhap] ADD CONSTRAINT [FK_CTPN_PhieuNhap] FOREIGN KEY ([MaPN]) REFERENCES dbo.[PhieuNhap] ([MaPN]);
END
GO

IF OBJECT_ID(N'dbo.FK_CTPN_SanPham', N'F') IS NULL AND OBJECT_ID(N'dbo.ChiTietPhieuNhap', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.SanPham', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[ChiTietPhieuNhap] ADD CONSTRAINT [FK_CTPN_SanPham] FOREIGN KEY ([MaSP]) REFERENCES dbo.[SanPham] ([MaSP]);
END
GO

IF OBJECT_ID(N'dbo.FK_PhieuDieuChuyen_DVVC', N'F') IS NULL AND OBJECT_ID(N'dbo.PhieuDieuChuyen', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.DonViVanChuyenKH', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[PhieuDieuChuyen] ADD CONSTRAINT [FK_PhieuDieuChuyen_DVVC] FOREIGN KEY ([MaVC]) REFERENCES dbo.[DonViVanChuyenKH] ([MaVC]);
END
GO

IF OBJECT_ID(N'dbo.FK_PhieuDieuChuyen_NV', N'F') IS NULL AND OBJECT_ID(N'dbo.PhieuDieuChuyen', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.TaiKhoanNV', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[PhieuDieuChuyen] ADD CONSTRAINT [FK_PhieuDieuChuyen_NV] FOREIGN KEY ([MaNV]) REFERENCES dbo.[TaiKhoanNV] ([MaNV]);
END
GO

IF OBJECT_ID(N'dbo.FK_ChiTietHoaDon_HoaDon', N'F') IS NULL AND OBJECT_ID(N'dbo.ChiTietHoaDon', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.HoaDon', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[ChiTietHoaDon] ADD CONSTRAINT [FK_ChiTietHoaDon_HoaDon] FOREIGN KEY ([MaHD]) REFERENCES dbo.[HoaDon] ([MaHD]);
END
GO

IF OBJECT_ID(N'dbo.FK_ChiTietHoaDon_SanPham', N'F') IS NULL AND OBJECT_ID(N'dbo.ChiTietHoaDon', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.SanPham', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[ChiTietHoaDon] ADD CONSTRAINT [FK_ChiTietHoaDon_SanPham] FOREIGN KEY ([MaSP]) REFERENCES dbo.[SanPham] ([MaSP]);
END
GO

IF OBJECT_ID(N'dbo.FK_CaCoDinhNV_CaLamViec', N'F') IS NULL AND OBJECT_ID(N'dbo.CaCoDinhNV', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.CaLamViec', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[CaCoDinhNV] ADD CONSTRAINT [FK_CaCoDinhNV_CaLamViec] FOREIGN KEY ([MaCa]) REFERENCES dbo.[CaLamViec] ([MaCa]);
END
GO

IF OBJECT_ID(N'dbo.FK_CaCoDinhNV_Kho', N'F') IS NULL AND OBJECT_ID(N'dbo.CaCoDinhNV', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.Kho', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[CaCoDinhNV] ADD CONSTRAINT [FK_CaCoDinhNV_Kho] FOREIGN KEY ([MaKho]) REFERENCES dbo.[Kho] ([MaKho]);
END
GO

IF OBJECT_ID(N'dbo.FK_CaCoDinhNV_TaiKhoanNV', N'F') IS NULL AND OBJECT_ID(N'dbo.CaCoDinhNV', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.TaiKhoanNV', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[CaCoDinhNV] ADD CONSTRAINT [FK_CaCoDinhNV_TaiKhoanNV] FOREIGN KEY ([MaNV]) REFERENCES dbo.[TaiKhoanNV] ([MaNV]);
END
GO

IF OBJECT_ID(N'dbo.FK_DangKyLichTruc_CaLamViec', N'F') IS NULL AND OBJECT_ID(N'dbo.DangKyLichTruc', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.CaLamViec', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[DangKyLichTruc] ADD CONSTRAINT [FK_DangKyLichTruc_CaLamViec] FOREIGN KEY ([MaCa]) REFERENCES dbo.[CaLamViec] ([MaCa]);
END
GO

IF OBJECT_ID(N'dbo.FK_DangKyLichTruc_Kho', N'F') IS NULL AND OBJECT_ID(N'dbo.DangKyLichTruc', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.Kho', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[DangKyLichTruc] ADD CONSTRAINT [FK_DangKyLichTruc_Kho] FOREIGN KEY ([MaKho]) REFERENCES dbo.[Kho] ([MaKho]);
END
GO

IF OBJECT_ID(N'dbo.FK_DangKyLichTruc_TaiKhoanAD', N'F') IS NULL AND OBJECT_ID(N'dbo.DangKyLichTruc', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.TaiKhoanAD', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[DangKyLichTruc] ADD CONSTRAINT [FK_DangKyLichTruc_TaiKhoanAD] FOREIGN KEY ([MaAdminDuyet]) REFERENCES dbo.[TaiKhoanAD] ([MaAdmin]);
END
GO

IF OBJECT_ID(N'dbo.FK_DangKyLichTruc_TaiKhoanNV', N'F') IS NULL AND OBJECT_ID(N'dbo.DangKyLichTruc', N'U') IS NOT NULL AND OBJECT_ID(N'dbo.TaiKhoanNV', N'U') IS NOT NULL
BEGIN
    ALTER TABLE dbo.[DangKyLichTruc] ADD CONSTRAINT [FK_DangKyLichTruc_TaiKhoanNV] FOREIGN KEY ([MaNV]) REFERENCES dbo.[TaiKhoanNV] ([MaNV]);
END
GO
