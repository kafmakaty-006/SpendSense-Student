package com.spendsense.controller;

import com.spendsense.dto.UserResponse;
import com.spendsense.dto.ProfileUpdateRequest;
import com.spendsense.entity.Currency;
import com.spendsense.exception.BusinessRuleException;
import com.spendsense.repository.CurrencyRepository;
import com.spendsense.repository.TransactionRepository;
import com.spendsense.security.SecurityUtils;
import com.spendsense.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.spendsense.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.validation.BindingResult;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;

@Controller
@RequestMapping("/profile")
public class ProfileController {

    private static final Logger log = LoggerFactory.getLogger(ProfileController.class);

    private final UserService userService;
    private final CurrencyRepository currencyRepository;
    private final TransactionRepository transactionRepository;

    public ProfileController(UserService userService,
                             CurrencyRepository currencyRepository,
                             TransactionRepository transactionRepository) {
        this.userService = userService;
        this.currencyRepository = currencyRepository;
        this.transactionRepository = transactionRepository;
    }

    @GetMapping
    public String showProfile(Model model) {
        Long userId = SecurityUtils.getCurrentUserId();
        populateProfileModel(userId, model);
        return "profile";
    }

    @PostMapping("/details")
    public String updateDetails(@Valid @org.springframework.web.bind.annotation.ModelAttribute("profileRequest") ProfileUpdateRequest request,
                                BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (bindingResult.hasErrors()) {
            populateProfileModel(userId, model);
            model.addAttribute("profileRequest", request);
            return "profile";
        }
        try {
            UserResponse updated = userService.updateProfile(userId, request);
            Authentication current = SecurityContextHolder.getContext().getAuthentication();
            if (current != null && current.getPrincipal() instanceof CustomUserDetails previous) {
                CustomUserDetails refreshed = new CustomUserDetails(userId, updated.getFullName(), updated.getEmail(),
                        previous.getPassword(), updated.getCurrencyCode(), updated.getCurrencySymbol());
                SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                        refreshed, current.getCredentials(), refreshed.getAuthorities()));
            }
            redirectAttributes.addFlashAttribute("successMessage", "Profile information updated.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", "An account already uses that email address.");
        }
        return "redirect:/profile";
    }

    @PostMapping("/password")
    public String changePassword(@org.springframework.web.bind.annotation.RequestParam String currentPassword,
                                 @org.springframework.web.bind.annotation.RequestParam String newPassword,
                                 @org.springframework.web.bind.annotation.RequestParam String confirmPassword,
                                 RedirectAttributes redirectAttributes) {
        Long userId = SecurityUtils.getCurrentUserId();
        try {
            String newHash = userService.changePassword(userId, currentPassword, newPassword, confirmPassword);
            Authentication current = SecurityContextHolder.getContext().getAuthentication();
            if (current != null && current.getPrincipal() instanceof CustomUserDetails previous) {
                CustomUserDetails refreshed = new CustomUserDetails(userId, previous.getFullName(), previous.getUsername(),
                        newHash, previous.getCurrencyCode(), previous.getCurrencySymbol());
                SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                        refreshed, current.getCredentials(), refreshed.getAuthorities()));
            }
            redirectAttributes.addFlashAttribute("successMessage", "Password changed successfully.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (Exception ex) {
            log.error("Unexpected password update error for user {}", userId, ex);
            redirectAttributes.addFlashAttribute("errorMessage", "Password could not be changed. Please try again later.");
        }
        return "redirect:/profile";
    }

    @PostMapping("/currency")
    public String updateCurrency(
            @RequestParam String currencyCode,
            RedirectAttributes redirectAttributes) {

        Long userId = SecurityUtils.getCurrentUserId();
        try {
            userService.updateCurrency(userId, currencyCode);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Preferred currency updated to " + currencyCode.toUpperCase() + " successfully!");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (Exception ex) {
            log.error("Unexpected currency update error for user {}", userId, ex);
            redirectAttributes.addFlashAttribute("errorMessage", "Currency could not be updated. Please try again later.");
        }
        return "redirect:/profile";
    }

    private void populateProfileModel(Long userId, Model model) {
        UserResponse user = userService.getUserById(userId);
        model.addAttribute("student", user);
        model.addAttribute("hasTransactions", transactionRepository.existsByUserId(userId));
        model.addAttribute("transactionCount", transactionRepository.countByUserId(userId));
        List<Currency> currencies = currencyRepository.findByIsActiveTrue();
        model.addAttribute("currencies", currencies);
        model.addAttribute("profileRequest", new ProfileUpdateRequest(user.getFullName(), user.getEmail()));
    }
}

