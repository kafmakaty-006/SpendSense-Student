package com.spendsense.service;

import com.spendsense.dto.BudgetCategoryResponse;
import com.spendsense.dto.BudgetStatusResponse;
import com.spendsense.dto.RecommendationResponse;
import com.spendsense.entity.Budget;
import com.spendsense.entity.Category;
import com.spendsense.entity.CategoryType;
import com.spendsense.entity.Recommendation;
import com.spendsense.entity.RecommendationType;
import com.spendsense.entity.Transaction;
import com.spendsense.entity.User;
import com.spendsense.exception.UnauthorizedOperationException;
import com.spendsense.repository.RecommendationRepository;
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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {

    @Mock
    private RecommendationRepository recommendationRepository;

    @Mock
    private BudgetService budgetService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private RecommendationService recommendationService;

    private User alice;
    private Budget budget;

    @BeforeEach
    void setUp() {
        alice = new User();
        alice.setId(1L);

        budget = new Budget(alice, "Food Budget", new BigDecimal("400.00"),
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
        budget.setId(10L);
    }

    @Test
    @DisplayName("Should generate ALERT when budget limit is exceeded")
    void testBudgetExceededAlert() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(budgetService.findBudgetEntity(1L, 10L)).thenReturn(budget);

        BudgetStatusResponse exceededStatus = new BudgetStatusResponse(
                10L, 1L, "Food Budget", new BigDecimal("400.00"),
                budget.getStartDate(), budget.getEndDate(),
                new BigDecimal("450.00"), new BigDecimal("-50.00"),
                new BigDecimal("112.50"), Collections.emptyList()
        );
        when(budgetService.getBudgetStatus(1L, 10L)).thenReturn(exceededStatus);

        when(recommendationRepository.save(any(Recommendation.class))).thenAnswer(invocation -> {
            Recommendation r = invocation.getArgument(0);
            r.setId(101L);
            return r;
        });

        List<RecommendationResponse> recs = recommendationService.generateBudgetRecommendations(1L, 10L);

        assertEquals(1, recs.size());
        assertEquals("BUDGET_LIMIT_REACHED", recs.get(0).getRuleCode());
        assertEquals(RecommendationType.ALERT, recs.get(0).getRecommendationType());
    }

    @Test
    @DisplayName("Should generate WARNING when budget is approaching limit (>= 80%)")
    void testBudgetApproachingLimitWarning() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(budgetService.findBudgetEntity(1L, 10L)).thenReturn(budget);

        BudgetStatusResponse warningStatus = new BudgetStatusResponse(
                10L, 1L, "Food Budget", new BigDecimal("400.00"),
                budget.getStartDate(), budget.getEndDate(),
                new BigDecimal("340.00"), new BigDecimal("60.00"),
                new BigDecimal("85.00"), Collections.emptyList()
        );
        when(budgetService.getBudgetStatus(1L, 10L)).thenReturn(warningStatus);
        when(recommendationRepository.existsBudgetAlert(1L, 10L, "BUDGET_APPROACHING_LIMIT",
                budget.getStartDate(), budget.getEndDate())).thenReturn(false, true);

        when(recommendationRepository.save(any(Recommendation.class))).thenAnswer(invocation -> {
            Recommendation r = invocation.getArgument(0);
            r.setId(102L);
            return r;
        });

        List<RecommendationResponse> recs = recommendationService.generateBudgetRecommendations(1L, 10L);
        List<RecommendationResponse> duplicateScan = recommendationService.generateBudgetRecommendations(1L, 10L);

        assertEquals(1, recs.size());
        assertEquals("BUDGET_APPROACHING_LIMIT", recs.get(0).getRuleCode());
        assertEquals(RecommendationType.WARNING, recs.get(0).getRecommendationType());
        assertTrue(duplicateScan.isEmpty());
        verify(recommendationRepository, times(1)).save(any(Recommendation.class));
    }

    @Test
    @DisplayName("Exactly 100 percent creates a limit reached alert")
    void exactBudgetLimitCreatesOneAlert() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(budgetService.findBudgetEntity(1L, 10L)).thenReturn(budget);
        BudgetStatusResponse exactlyAtLimit = new BudgetStatusResponse(
                10L, 1L, "Food Budget", new BigDecimal("400.00"), budget.getStartDate(), budget.getEndDate(),
                new BigDecimal("400.00"), BigDecimal.ZERO, new BigDecimal("100.00"), Collections.emptyList());
        BudgetStatusResponse aboveLimit = new BudgetStatusResponse(
                10L, 1L, "Food Budget", new BigDecimal("400.00"), budget.getStartDate(), budget.getEndDate(),
                new BigDecimal("420.00"), new BigDecimal("-20.00"), new BigDecimal("105.00"), Collections.emptyList());
        when(budgetService.getBudgetStatus(1L, 10L)).thenReturn(exactlyAtLimit, aboveLimit);
        when(recommendationRepository.existsBudgetAlert(1L, 10L, "BUDGET_LIMIT_REACHED",
                budget.getStartDate(), budget.getEndDate())).thenReturn(false, true);
        when(recommendationRepository.save(any(Recommendation.class))).thenAnswer(call -> {
            Recommendation saved = call.getArgument(0); saved.setId(205L); return saved;
        });
        List<RecommendationResponse> recs = recommendationService.generateBudgetRecommendations(1L, 10L);
        List<RecommendationResponse> repeatAboveThreshold = recommendationService.generateBudgetRecommendations(1L, 10L);
        assertEquals(1, recs.size());
        assertEquals("BUDGET_LIMIT_REACHED", recs.getFirst().getRuleCode());
        assertEquals(RecommendationType.ALERT, recs.getFirst().getRecommendationType());
        assertTrue(repeatAboveThreshold.isEmpty());
        verify(recommendationRepository, times(1)).save(any(Recommendation.class));
    }

    @Test
    @DisplayName("Should generate WARNING when spending increases by > 15%")
    void testSpendingTrendIncrease() {
        LocalDate cStart = LocalDate.of(2026, 11, 1);
        LocalDate cEnd = LocalDate.of(2026, 11, 15);
        LocalDate pStart = LocalDate.of(2026, 10, 15);
        LocalDate pEnd = LocalDate.of(2026, 10, 31);

        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));

        Category expenseCat = new Category(alice, "Living", CategoryType.EXPENSE);
        Transaction currentTx = new Transaction(alice, expenseCat, new BigDecimal("300.00"), "desc", cStart);
        Transaction previousTx = new Transaction(alice, expenseCat, new BigDecimal("200.00"), "desc", pStart);

        when(transactionRepository.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(1L, cStart, cEnd))
                .thenReturn(Collections.singletonList(currentTx));
        when(transactionRepository.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(1L, pStart, pEnd))
                .thenReturn(Collections.singletonList(previousTx));

        when(recommendationRepository.save(any(Recommendation.class))).thenAnswer(invocation -> {
            Recommendation r = invocation.getArgument(0);
            r.setId(103L);
            return r;
        });

        List<RecommendationResponse> recs = recommendationService.generatePeriodComparisonRecommendations(
                1L, cStart, cEnd, pStart, pEnd);

        assertEquals(2, recs.size());
        assertTrue(recs.stream().anyMatch(rec -> "SPENDING_INCREASED".equals(rec.getRuleCode())));
        assertTrue(recs.stream().anyMatch(rec -> rec.getRuleCode().startsWith("CATEGORY_SPEND_UP_")));
        assertTrue(recs.stream().allMatch(rec -> rec.getRecommendationType() == RecommendationType.WARNING));
    }

    @Test
    @DisplayName("Should dismiss recommendation and set dismissed timestamp")
    void testDismissRecommendation() {
        Recommendation rec = new Recommendation(
                alice, budget, "RULE", RecommendationType.INFO, "Title", "Msg", "Reason"
        );
        rec.setId(55L);
        rec.setIsDismissed(false);

        when(recommendationRepository.findById(55L)).thenReturn(Optional.of(rec));
        when(recommendationRepository.save(any(Recommendation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RecommendationResponse response = recommendationService.dismissRecommendation(1L, 55L);

        assertTrue(response.getIsDismissed());
    }

    @Test
    @DisplayName("Should block cross-student recommendation dismissal")
    void testCrossStudentRecommendationDismissalBlocked() {
        User bob = new User();
        bob.setId(2L);

        Recommendation bobsRec = new Recommendation(
                bob, budget, "RULE", RecommendationType.INFO, "Title", "Msg", "Reason"
        );
        bobsRec.setId(99L);

        when(recommendationRepository.findById(99L)).thenReturn(Optional.of(bobsRec));

        assertThrows(UnauthorizedOperationException.class,
                () -> recommendationService.dismissRecommendation(1L, 99L));
    }

    @Test
    @DisplayName("Should generate INFO recommendation when spending decreases by > 10%")
    void testSpendingTrendDecrease() {
        LocalDate cStart = LocalDate.of(2026, 11, 1);
        LocalDate cEnd = LocalDate.of(2026, 11, 15);
        LocalDate pStart = LocalDate.of(2026, 10, 15);
        LocalDate pEnd = LocalDate.of(2026, 10, 31);

        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));

        Category expenseCat = new Category(alice, "Living", CategoryType.EXPENSE);
        Transaction currentTx = new Transaction(alice, expenseCat, new BigDecimal("150.00"), "desc", cStart);
        Transaction previousTx = new Transaction(alice, expenseCat, new BigDecimal("200.00"), "desc", pStart);

        when(transactionRepository.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(1L, cStart, cEnd))
                .thenReturn(Collections.singletonList(currentTx));
        when(transactionRepository.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(1L, pStart, pEnd))
                .thenReturn(Collections.singletonList(previousTx));

        when(recommendationRepository.save(any(Recommendation.class))).thenAnswer(invocation -> {
            Recommendation r = invocation.getArgument(0);
            r.setId(104L);
            return r;
        });

        List<RecommendationResponse> recs = recommendationService.generatePeriodComparisonRecommendations(
                1L, cStart, cEnd, pStart, pEnd);

        assertEquals(1, recs.size());
        assertEquals("SPENDING_DECREASED", recs.get(0).getRuleCode());
        assertEquals(RecommendationType.INFO, recs.get(0).getRecommendationType());
    }
}

