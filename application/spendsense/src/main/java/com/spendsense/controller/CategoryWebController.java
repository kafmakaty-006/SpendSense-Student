package com.spendsense.controller;

import com.spendsense.dto.CategoryRequest;
import com.spendsense.dto.CategoryResponse;
import com.spendsense.dto.UserResponse;
import com.spendsense.entity.CategoryType;
import com.spendsense.exception.BusinessRuleException;
import com.spendsense.security.SecurityUtils;
import com.spendsense.service.CategoryService;
import com.spendsense.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;

@Controller
@RequestMapping("/categories")
public class CategoryWebController {

    private static final Logger log = LoggerFactory.getLogger(CategoryWebController.class);

    private final CategoryService categoryService;
    private final UserService userService;

    public CategoryWebController(CategoryService categoryService, UserService userService) {
        this.categoryService = categoryService;
        this.userService = userService;
    }

    @GetMapping
    public String listCategories(Model model) {
        Long userId = SecurityUtils.getCurrentUserId();
        UserResponse user = userService.getUserById(userId);
        model.addAttribute("student", user);

        List<CategoryResponse> incomeCategories = categoryService.getCategoriesByUserIdAndType(userId, CategoryType.INCOME);
        List<CategoryResponse> expenseCategories = categoryService.getCategoriesByUserIdAndType(userId, CategoryType.EXPENSE);

        model.addAttribute("incomeCategories", incomeCategories);
        model.addAttribute("expenseCategories", expenseCategories);

        if (!model.containsAttribute("categoryRequest")) {
            model.addAttribute("categoryRequest", new CategoryRequest());
        }

        return "categories";
    }

    @PostMapping
    public String createCategory(
            @Valid @ModelAttribute("categoryRequest") CategoryRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        Long userId = SecurityUtils.getCurrentUserId();

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Validation error: category name and type are required.");
            return "redirect:/categories";
        }

        try {
            categoryService.createCategory(userId, request);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Category '" + request.getName() + "' created successfully!");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (Exception ex) {
            log.error("Unexpected category creation error for user {}", userId, ex);
            redirectAttributes.addFlashAttribute("errorMessage", "Category could not be saved. Please try again later.");
        }

        return "redirect:/categories";
    }

    @PostMapping("/{categoryId}")
    public String updateCategory(@PathVariable Long categoryId,
            @Valid @ModelAttribute("categoryRequest") CategoryRequest request,
            BindingResult bindingResult, RedirectAttributes redirectAttributes) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please provide a valid category name and type.");
            return "redirect:/categories";
        }
        try {
            categoryService.updateCategory(userId, categoryId, request);
            redirectAttributes.addFlashAttribute("successMessage", "Category updated successfully.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (Exception ex) {
            log.error("Unexpected category update error for user {}", userId, ex);
            redirectAttributes.addFlashAttribute("errorMessage", "Category could not be updated.");
        }
        return "redirect:/categories";
    }

    @PostMapping("/{categoryId}/delete")
    public String deleteCategory(@PathVariable Long categoryId, RedirectAttributes redirectAttributes) {
        Long userId = SecurityUtils.getCurrentUserId();
        try {
            categoryService.deleteCategory(userId, categoryId);
            redirectAttributes.addFlashAttribute("successMessage", "Category deleted.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (Exception ex) {
            log.error("Unexpected category deletion error for user {}", userId, ex);
            redirectAttributes.addFlashAttribute("errorMessage", "Category could not be deleted.");
        }
        return "redirect:/categories";
    }
}

