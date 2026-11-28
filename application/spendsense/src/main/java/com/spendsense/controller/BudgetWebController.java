package com.spendsense.controller;

import com.spendsense.dto.BudgetCategoryRequest;
import com.spendsense.dto.BudgetRequest;
import com.spendsense.dto.BudgetStatusResponse;
import com.spendsense.dto.CategoryResponse;
import com.spendsense.dto.UserResponse;
import com.spendsense.exception.BusinessRuleException;
import com.spendsense.entity.Budget;
import com.spendsense.entity.CategoryType;
import com.spendsense.security.SecurityUtils;
import com.spendsense.service.BudgetService;
import com.spendsense.service.CategoryService;
import com.spendsense.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/budgets")
public class BudgetWebController {

    private static final Logger log = LoggerFactory.getLogger(BudgetWebController.class);

    private final BudgetService budgetService;
    private final CategoryService categoryService;
    private final UserService userService;

    public BudgetWebController(BudgetService budgetService,
                               CategoryService categoryService,
                               UserService userService) {
        this.budgetService = budgetService;
        this.categoryService = categoryService;
        this.userService = userService;
    }

    @GetMapping
    public String listBudgets(Model model) {
        Long userId = SecurityUtils.getCurrentUserId();
        UserResponse user = userService.getUserById(userId);
        model.addAttribute("student", user);

        List<Budget> budgets = budgetService.getBudgetsByUserId(userId);
        List<BudgetStatusResponse> budgetStatuses = new ArrayList<>();
        for (Budget b : budgets) {
            budgetStatuses.add(budgetService.getBudgetStatus(userId, b.getId()));
        }
        model.addAttribute("budgets", budgetStatuses);

        // Expense categories for category limit allocations
        List<CategoryResponse> expenseCategories = categoryService.getCategoriesByUserIdAndType(userId, CategoryType.EXPENSE);
        model.addAttribute("expenseCategories", expenseCategories);

        if (!model.containsAttribute("budgetRequest")) {
            BudgetRequest br = new BudgetRequest();
            LocalDate now = LocalDate.now();
            br.setStartDate(now.withDayOfMonth(1));
            br.setEndDate(now.withDayOfMonth(now.lengthOfMonth()));
            model.addAttribute("budgetRequest", br);
        }

        if (!model.containsAttribute("budgetCategoryRequest")) {
            model.addAttribute("budgetCategoryRequest", new BudgetCategoryRequest());
        }

        return "budgets";
    }

    @PostMapping
    public String createBudget(
            @Valid @ModelAttribute("budgetRequest") BudgetRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        Long userId = SecurityUtils.getCurrentUserId();

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Validation error: please check budget name, limit, and dates.");
            return "redirect:/budgets";
        }

        try {
            budgetService.createBudget(userId, request);
            redirectAttributes.addFlashAttribute("successMessage", "Budget '" + request.getName() + "' created successfully!");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (Exception ex) {
            log.error("Unexpected budget creation error for user {}", userId, ex);
            redirectAttributes.addFlashAttribute("errorMessage", "Budget could not be saved. Please try again later.");
        }

        return "redirect:/budgets";
    }

    @PostMapping("/{budgetId}")
    public String updateBudget(@PathVariable Long budgetId,
            @Valid @ModelAttribute("budgetRequest") BudgetRequest request,
            BindingResult bindingResult, RedirectAttributes redirectAttributes) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please check the budget name, limit, and dates.");
            return "redirect:/budgets";
        }
        try {
            budgetService.updateBudget(userId, budgetId, request);
            redirectAttributes.addFlashAttribute("successMessage", "Budget updated successfully.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (Exception ex) {
            log.error("Unexpected budget update error for user {}", userId, ex);
            redirectAttributes.addFlashAttribute("errorMessage", "Budget could not be updated.");
        }
        return "redirect:/budgets";
    }

    @PostMapping("/{budgetId}/delete")
    public String deleteBudget(@PathVariable Long budgetId, RedirectAttributes redirectAttributes) {
        Long userId = SecurityUtils.getCurrentUserId();
        try {
            budgetService.deleteBudget(userId, budgetId);
            redirectAttributes.addFlashAttribute("successMessage", "Budget deleted. Transactions were kept.");
        } catch (Exception ex) {
            log.error("Unexpected budget deletion error for user {}", userId, ex);
            redirectAttributes.addFlashAttribute("errorMessage", "Budget could not be deleted.");
        }
        return "redirect:/budgets";
    }

    @PostMapping("/{budgetId}/categories")
    public String assignCategoryLimit(
            @PathVariable Long budgetId,
            @Valid @ModelAttribute("budgetCategoryRequest") BudgetCategoryRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        Long userId = SecurityUtils.getCurrentUserId();

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Validation error: category and positive spending limit are required.");
            return "redirect:/budgets";
        }

        try {
            budgetService.assignCategoryToBudget(userId, budgetId, request);
            redirectAttributes.addFlashAttribute("successMessage", "Category limit successfully assigned to budget!");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (Exception ex) {
            log.error("Unexpected budget category assignment error for user {}", userId, ex);
            redirectAttributes.addFlashAttribute("errorMessage", "Category limit could not be saved. Please try again later.");
        }

        return "redirect:/budgets";
    }
}

