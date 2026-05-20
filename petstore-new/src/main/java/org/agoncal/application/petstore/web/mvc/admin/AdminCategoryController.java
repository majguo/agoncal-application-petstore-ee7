package org.agoncal.application.petstore.web.mvc.admin;

import org.agoncal.application.petstore.aop.Loggable;
import org.agoncal.application.petstore.model.Category;
import org.agoncal.application.petstore.service.CategoryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Admin CRUD for {@link Category} (REQ-051/052). Pattern mirrored by all sibling admin
 * controllers: GET search (list + filter form), GET/POST create, GET view/{id}, POST update,
 * POST delete/{id}.
 */
@Controller
@RequestMapping("/admin/category")
@Loggable
public class AdminCategoryController {

    private final CategoryService categoryService;

    public AdminCategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping("/search")
    public String search(@ModelAttribute("example") Category example, Model model) {
        model.addAttribute("items", categoryService.page(example, 0, 100));
        return "admin/category/search";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        if (!model.containsAttribute("entity")) {
            model.addAttribute("entity", new Category());
        }
        return "admin/category/create";
    }

    @PostMapping("/create")
    public String create(@ModelAttribute("entity") Category entity) {
        categoryService.persist(entity);
        return "redirect:/admin/category/search";
    }

    @GetMapping("/view/{id}")
    public String view(@PathVariable("id") Long id, Model model) {
        model.addAttribute("entity", categoryService.findById(id));
        return "admin/category/view";
    }

    @GetMapping("/update/{id}")
    public String updateForm(@PathVariable("id") Long id, Model model) {
        model.addAttribute("entity", categoryService.findById(id));
        return "admin/category/create";
    }

    @PostMapping("/update")
    public String update(@ModelAttribute("entity") Category entity) {
        categoryService.merge(entity);
        return "redirect:/admin/category/view/" + entity.getId();
    }

    @PostMapping("/delete/{id}")
    public String delete(@PathVariable("id") Long id) {
        Category attached = categoryService.findById(id);
        if (attached != null) {
            categoryService.remove(attached);
        }
        return "redirect:/admin/category/search";
    }
}
