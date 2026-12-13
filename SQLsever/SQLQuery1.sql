USE HeThongThuongMaiDienTuKNNN;
GO

-- =========================================================================
-- 1. TÀI KHOẢN & PHÂN QUYỀN
-- =========================================================================

CREATE TABLE TaiKhoanNhaPhatHanh (
    MaNPH INT NOT NULL PRIMARY KEY,
    TenDangNhap VARCHAR(50) NOT NULL,
    MatKhau VARCHAR(50) NOT NULL,
    QuyenNV INT NOT NULL
);
GO

CREATE TABLE TaiKhoanNV (
    MaNV VARCHAR(20) NOT NULL PRIMARY KEY,
    TenDangNhap VARCHAR(50) NOT NULL,
    MatKhau VARCHAR(50) NOT NULL,
    HoTenNV NVARCHAR(100) NULL,
    GioiTinhNV NVARCHAR(10) NULL,
    SDTNV VARCHAR(20) NULL,
    QuyenNV INT NOT NULL,
    LuongNV DECIMAL(18, 0) NULL,
    CaTrucNV NVARCHAR(50) NULL,
    TinhTrangNV NVARCHAR(50) NULL,
    HinhAnhNV NVARCHAR(MAX) NULL
);
GO

CREATE TABLE YCCapLaiMatKhau (
    MaYeuCau INT NOT NULL PRIMARY KEY,
    MaNPH INT NOT NULL,
    TenDangNhap VARCHAR(50) NOT NULL,
    MatKhau VARCHAR(50) NOT NULL,
    QuyenNV INT NOT NULL,
    LyDoYeuCau NVARCHAR(500) NOT NULL,
    TinhTrang VARCHAR(50) NOT NULL,
    CONSTRAINT FK_YCCapLaiMatKhau_NPH FOREIGN KEY (MaNPH) REFERENCES TaiKhoanNhaPhatHanh(MaNPH)
);
GO

CREATE TABLE TaiKhoanAD (
    MaAdmin VARCHAR(20) NOT NULL PRIMARY KEY,
    TenDangNhap VARCHAR(50) NOT NULL,
    MatKhau VARCHAR(50) NOT NULL,
    HoTen NVARCHAR(100) NULL,
    GioiTinh NVARCHAR(10) NULL,
    SDT VARCHAR(20) NULL,
    Quyen INT NULL,
    Luong DECIMAL(18, 0) NULL,
    CaTruc NVARCHAR(50) NULL,
    TinhTrang NVARCHAR(50) NULL,
    HinhAnh NVARCHAR(MAX) NULL,
    MaNV VARCHAR(20) NOT NULL,
    MaNPH INT NOT NULL,
    CONSTRAINT FK_TaiKhoanAD_NV FOREIGN KEY (MaNV) REFERENCES TaiKhoanNV(MaNV),
    CONSTRAINT FK_TaiKhoanAD_NPH FOREIGN KEY (MaNPH) REFERENCES TaiKhoanNhaPhatHanh(MaNPH)
);
GO

-- =========================================================================
-- 2. KHÁCH HÀNG & KHUYẾN MÃI
-- =========================================================================

CREATE TABLE KhachHang (
    MaKH VARCHAR(200) NOT NULL PRIMARY KEY,
    TenKH NVARCHAR(200) NOT NULL,
    SDT VARCHAR(20) NULL,
    Email VARCHAR(200) NULL,
    DiaChi NVARCHAR(200) NULL,
    MatKhau VARCHAR(100) NULL,
    QuyenKH INT NOT NULL
);
GO

CREATE TABLE KhuyenMai (
    MaKM VARCHAR(200) NOT NULL PRIMARY KEY,
    MaAdmin VARCHAR(20) NULL,
    TenKM NVARCHAR(200) NULL,
    NgayTao DATETIME NOT NULL,
    NgayBatDau DATETIME NOT NULL,
    NgayKetThuc DATETIME NOT NULL,
    TrangThai NVARCHAR(50) NOT NULL,
    CONSTRAINT FK_KhuyenMai_Admin FOREIGN KEY (MaAdmin) REFERENCES TaiKhoanAD(MaAdmin)
);
GO

