package org.agoncal.application.petstore.web.mvc.shopping;

import org.agoncal.application.petstore.aop.Loggable;
import org.agoncal.application.petstore.model.Item;
import org.agoncal.application.petstore.service.CatalogService;
import org.agoncal.application.petstore.web.mvc.shopping.support.ShoppingCart;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Shopping cart endpoints: add / remove / update / clear / show. State is held in the
 * session-scoped {@link ShoppingCart} (t2 §3.3). Replaces the legacy {@code ShoppingCartBean}.
 */
@Controller
@Loggable
public class CartController {

    private final ShoppingCart cart;
    private final CatalogService catalogService;

    public CartController(ShoppingCart cart, CatalogService catalogService) {
        this.cart = cart;
        this.catalogService = catalogService;
    }

    @GetMapping("/shopping/showcart")
    public String show(Model model) {
        model.addAttribute("cart", cart);
        return "shopping/showcart";
    }

    @PostMapping("/cart/add")
    public String add(@RequestParam("itemId") Long itemId) {
        Item item = catalogService.findItem(itemId);
        if (item != null) {
            cart.addItem(item);
        }
        return "redirect:/shopping/showcart";
    }

    @PostMapping("/cart/remove")
    public String remove(@RequestParam("itemId") Long itemId) {
        cart.removeItem(itemId);
        return "redirect:/shopping/showcart";
    }

    @PostMapping("/cart/update")
    public String update(@RequestParam("itemId") Long itemId,
                         @RequestParam("quantity") int quantity) {
        cart.updateQuantity(itemId, quantity);
        return "redirect:/shopping/showcart";
    }

    @PostMapping("/cart/clear")
    public String clear() {
        cart.clear();
        return "redirect:/shopping/showcart";
    }
}
