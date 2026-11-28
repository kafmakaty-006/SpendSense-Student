package com.spendsense.controller;

import com.spendsense.dto.BudgetStatusResponse;
import com.spendsense.dto.FinancialSummaryResponse;
import com.spendsense.dto.RecommendationResponse;
import com.spendsense.dto.TransactionResponse;
import com.spendsense.dto.UserResponse;
import com.spendsense.entity.Budget;
import com.spendsense.entity.CategoryType;
import com.spendsense.security.SecurityUtils;
import com.spendsense.service.BudgetService;
import com.spendsense.service.RecommendationService;
import com.spendsense.service.TransactionService;
import com.spendsense.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Controller
@RequestMapping("/dashboard")
public class DashboardController {
    private final UserService userService;
    private final TransactionService transactionService;
    private final BudgetService budgetService;
    private final RecommendationService recommendationService;

    public DashboardController(UserService userService, TransactionService transactionService,
                               BudgetService budgetService, RecommendationService recommendationService) {
        this.userService = userService;
        this.transactionService = transactionService;
        this.budgetService = budgetService;
        this.recommendationService = recommendationService;
    }

    @GetMapping
    public String dashboard(@RequestParam(defaultValue = "MONTH") String period, Model model) {
        Long userId = SecurityUtils.getCurrentUserId();
        UserResponse user = userService.getUserById(userId);
        model.addAttribute("student", user);

        LocalDate now = LocalDate.now();
        String selectedPeriod = normalizePeriod(period);
        LocalDate start = switch (selectedPeriod) {
            case "WEEK" -> now.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case "YEAR" -> now.withDayOfYear(1);
            default -> now.withDayOfMonth(1);
        };
        FinancialSummaryResponse summary = transactionService.calculateFinancialSummary(userId, start, now);
        model.addAttribute("summary", summary);
        model.addAttribute("selectedPeriod", selectedPeriod);
        model.addAttribute("periodLabel", switch (selectedPeriod) {
            case "WEEK" -> "This week";
            case "YEAR" -> "This year";
            default -> now.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH));
        });

        List<TransactionResponse> allTx = transactionService.getTransactionsByUserId(userId);
        List<TransactionResponse> periodTx = allTx.stream()
                .filter(tx -> !tx.getTransactionDate().isBefore(start) && !tx.getTransactionDate().isAfter(now)).toList();
        model.addAttribute("recentTransactions", periodTx.stream().limit(5).toList());

        List<Budget> budgets = budgetService.getBudgetsByUserId(userId);
        Budget activeBudget = budgets.stream()
                .filter(b -> !now.isBefore(b.getStartDate()) && !now.isAfter(b.getEndDate()))
                .findFirst().orElse(budgets.isEmpty() ? null : budgets.get(0));
        BudgetStatusResponse budgetStatus = activeBudget == null ? null : budgetService.getBudgetStatus(userId, activeBudget.getId());
        model.addAttribute("activeBudget", activeBudget);
        model.addAttribute("budgetStatus", budgetStatus);

        Map<String, BigDecimal> categoryExpenses = new LinkedHashMap<>();
        periodTx.stream().filter(tx -> tx.getCategoryType() == CategoryType.EXPENSE)
                .forEach(tx -> categoryExpenses.merge(tx.getCategoryName(), tx.getAmount(), BigDecimal::add));
        model.addAttribute("categoryExpenses", categoryExpenses);

        List<String> labels = new ArrayList<>();
        List<BigDecimal> expenses = new ArrayList<>();
        if ("WEEK".equals(selectedPeriod)) {
            LocalDate monday = start;
            for (int i = 0; i < 7; i++) {
                LocalDate day = monday.plusDays(i);
                labels.add(day.format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)));
                expenses.add(day.isAfter(now) ? BigDecimal.ZERO : expenseFor(periodTx, day, day));
            }
        } else if ("YEAR".equals(selectedPeriod)) {
            for (int month = 1; month <= 12; month++) {
                LocalDate monthStart = LocalDate.of(now.getYear(), month, 1);
                LocalDate monthEnd = monthStart.withDayOfMonth(monthStart.lengthOfMonth());
                labels.add(monthStart.format(DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)));
                expenses.add(monthStart.isAfter(now) ? BigDecimal.ZERO : expenseFor(periodTx, monthStart, monthEnd.isAfter(now) ? now : monthEnd));
            }
        } else {
            LocalDate bucketStart = start;
            int bucket = 1;
            while (!bucketStart.isAfter(now)) {
                LocalDate bucketEnd = bucketStart.plusDays(6);
                if (bucketEnd.isAfter(now)) bucketEnd = now;
                labels.add("Week " + bucket++);
                expenses.add(expenseFor(periodTx, bucketStart, bucketEnd));
                bucketStart = bucketStart.plusDays(7);
            }
        }
        model.addAttribute("trendMonths", labels);
        model.addAttribute("trendExpenses", expenses);

        // Evaluate configured budget thresholds when the authenticated student opens the dashboard.
        budgets.stream().filter(b -> !now.isBefore(b.getStartDate()) && !now.isAfter(b.getEndDate()))
                .forEach(b -> recommendationService.generateBudgetRecommendations(userId, b.getId()));
        List<RecommendationResponse> recommendations = recommendationService.getRecommendations(userId, false);
        model.addAttribute("recommendations", recommendations.stream().limit(3).toList());
        model.addAttribute("totalRecommendationsCount", recommendations.size());
        return "dashboard";
    }

    /** Kept for existing direct controller tests and callers. */
    public String dashboard(Model model) { return dashboard("MONTH", model); }

    private String normalizePeriod(String period) {
        if (period == null) return "MONTH";
        return switch (period.trim().toUpperCase(Locale.ROOT)) {
            case "WEEK", "YEAR" -> period.trim().toUpperCase(Locale.ROOT);
            default -> "MONTH";
        };
    }

    private BigDecimal expenseFor(List<TransactionResponse> transactions, LocalDate from, LocalDate to) {
        return transactions.stream().filter(tx -> tx.getCategoryType() == CategoryType.EXPENSE
                        && !tx.getTransactionDate().isBefore(from) && !tx.getTransactionDate().isAfter(to))
                .map(TransactionResponse::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
