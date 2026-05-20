package org.agoncal.application.petstore.web.mvc.admin;

import org.agoncal.application.petstore.aop.Loggable;
import org.agoncal.application.petstore.model.Category;
import org.agoncal.application.petstore.model.Product;
import org.agoncal.application.petstore.service.CatalogService;
import org.agoncal.application.petstore.service.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin/product")
@Loggable
public class AdminProductController {

    private final ProductService productService;
    private final CatalogService catalogService;

    public AdminProductController(ProductService productService, CatalogService catalogService) {
        this.productService = productService;
        this.catalogService = catalogService;
    }

    @GetMapping("/search")
    public String search(@ModelAttribute("example") Product example, Model model) {
        model.addAttribute("items", productService.page(example, 0, 100));
        return "admin/product/search";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        if (!model.containsAttribute("entity")) {
            model.addAttribute("entity", new Product());
        }
        model.addAttribute("categories", catalogService.findAllCategories());
        return "admin/product/create";
    }

    @PostMapping("/create")
    public String create(@ModelAttribute("entity") Product entity,
                         @RequestParam(value = "categoryId", required = false) Long categoryId) {
        if (categoryId != null) {
            Category category = catalogService.findCategory(categoryId);
            entity.setCategory(category);
        }
        productService.persist(entity);
        return "redirect:/admin/product/search";
    }

    @GetMapping("/view/{id}")
    public String view(@PathVariable("id") Long id, Model model) {
        model.addAttribute("entity", productService.findById(id));
        return "admin/product/view";
    }

    @GetMapping("/update/{id}")
    public String updateForm(@PathVariable("id") Long id, Model model) {
        model.addAttribute("entity", productService.findById(id));
        model.addAttribute("categories", catalogService.findAllCategories());
        return "admin/product/create";
    }

    @PostMapping("/update")
    public String update(@ModelAttribute("entity") Product entity,
                         @RequestParam(value = "categoryId", required = false) Long categoryId) {
        if (categoryId != null) {
            entity.setCategory(catalogService.findCategory(categoryId));
        }
        productService.merge(entity);
        return "redirect:/admin/product/view/" + entity.getId();
    }

    @PostMapping("/delete/{id}")
    public String delete(@PathVariable("id") Long id) {
        Product attached = productService.findById(id);
        if (attached != null) {
            productService.remove(attached);
        }
        return "redirect:/admin/product/search";
    }
}
