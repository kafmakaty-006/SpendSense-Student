package com.spendsense.dto;

import com.spendsense.entity.RecommendationType;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class RecommendationResponse {
    private Long id;
    private Long userId;
    private Long budgetId;
    private String ruleCode;
    private RecommendationType recommendationType;
    private String title;
    private String message;
    private String reason;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private Boolean isDismissed;
    private LocalDateTime createdAt;

    public RecommendationResponse() {
    }

    public RecommendationResponse(Long id, Long userId, Long budgetId, String ruleCode,
                                  RecommendationType recommendationType, String title,
                                  String message, String reason, LocalDate periodStart,
                                  LocalDate periodEnd, Boolean isDismissed, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.budgetId = budgetId;
        this.ruleCode = ruleCode;
        this.recommendationType = recommendationType;
        this.title = title;
        this.message = message;
        this.reason = reason;
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;
        this.isDismissed = isDismissed;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getBudgetId() {
        return budgetId;
    }

    public void setBudgetId(Long budgetId) {
        this.budgetId = budgetId;
    }

    public String getRuleCode() {
        return ruleCode;
    }

    public void setRuleCode(String ruleCode) {
        this.ruleCode = ruleCode;
    }

    public RecommendationType getRecommendationType() {
        return recommendationType;
    }

    public void setRecommendationType(RecommendationType recommendationType) {
        this.recommendationType = recommendationType;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public void setPeriodStart(LocalDate periodStart) {
        this.periodStart = periodStart;
    }

    public LocalDate getPeriodEnd() {
        return periodEnd;
    }

    public void setPeriodEnd(LocalDate periodEnd) {
        this.periodEnd = periodEnd;
    }

    public Boolean getIsDismissed() {
        return isDismissed;
    }

    public void setIsDismissed(Boolean dismissed) {
        isDismissed = dismissed;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

