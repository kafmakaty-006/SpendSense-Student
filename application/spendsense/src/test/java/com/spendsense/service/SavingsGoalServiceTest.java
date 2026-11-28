package com.spendsense.service;

import com.spendsense.dto.SavingsGoalRequest;
import com.spendsense.entity.SavingsGoal;
import com.spendsense.entity.User;
import com.spendsense.exception.BusinessRuleException;
import com.spendsense.exception.ResourceNotFoundException;
import com.spendsense.repository.SavingsGoalRepository;
import com.spendsense.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SavingsGoalServiceTest {
    @Mock SavingsGoalRepository repository;
    @Mock UserRepository users;
    @InjectMocks SavingsGoalService service;

    @Test void createsGoalForAuthenticatedOwnerAndInitializesProgress() {
        User user = new User(); user.setId(7L);
        when(users.findById(7L)).thenReturn(Optional.of(user));
        when(repository.save(any(SavingsGoal.class))).thenAnswer(call -> call.getArgument(0));
        var result = service.create(7L, new SavingsGoalRequest("Laptop", new BigDecimal("1000"), null));
        assertEquals("Laptop", result.getName());
        assertEquals(0, result.getSavedAmount().compareTo(BigDecimal.ZERO.setScale(2)));
        assertEquals(0, result.getRemainingAmount().compareTo(new BigDecimal("1000.00")));
    }

    @Test void recordsContributionAndReportsProgress() {
        User user = new User(); user.setId(7L);
        SavingsGoal goal = new SavingsGoal(user, "Books", new BigDecimal("100"), null);
        when(repository.findByIdAndUserId(4L, 7L)).thenReturn(Optional.of(goal));
        when(repository.save(any(SavingsGoal.class))).thenAnswer(call -> call.getArgument(0));
        var result = service.contribute(7L, 4L, new BigDecimal("25.50"));
        assertEquals(0, result.getSavedAmount().compareTo(new BigDecimal("25.50")));
        assertEquals(0, result.getRemainingAmount().compareTo(new BigDecimal("74.50")));
        assertEquals(0, result.getPercentage().compareTo(new BigDecimal("25.50")));
    }

    @Test void rejectsInvalidAndOverTargetContributions() {
        User user = new User(); user.setId(7L);
        SavingsGoal goal = new SavingsGoal(user, "Books", new BigDecimal("100"), null);
        when(repository.findByIdAndUserId(4L, 7L)).thenReturn(Optional.of(goal));
        assertThrows(BusinessRuleException.class, () -> service.contribute(7L, 4L, BigDecimal.ZERO));
        assertThrows(BusinessRuleException.class, () -> service.contribute(7L, 4L, new BigDecimal("101")));
        verify(repository, never()).save(any());
    }

    @Test void anotherStudentsGoalCannotBeFoundOrChanged() {
        when(repository.findByIdAndUserId(4L, 7L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.delete(7L, 4L));
        verify(repository, never()).delete(any(SavingsGoal.class));
    }

    @Test void ownerCanEditAndDeleteGoalButCannotLowerTargetBelowSavedAmount() {
        User user = new User(); user.setId(7L);
        SavingsGoal goal = new SavingsGoal(user, "Old name", new BigDecimal("100"), null);
        goal.setSavedAmount(new BigDecimal("40.00"));
        when(repository.findByIdAndUserId(4L, 7L)).thenReturn(Optional.of(goal));
        when(repository.save(any(SavingsGoal.class))).thenAnswer(call -> call.getArgument(0));
        var updated = service.update(7L, 4L, new SavingsGoalRequest("Updated name", new BigDecimal("120"), null));
        assertEquals("Updated name", updated.getName());
        assertThrows(BusinessRuleException.class,
                () -> service.update(7L, 4L, new SavingsGoalRequest("Too small", new BigDecimal("30"), null)));
        service.delete(7L, 4L);
        verify(repository).delete(goal);
    }
}
