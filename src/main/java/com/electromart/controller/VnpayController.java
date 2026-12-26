package com.electromart.controller;

import com.electromart.dto.VnpayCallbackResult;
import com.electromart.service.VnpayService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class VnpayController {
    private final VnpayService vnpayService;

    @GetMapping("/payment/vnpay/return")
    public String paymentReturn(HttpServletRequest request, RedirectAttributes redirectAttributes) {
        VnpayCallbackResult result = vnpayService.processCallback(readParameters(request));
        if (!result.valid()) {
            redirectAttributes.addFlashAttribute("error", "Không xác minh được kết quả VNPay. Hãy kiểm tra trạng thái trong đơn hàng.");
            return "redirect:/customer/orders";
        }
        if (result.orderId() == null) return "redirect:/customer/orders";
        if (result.successful())
            redirectAttributes.addFlashAttribute("success", "VNPay đã xác nhận thanh toán cho đơn hàng #" + result.orderId() + ".");
        else
            redirectAttributes.addFlashAttribute("error", "Thanh toán VNPay chưa thành công. Bạn có thể thử lại hoặc hủy đơn hàng.");
        return "redirect:/customer/orders/" + result.orderId();
    }

    @GetMapping("/payment/vnpay/ipn")
    @ResponseBody
    public Map<String, String> paymentIpn(HttpServletRequest request) {
        VnpayCallbackResult result;
        try {
            result = vnpayService.processCallback(readParameters(request));
        } catch (RuntimeException e) {
            return Map.of("RspCode", "99", "Message", "Internal error");
        }
        Map<String, String> response = new LinkedHashMap<>();
        response.put("RspCode", result.responseCode());
        response.put("Message", result.message());
        return response;
    }

    private Map<String, String> readParameters(HttpServletRequest request) {
        Map<String, String> parameters = new LinkedHashMap<>();
        request.getParameterMap().forEach((key, values) -> {
            if (values != null && values.length > 0) parameters.put(key, values[0]);
        });
        return parameters;
    }
}
