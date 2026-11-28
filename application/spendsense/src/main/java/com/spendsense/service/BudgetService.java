package com.spendsense.service;

import com.spendsense.dto.BudgetCategoryRequest;
import com.spendsense.dto.BudgetCategoryResponse;
import com.spendsense.dto.BudgetRequest;
import com.spendsense.dto.BudgetStatusResponse;
import com.spendsense.entity.Budget;
import com.spendsense.entity.BudgetCategory;
import com.spendsense.entity.Category;
import com.spendsense.entity.CategoryType;
import com.spendsense.entity.Transaction;
import com.spendsense.entity.User;
import com.spendsense.exception.BusinessRuleException;
import com.spendsense.exception.ResourceNotFoundException;
import com.spendsense.exception.UnauthorizedOperationException;
import com.spendsense.repository.BudgetCategoryRepository;
import com.spendsense.repository.BudgetRepository;
import com.spendsense.repository.TransactionRepository;
import com.spendsense.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final BudgetCategoryRepository budgetCategoryRepository;
    private final UserRepository userRepository;
    private final CategoryService categoryService;
    private final TransactionRepository transactionRepository;

    public BudgetService(BudgetRepository budgetRepository,
                         BudgetCategoryRepository budgetCategoryRepository,
                         UserRepository userRepository,
                         CategoryService categoryService,
                         TransactionRepository transactionRepository) {
        this.budgetRepository = budgetRepository;
        this.budgetCategoryRepository = budgetCategoryRepository;
        this.userRepository = userRepository;
        this.categoryService = categoryService;
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public Budget createBudget(Long userId, BudgetRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        if (request.getTotalLimit() == null || request.getTotalLimit().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Budget total limit must be strictly greater than zero.");
        }

        if (request.getStartDate() == null || request.getEndDate() == null) {
            throw new BusinessRuleException("Budget start date and end date are required.");
        }

        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new BusinessRuleException("Budget end date cannot be before start date.");
        }

        Budget budget = new Budget(
                user,
                request.getName().trim(),
                request.getTotalLimit().setScale(2, RoundingMode.HALF_UP),
                request.getStartDate(),
                request.getEndDate()
        );

        return budgetRepository.save(budget);
    }

    @Transactional(readOnly = true)
    public List<Budget> getBudgetsByUserId(Long userId) {
        return budgetRepository.findByUserIdOrderByStartDateDesc(userId);
    }

    @Transactional
    public Budget updateBudget(Long userId, Long budgetId, BudgetRequest request) {
        Budget budget = findBudgetEntity(userId, budgetId);
        validateBudgetRequest(request);
        budget.setName(request.getName().trim());
        budget.setTotalLimit(request.getTotalLimit().setScale(2, RoundingMode.HALF_UP));
        budget.setStartDate(request.getStartDate());
        budget.setEndDate(request.getEndDate());
        return budgetRepository.save(budget);
    }

    @Transactional
    public void deleteBudget(Long userId, Long budgetId) {
        Budget budget = findBudgetEntity(userId, budgetId);
        budgetCategoryRepository.deleteAll(budgetCategoryRepository.findByBudgetIdAndUserId(budgetId, userId));
        budgetRepository.delete(budget);
    }

    private void validateBudgetRequest(BudgetRequest request) {
        if (request.getTotalLimit() == null || request.getTotalLimit().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Budget total limit must be strictly greater than zero.");
        }
        if (request.getName() == null || request.getName().isBlank() || request.getStartDate() == null || request.getEndDate() == null) {
            throw new BusinessRuleException("Budget name and date range are required.");
        }
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new BusinessRuleException("Budget end date cannot be before start date.");
        }
    }

    @Transactional(readOnly = true)
    public Budget findBudgetEntity(Long userId, Long budgetId) {
        Budget budget = budgetRepository.findById(budgetId)
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found with id: " + budgetId));

        if (!budget.getUser().getId().equals(userId)) {
            throw new UnauthorizedOperationException("Budget does not belong to the requesting student.");
        }
        return budget;
    }

    @Transactional
    public BudgetCategoryResponse assignCategoryToBudget(Long userId, Long budgetId, BudgetCategoryRequest request) {
        Budget budget = findBudgetEntity(userId, budgetId);

        if (request.getSpendingLimit() == null || request.getSpendingLimit().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Category spending limit must be strictly greater than zero.");
        }

        // Validate that category belongs to this student
        Category category = categoryService.findCategoryEntity(userId, request.getCategoryId());

        // Business Rule: Budget category limits can only be set for EXPENSE categories
        if (category.getCategoryType() != CategoryType.EXPENSE) {
            throw new BusinessRuleException("Budget limits can only be assigned to EXPENSE categories.");
        }

        // Check for duplicate category in the same budget
        if (budgetCategoryRepository.findByBudgetIdAndCategoryIdAndUserId(budgetId, category.getId(), userId).isPresent()) {
            throw new BusinessRuleException("This category is already assigned to the budget.");
        }

        BudgetCategory budgetCategory = new BudgetCategory(
                budget.getUser(),
                budget,
                category,
                request.getSpendingLimit().setScale(2, RoundingMode.HALF_UP)
        );

        BudgetCategory saved = budgetCategoryRepository.save(budgetCategory);
        return calculateCategoryStatus(saved, budget);
    }

    @Transactional(readOnly = true)
    public BudgetStatusResponse getBudgetStatus(Long userId, Long budgetId) {
        Budget budget = findBudgetEntity(userId, budgetId);

        // Fetch transactions in this budget's date window
        List<Transaction> transactions = transactionRepository
                .findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(
                        userId, budget.getStartDate(), budget.getEndDate());

        BigDecimal totalSpent = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (Transaction tx : transactions) {
            if (tx.getCategory().getCategoryType() == CategoryType.EXPENSE) {
                totalSpent = totalSpent.add(tx.getAmount());
            }
        }

        BigDecimal remainingBalance = budget.getTotalLimit().subtract(totalSpent);
        BigDecimal percentageUsed = calculatePercentage(totalSpent, budget.getTotalLimit());

        // Calculate statuses for assigned categories
        List<BudgetCategory> budgetCategories = budgetCategoryRepository.findByBudgetIdAndUserId(budgetId, userId);
        List<BudgetCategoryResponse> categoryResponses = new ArrayList<>();

        for (BudgetCategory bc : budgetCategories) {
            BigDecimal catSpent = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            for (Transaction tx : transactions) {
                if (tx.getCategory().getId().equals(bc.getCategory().getId())) {
                    catSpent = catSpent.add(tx.getAmount());
                }
            }
            BigDecimal catRemaining = bc.getSpendingLimit().subtract(catSpent);
            BigDecimal catPercentage = calculatePercentage(catSpent, bc.getSpendingLimit());

            categoryResponses.add(new BudgetCategoryResponse(
                    bc.getId(),
                    budget.getId(),
                    bc.getCategory().getId(),
                    bc.getCategory().getName(),
                    bc.getSpendingLimit(),
                    catSpent,
                    catRemaining,
                    catPercentage
            ));
        }

        return new BudgetStatusResponse(
                budget.getId(),
                userId,
                budget.getName(),
                budget.getTotalLimit(),
                budget.getStartDate(),
                budget.getEndDate(),
                totalSpent,
                remainingBalance,
                percentageUsed,
                categoryResponses
        );
    }

    private BudgetCategoryResponse calculateCategoryStatus(BudgetCategory bc, Budget budget) {
        List<Transaction> transactions = transactionRepository
                .findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(
                        budget.getUser().getId(), budget.getStartDate(), budget.getEndDate());

        BigDecimal catSpent = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (Transaction tx : transactions) {
            if (tx.getCategory().getId().equals(bc.getCategory().getId())) {
                catSpent = catSpent.add(tx.getAmount());
            }
        }
        BigDecimal catRemaining = bc.getSpendingLimit().subtract(catSpent);
        BigDecimal catPercentage = calculatePercentage(catSpent, bc.getSpendingLimit());

        return new BudgetCategoryResponse(
                bc.getId(),
                budget.getId(),
                bc.getCategory().getId(),
                bc.getCategory().getName(),
                bc.getSpendingLimit(),
                catSpent,
                catRemaining,
                catPercentage
        );
    }

    private BigDecimal calculatePercentage(BigDecimal part, BigDecimal total) {
        if (total == null || total.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return part.multiply(BigDecimal.valueOf(100))
                .divide(total, 2, RoundingMode.HALF_UP);
    }
}

