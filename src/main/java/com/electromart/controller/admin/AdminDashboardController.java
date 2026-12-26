
package com.electromart.controller.admin;

import com.electromart.repository.DanhGiaRepository;
import com.electromart.repository.SanPhamRepository;
import com.electromart.repository.DonHangRepository;
import com.electromart.repository.ThanhToanRepository;
import com.electromart.repository.UserRepository;
import com.electromart.entity.OrderStatus;
import com.electromart.entity.PaymentStatus;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class AdminDashboardController {

    private final SanPhamRepository sanPhamRepository;
    private final UserRepository userRepository;
    private final DonHangRepository donHangRepository;
    private final ThanhToanRepository thanhToanRepository;
    private final DanhGiaRepository danhGiaRepository;

    @GetMapping("/admin/dashboard")
    public String dashboard(Model model) {

        long totalProducts = sanPhamRepository.count();

        long totalUsers = userRepository.count();

        model.addAttribute("totalProducts", totalProducts);
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("totalOrders", donHangRepository.count());
        model.addAttribute("pendingOrders", donHangRepository.countByStatus(OrderStatus.PENDING));
        model.addAttribute("totalReviews", danhGiaRepository.count());
        BigDecimal collectedRevenue = thanhToanRepository.sumByStatus(PaymentStatus.SUCCESS);
        model.addAttribute("collectedRevenue", collectedRevenue == null ? BigDecimal.ZERO : collectedRevenue);

        return "admin/dashboard";
    }
}
