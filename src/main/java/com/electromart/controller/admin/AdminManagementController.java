package com.electromart.controller.admin;

import com.electromart.entity.OrderStatus;
import com.electromart.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.ui.Model;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class AdminManagementController {
    private final OrderService orderService;

    @GetMapping("/admin/orders")
    public String orders(@RequestParam(required = false) String status,
                         @RequestParam(required = false) String q,
                         Model model) {
        OrderStatus selected = null;
        if (status != null && !status.isBlank()) {
            try { selected = OrderStatus.valueOf(status); }
            catch (IllegalArgumentException ignored) { selected = null; }
        }
        var counts = orderService.adminOrderCounts();
        Map<String, Long> statusCounts = new LinkedHashMap<>();
        counts.forEach((orderStatus, count) -> statusCounts.put(orderStatus.name(), count));
        model.addAttribute("orders", orderService.adminOrders(selected, q));
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("selectedStatus", selected == null ? "" : selected.name());
        model.addAttribute("searchQuery", q == null ? "" : q.trim());
        model.addAttribute("statusCounts", statusCounts);
        model.addAttribute("totalOrders", counts.values().stream().mapToLong(Long::longValue).sum());
        return "admin/orders";
    }

    @GetMapping("/admin/orders/{id}")
    public String order(@PathVariable Long id, Model model) {
        model.addAttribute("order", orderService.adminOrder(id));
        return "admin/order-detail";
    }

    @PostMapping("/admin/orders/{id}/status")
    public String updateOrderStatus(@PathVariable Long id,
                                    @RequestParam OrderStatus status,
                                    RedirectAttributes redirectAttributes) {
        try {
            orderService.updateAdminStatus(id, status);
            redirectAttributes.addFlashAttribute("success", "Đã cập nhật trạng thái đơn hàng.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/orders/" + id;
    }

    @GetMapping("/admin/settings")
    public String settings() {
        return "admin/settings"; // src/main/resources/templates/admin/settings.html
    }
}
