package com.spendsense.controller;

import com.spendsense.dto.RecommendationResponse;
import com.spendsense.dto.FinancialInsightsResponse;
import com.spendsense.dto.UserResponse;
import com.spendsense.entity.Budget;
import com.spendsense.security.SecurityUtils;
import com.spendsense.service.BudgetService;
import com.spendsense.service.RecommendationService;
import com.spendsense.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/recommendations")
public class RecommendationWebController {

    private static final Logger log = LoggerFactory.getLogger(RecommendationWebController.class);

    private final RecommendationService recommendationService;
    private final BudgetService budgetService;
    private final UserService userService;

    public RecommendationWebController(RecommendationService recommendationService,
                                       BudgetService budgetService,
                                       UserService userService) {
        this.recommendationService = recommendationService;
        this.budgetService = budgetService;
        this.userService = userService;
    }

    @GetMapping
    public String listRecommendations(Model model) {
        Long userId = SecurityUtils.getCurrentUserId();
        UserResponse user = userService.getUserById(userId);
        model.addAttribute("student", user);

        List<Budget> budgets = budgetService.getBudgetsByUserId(userId);
        LocalDate now = LocalDate.now();
        for (Budget budget : budgets) {
            if (!now.isBefore(budget.getStartDate()) && !now.isAfter(budget.getEndDate()))
                recommendationService.generateBudgetRecommendations(userId, budget.getId());
        }
        LocalDate previousStart = now.minusMonths(1).withDayOfMonth(1);
        LocalDate previousEnd = previousStart.plusDays(Math.min(now.getDayOfMonth(), previousStart.lengthOfMonth()) - 1L);
        recommendationService.generatePeriodComparisonRecommendations(userId, now.withDayOfMonth(1), now, previousStart, previousEnd);
        FinancialInsightsResponse financialInsights = recommendationService.getCurrentMonthInsights(userId, now);
        model.addAttribute("financialInsights", financialInsights);

        List<RecommendationResponse> activeRecs = recommendationService.getRecommendations(userId, false);
        List<RecommendationResponse> allRecs = recommendationService.getRecommendations(userId, true);
        List<RecommendationResponse> dismissedRecs = allRecs.stream().filter(RecommendationResponse::getIsDismissed).toList();

        model.addAttribute("activeRecommendations", activeRecs);
        model.addAttribute("dismissedRecommendations", dismissedRecs);

        return "recommendations";
    }

    @PostMapping("/{id}/dismiss")
    public String dismissRecommendation(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        Long userId = SecurityUtils.getCurrentUserId();
        try {
            recommendationService.dismissRecommendation(userId, id);
            redirectAttributes.addFlashAttribute("successMessage", "Recommendation dismissed.");
        } catch (Exception ex) {
            log.error("Unable to dismiss recommendation {} for user {}", id, userId, ex);
            redirectAttributes.addFlashAttribute("errorMessage", "That recommendation could not be dismissed.");
        }
        return "redirect:/recommendations";
    }

    @PostMapping("/generate")
    public String triggerRecommendationScan(RedirectAttributes redirectAttributes) {
        Long userId = SecurityUtils.getCurrentUserId();
        try {
            List<Budget> budgets = budgetService.getBudgetsByUserId(userId);
            int count = 0;
            for (Budget b : budgets) {
                if (!LocalDate.now().isBefore(b.getStartDate()) && !LocalDate.now().isAfter(b.getEndDate()))
                    count += recommendationService.generateBudgetRecommendations(userId, b.getId()).size();
            }

            // Period comparison: Current month vs Previous month
            LocalDate now = LocalDate.now();
            LocalDate curStart = now.withDayOfMonth(1);
            LocalDate curEnd = now;
            LocalDate prevStart = now.minusMonths(1).withDayOfMonth(1);
            LocalDate prevEnd = prevStart.plusDays(Math.min(now.getDayOfMonth(), prevStart.lengthOfMonth()) - 1L);

            count += recommendationService.generatePeriodComparisonRecommendations(
                    userId, curStart, curEnd, prevStart, prevEnd).size();

            redirectAttributes.addFlashAttribute("successMessage", "Spending analysis complete. " + count + " new recommendation(s) found.");
        } catch (Exception ex) {
            log.error("Spending analysis failed for user {}", userId, ex);
            redirectAttributes.addFlashAttribute("errorMessage", "Analysis could not be completed. Please try again.");
        }
        return "redirect:/recommendations";
    }
}

