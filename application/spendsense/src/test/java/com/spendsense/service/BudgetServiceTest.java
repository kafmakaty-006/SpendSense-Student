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
import com.spendsense.exception.UnauthorizedOperationException;
import com.spendsense.repository.BudgetCategoryRepository;
import com.spendsense.repository.BudgetRepository;
import com.spendsense.repository.TransactionRepository;
import com.spendsense.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BudgetServiceTest {

    @Mock
    private BudgetRepository budgetRepository;

    @Mock
    private BudgetCategoryRepository budgetCategoryRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CategoryService categoryService;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private BudgetService budgetService;

    private User alice;
    private Budget budget;
    private Category foodExpense;
    private Category allowanceIncome;

    @BeforeEach
    void setUp() {
        alice = new User();
        alice.setId(1L);

        LocalDate start = LocalDate.of(2026, 11, 1);
        LocalDate end = LocalDate.of(2026, 11, 30);
        budget = new Budget(alice, "Monthly Budget", new BigDecimal("500.00"), start, end);
        budget.setId(10L);

        foodExpense = new Category(alice, "Food", CategoryType.EXPENSE);
        foodExpense.setId(5L);

        allowanceIncome = new Category(alice, "Allowance", CategoryType.INCOME);
        allowanceIncome.setId(6L);
    }

    @Test
    @DisplayName("Should reject budget where end date is before start date")
    void testBudgetDateValidation() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));

        BudgetRequest invalidDates = new BudgetRequest(
                "Invalid Budget",
                new BigDecimal("500.00"),
                LocalDate.of(2026, 11, 30),
                LocalDate.of(2026, 11, 1)
        );

        assertThrows(BusinessRuleException.class, () -> budgetService.createBudget(1L, invalidDates));
    }

    @Test
    @DisplayName("Should reject assigning an INCOME category to a budget")
    void testAssignIncomeCategoryThrowsException() {
        when(budgetRepository.findById(10L)).thenReturn(Optional.of(budget));
        when(categoryService.findCategoryEntity(1L, 6L)).thenReturn(allowanceIncome);

        BudgetCategoryRequest request = new BudgetCategoryRequest(6L, new BigDecimal("100.00"));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> budgetService.assignCategoryToBudget(1L, 10L, request));
        assertTrue(ex.getMessage().contains("EXPENSE"));
    }

    @Test
    @DisplayName("Should prevent assigning duplicate categories to the same budget")
    void testDuplicateCategoryAssignment() {
        when(budgetRepository.findById(10L)).thenReturn(Optional.of(budget));
        when(categoryService.findCategoryEntity(1L, 5L)).thenReturn(foodExpense);
        when(budgetCategoryRepository.findByBudgetIdAndCategoryIdAndUserId(10L, 5L, 1L))
                .thenReturn(Optional.of(new BudgetCategory()));

        BudgetCategoryRequest request = new BudgetCategoryRequest(5L, new BigDecimal("200.00"));

        assertThrows(BusinessRuleException.class,
                () -> budgetService.assignCategoryToBudget(1L, 10L, request));
    }

    @Test
    @DisplayName("Should correctly calculate budget usage and remaining limits")
    void testBudgetLimitCalculations() {
        when(budgetRepository.findById(10L)).thenReturn(Optional.of(budget));

        Transaction tx1 = new Transaction(alice, foodExpense, new BigDecimal("250.00"), "Groceries", LocalDate.of(2026, 11, 5));

        when(transactionRepository.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(
                1L, budget.getStartDate(), budget.getEndDate()))
                .thenReturn(Collections.singletonList(tx1));

        BudgetCategory bc = new BudgetCategory(alice, budget, foodExpense, new BigDecimal("300.00"));
        bc.setId(100L);
        when(budgetCategoryRepository.findByBudgetIdAndUserId(10L, 1L))
                .thenReturn(Collections.singletonList(bc));

        BudgetStatusResponse status = budgetService.getBudgetStatus(1L, 10L);

        assertEquals(new BigDecimal("500.00"), status.getTotalLimit());
        assertEquals(new BigDecimal("250.00"), status.getTotalSpent());
        assertEquals(new BigDecimal("250.00"), status.getRemainingBalance());
        assertEquals(new BigDecimal("50.00"), status.getPercentageUsed());

        assertEquals(1, status.getCategoryStatuses().size());
        BudgetCategoryResponse catStatus = status.getCategoryStatuses().get(0);
        assertEquals(new BigDecimal("300.00"), catStatus.getSpendingLimit());
        assertEquals(new BigDecimal("250.00"), catStatus.getCurrentSpent());
        assertEquals(new BigDecimal("50.00"), catStatus.getRemainingLimit());
        assertEquals(new BigDecimal("83.33"), catStatus.getPercentageUsed());
    }

    @Test
    @DisplayName("Should reject budget with null dates")
    void testNullBudgetDatesFail() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));

        BudgetRequest nullStart = new BudgetRequest("Budget", new BigDecimal("300.00"), null, LocalDate.now());
        assertThrows(BusinessRuleException.class, () -> budgetService.createBudget(1L, nullStart));

        BudgetRequest nullEnd = new BudgetRequest("Budget", new BigDecimal("300.00"), LocalDate.now(), null);
        assertThrows(BusinessRuleException.class, () -> budgetService.createBudget(1L, nullEnd));
    }

    @Test
    @DisplayName("Should prevent cross-student budget access")
    void testCrossStudentBudgetAccessBlocked() {
        User bob = new User();
        bob.setId(2L);

        Budget bobsBudget = new Budget(bob, "Bob's Budget", new BigDecimal("500.00"), LocalDate.now(), LocalDate.now().plusDays(30));
        bobsBudget.setId(200L);

        when(budgetRepository.findById(200L)).thenReturn(Optional.of(bobsBudget));

        assertThrows(UnauthorizedOperationException.class, () -> budgetService.findBudgetEntity(1L, 200L));
    }
}

