package com.spendsense.dto;

import java.math.BigDecimal;

public class BudgetCategoryResponse {
    private Long id;
    private Long budgetId;
    private Long categoryId;
    private String categoryName;
    private BigDecimal spendingLimit;
    private BigDecimal currentSpent;
    private BigDecimal remainingLimit;
    private BigDecimal percentageUsed;

    public BudgetCategoryResponse() {
    }

    public BudgetCategoryResponse(Long id, Long budgetId, Long categoryId, String categoryName,
                                  BigDecimal spendingLimit, BigDecimal currentSpent,
                                  BigDecimal remainingLimit, BigDecimal percentageUsed) {
        this.id = id;
        this.budgetId = budgetId;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.spendingLimit = spendingLimit;
        this.currentSpent = currentSpent;
        this.remainingLimit = remainingLimit;
        this.percentageUsed = percentageUsed;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getBudgetId() {
        return budgetId;
    }

    public void setBudgetId(Long budgetId) {
        this.budgetId = budgetId;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public BigDecimal getSpendingLimit() {
        return spendingLimit;
    }

    public void setSpendingLimit(BigDecimal spendingLimit) {
        this.spendingLimit = spendingLimit;
    }

    public BigDecimal getCurrentSpent() {
        return currentSpent;
    }

    public void setCurrentSpent(BigDecimal currentSpent) {
        this.currentSpent = currentSpent;
    }

    public BigDecimal getRemainingLimit() {
        return remainingLimit;
    }

    public void setRemainingLimit(BigDecimal remainingLimit) {
        this.remainingLimit = remainingLimit;
    }

    public BigDecimal getPercentageUsed() {
        return percentageUsed;
    }

    public void setPercentageUsed(BigDecimal percentageUsed) {
        this.percentageUsed = percentageUsed;
    }
}

