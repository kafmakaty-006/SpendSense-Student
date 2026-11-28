package com.spendsense.controller;

import com.spendsense.dto.RegisterRequest;
import com.spendsense.entity.Currency;
import com.spendsense.exception.BusinessRuleException;
import com.spendsense.repository.CurrencyRepository;
import com.spendsense.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;

@Controller
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final UserService userService;
    private final CurrencyRepository currencyRepository;

    public AuthController(UserService userService, CurrencyRepository currencyRepository) {
        this.userService = userService;
        this.currencyRepository = currencyRepository;
    }

    @GetMapping("/login")
    public String login(
            @RequestParam(required = false) String error,
            @RequestParam(required = false) String logout,
            Model model) {
        if (error != null) {
            model.addAttribute("errorMessage", "Invalid email or password. Please try again.");
        }
        if (logout != null) {
            model.addAttribute("successMessage", "You have been logged out successfully.");
        }
        return "login";
    }

    @GetMapping("/register")
    public String showRegistrationForm(Model model) {
        if (!model.containsAttribute("registerRequest")) {
            model.addAttribute("registerRequest", new RegisterRequest());
        }
        List<Currency> activeCurrencies = currencyRepository.findByIsActiveTrue();
        model.addAttribute("currencies", activeCurrencies);
        return "register";
    }

    @PostMapping("/register")
    public String processRegistration(
            @Valid @ModelAttribute("registerRequest") RegisterRequest request,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("currencies", currencyRepository.findByIsActiveTrue());
            return "register";
        }

        try {
            userService.registerStudent(request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Registration successful! You can now log in with your credentials.");
            return "redirect:/login";
        } catch (BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("currencies", currencyRepository.findByIsActiveTrue());
            return "register";
        } catch (Exception ex) {
            log.error("Unexpected registration error", ex);
            model.addAttribute("errorMessage", "Registration could not be completed. Please try again later.");
            model.addAttribute("currencies", currencyRepository.findByIsActiveTrue());
            return "register";
        }
    }
}

