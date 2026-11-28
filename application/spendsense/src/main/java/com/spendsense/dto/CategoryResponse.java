package com.spendsense.dto;

import com.spendsense.entity.CategoryType;
import java.time.LocalDateTime;

public class CategoryResponse {
    private Long id;
    private Long userId;
    private String name;
    private CategoryType categoryType;
    private LocalDateTime createdAt;

    public CategoryResponse() {
    }

    public CategoryResponse(Long id, Long userId, String name, CategoryType categoryType, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.categoryType = categoryType;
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public CategoryType getCategoryType() {
        return categoryType;
    }

    public void setCategoryType(CategoryType categoryType) {
        this.categoryType = categoryType;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

