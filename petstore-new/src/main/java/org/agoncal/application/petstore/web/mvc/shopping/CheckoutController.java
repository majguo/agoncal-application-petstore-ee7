package org.agoncal.application.petstore.web.mvc.shopping;

import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import org.agoncal.application.petstore.aop.Loggable;
import org.agoncal.application.petstore.exception.ValidationException;
import org.agoncal.application.petstore.model.CreditCard;
import org.agoncal.application.petstore.model.CreditCardType;
import org.agoncal.application.petstore.model.Customer;
import org.agoncal.application.petstore.service.CountryService;
import org.agoncal.application.petstore.service.CustomerService;
import org.agoncal.application.petstore.service.PurchaseOrderService;
import org.agoncal.application.petstore.web.mvc.shopping.support.ShoppingCart;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * Checkout flow: confirm order form → place order → confirmation page (REQ-035…REQ-039).
 * Reads the logged-in customer from the Spring Security {@link Principal}.
 */
@Controller
@Loggable
public class CheckoutController {

    private final ShoppingCart cart;
    private final CustomerService customerService;
    private final CountryService countryService;
    private final PurchaseOrderService purchaseOrderService;

    public CheckoutController(ShoppingCart cart,
                              CustomerService customerService,
                              CountryService countryService,
                              PurchaseOrderService purchaseOrderService) {
        this.cart = cart;
        this.customerService = customerService;
        this.countryService = countryService;
        this.purchaseOrderService = purchaseOrderService;
    }

    @GetMapping("/confirmorder")
    public String show(Principal principal, Model model) {
        if (cart.isEmpty()) {
            return "redirect:/shopping/showcart";
        }
        Customer customer = currentCustomer(principal);
        model.addAttribute("customer", customer);
        model.addAttribute("creditCard", new CreditCard());
        model.addAttribute("creditCardTypes", CreditCardType.values());
        model.addAttribute("countries", countryService.listAll());
        model.addAttribute("cart", cart);
        return "shopping/confirmorder";
    }

    @PostMapping("/confirmorder")
    public String submit(@ModelAttribute("creditCard") CreditCard creditCard,
                         BindingResult bindingResult,
                         Principal principal,
                         Model model) {
        if (cart.isEmpty()) {
            return "redirect:/shopping/showcart";
        }
        Customer customer = currentCustomer(principal);
        try {
            var order = purchaseOrderService.createOrder(customer, creditCard, cart.getItems());
            cart.clear();
            return "redirect:/orderconfirmed/" + order.getId();
        } catch (ValidationException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("customer", customer);
            model.addAttribute("creditCardTypes", CreditCardType.values());
            model.addAttribute("countries", countryService.listAll());
            model.addAttribute("cart", cart);
            return "shopping/confirmorder";
        }
    }

    @GetMapping("/orderconfirmed/{id}")
    public String confirmed(@PathVariable("id") Long id, Model model) {
        model.addAttribute("order", purchaseOrderService.findOrder(id));
        return "shopping/orderconfirmed";
    }

    private Customer currentCustomer(Principal principal) {
        if (principal == null) {
            throw new IllegalStateException("No authenticated principal — security misconfig");
        }
        return customerService.findCustomer(principal.getName());
    }

    // Suppress unused IDE warning for HttpServletRequest dependency hint
    @SuppressWarnings("unused")
    private void touch(HttpServletRequest req) { /* placeholder so import stays valid if needed */ }
}
