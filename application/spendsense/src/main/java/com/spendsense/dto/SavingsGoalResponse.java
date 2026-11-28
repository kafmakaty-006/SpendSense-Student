package com.spendsense.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class SavingsGoalResponse {
    private final Long id;
    private final String name;
    private final BigDecimal targetAmount;
    private final BigDecimal savedAmount;
    private final BigDecimal remainingAmount;
    private final BigDecimal percentage;
    private final LocalDate targetDate;
    public SavingsGoalResponse(Long id, String name, BigDecimal targetAmount, BigDecimal savedAmount,
                               BigDecimal remainingAmount, BigDecimal percentage, LocalDate targetDate) {
        this.id=id; this.name=name; this.targetAmount=targetAmount; this.savedAmount=savedAmount;
        this.remainingAmount=remainingAmount; this.percentage=percentage; this.targetDate=targetDate;
    }
    public Long getId(){return id;} public String getName(){return name;}
    public BigDecimal getTargetAmount(){return targetAmount;} public BigDecimal getSavedAmount(){return savedAmount;}
    public BigDecimal getRemainingAmount(){return remainingAmount;} public BigDecimal getPercentage(){return percentage;}
    public LocalDate getTargetDate(){return targetDate;}
}
