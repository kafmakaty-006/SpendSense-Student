package com.spendsense.dto;

import java.math.BigDecimal;

public class CategoryIncreaseInsight {
    private final String categoryName;
    private final BigDecimal currentAmount;
    private final BigDecimal previousAmount;
    private final BigDecimal percentageIncrease;
    public CategoryIncreaseInsight(String categoryName, BigDecimal currentAmount, BigDecimal previousAmount, BigDecimal percentageIncrease) {
        this.categoryName=categoryName; this.currentAmount=currentAmount; this.previousAmount=previousAmount; this.percentageIncrease=percentageIncrease;
    }
    public String getCategoryName(){return categoryName;} public BigDecimal getCurrentAmount(){return currentAmount;}
    public BigDecimal getPreviousAmount(){return previousAmount;} public BigDecimal getPercentageIncrease(){return percentageIncrease;}
}
