package org.agoncal.application.petstore.web.mvc.shopping;

import org.agoncal.application.petstore.aop.Loggable;
import org.agoncal.application.petstore.service.CatalogService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Shopping catalog browsing: main page, product list per category, item list per product,
 * single-item detail, keyword search. Replaces the legacy {@code CatalogBean}
 * (t2 §4.8, REQ-002…REQ-007).
 */
@Controller
@RequestMapping("/shopping")
@Loggable
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/main")
    public String main() {
        return "shopping/main";
    }

    /**
     * Legacy URL shape preserved: {@code /shopping/showproducts?categoryName=Fish} (REQ-003).
     */
    @GetMapping("/showproducts")
    public String showProducts(@RequestParam("categoryName") String categoryName, Model model) {
        model.addAttribute("categoryName", categoryName);
        model.addAttribute("products", catalogService.findProducts(categoryName));
        return "shopping/showproducts";
    }

    /**
     * Legacy URL shape: {@code /shopping/showitems?productId=NN} (REQ-004).
     */
    @GetMapping("/showitems")
    public String showItems(@RequestParam("productId") Long productId, Model model) {
        model.addAttribute("product", catalogService.findProduct(productId));
        model.addAttribute("items", catalogService.findItems(productId));
        return "shopping/showitems";
    }

    /**
     * Legacy URL shape: {@code /shopping/showitem?itemId=NN} (REQ-005).
     */
    @GetMapping("/showitem")
    public String showItem(@RequestParam("itemId") Long itemId, Model model) {
        model.addAttribute("item", catalogService.findItem(itemId));
        return "shopping/showitem";
    }

    /**
     * Search: {@code /shopping/search?keyword=tail} (REQ-006).
     */
    @GetMapping("/search")
    public String search(@RequestParam(value = "keyword", required = false) String keyword, Model model) {
        model.addAttribute("keyword", keyword);
        model.addAttribute("items", catalogService.searchItems(keyword));
        return "shopping/searchresult";
    }

    /**
     * Alternate REST-style path-variable shape, kept for compatibility with the architect's
     * {@code /shopping/categories/{name}} note (t2 §2). The query-parameter form above remains
     * the canonical legacy URL.
     */
    @GetMapping("/categories/{name}")
    public String categoryByName(@PathVariable("name") String name, Model model) {
        model.addAttribute("categoryName", name);
        model.addAttribute("products", catalogService.findProducts(name));
        return "shopping/showproducts";
    }
}
