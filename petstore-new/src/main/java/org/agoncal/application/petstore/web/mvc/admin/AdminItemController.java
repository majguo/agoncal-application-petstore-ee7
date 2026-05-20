package org.agoncal.application.petstore.web.mvc.admin;

import org.agoncal.application.petstore.aop.Loggable;
import org.agoncal.application.petstore.model.Item;
import org.agoncal.application.petstore.model.Product;
import org.agoncal.application.petstore.service.CatalogService;
import org.agoncal.application.petstore.service.ItemService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin/item")
@Loggable
public class AdminItemController {

    private final ItemService itemService;
    private final CatalogService catalogService;

    public AdminItemController(ItemService itemService, CatalogService catalogService) {
        this.itemService = itemService;
        this.catalogService = catalogService;
    }

    @GetMapping("/search")
    public String search(@ModelAttribute("example") Item example, Model model) {
        model.addAttribute("items", itemService.page(example, 0, 100));
        return "admin/item/search";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        if (!model.containsAttribute("entity")) {
            model.addAttribute("entity", new Item());
        }
        model.addAttribute("products", catalogService.findAllProducts());
        return "admin/item/create";
    }

    @PostMapping("/create")
    public String create(@ModelAttribute("entity") Item entity,
                         @RequestParam(value = "productId", required = false) Long productId) {
        if (productId != null) {
            Product product = catalogService.findProduct(productId);
            entity.setProduct(product);
        }
        itemService.persist(entity);
        return "redirect:/admin/item/search";
    }

    @GetMapping("/view/{id}")
    public String view(@PathVariable("id") Long id, Model model) {
        model.addAttribute("entity", itemService.findById(id));
        return "admin/item/view";
    }

    @GetMapping("/update/{id}")
    public String updateForm(@PathVariable("id") Long id, Model model) {
        model.addAttribute("entity", itemService.findById(id));
        model.addAttribute("products", catalogService.findAllProducts());
        return "admin/item/create";
    }

    @PostMapping("/update")
    public String update(@ModelAttribute("entity") Item entity,
                         @RequestParam(value = "productId", required = false) Long productId) {
        if (productId != null) {
            entity.setProduct(catalogService.findProduct(productId));
        }
        itemService.merge(entity);
        return "redirect:/admin/item/view/" + entity.getId();
    }

    @PostMapping("/delete/{id}")
    public String delete(@PathVariable("id") Long id) {
        Item attached = itemService.findById(id);
        if (attached != null) {
            itemService.remove(attached);
        }
        return "redirect:/admin/item/search";
    }
}
