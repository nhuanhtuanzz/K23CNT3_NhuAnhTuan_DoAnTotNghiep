package com.electromart.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CheckoutForm {
    @NotBlank(message = "Vui lòng nhập tên người nhận.")
    @Size(max = 100, message = "Tên người nhận tối đa 100 ký tự.")
    private String recipientName;

    @NotBlank(message = "Vui lòng nhập số điện thoại.")
    @Pattern(regexp = "[0-9+() .-]{9,20}", message = "Số điện thoại chưa đúng định dạng.")
    private String recipientPhone;

    @NotBlank(message = "Vui lòng nhập địa chỉ giao hàng.")
    @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự.")
    private String shippingAddress;

    @Size(max = 500, message = "Ghi chú tối đa 500 ký tự.")
    private String note;

    @NotBlank(message = "Vui lòng chọn phương thức thanh toán.")
    @Pattern(regexp = "COD|VNPAY", message = "Phương thức thanh toán không hợp lệ.")
    private String paymentMethod = "COD";

    public String getRecipientName() { return recipientName; }
    public void setRecipientName(String recipientName) { this.recipientName = recipientName; }
    public String getRecipientPhone() { return recipientPhone; }
    public void setRecipientPhone(String recipientPhone) { this.recipientPhone = recipientPhone; }
    public String getShippingAddress() { return shippingAddress; }
    public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
}
