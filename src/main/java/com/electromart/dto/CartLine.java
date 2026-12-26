package com.electromart.dto;

import java.math.BigDecimal;

public record CartLine(
        Long cartItemId,
        Long productId,
        String name,
        String brand,
        String imageUrl,
        BigDecimal unitPrice,
        int quantity,
        int availableStock,
        BigDecimal subtotal,
        boolean available
) {
    public Long getCartItemId() { return cartItemId; }
    public Long getProductId() { return productId; }
    public String getName() { return name; }
    public String getBrand() { return brand; }
    public String getImageUrl() { return imageUrl; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public int getQuantity() { return quantity; }
    public int getAvailableStock() { return availableStock; }
    public BigDecimal getSubtotal() { return subtotal; }
    public boolean isAvailable() { return available; }
}
