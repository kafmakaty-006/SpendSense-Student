package com.spendsense.service;

import com.spendsense.dto.BudgetCategoryResponse;
import com.spendsense.dto.BudgetStatusResponse;
import com.spendsense.dto.CategoryIncreaseInsight;
import com.spendsense.dto.FinancialInsightsResponse;
import com.spendsense.dto.RecommendationResponse;
import com.spendsense.entity.Budget;
import com.spendsense.entity.CategoryType;
import com.spendsense.entity.Recommendation;
import com.spendsense.entity.RecommendationType;
import com.spendsense.entity.Transaction;
import com.spendsense.entity.User;
import com.spendsense.exception.BusinessRuleException;
import com.spendsense.exception.ResourceNotFoundException;
import com.spendsense.exception.UnauthorizedOperationException;
import com.spendsense.repository.RecommendationRepository;
import com.spendsense.repository.TransactionRepository;
import com.spendsense.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Comparator;
import java.util.stream.Collectors;

@Service
public class RecommendationService {

    @Value("${spendsense.budget.warning-threshold:80}")
    private BigDecimal warningThreshold = BigDecimal.valueOf(80);
    @Value("${spendsense.budget.limit-threshold:100}")
    private BigDecimal limitThreshold = BigDecimal.valueOf(100);

    private final RecommendationRepository recommendationRepository;
    private final BudgetService budgetService;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;

