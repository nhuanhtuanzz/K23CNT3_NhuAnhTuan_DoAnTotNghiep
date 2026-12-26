package com.electromart;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PasswordGenerator {

    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        System.out.println("admin123: " + encoder.encode("admin123"));
        System.out.println("12345678: " + encoder.encode("12345678"));
    }
}