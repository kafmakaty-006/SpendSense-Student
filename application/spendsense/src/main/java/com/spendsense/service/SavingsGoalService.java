package com.spendsense.service;

import com.spendsense.dto.SavingsGoalRequest;
import com.spendsense.dto.SavingsGoalResponse;
import com.spendsense.entity.SavingsGoal;
import com.spendsense.entity.User;
import com.spendsense.exception.BusinessRuleException;
import com.spendsense.exception.ResourceNotFoundException;
import com.spendsense.repository.SavingsGoalRepository;
import com.spendsense.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class SavingsGoalService {
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999999.99");
    private final SavingsGoalRepository goalRepository;
    private final UserRepository userRepository;
    public SavingsGoalService(SavingsGoalRepository goalRepository, UserRepository userRepository) {
        this.goalRepository = goalRepository; this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<SavingsGoalResponse> getGoals(Long userId) {
        return goalRepository.findByUserIdOrderByCreatedAtDesc(userId).stream().map(this::map).toList();
    }

    @Transactional
    public SavingsGoalResponse create(Long userId, SavingsGoalRequest request) {
        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        validate(request);
        return map(goalRepository.save(new SavingsGoal(user, request.getName().trim(), money(request.getTargetAmount()), request.getTargetDate())));
    }

    @Transactional
    public SavingsGoalResponse update(Long userId, Long goalId, SavingsGoalRequest request) {
        SavingsGoal goal = ownedGoal(userId, goalId);
        validate(request);
        BigDecimal target = money(request.getTargetAmount());
        if (target.compareTo(goal.getSavedAmount()) < 0) throw new BusinessRuleException("Target amount cannot be less than the amount already saved.");
        goal.setName(request.getName().trim()); goal.setTargetAmount(target); goal.setTargetDate(request.getTargetDate());
        return map(goalRepository.save(goal));
    }

    @Transactional
    public SavingsGoalResponse contribute(Long userId, Long goalId, BigDecimal amount) {
        SavingsGoal goal = ownedGoal(userId, goalId);
        BigDecimal contribution = money(amount);
        if (contribution.signum() <= 0) throw new BusinessRuleException("Contribution must be greater than zero.");
        if (goal.getSavedAmount().add(contribution).compareTo(goal.getTargetAmount()) > 0)
            throw new BusinessRuleException("Contribution is greater than the amount remaining for this goal.");
        goal.setSavedAmount(goal.getSavedAmount().add(contribution));
        return map(goalRepository.save(goal));
    }

    @Transactional
    public void delete(Long userId, Long goalId) { goalRepository.delete(ownedGoal(userId, goalId)); }

    private SavingsGoal ownedGoal(Long userId, Long goalId) {
        return goalRepository.findByIdAndUserId(goalId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Savings goal not found."));
    }
    private void validate(SavingsGoalRequest request) {
        if (request == null || request.getName() == null || request.getName().isBlank() || request.getName().trim().length() > 100)
            throw new BusinessRuleException("Goal name is required and must be 100 characters or fewer.");
        BigDecimal target = request.getTargetAmount();
        if (target == null || target.signum() <= 0 || target.compareTo(MAX_AMOUNT) > 0)
            throw new BusinessRuleException("Target amount must be greater than zero and within the supported range.");
        if (money(target).signum() <= 0) throw new BusinessRuleException("Target amount must be at least 0.01.");
    }
    private BigDecimal money(BigDecimal amount) {
        if (amount == null) throw new BusinessRuleException("Amount is required.");
        BigDecimal result = amount.setScale(2, RoundingMode.HALF_UP);
        if (result.signum() <= 0) throw new BusinessRuleException("Amount must be at least 0.01.");
        if (result.compareTo(MAX_AMOUNT) > 0) throw new BusinessRuleException("Amount exceeds the supported range.");
        return result;
    }
    private SavingsGoalResponse map(SavingsGoal goal) {
        BigDecimal saved = goal.getSavedAmount();
        BigDecimal remaining = goal.getTargetAmount().subtract(saved).max(BigDecimal.ZERO);
        BigDecimal percent = saved.multiply(BigDecimal.valueOf(100)).divide(goal.getTargetAmount(), 2, RoundingMode.HALF_UP);
        return new SavingsGoalResponse(goal.getId(), goal.getName(), goal.getTargetAmount(), saved, remaining, percent, goal.getTargetDate());
    }
}
