package com.electromart.dto;

import java.math.BigDecimal;
import java.util.List;

public record OrderView(Long id, String orderDate, BigDecimal totalAmount, String status,
                        String statusLabel, String recipientName, String recipientPhone,
                        String shippingAddress, String note, String customerName,
                        String customerEmail, List<OrderItemView> items,
                        String paymentMethod, String paymentStatusLabel,
                        boolean canRetryVnpayPayment, boolean paymentWasSuccessful) { }