CREATE TABLE ChiTietKH (
    MaChiTietKH VARCHAR(200) NOT NULL PRIMARY KEY,
    MaKH VARCHAR(200) NOT NULL,
    SoLuongHangDaMua INT NOT NULL,
    SoLuongDonHoanTra INT NOT NULL,
    SLDanhGia INT NOT NULL,
    SLMatHangDaThich INT NOT NULL,
    MaKhuyenMai VARCHAR(200) NOT NULL,
    NgayTaoTaiKhoan DATETIME NOT NULL,
    CONSTRAINT FK_ChiTietKH_KhachHang FOREIGN KEY (MaKH) REFERENCES KhachHang(MaKH)
    -- Quan hệ chờ: MaKhuyenMai -> KhuyenMai(MaKM)
);
GO

-- =========================================================================
-- 3. DANH MỤC & THƯƠNG HIỆU (N-N)
-- =========================================================================

CREATE TABLE DanhMuc (
    MaDanhMuc INT NOT NULL PRIMARY KEY,
    MaNV VARCHAR(20) NOT NULL,
    TenDanhMuc NVARCHAR(200) NOT NULL,
    MaNVTao VARCHAR(20) NULL,
    MaNVSua VARCHAR(20) NULL,
    NgaySua DATETIME NULL,
    NgayTao DATETIME NOT NULL
    -- Quan hệ chờ: MaNV -> TaiKhoanNV(MaNV)
);
GO

CREATE TABLE ThuongHieu (
    MaTH VARCHAR(50) NOT NULL PRIMARY KEY,
    MaNV VARCHAR(20) NOT NULL,
    TenTH NVARCHAR(200) NULL,
    MaNVTao VARCHAR(20) NULL,
    MaNVSua VARCHAR(20) NULL,
    NgayTao DATETIME NULL,
    NgaySua DATETIME NULL
    -- Quan hệ chờ: MaNV -> TaiKhoanNV(MaNV)
);
GO

CREATE TABLE DanhMuc_ThuongHieu (
    MaDanhMuc INT NOT NULL,
    MaTH VARCHAR(50) NOT NULL,
    CONSTRAINT PK_DanhMuc_ThuongHieu PRIMARY KEY (MaDanhMuc, MaTH),
    CONSTRAINT FK_DMTH_DanhMuc FOREIGN KEY (MaDanhMuc) REFERENCES DanhMuc(MaDanhMuc),
    CONSTRAINT FK_DMTH_ThuongHieu FOREIGN KEY (MaTH) REFERENCES ThuongHieu(MaTH)
);
GO

-- =========================================================================
-- 4. SẢN PHẨM, MÔ TẢ & CHI TIẾT KHUYẾN MÃI
-- =========================================================================

CREATE TABLE SanPham (
    MaSP VARCHAR(50) NOT NULL PRIMARY KEY,
    MaNV VARCHAR(20) NOT NULL,
    MaTH VARCHAR(50) NOT NULL,
    MaDanhMuc INT NOT NULL,
    MaGG VARCHAR(200) NOT NULL,
    TenSP NVARCHAR(200) NULL,
    Gia DECIMAL(18, 0) NULL,
    GiaNhap DECIMAL(18, 0) NOT NULL,
    TinhTrang NVARCHAR(50) NULL,
    HinhAnh NVARCHAR(MAX) NULL,
    NgayTao DATETIME NULL,
    NgaySua DATETIME NULL,
    NguoiTao VARCHAR(20) NULL,
    NguoiSua VARCHAR(20) NULL,
    BaoHanh INT NULL,
    GiamGia FLOAT NULL,
    TrangThai VARCHAR(50) NULL,
    SoLuong INT NOT NULL,
    CONSTRAINT FK_SanPham_DanhMuc FOREIGN KEY (MaDanhMuc) REFERENCES DanhMuc(MaDanhMuc),
    CONSTRAINT FK_SanPham_ThuongHieu FOREIGN KEY (MaTH) REFERENCES ThuongHieu(MaTH),
    -- FK kép tham chiếu bảng trung gian N-N theo ghi chú sơ đồ:
    CONSTRAINT FK_SanPham_DMTH FOREIGN KEY (MaDanhMuc, MaTH) REFERENCES DanhMuc_ThuongHieu(MaDanhMuc, MaTH)
    -- Quan hệ chờ: MaNV -> TaiKhoanNV(MaNV)
);
GO

