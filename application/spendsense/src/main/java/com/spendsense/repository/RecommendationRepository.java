package com.spendsense.repository;

import com.spendsense.entity.Recommendation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

@Repository
public interface RecommendationRepository extends JpaRepository<Recommendation, Long> {

    List<Recommendation> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Recommendation> findByUserIdAndIsDismissedFalseOrderByCreatedAtDesc(Long userId);

    Optional<Recommendation> findByIdAndUserId(Long id, Long userId);

    @Query("select case when count(r) > 0 then true else false end from Recommendation r " +
            "where r.user.id = :userId and r.budget.id = :budgetId and r.ruleCode = :ruleCode " +
            "and r.periodStart = :start and r.periodEnd = :end")
    boolean existsBudgetAlert(@Param("userId") Long userId, @Param("budgetId") Long budgetId,
                              @Param("ruleCode") String ruleCode, @Param("start") java.time.LocalDate start,
                              @Param("end") java.time.LocalDate end);

    @Query("select case when count(r) > 0 then true else false end from Recommendation r " +
            "where r.user.id = :userId and r.budget is null and r.ruleCode = :ruleCode " +
            "and r.periodStart = :start and r.periodEnd = :end")
    boolean existsPeriodInsight(@Param("userId") Long userId, @Param("ruleCode") String ruleCode,
                                @Param("start") java.time.LocalDate start, @Param("end") java.time.LocalDate end);
}

