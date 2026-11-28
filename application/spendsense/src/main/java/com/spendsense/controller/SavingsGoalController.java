package com.spendsense.controller;

import com.spendsense.dto.SavingsGoalRequest;
import com.spendsense.security.SecurityUtils;
import com.spendsense.service.SavingsGoalService;
import com.spendsense.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import org.springframework.validation.BindingResult;

@Controller
@RequestMapping("/goals")
public class SavingsGoalController {
    private final SavingsGoalService goalService;
    private final UserService userService;
    public SavingsGoalController(SavingsGoalService goalService, UserService userService) {
        this.goalService = goalService; this.userService = userService;
    }
    @GetMapping
    public String goals(Model model) {
        Long userId = SecurityUtils.getCurrentUserId();
        model.addAttribute("student", userService.getUserById(userId));
        model.addAttribute("goals", goalService.getGoals(userId));
        return "goals";
    }
    @PostMapping("/create")
    public String create(@ModelAttribute SavingsGoalRequest request, BindingResult binding, RedirectAttributes flash) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (binding.hasErrors()) { flash.addFlashAttribute("errorMessage", "Enter a valid goal amount and target date."); return "redirect:/goals"; }
        try { goalService.create(userId, request); flash.addFlashAttribute("successMessage", "Savings goal created."); }
        catch (RuntimeException ex) { flash.addFlashAttribute("errorMessage", safeMessage(ex)); }
        return "redirect:/goals";
    }
    @PostMapping("/{id}/edit")
    public String edit(@PathVariable Long id, @ModelAttribute SavingsGoalRequest request, BindingResult binding, RedirectAttributes flash) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (binding.hasErrors()) { flash.addFlashAttribute("errorMessage", "Enter a valid goal amount and target date."); return "redirect:/goals"; }
        try { goalService.update(userId, id, request); flash.addFlashAttribute("successMessage", "Savings goal updated."); }
        catch (RuntimeException ex) { flash.addFlashAttribute("errorMessage", safeMessage(ex)); }
        return "redirect:/goals";
    }
    @PostMapping("/{id}/contributions")
    public String contribute(@PathVariable Long id, @RequestParam(required = false) String amount, RedirectAttributes flash) {
        Long userId = SecurityUtils.getCurrentUserId();
        try {
            if (amount == null || amount.isBlank()) throw new com.spendsense.exception.BusinessRuleException("Contribution amount is required.");
            goalService.contribute(userId, id, new BigDecimal(amount.trim()));
            flash.addFlashAttribute("successMessage", "Contribution recorded.");
        }
        catch (NumberFormatException ex) { flash.addFlashAttribute("errorMessage", "Enter a valid contribution amount."); }
        catch (RuntimeException ex) { flash.addFlashAttribute("errorMessage", safeMessage(ex)); }
        return "redirect:/goals";
    }
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes flash) {
        Long userId = SecurityUtils.getCurrentUserId();
        try { goalService.delete(userId, id); flash.addFlashAttribute("successMessage", "Savings goal deleted."); }
        catch (RuntimeException ex) { flash.addFlashAttribute("errorMessage", safeMessage(ex)); }
        return "redirect:/goals";
    }
    private String safeMessage(RuntimeException ex) {
        if (ex instanceof com.spendsense.exception.BusinessRuleException || ex instanceof com.spendsense.exception.ResourceNotFoundException)
            return ex.getMessage();
        return "The savings goal could not be saved. Please try again.";
    }
}