    public RecommendationService(RecommendationRepository recommendationRepository,
                                 BudgetService budgetService,
                                 UserRepository userRepository,
                                 TransactionRepository transactionRepository) {
        this.recommendationRepository = recommendationRepository;
        this.budgetService = budgetService;
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public List<RecommendationResponse> generateBudgetRecommendations(Long userId, Long budgetId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        Budget budget = budgetService.findBudgetEntity(userId, budgetId);
        BudgetStatusResponse status = budgetService.getBudgetStatus(userId, budgetId);

        List<Recommendation> generated = new ArrayList<>();

        // Each budget/threshold/date range is persisted once, including dismissed alerts.
        if (status.getPercentageUsed().compareTo(limitThreshold) >= 0) {
            BigDecimal overage = status.getTotalSpent().subtract(status.getTotalLimit());
            String ruleCode = "BUDGET_LIMIT_REACHED";
            Recommendation rec = new Recommendation(
                    user,
                    budget,
                    ruleCode,
                    RecommendationType.ALERT,
                        "Budget limit reached: " + budget.getName(),
                    "You have spent " + status.getTotalSpent() + " of your " + status.getTotalLimit() + " budget.",
                    overage.signum() > 0 ? "Spending is " + overage + " above the budget (" + status.getPercentageUsed() + "%)." : "Spending has reached 100% of this budget."
            );
            rec.setPeriodStart(budget.getStartDate());
            rec.setPeriodEnd(budget.getEndDate());
            saveBudgetAlertOnce(userId, budgetId, ruleCode, budget, rec, generated);

        } else if (status.getPercentageUsed().compareTo(warningThreshold) >= 0) {
            Recommendation rec = new Recommendation(
                    user,
                    budget,
                    "BUDGET_APPROACHING_LIMIT",
                    RecommendationType.WARNING,
                    "Budget Approaching Limit: " + budget.getName(),
                    "You have used " + status.getPercentageUsed() + "% of your total budget with " + status.getRemainingBalance() + " remaining.",
                    "Spending has reached or exceeded 80% of the total limit."
            );
            rec.setPeriodStart(budget.getStartDate());
            rec.setPeriodEnd(budget.getEndDate());
            saveBudgetAlertOnce(userId, budgetId, "BUDGET_APPROACHING_LIMIT", budget, rec, generated);
        }

        // Rule 3: Category Level Checks
        for (BudgetCategoryResponse catStatus : status.getCategoryStatuses()) {
            String categoryRuleId = catStatus.getCategoryId() == null ? catStatus.getCategoryName().replaceAll("[^A-Za-z0-9]", "") : catStatus.getCategoryId().toString();
            if (catStatus.getPercentageUsed().compareTo(limitThreshold) >= 0) {
                BigDecimal overage = catStatus.getCurrentSpent().subtract(catStatus.getSpendingLimit());
                String ruleCode = "CATEGORY_" + categoryRuleId + "_LIMIT_REACHED";
                Recommendation rec = new Recommendation(
                        user,
                        budget,
                        ruleCode,
                        RecommendationType.ALERT,
                        "Category Limit Exceeded: " + catStatus.getCategoryName(),
                        overage.signum() > 0
                                ? "You have exceeded your spending limit for " + catStatus.getCategoryName() + " by " + overage + "."
                                : "You have reached the spending limit for " + catStatus.getCategoryName() + ".",
                        "Category spending is " + catStatus.getCurrentSpent() + " against the limit of " + catStatus.getSpendingLimit() + "."
                );
                rec.setPeriodStart(budget.getStartDate());
                rec.setPeriodEnd(budget.getEndDate());
                saveBudgetAlertOnce(userId, budgetId, ruleCode, budget, rec, generated);
            } else if (catStatus.getPercentageUsed().compareTo(warningThreshold) >= 0) {
                String ruleCode = "CATEGORY_" + categoryRuleId + "_APPROACHING_LIMIT";
                Recommendation rec = new Recommendation(
                        user,
                        budget,
                        ruleCode,
                        RecommendationType.WARNING,
                        "Category Approaching Limit: " + catStatus.getCategoryName(),
                        "You have used " + catStatus.getPercentageUsed() + "% of your limit for " + catStatus.getCategoryName() + ".",
                        "Category spending is at or above 80% with " + catStatus.getRemainingLimit() + " remaining."
                );
                rec.setPeriodStart(budget.getStartDate());
                rec.setPeriodEnd(budget.getEndDate());
                saveBudgetAlertOnce(userId, budgetId, ruleCode, budget, rec, generated);
            }
        }

        return generated.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional
    public List<RecommendationResponse> generatePeriodComparisonRecommendations(
            Long userId, LocalDate currentStart, LocalDate currentEnd,
            LocalDate previousStart, LocalDate previousEnd) {

        if (currentEnd.isBefore(currentStart) || previousEnd.isBefore(previousStart)) {
            throw new BusinessRuleException("End dates cannot be before start dates.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        BigDecimal currentExpense = calculatePeriodExpense(userId, currentStart, currentEnd);
        BigDecimal previousExpense = calculatePeriodExpense(userId, previousStart, previousEnd);

        List<Recommendation> generated = new ArrayList<>();

        if (previousExpense.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal difference = currentExpense.subtract(previousExpense);
            BigDecimal percentageChange = difference.multiply(BigDecimal.valueOf(100))
                    .divide(previousExpense, 2, RoundingMode.HALF_UP);

            // Rule 4: Spending Increased by > 15%
            if (percentageChange.compareTo(BigDecimal.valueOf(15)) > 0) {
                Recommendation rec = new Recommendation(
                        user,
                        null,
                        "SPENDING_INCREASED",
                        RecommendationType.WARNING,
                        "Spending Increased",
                        "Your total spending increased by " + percentageChange + "% compared to the previous period.",
                        "Current period expense is " + currentExpense + " compared to previous period expense of " + previousExpense + "."
                );
                rec.setPeriodStart(currentStart);
                rec.setPeriodEnd(currentEnd);
                if (!recommendationRepository.existsPeriodInsight(userId, "SPENDING_INCREASED", currentStart, currentEnd))
                    generated.add(recommendationRepository.save(rec));

            // Rule 5: Spending Decreased by > 10%
            } else if (percentageChange.compareTo(BigDecimal.valueOf(-10)) < 0) {
                BigDecimal positiveDecrease = percentageChange.abs();
                Recommendation rec = new Recommendation(
                        user,
                        null,
                        "SPENDING_DECREASED",
                        RecommendationType.INFO,
                        "Spending Reduced",
                        "Great job! Your total spending decreased by " + positiveDecrease + "% compared to the previous period.",
                        "Current period expense is " + currentExpense + " down from " + previousExpense + " in the previous period."
                );
                rec.setPeriodStart(currentStart);
                rec.setPeriodEnd(currentEnd);
                if (!recommendationRepository.existsPeriodInsight(userId, "SPENDING_DECREASED", currentStart, currentEnd))
                    generated.add(recommendationRepository.save(rec));
            }
        }

        // Category changes are compared only when there is a previous-period baseline.
        Map<Long, BigDecimal> currentByCategory = expenseByCategory(userId, currentStart, currentEnd);
        Map<Long, BigDecimal> previousByCategory = expenseByCategory(userId, previousStart, previousEnd);
        Map<Long, String> names = new LinkedHashMap<>();
        for (Transaction tx : transactionRepository.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(userId, currentStart, currentEnd)) {
            if (tx.getCategory().getCategoryType() == CategoryType.EXPENSE) names.put(tx.getCategory().getId(), tx.getCategory().getName());
        }
        for (Map.Entry<Long, BigDecimal> entry : currentByCategory.entrySet()) {
            BigDecimal previous = previousByCategory.get(entry.getKey());
            if (previous == null || previous.signum() <= 0) continue;
            BigDecimal pct = entry.getValue().subtract(previous).multiply(BigDecimal.valueOf(100)).divide(previous, 2, RoundingMode.HALF_UP);
            String rule = "CATEGORY_SPEND_UP_" + entry.getKey();
            if (pct.compareTo(BigDecimal.valueOf(15)) > 0 &&
                    !recommendationRepository.existsPeriodInsight(userId, rule, currentStart, currentEnd)) {
                String name = names.getOrDefault(entry.getKey(), "a category");
                Recommendation rec = new Recommendation(user, null, rule, RecommendationType.WARNING,
                        name + " spending increased", "Spending in " + name + " is up " + pct + "% compared with the previous period.",
                        "Current period: " + entry.getValue() + "; previous period: " + previous + ". Consider reviewing recent purchases in this category.");
                rec.setPeriodStart(currentStart); rec.setPeriodEnd(currentEnd);
                generated.add(recommendationRepository.save(rec));
            }
        }

        return generated.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public FinancialInsightsResponse getCurrentMonthInsights(Long userId, LocalDate today) {
        LocalDate currentStart = today.withDayOfMonth(1);
        LocalDate previousStart = today.minusMonths(1).withDayOfMonth(1);
        LocalDate previousEnd = previousStart.plusDays(Math.min(today.getDayOfMonth(), previousStart.lengthOfMonth()) - 1L);
        List<Transaction> current = transactionRepository.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(userId, currentStart, today);
        List<Transaction> previous = transactionRepository.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(userId, previousStart, previousEnd);
        BigDecimal currentTotal = sumExpenses(current);
        BigDecimal previousTotal = sumExpenses(previous);
        boolean hasPrevious = previous.stream().anyMatch(tx -> tx.getCategory().getCategoryType() == CategoryType.EXPENSE);
        BigDecimal percent = hasPrevious && previousTotal.signum() > 0
                ? currentTotal.subtract(previousTotal).multiply(BigDecimal.valueOf(100)).divide(previousTotal, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        Map<Long, BigDecimal> totals = expenseTotalsByCategory(current);
        Map<Long, String> categoryNames = new LinkedHashMap<>();
        current.stream().filter(tx -> tx.getCategory().getCategoryType() == CategoryType.EXPENSE)
                .forEach(tx -> categoryNames.put(tx.getCategory().getId(), tx.getCategory().getName()));
        Map.Entry<Long, BigDecimal> top = totals.entrySet().stream().max(Map.Entry.comparingByValue()).orElse(null);
        Map<Long, BigDecimal> previousTotals = expenseTotalsByCategory(previous);
        List<CategoryIncreaseInsight> increases = new ArrayList<>();
        for (Map.Entry<Long, BigDecimal> e : totals.entrySet()) {
            BigDecimal was = previousTotals.get(e.getKey());
            if (was == null || was.signum() <= 0) continue;
            BigDecimal change = e.getValue().subtract(was).multiply(BigDecimal.valueOf(100)).divide(was, 2, RoundingMode.HALF_UP);
            if (change.compareTo(BigDecimal.valueOf(15)) > 0)
                increases.add(new CategoryIncreaseInsight(categoryNames.get(e.getKey()), e.getValue(), was, change));
        }
        increases.sort(Comparator.comparing(CategoryIncreaseInsight::getPercentageIncrease).reversed());
        return new FinancialInsightsResponse(currentTotal, previousTotal, percent, hasPrevious,
                top == null ? null : categoryNames.get(top.getKey()), top == null ? BigDecimal.ZERO : top.getValue(), increases);
    }

    @Transactional(readOnly = true)
    public List<RecommendationResponse> getRecommendations(Long userId, boolean includeDismissed) {
        List<Recommendation> list;
        if (includeDismissed) {
            list = recommendationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        } else {
            list = recommendationRepository.findByUserIdAndIsDismissedFalseOrderByCreatedAtDesc(userId);
        }
        return list.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional
    public RecommendationResponse dismissRecommendation(Long userId, Long recommendationId) {
        Recommendation rec = recommendationRepository.findById(recommendationId)
                .orElseThrow(() -> new ResourceNotFoundException("Recommendation not found with id: " + recommendationId));

        if (!rec.getUser().getId().equals(userId)) {
            throw new UnauthorizedOperationException("Recommendation does not belong to the requesting student.");
        }

        rec.setIsDismissed(true);
        rec.setDismissedAt(LocalDateTime.now());
        Recommendation saved = recommendationRepository.save(rec);
        return mapToResponse(saved);
    }

    private void saveBudgetAlertOnce(Long userId, Long budgetId, String ruleCode, Budget budget,
                                     Recommendation recommendation, List<Recommendation> generated) {
        if (!recommendationRepository.existsBudgetAlert(userId, budgetId, ruleCode, budget.getStartDate(), budget.getEndDate()))
            generated.add(recommendationRepository.save(recommendation));
    }

    private Map<Long, BigDecimal> expenseByCategory(Long userId, LocalDate start, LocalDate end) {
        return expenseTotalsByCategory(transactionRepository.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(userId, start, end));
    }

    private Map<Long, BigDecimal> expenseTotalsByCategory(List<Transaction> transactions) {
        Map<Long, BigDecimal> totals = new LinkedHashMap<>();
        for (Transaction tx : transactions) {
            if (tx.getCategory().getCategoryType() == CategoryType.EXPENSE)
                totals.merge(tx.getCategory().getId(), tx.getAmount(), BigDecimal::add);
        }
        return totals;
    }

    private BigDecimal sumExpenses(List<Transaction> transactions) {
        return transactions.stream().filter(tx -> tx.getCategory().getCategoryType() == CategoryType.EXPENSE)
                .map(Transaction::getAmount).reduce(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP), BigDecimal::add);
    }

    private BigDecimal calculatePeriodExpense(Long userId, LocalDate start, LocalDate end) {
        List<Transaction> transactions = transactionRepository
                .findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(userId, start, end);
        BigDecimal total = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (Transaction tx : transactions) {
            if (tx.getCategory().getCategoryType() == CategoryType.EXPENSE) {
                total = total.add(tx.getAmount());
            }
        }
        return total;
    }

    private RecommendationResponse mapToResponse(Recommendation rec) {
        Long budgetId = rec.getBudget() != null ? rec.getBudget().getId() : null;
        return new RecommendationResponse(
                rec.getId(),
                rec.getUser().getId(),
                budgetId,
                rec.getRuleCode(),
                rec.getRecommendationType(),
                rec.getTitle(),
                rec.getMessage(),
                rec.getReason(),
                rec.getPeriodStart(),
                rec.getPeriodEnd(),
                rec.getIsDismissed(),
                rec.getCreatedAt()
        );
    }
}