CREATE TABLE ChiTietSanPham (
    MaCTSP VARCHAR(50) NOT NULL PRIMARY KEY,
    MaSP VARCHAR(50) NOT NULL,
    TenMoTa NVARCHAR(MAX) NULL,
    MoTa NVARCHAR(MAX) NULL,
    CONSTRAINT FK_ChiTietSanPham_SanPham FOREIGN KEY (MaSP) REFERENCES SanPham(MaSP)
);
GO

CREATE TABLE ChiTietKhuyenMai (
    MaCTKM VARCHAR(200) NOT NULL PRIMARY KEY,
    MaKM VARCHAR(200) NOT NULL,
    MaDanhMuc INT NOT NULL,
    MaTH VARCHAR(50) NOT NULL,
    MaSP VARCHAR(50) NULL,
    PhanTramKhuyenMai INT NOT NULL,
    GiamToiDa DECIMAL(18, 0) NULL,
    CONSTRAINT FK_CTKM_KhuyenMai FOREIGN KEY (MaKM) REFERENCES KhuyenMai(MaKM),
    CONSTRAINT FK_CTKM_SanPham FOREIGN KEY (MaSP) REFERENCES SanPham(MaSP),
    -- FK kép tham chiếu bảng trung gian N-N theo ghi chú sơ đồ:
    CONSTRAINT FK_CTKM_DMTH FOREIGN KEY (MaDanhMuc, MaTH) REFERENCES DanhMuc_ThuongHieu(MaDanhMuc, MaTH)
);
GO

-- =========================================================================
-- 5. KHO, TỒN KHO & NHẬP HÀNG
-- =========================================================================

CREATE TABLE Kho (
    MaKho VARCHAR(50) NOT NULL PRIMARY KEY,
    MaAdmin VARCHAR(20) NOT NULL,
    TenKho NVARCHAR(100) NOT NULL,
    DiaChi NVARCHAR(200) NOT NULL,
    SoDienThoai VARCHAR(20) NOT NULL,
    NguoiTao NVARCHAR(200) NOT NULL,
    NguoiSua NVARCHAR(200) NULL,
    NgayTao DATETIME NOT NULL,
    NgaySua DATETIME NULL
    -- Quan hệ chờ: MaAdmin -> TaiKhoanAD(MaAdmin)
);
GO

CREATE TABLE TonKho (
    MaTonKho VARCHAR(50) NOT NULL PRIMARY KEY,
    MaKho VARCHAR(50) NOT NULL,
    MaSP VARCHAR(50) NOT NULL,
    SoLuongTon INT NULL,
    CONSTRAINT FK_TonKho_Kho FOREIGN KEY (MaKho) REFERENCES Kho(MaKho),
    CONSTRAINT FK_TonKho_SanPham FOREIGN KEY (MaSP) REFERENCES SanPham(MaSP)
);
GO

CREATE TABLE PhieuNhap (
    MaPN VARCHAR(50) NOT NULL PRIMARY KEY,
    MaKho VARCHAR(50) NOT NULL,
    MaNV VARCHAR(20) NOT NULL,
    NgayNhap DATETIME NOT NULL,
    TongTien DECIMAL(18, 0) NOT NULL,
    NguoiTao NVARCHAR(200) NOT NULL,
    NguoiSua NVARCHAR(200) NULL,
    NgayTao DATETIME NOT NULL,
    NgaySua DATETIME NULL,
    GhiChu NVARCHAR(MAX) NULL,
    CONSTRAINT FK_PhieuNhap_Kho FOREIGN KEY (MaKho) REFERENCES Kho(MaKho)
    -- Quan hệ chờ: MaNV -> TaiKhoanNV(MaNV)
);
GO

CREATE TABLE ChiTietPhieuNhap (
    MaCTPN INT NOT NULL PRIMARY KEY,
    MaPN VARCHAR(50) NOT NULL,
    MaSP VARCHAR(50) NOT NULL,
    SoLuongNhap INT NOT NULL,
    DonGiaNhap DECIMAL(18, 0) NOT NULL,
    ThanhTien DECIMAL(18, 0) NOT NULL,
    CONSTRAINT FK_CTPN_PhieuNhap FOREIGN KEY (MaPN) REFERENCES PhieuNhap(MaPN),
    CONSTRAINT FK_CTPN_SanPham FOREIGN KEY (MaSP) REFERENCES SanPham(MaSP)
);
GO

