package com.electromart.dto;

import java.math.BigDecimal;
import java.util.List;

public record CartSummary(List<CartLine> lines, BigDecimal total, int itemCount) {
    public CartSummary {
        lines = List.copyOf(lines);
    }

    public List<CartLine> getLines() { return lines; }
    public BigDecimal getTotal() { return total; }
    public int getItemCount() { return itemCount; }
}
