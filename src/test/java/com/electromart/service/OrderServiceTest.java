package com.electromart.service;

import com.electromart.entity.ChiTietDonHang;
import com.electromart.entity.DonHang;
import com.electromart.entity.OrderStatus;
import com.electromart.entity.PaymentStatus;
import com.electromart.entity.PhuongThucThanhToan;
import com.electromart.entity.SanPham;
import com.electromart.entity.ThanhToan;
import com.electromart.entity.User;
import com.electromart.repository.ChiTietDonHangRepository;
import com.electromart.repository.DonHangRepository;
import com.electromart.repository.SanPhamRepository;
import com.electromart.repository.ThanhToanRepository;
import com.electromart.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    @Mock private DonHangRepository donHangRepository;
    @Mock private ChiTietDonHangRepository chiTietDonHangRepository;
    @Mock private UserRepository userRepository;
    @Mock private SanPhamRepository sanPhamRepository;
    @Mock private ThanhToanRepository thanhToanRepository;
    @InjectMocks private OrderService orderService;

    private User user;
    private DonHang order;
    private SanPham product;
    private ChiTietDonHang line;
    private ThanhToan payment;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(7L);
        user.setEmail("buyer@example.com");

        order = new DonHang();
        order.setId(42L);
        order.setUser(user);
        order.setStatus(OrderStatus.PENDING);

        product = new SanPham();
        product.setId(12L);
        product.setSoLuongKho(6);

        line = new ChiTietDonHang();
        line.setProduct(product);
        line.setQuantity(2);

        PhuongThucThanhToan cod = new PhuongThucThanhToan();
        cod.setMaPhuongThuc("COD");
        cod.setTenPhuongThuc("Thanh toán khi nhận hàng");

        payment = new ThanhToan();
        payment.setOrder(order);
        payment.setPhuongThuc(cod);
        payment.setAmount(new java.math.BigDecimal("250000.00"));
        payment.setStatus(PaymentStatus.PENDING);

        lenient().when(userRepository.findByEmail("buyer@example.com")).thenReturn(Optional.of(user));
        lenient().when(donHangRepository.findByIdForUpdate(42L)).thenReturn(Optional.of(order));
        lenient().when(thanhToanRepository.findFirstByOrder_IdOrderByCreatedAtDescIdDesc(42L)).thenReturn(Optional.of(payment));
    }

    @Test
    void cancellingPendingOrderRestoresStockOnlyOnce() {
        when(chiTietDonHangRepository.findByOrder_IdOrderByIdAsc(42L)).thenReturn(List.of(line));
        when(sanPhamRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(product));

        orderService.cancelCustomerOrder("buyer@example.com", 42L);

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        assertEquals(PaymentStatus.FAILED, payment.getStatus());
        assertEquals(8, product.getSoLuongKho());
        assertThrows(IllegalArgumentException.class,
                () -> orderService.cancelCustomerOrder("buyer@example.com", 42L));
        verify(chiTietDonHangRepository, times(1)).findByOrder_IdOrderByIdAsc(42L);
    }

    @Test
    void customerCannotCancelAnotherCustomersOrder() {
        User otherUser = new User();
        otherUser.setId(8L);
        when(userRepository.findByEmail("buyer@example.com")).thenReturn(Optional.of(otherUser));

        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> orderService.cancelCustomerOrder("buyer@example.com", 42L));
        verify(chiTietDonHangRepository, never()).findByOrder_IdOrderByIdAsc(anyLong());
        assertEquals(6, product.getSoLuongKho());
    }

    @Test
    void adminCannotSkipOrderProgressStates() {
        assertThrows(IllegalArgumentException.class,
                () -> orderService.updateAdminStatus(42L, OrderStatus.COMPLETED));
        assertEquals(OrderStatus.PENDING, order.getStatus());
        verify(chiTietDonHangRepository, never()).findByOrder_IdOrderByIdAsc(anyLong());
    }

    @Test
    void completingDeliveryMarksCashOnDeliveryAsCollected() {
        order.setStatus(OrderStatus.SHIPPING);

        orderService.updateAdminStatus(42L, OrderStatus.COMPLETED);

        assertEquals(OrderStatus.COMPLETED, order.getStatus());
        assertEquals(PaymentStatus.SUCCESS, payment.getStatus());
        assertNotNull(payment.getPaidAt());
    }

    @Test
    void paidOrderCannotBeCancelledWithoutRefund() {
        payment.setStatus(PaymentStatus.SUCCESS);

        assertThrows(IllegalArgumentException.class,
                () -> orderService.cancelCustomerOrder("buyer@example.com", 42L));
        assertEquals(OrderStatus.PENDING, order.getStatus());
        assertEquals(6, product.getSoLuongKho());
        verify(chiTietDonHangRepository, never()).findByOrder_IdOrderByIdAsc(anyLong());
    }

    @Test
    void unpaidVnpayPendingOrderAllowsResumingPayment() {
        PhuongThucThanhToan vnpay = new PhuongThucThanhToan();
        vnpay.setMaPhuongThuc("VNPAY");
        vnpay.setTenPhuongThuc("VNPay");
        payment.setPhuongThuc(vnpay);
        payment.setStatus(PaymentStatus.PENDING);
        order.setOrderDate(java.time.LocalDateTime.now());
        when(donHangRepository.findByIdAndUser_Id(42L, 7L)).thenReturn(Optional.of(order));
        when(chiTietDonHangRepository.findByOrder_IdOrderByIdAsc(42L)).thenReturn(List.of(line));

        var view = orderService.customerOrder("buyer@example.com", 42L);

        assertTrue(view.canRetryVnpayPayment());
        assertFalse(view.paymentWasSuccessful());
        assertEquals("Chưa thanh toán (VNPay)", view.paymentStatusLabel());
    }

    @Test
    void orderWithEarlierSuccessfulVnpayTransactionCannotRetry() {
        PhuongThucThanhToan vnpay = new PhuongThucThanhToan();
        vnpay.setMaPhuongThuc("VNPAY");
        vnpay.setTenPhuongThuc("VNPay");
        payment.setPhuongThuc(vnpay);
        payment.setStatus(PaymentStatus.PENDING);
        order.setOrderDate(java.time.LocalDateTime.now());
        when(donHangRepository.findByIdAndUser_Id(42L, 7L)).thenReturn(Optional.of(order));
        when(chiTietDonHangRepository.findByOrder_IdOrderByIdAsc(42L)).thenReturn(List.of(line));
        when(thanhToanRepository.existsByOrder_IdAndStatus(42L, PaymentStatus.SUCCESS)).thenReturn(true);

        var view = orderService.customerOrder("buyer@example.com", 42L);

        assertFalse(view.canRetryVnpayPayment());
        assertTrue(view.paymentWasSuccessful());
    }
}
