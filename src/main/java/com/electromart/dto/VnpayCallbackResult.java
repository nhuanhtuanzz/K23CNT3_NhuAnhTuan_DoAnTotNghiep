package com.electromart.dto;

public record VnpayCallbackResult(Long orderId, boolean valid, boolean successful,
                                  String responseCode, String message) {
}