-- =========================================================================
-- 6. VẬN CHUYỂN & ĐIỀU CHUYỂN
-- =========================================================================

CREATE TABLE DonViVanChuyenKH (
    MaVC VARCHAR(200) NOT NULL PRIMARY KEY,
    TenDVVC NVARCHAR(200) NOT NULL,
    SDT VARCHAR(20) NULL,
    NgayGuiHang DATETIME NOT NULL,
    TrangThaiGiaoHang NVARCHAR(200) NULL,
    PhiCoBan DECIMAL(18, 0) NOT NULL,
    KhuVuc NVARCHAR(100) NOT NULL,
    TrangThaiHoatDong NVARCHAR(100) NOT NULL,
    DiaChi NVARCHAR(255) NOT NULL,
    NgayTao DATETIME NOT NULL,
    NguoiTao NVARCHAR(200) NULL,
    NgaySua DATETIME NULL,
    NguoiSua NVARCHAR(200) NULL
);
GO

CREATE TABLE PhieuDieuChuyen (
    MaDC VARCHAR(50) NOT NULL PRIMARY KEY,
    MaKhoGui VARCHAR(50) NOT NULL,
    MaKhoNhan VARCHAR(50) NOT NULL,
    MaVC VARCHAR(200) NOT NULL,
    MaVanDon VARCHAR(100) NULL,
    MaNV VARCHAR(20) NOT NULL,
    TrangThai NVARCHAR(50) NOT NULL,
    NgayTao DATETIME NOT NULL,
    NgayDuKienNhan DATETIME NULL,
    NgayNhan DATETIME NULL,
    NguoiTao NVARCHAR(200) NULL,
    NguoiDuyet NVARCHAR(200) NULL,
    NguoiSua NVARCHAR(200) NULL,
    NgaySua DATETIME NULL,
    GhiChu NVARCHAR(MAX) NULL,
    LyDoHuy NVARCHAR(500) NULL,
    CONSTRAINT FK_PhieuDieuChuyen_DVVC FOREIGN KEY (MaVC) REFERENCES DonViVanChuyenKH(MaVC),
    CONSTRAINT FK_PhieuDieuChuyen_NV FOREIGN KEY (MaNV) REFERENCES TaiKhoanNV(MaNV)
    -- Ghi chú từ sơ đồ: MaKhoGui và MaKhoNhan chưa nối FK cứng tới bảng Kho
);
GO

USE HeThongThuongMaiDienTuKNNN;
GO

-- =========================================================================
-- BỔ SUNG 3 BẢNG LỊCH LÀM VIỆC & ĐĂNG KÝ CA TRỰC
-- =========================================================================

-- 1. Bảng danh mục khung ca chuẩn
CREATE TABLE dbo.CaLamViec (
    MaCa        varchar(20)     NOT NULL,
    TenCa       nvarchar(100)   NOT NULL,
    GioBatDau   time(0)         NOT NULL,
    GioKetThuc  time(0)         NOT NULL,
    HeSoLuong   decimal(4, 2)   NOT NULL CONSTRAINT DF_CaLamViec_HeSoLuong DEFAULT (1.00),
    TrangThai   nvarchar(50)    NOT NULL CONSTRAINT DF_CaLamViec_TrangThai DEFAULT (N'Hoạt động'),

    CONSTRAINT PK_CaLamViec PRIMARY KEY (MaCa),
    CONSTRAINT UQ_CaLamViec_TenCa UNIQUE (TenCa),
    CONSTRAINT CK_CaLamViec_Gio CHECK (GioKetThuc > GioBatDau),
    CONSTRAINT CK_CaLamViec_TrangThai CHECK (TrangThai IN (N'Hoạt động', N'Tạm ngưng'))
);
GO

