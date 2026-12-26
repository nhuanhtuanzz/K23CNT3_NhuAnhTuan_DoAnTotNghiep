package com.electromart.config;

import com.electromart.entity.*;
import com.electromart.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.List;

@Configuration
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final DanhMucRepository danhMucRepository;
    private final SanPhamRepository sanPhamRepository;
    private final PhuongThucThanhToanRepository phuongThucThanhToanRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(RoleRepository roleRepository,
                           UserRepository userRepository,
                           DanhMucRepository danhMucRepository,
                           SanPhamRepository sanPhamRepository,
                           PhuongThucThanhToanRepository phuongThucThanhToanRepository,
                           PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.danhMucRepository = danhMucRepository;
        this.sanPhamRepository = sanPhamRepository;
        this.phuongThucThanhToanRepository = phuongThucThanhToanRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        initRoles();
        initDefaultAdmin();
        initSampleCategoriesAndProducts();
        initPaymentMethods();
    }

    private void initPaymentMethods() {
        ensurePaymentMethod("COD", "Thanh toán khi nhận hàng", "Thanh toán trực tiếp khi nhận hàng.");
        ensurePaymentMethod("VNPAY", "VNPay", "Thanh toán trực tuyến qua cổng VNPay.");
    }

    private void ensurePaymentMethod(String code, String name, String description) {
        PhuongThucThanhToan method = phuongThucThanhToanRepository.findByMaPhuongThuc(code)
                .orElseGet(PhuongThucThanhToan::new);
        method.setMaPhuongThuc(code);
        method.setTenPhuongThuc(name);
        method.setMoTa(description);
        method.setTrangThai(true);
        phuongThucThanhToanRepository.save(method);
    }

    private void initRoles() {
        if (roleRepository.findByTenRole(UserRole.ADMIN.name()).isEmpty()) {
            Role adminRole = new Role();
            adminRole.setTenRole(UserRole.ADMIN.name());
            adminRole.setMoTa("Quản trị viên hệ thống");
            roleRepository.save(adminRole);
        }

        if (roleRepository.findByTenRole(UserRole.CUSTOMER.name()).isEmpty()) {
            Role customerRole = new Role();
            customerRole.setTenRole(UserRole.CUSTOMER.name());
            customerRole.setMoTa("Khách hàng");
            roleRepository.save(customerRole);
        }
    }

    private void initDefaultAdmin() {
        String oldAdminEmail = "admin@electromart.com";
        String newAdminEmail = "nhutuan21102005@gmail.com";

        Role adminRole = roleRepository.findByTenRole(UserRole.ADMIN.name()).orElse(null);
        if (adminRole == null) {
            return;
        }

        // Nếu cả 2 tài khoản cùng tồn tại thì xóa tài khoản admin cũ, nếu chỉ có tài khoản cũ thì đổi sang email mới
        userRepository.findByEmail(oldAdminEmail).ifPresent(oldAdmin -> {
            if (userRepository.findByEmail(newAdminEmail).isPresent()) {
                userRepository.delete(oldAdmin);
            } else {
                oldAdmin.setEmail(newAdminEmail);
                userRepository.save(oldAdmin);
            }
        });

        User admin = userRepository.findByEmail(newAdminEmail).orElseGet(() -> {
            User u = new User();
            u.setEmail(newAdminEmail);
            u.setFullName("Quản trị viên (Admin)");
            u.setRole(adminRole);
            u.setPhone("0987654321");
            u.setAddress("Hà Nội, Việt Nam");
            u.setActive(true);
            u.setEmailDaXacThuc(true);
            return u;
        });

        admin.setRole(adminRole);
        if (admin.getPassword() == null || admin.getPassword().isBlank()) {
            admin.setPassword(passwordEncoder.encode("admin123"));
        }
        admin.setActive(true);
        userRepository.save(admin);
    }

    private void initSampleCategoriesAndProducts() {
        if (danhMucRepository.count() == 0) {
            DanhMuc dm1 = new DanhMuc();
            dm1.setTenDanhMuc("Điện thoại & Tablet");
            dm1.setMoTa("Smartphones, máy tính bảng các hãng Apple, Samsung, Xiaomi");
            danhMucRepository.save(dm1);

            DanhMuc dm2 = new DanhMuc();
            dm2.setTenDanhMuc("Laptop & Máy tính");
            dm2.setMoTa("Laptop gaming, văn phòng, đồ họa cao cấp");
            danhMucRepository.save(dm2);

            DanhMuc dm3 = new DanhMuc();
            dm3.setTenDanhMuc("Phụ kiện & Âm thanh");
            dm3.setMoTa("Tai nghe, sạc dự phòng, chuột, bàn phím cơ");
            danhMucRepository.save(dm3);

            if (sanPhamRepository.count() == 0) {
                SanPham p1 = new SanPham();
                p1.setTenSanPham("iPhone 15 Pro Max 256GB");
                p1.setThuongHieu("Apple");
                p1.setGia(new BigDecimal("29990000"));
                p1.setSoLuongKho(15);
                p1.setImageUrl("https://images.unsplash.com/photo-1695048133142-1a20484d2569?w=500&auto=format&fit=crop&q=60");
                p1.setMoTa("Chip A17 Pro mạnh mẽ, khung viền Titan siêu nhẹ, camera tiềm vọng 5x");
                p1.setIsActive(true);
                p1.setDanhMuc(dm1);
                sanPhamRepository.save(p1);

                SanPham p2 = new SanPham();
                p2.setTenSanPham("MacBook Air M2 13.6 inch");
                p2.setThuongHieu("Apple");
                p2.setGia(new BigDecimal("24490000"));
                p2.setSoLuongKho(8);
                p2.setImageUrl("https://images.unsplash.com/photo-1517336714731-489689fd1ca8?w=500&auto=format&fit=crop&q=60");
                p2.setMoTa("Mỏng nhẹ ấn tượng, thời lượng pin lên đến 18 giờ, màn hình Liquid Retina tuyệt đẹp");
                p2.setIsActive(true);
                p2.setDanhMuc(dm2);
                sanPhamRepository.save(p2);
            }
        }
    }
}
