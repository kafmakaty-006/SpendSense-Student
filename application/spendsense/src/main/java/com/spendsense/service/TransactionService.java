package com.spendsense.service;

import com.spendsense.dto.FinancialSummaryResponse;
import com.spendsense.dto.TransactionRequest;
import com.spendsense.dto.TransactionResponse;
import com.spendsense.entity.Category;
import com.spendsense.entity.CategoryType;
import com.spendsense.entity.Transaction;
import com.spendsense.entity.User;
import com.spendsense.exception.BusinessRuleException;
import com.spendsense.exception.ResourceNotFoundException;
import com.spendsense.exception.UnauthorizedOperationException;
import com.spendsense.repository.TransactionRepository;
import com.spendsense.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final CategoryService categoryService;

    public TransactionService(TransactionRepository transactionRepository,
                              UserRepository userRepository,
                              CategoryService categoryService) {
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
        this.categoryService = categoryService;
    }

    @Transactional
    public TransactionResponse recordTransaction(Long userId, TransactionRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Transaction amount must be strictly greater than zero.");
        }

        if (request.getTransactionDate() == null) {
            throw new BusinessRuleException("Transaction date is required.");
        }

        // Enforce that category belongs to the same student
        Category category = categoryService.findCategoryEntity(userId, request.getCategoryId());

        BigDecimal scaledAmount = request.getAmount().setScale(2, RoundingMode.HALF_UP);

        Transaction transaction = new Transaction(
                user,
                category,
                scaledAmount,
                request.getDescription(),
                request.getTransactionDate()
        );

        Transaction saved = transactionRepository.save(transaction);
        return mapToResponse(saved);
    }

    @Transactional
    public TransactionResponse updateTransaction(Long userId, Long transactionId, TransactionRequest request) {
        Transaction transaction = transactionRepository.findByIdAndUserId(transactionId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found."));
        validateRequest(request);
        Category category = categoryService.findCategoryEntity(userId, request.getCategoryId());
        transaction.setCategory(category);
        transaction.setAmount(request.getAmount().setScale(2, RoundingMode.HALF_UP));
        transaction.setDescription(request.getDescription());
        transaction.setTransactionDate(request.getTransactionDate());
        return mapToResponse(transactionRepository.save(transaction));
    }

    @Transactional
    public void deleteTransaction(Long userId, Long transactionId) {
        Transaction transaction = transactionRepository.findByIdAndUserId(transactionId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found."));
        transactionRepository.delete(transaction);
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> searchTransactions(Long userId, Long categoryId, LocalDate startDate,
                                                         LocalDate endDate, String query) {
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new BusinessRuleException("End date cannot be before start date.");
        }
        if (categoryId != null && categoryId > 0) {
            categoryService.findCategoryEntity(userId, categoryId);
        } else {
            categoryId = null;
        }
        String normalized = query == null || query.isBlank() ? null : query.trim();
        return transactionRepository.searchByFilters(userId, categoryId, startDate, endDate, normalized).stream()
                .map(this::mapToResponse).toList();
    }

    private void validateRequest(TransactionRequest request) {
        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Transaction amount must be strictly greater than zero.");
        }
        if (request.getTransactionDate() == null) {
            throw new BusinessRuleException("Transaction date is required.");
        }
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactionsByUserId(Long userId) {
        return transactionRepository.findByUserIdOrderByTransactionDateDesc(userId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactionsByDateRange(Long userId, LocalDate startDate, LocalDate endDate) {
        if (endDate.isBefore(startDate)) {
            throw new BusinessRuleException("End date cannot be before start date.");
        }
        return transactionRepository.findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(userId, startDate, endDate).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactionsByCategory(Long userId, Long categoryId) {
        // Validate category ownership
        categoryService.findCategoryEntity(userId, categoryId);

        return transactionRepository.findByUserIdAndCategoryIdOrderByTransactionDateDesc(userId, categoryId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public TransactionResponse getTransactionById(Long userId, Long transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found with id: " + transactionId));

        if (!transaction.getUser().getId().equals(userId)) {
            throw new UnauthorizedOperationException("Transaction does not belong to the requesting student.");
        }
        return mapToResponse(transaction);
    }

    @Transactional(readOnly = true)
    public FinancialSummaryResponse calculateFinancialSummary(Long userId, LocalDate startDate, LocalDate endDate) {
        if (endDate.isBefore(startDate)) {
            throw new BusinessRuleException("End date cannot be before start date.");
        }

        List<Transaction> transactions = transactionRepository
                .findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(userId, startDate, endDate);

        BigDecimal totalIncome = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalExpense = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        for (Transaction tx : transactions) {
            BigDecimal amount = tx.getAmount();
            if (tx.getCategory().getCategoryType() == CategoryType.INCOME) {
                totalIncome = totalIncome.add(amount);
            } else if (tx.getCategory().getCategoryType() == CategoryType.EXPENSE) {
                totalExpense = totalExpense.add(amount);
            }
        }

        BigDecimal netBalance = totalIncome.subtract(totalExpense);

        return new FinancialSummaryResponse(
                totalIncome,
                totalExpense,
                netBalance,
                startDate,
                endDate,
                transactions.size()
        );
    }

    private TransactionResponse mapToResponse(Transaction tx) {
        return new TransactionResponse(
                tx.getId(),
                tx.getUser().getId(),
                tx.getCategory().getId(),
                tx.getCategory().getName(),
                tx.getCategory().getCategoryType(),
                tx.getAmount(),
                tx.getDescription(),
                tx.getTransactionDate(),
                tx.getCreatedAt()
        );
    }
}