-- 2. Bảng lịch trực cố định theo thứ trong tuần của nhân viên
CREATE TABLE dbo.CaCoDinhNV (
    MaCaCoDinh   int IDENTITY(1,1) NOT NULL,
    MaNV         varchar(20)       NOT NULL,
    MaCa         varchar(20)       NOT NULL,
    MaKho        varchar(50)       NULL,
    ThuTrongTuan tinyint           NOT NULL, -- 2: Thứ 2 ... 7: Thứ 7, 8: Chủ Nhật
    NgayBatDau   date              NOT NULL CONSTRAINT DF_CaCoDinhNV_NgayBatDau DEFAULT (CAST(GETDATE() AS date)),
    NgayKetThuc  date              NULL,
    TrangThai    nvarchar(50)      NOT NULL CONSTRAINT DF_CaCoDinhNV_TrangThai DEFAULT (N'Đang áp dụng'),

    CONSTRAINT PK_CaCoDinhNV PRIMARY KEY (MaCaCoDinh),
    CONSTRAINT FK_CaCoDinhNV_TaiKhoanNV FOREIGN KEY (MaNV) REFERENCES dbo.TaiKhoanNV(MaNV) ON DELETE CASCADE,
    CONSTRAINT FK_CaCoDinhNV_CaLamViec  FOREIGN KEY (MaCa) REFERENCES dbo.CaLamViec(MaCa),
    CONSTRAINT FK_CaCoDinhNV_Kho        FOREIGN KEY (MaKho) REFERENCES dbo.Kho(MaKho),
    CONSTRAINT CK_CaCoDinhNV_Thu        CHECK (ThuTrongTuan BETWEEN 2 AND 8),
    CONSTRAINT CK_CaCoDinhNV_Ngay       CHECK (NgayKetThuc IS NULL OR NgayKetThuc >= NgayBatDau),
    CONSTRAINT CK_CaCoDinhNV_TrangThai  CHECK (TrangThai IN (N'Đang áp dụng', N'Tạm ngưng'))
);
GO

-- Chống gán trùng cùng 1 ca cố định vào cùng 1 thứ cho 1 nhân viên
CREATE UNIQUE INDEX UX_CaCoDinhNV_Active
ON dbo.CaCoDinhNV (MaNV, ThuTrongTuan, MaCa)
WHERE TrangThai = N'Đang áp dụng';
GO

-- 3. Bảng đăng ký ca Part-time & lịch trực thực tế theo ngày
CREATE TABLE dbo.DangKyLichTruc (
    MaLichTruc    int IDENTITY(1,1) NOT NULL,
    MaNV          varchar(20)       NOT NULL,
    MaCa          varchar(20)       NOT NULL,
    MaKho         varchar(50)       NULL,
    NgayTruc      date              NOT NULL,
    HinhThuc      nvarchar(30)      NOT NULL CONSTRAINT DF_DangKyLichTruc_HinhThuc DEFAULT (N'Part-time'),
    TrangThai     nvarchar(50)      NOT NULL CONSTRAINT DF_DangKyLichTruc_TrangThai DEFAULT (N'Chờ duyệt'),
    MaAdminDuyet  varchar(20)       NULL,
    GhiChu        nvarchar(255)     NULL,
    NgayTao       datetime2(0)      NOT NULL CONSTRAINT DF_DangKyLichTruc_NgayTao DEFAULT (SYSDATETIME()),
    NgaySua       datetime2(0)      NULL,

    CONSTRAINT PK_DangKyLichTruc PRIMARY KEY (MaLichTruc),
    CONSTRAINT FK_DangKyLichTruc_TaiKhoanNV FOREIGN KEY (MaNV) REFERENCES dbo.TaiKhoanNV(MaNV),
    CONSTRAINT FK_DangKyLichTruc_CaLamViec  FOREIGN KEY (MaCa) REFERENCES dbo.CaLamViec(MaCa),
    CONSTRAINT FK_DangKyLichTruc_Kho        FOREIGN KEY (MaKho) REFERENCES dbo.Kho(MaKho),
    CONSTRAINT FK_DangKyLichTruc_TaiKhoanAD FOREIGN KEY (MaAdminDuyet) REFERENCES dbo.TaiKhoanAD(MaAdmin),
    CONSTRAINT CK_DangKyLichTruc_HinhThuc   CHECK (HinhThuc IN (N'Cố định', N'Part-time', N'Tăng ca')),
    CONSTRAINT CK_DangKyLichTruc_TrangThai  CHECK (TrangThai IN (N'Chờ duyệt', N'Đã duyệt', N'Từ chối', N'Đã hủy'))
);
GO

-- Một nhân viên không thể có 2 bản ghi hoạt động cho cùng 1 ngày & 1 mã ca
CREATE UNIQUE INDEX UX_DangKyLichTruc_NV_Ngay_Ca
ON dbo.DangKyLichTruc (MaNV, NgayTruc, MaCa)
WHERE TrangThai IN (N'Chờ duyệt', N'Đã duyệt');
GO

