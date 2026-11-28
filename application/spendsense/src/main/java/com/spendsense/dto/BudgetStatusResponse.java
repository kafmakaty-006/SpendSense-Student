package com.spendsense.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class BudgetStatusResponse {
    private Long budgetId;
    private Long userId;
    private String name;
    private BigDecimal totalLimit;
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal totalSpent;
    private BigDecimal remainingBalance;
    private BigDecimal percentageUsed;
    private List<BudgetCategoryResponse> categoryStatuses = new ArrayList<>();

    public BudgetStatusResponse() {
    }

    public BudgetStatusResponse(Long budgetId, Long userId, String name, BigDecimal totalLimit,
                                LocalDate startDate, LocalDate endDate, BigDecimal totalSpent,
                                BigDecimal remainingBalance, BigDecimal percentageUsed,
                                List<BudgetCategoryResponse> categoryStatuses) {
        this.budgetId = budgetId;
        this.userId = userId;
        this.name = name;
        this.totalLimit = totalLimit;
        this.startDate = startDate;
        this.endDate = endDate;
        this.totalSpent = totalSpent;
        this.remainingBalance = remainingBalance;
        this.percentageUsed = percentageUsed;
        this.categoryStatuses = categoryStatuses != null ? categoryStatuses : new ArrayList<>();
    }

    public Long getBudgetId() {
        return budgetId;
    }

    public void setBudgetId(Long budgetId) {
        this.budgetId = budgetId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public String getBudgetName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getTotalLimit() {
        return totalLimit;
    }

    public void setTotalLimit(BigDecimal totalLimit) {
        this.totalLimit = totalLimit;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public BigDecimal getTotalSpent() {
        return totalSpent;
    }

    public void setTotalSpent(BigDecimal totalSpent) {
        this.totalSpent = totalSpent;
    }

    public BigDecimal getRemainingBalance() {
        return remainingBalance;
    }

    public void setRemainingBalance(BigDecimal remainingBalance) {
        this.remainingBalance = remainingBalance;
    }

    public BigDecimal getPercentageUsed() {
        return percentageUsed;
    }

    public void setPercentageUsed(BigDecimal percentageUsed) {
        this.percentageUsed = percentageUsed;
    }

    public List<BudgetCategoryResponse> getCategoryStatuses() {
        return categoryStatuses;
    }

    public void setCategoryStatuses(List<BudgetCategoryResponse> categoryStatuses) {
        this.categoryStatuses = categoryStatuses;
    }
}

