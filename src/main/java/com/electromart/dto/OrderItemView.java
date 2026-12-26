package com.electromart.dto;

import java.math.BigDecimal;

public record OrderItemView(Long productId, String productName, String imageUrl, int quantity,
                            BigDecimal unitPrice, BigDecimal subtotal) { }
