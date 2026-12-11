package com.example.court.web;

import com.example.court.exception.EmailAlreadyExistsException;
import com.example.court.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequiredArgsConstructor
public class RegistrationController {
    private final UserService users;

    @GetMapping("/register")
    public String form() { return "register"; }

    @PostMapping("/register")
    public String register(@RequestParam String email, @RequestParam String password,
                           @RequestParam String confirmPassword, Model model) {
        model.addAttribute("email", email);
        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "Пароли не совпадают");
            return "register";
        }
        try {
            users.register(email, password);
        } catch (IllegalArgumentException | EmailAlreadyExistsException e) {
            model.addAttribute("error", e.getMessage());
            return "register";
        }
        return "redirect:/login?registered";
    }
}
