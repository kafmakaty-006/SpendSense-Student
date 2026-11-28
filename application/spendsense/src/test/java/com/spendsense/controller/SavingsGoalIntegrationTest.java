package com.spendsense.controller;

import com.spendsense.entity.Currency;
import com.spendsense.entity.SavingsGoal;
import com.spendsense.entity.User;
import com.spendsense.repository.CurrencyRepository;
import com.spendsense.repository.SavingsGoalRepository;
import com.spendsense.repository.UserRepository;
import com.spendsense.security.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SavingsGoalIntegrationTest {
    @Autowired private WebApplicationContext context;
    @Autowired private UserRepository users;
    @Autowired private CurrencyRepository currencies;
    @Autowired private SavingsGoalRepository goals;
    private MockMvc mvc;
    private User owner;
    private CustomUserDetails principal;

    @BeforeEach void setUp() {
        mvc = webAppContextSetup(context).apply(springSecurity()).build();
        Currency currency = currencies.findById("GHS").orElseGet(() -> currencies.save(new Currency("GHS", "Ghana Cedi", "GH₵")));
        owner = users.save(new User("Goal Owner", "goal-owner@example.test", "test-hash", currency));
        principal = new CustomUserDetails(owner);
    }

    @Test void goalPageRendersAndCreationAndContributionPersistProgress() throws Exception {
        mvc.perform(get("/goals").with(user(principal)))
                .andExpect(status().isOk()).andExpect(view().name("goals"));
        mvc.perform(post("/goals/create").with(user(principal)).with(csrf())
                        .param("name", "Books").param("targetAmount", "120.00").param("targetDate", "2027-05-01"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/goals"));
        SavingsGoal goal = goals.findByUserIdOrderByCreatedAtDesc(owner.getId()).getFirst();
        mvc.perform(post("/goals/{id}/contributions", goal.getId()).with(user(principal)).with(csrf()).param("amount", "25.00"))
                .andExpect(status().is3xxRedirection());
        SavingsGoal saved = goals.findByIdAndUserId(goal.getId(), owner.getId()).orElseThrow();
        assertEquals(0, saved.getSavedAmount().compareTo(new BigDecimal("25.00")));
    }

    @Test void oneStudentCannotEditOrContributeToAnotherStudentsGoal() throws Exception {
        Currency currency = owner.getCurrency();
        User other = users.save(new User("Other Student", "other-goal@example.test", "test-hash", currency));
        SavingsGoal otherGoal = goals.save(new SavingsGoal(other, "Private goal", new BigDecimal("100.00"), null));
        mvc.perform(post("/goals/{id}/contributions", otherGoal.getId()).with(user(principal)).with(csrf()).param("amount", "10.00"))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attribute("errorMessage", "Savings goal not found."));
        assertEquals(0, goals.findById(otherGoal.getId()).orElseThrow().getSavedAmount().compareTo(BigDecimal.ZERO.setScale(2)));
    }

    @Test void recommendationsAndProfilePagesRenderForAuthenticatedStudent() throws Exception {
        mvc.perform(get("/recommendations").with(user(principal)))
                .andExpect(status().isOk()).andExpect(view().name("recommendations"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Monthly spending insights")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Not enough history yet")));
        mvc.perform(get("/profile").with(user(principal)))
                .andExpect(status().isOk()).andExpect(view().name("profile"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Change password")));
    }
}
