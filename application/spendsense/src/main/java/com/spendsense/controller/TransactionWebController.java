package com.spendsense.controller;

import com.spendsense.dto.CategoryResponse;
import com.spendsense.dto.TransactionRequest;
import com.spendsense.dto.TransactionResponse;
import com.spendsense.dto.UserResponse;
import com.spendsense.exception.BusinessRuleException;
import com.spendsense.exception.ResourceNotFoundException;
import com.spendsense.security.SecurityUtils;
import com.spendsense.service.CategoryService;
import com.spendsense.service.TransactionService;
import com.spendsense.service.UserService;
import com.spendsense.service.BudgetService;
import com.spendsense.service.RecommendationService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/transactions")
public class TransactionWebController {

    private static final Logger log = LoggerFactory.getLogger(TransactionWebController.class);

    private final TransactionService transactionService;
    private final CategoryService categoryService;
    private final UserService userService;
    private BudgetService budgetService;
    private RecommendationService recommendationService;

    public TransactionWebController(TransactionService transactionService,
                                    CategoryService categoryService,
                                    UserService userService) {
        this.transactionService = transactionService;
        this.categoryService = categoryService;
        this.userService = userService;
    }

    @Autowired
    public void setBudgetNotificationServices(BudgetService budgetService, RecommendationService recommendationService) {
        this.budgetService = budgetService;
        this.recommendationService = recommendationService;
    }

    @GetMapping
    public String listTransactions(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String search,
            Model model) {

        Long userId = SecurityUtils.getCurrentUserId();
        UserResponse user = userService.getUserById(userId);
        model.addAttribute("student", user);

        List<CategoryResponse> categories = categoryService.getCategoriesByUserId(userId);
        model.addAttribute("categories", categories);

        List<TransactionResponse> transactions = transactionService.searchTransactions(userId, categoryId, startDate, endDate, search);
        model.addAttribute("transactions", transactions);

        // Prepopulate form model
        if (!model.containsAttribute("transactionRequest")) {
            TransactionRequest req = new TransactionRequest();
            req.setTransactionDate(LocalDate.now());
            model.addAttribute("transactionRequest", req);
        }

        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("search", search);
        model.addAttribute("editTransactionId", null);

        return "transactions";
    }

    @GetMapping("/{transactionId}/edit")
    public String editTransaction(@PathVariable Long transactionId, Model model) {
        Long userId = SecurityUtils.getCurrentUserId();
        UserResponse user = userService.getUserById(userId);
        TransactionResponse transaction = transactionService.getTransactionById(userId, transactionId);
        model.addAttribute("student", user);
        model.addAttribute("categories", categoryService.getCategoriesByUserId(userId));
        model.addAttribute("transactions", transactionService.getTransactionsByUserId(userId));
        if (!model.containsAttribute("transactionRequest")) {
            model.addAttribute("transactionRequest", new TransactionRequest(transaction.getCategoryId(), transaction.getAmount(),
                    transaction.getDescription(), transaction.getTransactionDate()));
        }
        model.addAttribute("editTransactionId", transactionId);
        model.addAttribute("selectedCategoryId", null);
        model.addAttribute("startDate", null);
        model.addAttribute("endDate", null);
        model.addAttribute("search", null);
        return "transactions";
    }

    @PostMapping
    public String recordTransaction(
            @Valid @ModelAttribute("transactionRequest") TransactionRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        Long userId = SecurityUtils.getCurrentUserId();

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Validation error: please fill all required fields correctly.");
            return "redirect:/transactions";
        }

        try {
            transactionService.recordTransaction(userId, request);
            redirectAttributes.addFlashAttribute("successMessage", "Transaction recorded successfully!");
            addBudgetAlertMessage(userId, redirectAttributes);
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (Exception ex) {
            log.error("Unexpected transaction recording error for user {}", userId, ex);
            redirectAttributes.addFlashAttribute("errorMessage", "Transaction could not be saved. Please try again later.");
        }

        return "redirect:/transactions";
    }

    @PostMapping("/{transactionId}")
    public String updateTransaction(@PathVariable Long transactionId,
            @Valid @ModelAttribute("transactionRequest") TransactionRequest request,
            BindingResult bindingResult, RedirectAttributes redirectAttributes) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Some transaction details are invalid. Check the date, category, and amount, then try again.");
            redirectAttributes.addFlashAttribute("transactionRequest", request);
            return "redirect:/transactions/" + transactionId + "/edit";
        }
        try {
            transactionService.updateTransaction(userId, transactionId, request);
            redirectAttributes.addFlashAttribute("successMessage", "Transaction updated successfully.");
            addBudgetAlertMessage(userId, redirectAttributes);
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            redirectAttributes.addFlashAttribute("transactionRequest", request);
            return "redirect:/transactions/" + transactionId + "/edit";
        } catch (ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", "That transaction could not be found or updated.");
            return "redirect:/transactions";
        } catch (Exception ex) {
            log.error("Unexpected transaction update error for user {}", userId, ex);
            redirectAttributes.addFlashAttribute("errorMessage", "Transaction could not be saved. Your changes are still shown so you can try again.");
            redirectAttributes.addFlashAttribute("transactionRequest", request);
            return "redirect:/transactions/" + transactionId + "/edit";
        }
        return "redirect:/transactions";
    }

    @PostMapping("/{transactionId}/delete")
    public String deleteTransaction(@PathVariable Long transactionId, RedirectAttributes redirectAttributes) {
        Long userId = SecurityUtils.getCurrentUserId();
        try {
            transactionService.deleteTransaction(userId, transactionId);
            redirectAttributes.addFlashAttribute("successMessage", "Transaction deleted successfully.");
        } catch (Exception ex) {
            log.error("Unexpected transaction deletion error for user {}", userId, ex);
            redirectAttributes.addFlashAttribute("errorMessage", "Transaction could not be deleted.");
        }
        return "redirect:/transactions";
    }

    private void addBudgetAlertMessage(Long userId, RedirectAttributes redirectAttributes) {
        if (budgetService == null || recommendationService == null) return;
        try {
            LocalDate today = LocalDate.now();
            int newAlerts = budgetService.getBudgetsByUserId(userId).stream()
                    .filter(budget -> !today.isBefore(budget.getStartDate()) && !today.isAfter(budget.getEndDate()))
                    .mapToInt(budget -> recommendationService.generateBudgetRecommendations(userId, budget.getId()).size())
                    .sum();
            if (newAlerts > 0) {
                redirectAttributes.addFlashAttribute("infoMessage",
                        newAlerts + " new budget alert(s) added to your dashboard and Insights.");
            }
        } catch (Exception ex) {
            // A notification scan must not turn a successfully saved transaction into an error response.
            log.error("Budget alert scan failed after a transaction change for user {}", userId, ex);
        }
    }
}

