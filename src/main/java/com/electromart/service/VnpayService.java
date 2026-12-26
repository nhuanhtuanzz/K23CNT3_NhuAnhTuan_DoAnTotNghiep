package com.electromart.service;

import com.electromart.config.VnpayProperties;
import com.electromart.dto.VnpayCallbackResult;
import com.electromart.entity.PaymentStatus;
import com.electromart.entity.ThanhToan;
import com.electromart.repository.ThanhToanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

@Service
@RequiredArgsConstructor
public class VnpayService {
    private static final DateTimeFormatter VNPAY_DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final ZoneId VNPAY_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final VnpayProperties properties;
    private final ThanhToanRepository thanhToanRepository;

    public boolean isConfigured() {
        return properties.isConfigured();
    }

    @Transactional(readOnly = true)
    public String createPaymentUrlForOrder(Long orderId, String email, String clientIp) {
        ThanhToan payment = thanhToanRepository.findFirstByOrder_IdOrderByCreatedAtDescIdDesc(orderId)
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy khoản thanh toán của đơn hàng."));
        return createPaymentUrl(payment, email, clientIp);
    }

    @Transactional(readOnly = true)
    public String createPaymentUrlForPayment(Long paymentId, String email, String clientIp) {
        ThanhToan payment = thanhToanRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy khoản thanh toán."));
        return createPaymentUrl(payment, email, clientIp);
    }

    private String createPaymentUrl(ThanhToan payment, String email, String clientIp) {
        requireConfigured();
        if (!payment.getOrder().getUser().getEmail().equalsIgnoreCase(email))
            throw new IllegalArgumentException("Không tìm thấy đơn hàng.");
        if (!"VNPAY".equals(payment.getPhuongThuc().getMaPhuongThuc())
                || payment.getStatus() != PaymentStatus.PENDING)
            throw new IllegalStateException("Khoản thanh toán này không còn chờ thanh toán VNPay.");

        LocalDateTime now = LocalDateTime.now(VNPAY_ZONE);
        TreeMap<String, String> parameters = new TreeMap<>();
        parameters.put("vnp_Version", "2.1.0");
        parameters.put("vnp_Command", "pay");
        parameters.put("vnp_TmnCode", properties.getTmnCode().trim());
        parameters.put("vnp_Amount", payment.getAmount().movePointRight(2).longValueExact() + "");
        parameters.put("vnp_CurrCode", "VND");
        parameters.put("vnp_TxnRef", payment.getId().toString());
        parameters.put("vnp_OrderInfo", "Thanh toan don hang " + payment.getOrder().getId());
        parameters.put("vnp_OrderType", "other");
        parameters.put("vnp_Locale", "vn");
        parameters.put("vnp_ReturnUrl", properties.getReturnUrl().trim());
        parameters.put("vnp_IpAddr", normalizeIp(clientIp));
        parameters.put("vnp_CreateDate", now.format(VNPAY_DATE));
        parameters.put("vnp_ExpireDate", now.plusMinutes(15).format(VNPAY_DATE));

        String signedData = buildQuery(parameters);
        parameters.put("vnp_SecureHash", hmacSha512(properties.getHashSecret().trim(), signedData));
        return properties.getPaymentUrl().trim() + "?" + buildQuery(parameters);
    }

    @Transactional
    public VnpayCallbackResult processCallback(Map<String, String> parameters) {
        if (!properties.isConfigured()) return result(null, false, false, "99", "VNPay chưa được cấu hình.");
        String receivedHash = parameters.get("vnp_SecureHash");
        if (receivedHash == null || !MessageDigest.isEqual(
                receivedHash.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII),
                hmacSha512(properties.getHashSecret().trim(), buildQuery(signedParameters(parameters)))
                        .getBytes(StandardCharsets.US_ASCII)))
            return result(null, false, false, "97", "Sai chữ ký giao dịch.");
        if (!properties.getTmnCode().trim().equals(parameters.get("vnp_TmnCode")))
            return result(null, false, false, "97", "Mã website không hợp lệ.");

        Long paymentId;
        try {
            paymentId = Long.parseLong(parameters.get("vnp_TxnRef"));
        } catch (RuntimeException e) {
            return result(null, false, false, "01", "Không tìm thấy giao dịch.");
        }

        ThanhToan payment = thanhToanRepository.findByIdForUpdate(paymentId).orElse(null);
        if (payment == null || !"VNPAY".equals(payment.getPhuongThuc().getMaPhuongThuc()))
            return result(null, false, false, "01", "Không tìm thấy giao dịch.");
        Long orderId = payment.getOrder().getId();

        try {
            long callbackAmount = Long.parseLong(parameters.get("vnp_Amount"));
            long expectedAmount = payment.getAmount().movePointRight(2).longValueExact();
            if (callbackAmount != expectedAmount)
                return result(orderId, false, false, "04", "Số tiền giao dịch không khớp.");
        } catch (RuntimeException e) {
            return result(orderId, false, false, "04", "Số tiền giao dịch không hợp lệ.");
        }

        String responseCode = parameters.get("vnp_ResponseCode");
        String transactionStatus = parameters.get("vnp_TransactionStatus");
        if (responseCode == null || transactionStatus == null)
            return result(orderId, false, false, "99", "Thiếu kết quả giao dịch.");

        if (payment.getStatus() == PaymentStatus.SUCCESS || payment.getStatus() == PaymentStatus.REFUNDED)
            return result(orderId, true, payment.getStatus() == PaymentStatus.SUCCESS, "02", "Giao dịch đã được ghi nhận.");

        boolean successful = "00".equals(responseCode) && "00".equals(transactionStatus);
        payment.setTransactionCode(parameters.getOrDefault("vnp_TransactionNo", ""));
        if (successful) {
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setPaidAt(LocalDateTime.now(VNPAY_ZONE));
            return result(orderId, true, true, "00", "Thanh toán thành công.");
        }

        if (payment.getStatus() == PaymentStatus.PENDING) payment.setStatus(PaymentStatus.FAILED);
        return result(orderId, true, false, "00", "Giao dịch chưa thành công.");
    }

    private void requireConfigured() {
        if (!properties.isConfigured())
            throw new IllegalStateException("VNPay chưa được cấu hình. Hãy đặt VNPAY_TMN_CODE và VNPAY_HASH_SECRET trước khi thanh toán.");
    }

    private VnpayCallbackResult result(Long orderId, boolean valid, boolean successful,
                                        String responseCode, String message) {
        return new VnpayCallbackResult(orderId, valid, successful, responseCode, message);
    }

    private TreeMap<String, String> signedParameters(Map<String, String> parameters) {
        TreeMap<String, String> sorted = new TreeMap<>();
        parameters.forEach((key, value) -> {
            if (key.startsWith("vnp_") && !key.equals("vnp_SecureHash") && !key.equals("vnp_SecureHashType"))
                sorted.put(key, value);
        });
        return sorted;
    }

    private String buildQuery(Map<String, String> parameters) {
        return parameters.entrySet().stream()
                .map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                .reduce((left, right) -> left + "&" + right).orElse("");
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private String hmacSha512(String secret, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            byte[] digest = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte value : digest) hex.append(String.format("%02x", value));
            return hex.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Không thể ký dữ liệu thanh toán VNPay.", e);
        }
    }

    private String normalizeIp(String ip) {
        if (ip == null || ip.isBlank() || "0:0:0:0:0:0:0:1".equals(ip)) return "127.0.0.1";
        return ip.length() <= 45 ? ip : ip.substring(0, 45);
    }
}
