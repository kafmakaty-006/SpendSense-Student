package com.spendsense.dto;

import java.math.BigDecimal;
import java.util.List;

public class FinancialInsightsResponse {
    private final BigDecimal currentMonthExpense;
    private final BigDecimal previousMonthComparableExpense;
    private final BigDecimal percentageChange;
    private final boolean hasPreviousMonthData;
    private final String highestSpendingCategory;
    private final BigDecimal highestCategoryExpense;
    private final List<CategoryIncreaseInsight> increasedCategories;
    public FinancialInsightsResponse(BigDecimal currentMonthExpense, BigDecimal previousMonthComparableExpense,
                                     BigDecimal percentageChange, boolean hasPreviousMonthData,
                                     String highestSpendingCategory, BigDecimal highestCategoryExpense,
                                     List<CategoryIncreaseInsight> increasedCategories) {
        this.currentMonthExpense=currentMonthExpense; this.previousMonthComparableExpense=previousMonthComparableExpense;
        this.percentageChange=percentageChange; this.hasPreviousMonthData=hasPreviousMonthData;
        this.highestSpendingCategory=highestSpendingCategory; this.highestCategoryExpense=highestCategoryExpense;
        this.increasedCategories=List.copyOf(increasedCategories);
    }
    public BigDecimal getCurrentMonthExpense(){return currentMonthExpense;}
    public BigDecimal getPreviousMonthComparableExpense(){return previousMonthComparableExpense;}
    public BigDecimal getPercentageChange(){return percentageChange;}
    public boolean isHasPreviousMonthData(){return hasPreviousMonthData;}
    public String getHighestSpendingCategory(){return highestSpendingCategory;}
    public BigDecimal getHighestCategoryExpense(){return highestCategoryExpense;}
    public List<CategoryIncreaseInsight> getIncreasedCategories(){return increasedCategories;}
}