-- Index tối ưu truy vấn lưới lịch tuần của Admin
CREATE INDEX IX_DangKyLichTruc_NgayTruc_TrangThai
ON dbo.DangKyLichTruc (NgayTruc, TrangThai)
INCLUDE (MaNV, MaCa, MaKho, HinhThuc);
GO

-- =========================================================================
-- DỮ LIỆU MẪU CHO 3 BẢNG MỚI
-- =========================================================================

INSERT INTO dbo.CaLamViec (MaCa, TenCa, GioBatDau, GioKetThuc, HeSoLuong)
VALUES
    ('CA_SANG',  N'Ca Sáng',   '07:30:00', '12:00:00', 1.00),
    ('CA_CHIEU', N'Ca Chiều',  '13:00:00', '17:30:00', 1.00),
    ('CA_TOI',   N'Ca Tối',    '18:00:00', '21:30:00', 1.20),
    ('CA_FULL',  N'Full time', '07:30:00', '17:30:00', 1.00);
GO

USE HeThongThuongMaiDienTuKNNN;
GO

-- Xóa theo thứ tự con -> cha (tránh lỗi FK)
/* 1) Bảng con */
IF OBJECT_ID(N'dbo.ChiTietKH', N'U') IS NOT NULL
    DROP TABLE dbo.ChiTietKH;
GO

IF OBJECT_ID(N'dbo.ChiTietKhuyenMai', N'U') IS NOT NULL
    DROP TABLE dbo.ChiTietKhuyenMai;
GO

/* 2) Bảng cha / bảng độc lập không dùng */
IF OBJECT_ID(N'dbo.KhachHang', N'U') IS NOT NULL
    DROP TABLE dbo.KhachHang;
GO

IF OBJECT_ID(N'dbo.KhuyenMai', N'U') IS NOT NULL
    DROP TABLE dbo.KhuyenMai;
GO

IF OBJECT_ID(N'dbo.YCCapLaiMatKhau', N'U') IS NOT NULL
    DROP TABLE dbo.YCCapLaiMatKhau;
GO

IF OBJECT_ID(N'dbo.sysdiagrams', N'U') IS NOT NULL
    DROP TABLE dbo.sysdiagrams;
GO

/* 3) CHỈ chạy nếu bạn chắc không cần bản backup hợp đồng lao động cũ */
-- IF OBJECT_ID(N'dbo.TaiKhoanNV_BAK_HD', N'U') IS NOT NULL
--     DROP TABLE dbo.TaiKhoanNV_BAK_HD;
-- GO

USE HeThongThuongMaiDienTuKNNN;
GO

DECLARE @fk sysname;
DECLARE @sql nvarchar(max);

SELECT @fk = fk.name
FROM sys.foreign_keys fk
JOIN sys.foreign_key_columns fkc ON fk.object_id = fkc.constraint_object_id
JOIN sys.objects p ON p.object_id = fk.parent_object_id
JOIN sys.objects r ON r.object_id = fk.referenced_object_id
JOIN sys.columns c ON c.object_id = fkc.parent_object_id AND c.column_id = fkc.parent_column_id
WHERE p.name = 'TaiKhoanAD' AND r.name = 'TaiKhoanNhaPhatHanh' AND c.name = 'MaNPH';

IF @fk IS NOT NULL
BEGIN
    SET @sql = N'ALTER TABLE dbo.TaiKhoanAD DROP CONSTRAINT ' + QUOTENAME(@fk) + N';';
    EXEC sp_executesql @sql;
    PRINT N'Đã drop FK: ' + @fk;
END
ELSE
    PRINT N'Không tìm thấy FK TaiKhoanAD.MaNPH -> TaiKhoanNhaPhatHanh';
GO

IF OBJECT_ID(N'dbo.TaiKhoanNhaPhatHanh', N'U') IS NOT NULL
BEGIN
    DROP TABLE dbo.TaiKhoanNhaPhatHanh;
    PRINT N'Đã xóa bảng dbo.TaiKhoanNhaPhatHanh';
END
ELSE
    PRINT N'Bảng dbo.TaiKhoanNhaPhatHanh không tồn tại';
GO

