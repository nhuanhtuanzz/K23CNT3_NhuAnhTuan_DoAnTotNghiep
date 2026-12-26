// src/main/java/com/electromart/controller/admin/AdminUserController.java
package com.electromart.controller.admin;

import com.electromart.entity.User;
import com.electromart.service.admin.UserAdminService;
import com.electromart.entity.Role;
import com.electromart.repository.RoleRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final UserAdminService userAdminService;
    private final RoleRepository roleRepository;

    @ModelAttribute("allRoles")
    public java.util.List<Role> populateRoles() {
        return roleRepository.findAll();
    }

    @GetMapping
    public String list(Pageable pageable, Model model) {
        model.addAttribute("page", userAdminService.findAll(pageable));
        return "admin/users";
    }

    @GetMapping("/{id}")
    public String edit(@PathVariable Long id, Model model) {
        model.addAttribute("user", userAdminService.findById(id));
        return "admin/user-form";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("user", new User());
        return "admin/user-form";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("user") User user,
                       BindingResult result,
                       Model model) {
        if (result.hasErrors()) {
            return "admin/user-form";
        }
        userAdminService.save(user);
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        userAdminService.delete(id);
        return "redirect:/admin/users";
    }
}