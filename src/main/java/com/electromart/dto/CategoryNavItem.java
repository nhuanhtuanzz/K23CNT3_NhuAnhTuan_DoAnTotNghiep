package com.electromart.dto;

import java.util.List;

public record CategoryNavItem(Long id, String name, List<String> brands) { }
