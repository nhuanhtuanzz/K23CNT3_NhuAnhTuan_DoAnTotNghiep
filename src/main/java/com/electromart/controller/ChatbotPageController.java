package com.electromart.controller;

import com.electromart.repository.DanhMucRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ChatbotPageController {

    private final DanhMucRepository danhMucRepository;

    public ChatbotPageController(DanhMucRepository danhMucRepository) {
        this.danhMucRepository = danhMucRepository;
    }

    @GetMapping("/chat")
    public String chatPage(Model model) {
        model.addAttribute("categories", danhMucRepository.findAll(Sort.by("tenDanhMuc")));
        return "storefront/chatbot";
    }
}
