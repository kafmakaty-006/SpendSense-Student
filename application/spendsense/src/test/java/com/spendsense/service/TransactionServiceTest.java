package com.spendsense.service;

import com.spendsense.dto.FinancialSummaryResponse;
import com.spendsense.dto.TransactionRequest;
import com.spendsense.dto.TransactionResponse;
import com.spendsense.entity.Category;
import com.spendsense.entity.CategoryType;
import com.spendsense.entity.Transaction;
import com.spendsense.entity.User;
import com.spendsense.exception.BusinessRuleException;
import com.spendsense.exception.UnauthorizedOperationException;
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
import java.util.Arrays;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CategoryService categoryService;

    @InjectMocks
    private TransactionService transactionService;

    private User alice;
    private Category foodExpense;
    private Category stipendIncome;

    @BeforeEach
    void setUp() {
        alice = new User();
        alice.setId(1L);

        foodExpense = new Category(alice, "Food", CategoryType.EXPENSE);
        foodExpense.setId(10L);

        stipendIncome = new Category(alice, "Stipend", CategoryType.INCOME);
        stipendIncome.setId(11L);
    }

    @Test
    @DisplayName("Should reject invalid or zero transaction amount")
    void testInvalidTransactionAmount() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));

        TransactionRequest zeroRequest = new TransactionRequest(10L, BigDecimal.ZERO, "Zero test", LocalDate.now());
        assertThrows(BusinessRuleException.class, () -> transactionService.recordTransaction(1L, zeroRequest));

        TransactionRequest negativeRequest = new TransactionRequest(10L, new BigDecimal("-10.00"), "Negative test", LocalDate.now());
        assertThrows(BusinessRuleException.class, () -> transactionService.recordTransaction(1L, negativeRequest));
    }

    @Test
    @DisplayName("Should reject recording transaction with another student's category")
    void testRecordTransactionWithForeignCategoryFails() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(categoryService.findCategoryEntity(1L, 99L))
                .thenThrow(new UnauthorizedOperationException("Category does not belong to student"));

        TransactionRequest request = new TransactionRequest(99L, new BigDecimal("25.00"), "Test", LocalDate.now());
        assertThrows(UnauthorizedOperationException.class, () -> transactionService.recordTransaction(1L, request));
    }

    @Test
    @DisplayName("Should calculate total income, total expense, and net balance correctly")
    void testFinancialSummaryCalculation() {
        LocalDate start = LocalDate.of(2026, 11, 1);
        LocalDate end = LocalDate.of(2026, 11, 30);

        Transaction income1 = new Transaction(alice, stipendIncome, new BigDecimal("1000.00"), "Grant", start);
        Transaction expense1 = new Transaction(alice, foodExpense, new BigDecimal("150.50"), "Groceries", start.plusDays(2));
        Transaction expense2 = new Transaction(alice, foodExpense, new BigDecimal("49.50"), "Lunch", start.plusDays(3));

        when(transactionRepository.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(1L, start, end))
                .thenReturn(Arrays.asList(income1, expense1, expense2));

        FinancialSummaryResponse summary = transactionService.calculateFinancialSummary(1L, start, end);

        assertNotNull(summary);
        assertEquals(new BigDecimal("1000.00"), summary.getTotalIncome());
        assertEquals(new BigDecimal("200.00"), summary.getTotalExpense());
        assertEquals(new BigDecimal("800.00"), summary.getNetBalance());
        assertEquals(3, summary.getTransactionCount());
    }

    @Test
    @DisplayName("Should reject null transaction date")
    void testNullTransactionDateFails() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));

        TransactionRequest request = new TransactionRequest(10L, new BigDecimal("25.00"), "Test", null);
        assertThrows(BusinessRuleException.class, () -> transactionService.recordTransaction(1L, request));
    }

    @Test
    @DisplayName("Should prevent cross-student transaction retrieval")
    void testCrossStudentTransactionAccessBlocked() {
        User bob = new User();
        bob.setId(2L);

        Transaction bobsTx = new Transaction(bob, foodExpense, new BigDecimal("50.00"), "Bob's meal", LocalDate.now());
        bobsTx.setId(500L);

        when(transactionRepository.findById(500L)).thenReturn(Optional.of(bobsTx));

        assertThrows(UnauthorizedOperationException.class, () -> transactionService.getTransactionById(1L, 500L));
    }

    @Test
    @DisplayName("Should update only a transaction owned by the requesting student")
    void testUpdateOwnedTransaction() {
        Transaction tx = new Transaction(alice, foodExpense, new BigDecimal("20.00"), "Snack", LocalDate.now());
        tx.setId(25L);
        when(transactionRepository.findByIdAndUserId(25L, 1L)).thenReturn(Optional.of(tx));
        when(categoryService.findCategoryEntity(1L, 11L)).thenReturn(stipendIncome);
        when(transactionRepository.save(tx)).thenReturn(tx);

        TransactionResponse result = transactionService.updateTransaction(1L, 25L,
                new TransactionRequest(11L, new BigDecimal("30.00"), "Correction", LocalDate.now().minusDays(1)));

        assertEquals("Correction", result.getDescription());
        assertEquals(new BigDecimal("30.00"), result.getAmount());
        assertEquals(11L, result.getCategoryId());
    }

    @Test
    @DisplayName("Should reject transaction deletion when the record is not owned")
    void testDeleteForeignTransactionBlocked() {
        when(transactionRepository.findByIdAndUserId(500L, 1L)).thenReturn(Optional.empty());
        assertThrows(com.spendsense.exception.ResourceNotFoundException.class,
                () -> transactionService.deleteTransaction(1L, 500L));
        verify(transactionRepository, never()).delete(any(Transaction.class));
    }
}

