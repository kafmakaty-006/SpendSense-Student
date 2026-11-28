package com.spendsense.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class BudgetCategoryRequest {

    @NotNull(message = "Category ID is required")
    private Long categoryId;

    @NotNull(message = "Spending limit is required")
    @DecimalMin(value = "0.01", message = "Spending limit must be strictly greater than zero")
    private BigDecimal spendingLimit;

    public BudgetCategoryRequest() {
    }

    public BudgetCategoryRequest(Long categoryId, BigDecimal spendingLimit) {
        this.categoryId = categoryId;
        this.spendingLimit = spendingLimit;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public BigDecimal getSpendingLimit() {
        return spendingLimit;
    }

    public void setSpendingLimit(BigDecimal spendingLimit) {
        this.spendingLimit = spendingLimit;
    }
}

