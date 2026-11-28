package com.spendsense.repository;

import com.spendsense.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByUserIdOrderByTransactionDateDesc(Long userId);

    List<Transaction> findByUserIdAndTransactionDateBetweenOrderByTransactionDateDesc(
            Long userId, LocalDate startDate, LocalDate endDate);

    List<Transaction> findByUserIdAndCategoryIdOrderByTransactionDateDesc(Long userId, Long categoryId);

    @Query("select t from Transaction t join fetch t.category c where t.user.id = :userId " +
            "and (:categoryId is null or c.id = :categoryId) " +
            "and (:startDate is null or t.transactionDate >= :startDate) " +
            "and (:endDate is null or t.transactionDate <= :endDate) " +
            "and (:search is null or lower(coalesce(t.description, '')) like lower(concat('%', :search, '%')) " +
            "or lower(c.name) like lower(concat('%', :search, '%'))) " +
            "order by t.transactionDate desc, t.id desc")
    List<Transaction> searchByFilters(@Param("userId") Long userId,
                                      @Param("categoryId") Long categoryId,
                                      @Param("startDate") LocalDate startDate,
                                      @Param("endDate") LocalDate endDate,
                                      @Param("search") String search);

    Optional<Transaction> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserId(Long userId);

    boolean existsByCategoryId(Long categoryId);

    long countByUserId(Long userId);
}

