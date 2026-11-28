package com.spendsense.service;

import com.spendsense.dto.CategoryRequest;
import com.spendsense.dto.CategoryResponse;
import com.spendsense.entity.Category;
import com.spendsense.entity.CategoryType;
import com.spendsense.entity.User;
import com.spendsense.exception.BusinessRuleException;
import com.spendsense.exception.ResourceNotFoundException;
import com.spendsense.exception.UnauthorizedOperationException;
import com.spendsense.repository.BudgetCategoryRepository;
import com.spendsense.repository.CategoryRepository;
import com.spendsense.repository.TransactionRepository;
import com.spendsense.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final BudgetCategoryRepository budgetCategoryRepository;

    public CategoryService(CategoryRepository categoryRepository,
                           UserRepository userRepository,
                           TransactionRepository transactionRepository,
                           BudgetCategoryRepository budgetCategoryRepository) {
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.budgetCategoryRepository = budgetCategoryRepository;
    }

    @Transactional
    public CategoryResponse createCategory(Long userId, CategoryRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        String trimmedName = request.getName().trim();
        if (categoryRepository.existsByUserIdAndCategoryTypeAndNameIgnoreCase(userId, request.getCategoryType(), trimmedName)) {
            throw new BusinessRuleException("A " + request.getCategoryType() + " category named '" + trimmedName + "' already exists.");
        }

        Category category = new Category(user, trimmedName, request.getCategoryType());
        Category saved = categoryRepository.save(category);
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getCategoriesByUserId(Long userId) {
        return categoryRepository.findByUserIdOrderByNameAsc(userId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getCategoriesByUserIdAndType(Long userId, CategoryType categoryType) {
        return categoryRepository.findByUserIdAndCategoryTypeOrderByNameAsc(userId, categoryType).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public CategoryResponse getCategoryById(Long userId, Long categoryId) {
        Category category = findCategoryEntity(userId, categoryId);
        return mapToResponse(category);
    }

    @Transactional(readOnly = true)
    public Category findCategoryEntity(Long userId, Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + categoryId));

        if (!category.getUser().getId().equals(userId)) {
            throw new UnauthorizedOperationException("Category does not belong to the requesting student.");
        }
        return category;
    }

    @Transactional
    public CategoryResponse updateCategory(Long userId, Long categoryId, CategoryRequest request) {
        Category category = findCategoryEntity(userId, categoryId);

        String trimmedName = request.getName().trim();

        // Check if name is changing and causes duplicate
        if (!category.getName().equalsIgnoreCase(trimmedName) || category.getCategoryType() != request.getCategoryType()) {
            if (categoryRepository.existsByUserIdAndCategoryTypeAndNameIgnoreCase(userId, request.getCategoryType(), trimmedName)) {
                throw new BusinessRuleException("A " + request.getCategoryType() + " category named '" + trimmedName + "' already exists.");
            }
        }

        // Business Rule / Trigger rule: Category type cannot change if category is in use
        if (category.getCategoryType() != request.getCategoryType()) {
            boolean hasTransactions = transactionRepository.existsByCategoryId(categoryId);
            boolean hasBudgets = budgetCategoryRepository.existsByCategoryId(categoryId);
            if (hasTransactions || hasBudgets) {
                throw new BusinessRuleException("Cannot change category type after it has been used in transactions or budgets.");
            }
            category.setCategoryType(request.getCategoryType());
        }

        category.setName(trimmedName);
        Category saved = categoryRepository.save(category);
        return mapToResponse(saved);
    }

    @Transactional
    public void deleteCategory(Long userId, Long categoryId) {
        Category category = findCategoryEntity(userId, categoryId);
        if (transactionRepository.existsByCategoryId(categoryId) || budgetCategoryRepository.existsByCategoryId(categoryId)) {
            throw new BusinessRuleException("This category is used by transactions or budgets and cannot be deleted.");
        }
        categoryRepository.delete(category);
    }

    private CategoryResponse mapToResponse(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getUser().getId(),
                category.getName(),
                category.getCategoryType(),
                category.getCreatedAt()
        );
    }
}

