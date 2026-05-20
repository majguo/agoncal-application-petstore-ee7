package org.agoncal.application.petstore.web.mvc.shopping;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.security.Principal;
import org.agoncal.application.petstore.aop.Loggable;
import org.agoncal.application.petstore.model.Country;
import org.agoncal.application.petstore.model.Customer;
import org.agoncal.application.petstore.model.UserRole;
import org.agoncal.application.petstore.service.CountryService;
import org.agoncal.application.petstore.service.CustomerService;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Sign-on form (GET {@code /signon}), account creation flow (REQ-010…REQ-013/REQ-070),
 * show / update account (REQ-015/REQ-018). Form login itself is processed by Spring Security
 * (POST {@code /login}, see {@link org.agoncal.application.petstore.config.SecurityConfig}).
 * After {@code POST /createaccount} the new customer is automatically logged in via
 * programmatic authentication so the user lands on {@code /shopping/main} as a returning user.
 */
@Controller
@Loggable
public class AccountController {

    private final CustomerService customerService;
    private final CountryService countryService;
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    public AccountController(CustomerService customerService, CountryService countryService) {
        this.customerService = customerService;
        this.countryService = countryService;
    }

    /** Renders the sign-on page (loginPage in {@code SecurityConfig}). */
    @GetMapping("/signon")
    public String signon(@RequestParam(value = "error", required = false) String error,
                         @RequestParam(value = "logout", required = false) String logout,
                         Model model) {
        if (error != null) {
            model.addAttribute("errorMessage", "Invalid login or password");
        }
        if (logout != null) {
            model.addAttribute("infoMessage", "You have been logged out");
        }
        // Empty credentials model so Thymeleaf binds cleanly.
        model.addAttribute("credentials", new Credentials());
        return "shopping/signon";
    }

    /** Show the create-account form. Pre-populated with the chosen login/password. */
    @GetMapping("/createaccount")
    public String createAccountForm(Model model) {
        if (!model.containsAttribute("customer")) {
            model.addAttribute("customer", new Customer());
        }
        model.addAttribute("countries", countryService.listAll());
        return "shopping/createaccount";
    }

    /**
     * Persist the new customer and programmatically authenticate them so the resulting
     * redirect to {@code /shopping/main} arrives already logged in.
     */
    @PostMapping("/createaccount")
    public String createAccount(@Valid @ModelAttribute("customer") Customer customer,
                                BindingResult bindingResult,
                                @RequestParam(value = "countryId", required = false) Long countryId,
                                HttpServletRequest request,
                                HttpServletResponse response,
                                Model model) {
        if (customer.getLogin() == null || customer.getLogin().isEmpty()
                || customer.getPassword() == null || customer.getPassword().isEmpty()) {
            bindingResult.reject("id_pwd_filled", "Login and password must be provided");
        }
        if (customer.getLogin() != null && customerService.doesLoginAlreadyExist(customer.getLogin())) {
            bindingResult.reject("login_exists", "Login already exists");
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("countries", countryService.listAll());
            return "shopping/createaccount";
        }

        // Wire country (if supplied) into the embedded home address.
        if (countryId != null && customer.getHomeAddress() != null) {
            Country country = countryService.findById(countryId);
            customer.getHomeAddress().setCountry(country);
        }
        // Default role for new customers (REQ-070 / R2 — admin pre-seeded only).
        if (customer.getRole() == null) {
            customer.setRole(UserRole.USER);
        }

        // Keep the raw password to authenticate programmatically below, then create
        // (createCustomer hashes via PasswordEncoder).
        String rawPassword = customer.getPassword();
        Customer persisted = customerService.createCustomer(customer);

        // Programmatic login → user lands on main as authenticated.
        var auth = UsernamePasswordAuthenticationToken.authenticated(
                persisted.getLogin(),
                rawPassword,
                AuthorityUtils.createAuthorityList("ROLE_" + persisted.getRole().name()));
        var context = SecurityContextHolder.getContextHolderStrategy().createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.getContextHolderStrategy().setContext(context);
        securityContextRepository.saveContext(context, request, response);

        return "redirect:/shopping/main";
    }

    @GetMapping("/showaccount")
    public String showAccount(Principal principal, Model model) {
        Customer customer = customerService.findCustomer(principal.getName());
        model.addAttribute("customer", customer);
        return "shopping/showaccount";
    }

    @GetMapping("/updateaccount")
    public String updateAccountForm(Principal principal, Model model) {
        Customer customer = customerService.findCustomer(principal.getName());
        model.addAttribute("customer", customer);
        model.addAttribute("countries", countryService.listAll());
        return "shopping/updateaccount";
    }

    @PostMapping("/updateaccount")
    public String updateAccount(Principal principal,
                                @ModelAttribute("customer") Customer formCustomer,
                                @RequestParam(value = "countryId", required = false) Long countryId,
                                Model model) {
        Customer attached = customerService.findCustomer(principal.getName());
        if (attached == null) {
            return "redirect:/signon";
        }
        // Copy mutable user-editable fields verbatim from the legacy updateaccount form.
        attached.setFirstName(formCustomer.getFirstName());
        attached.setLastName(formCustomer.getLastName());
        attached.setEmail(formCustomer.getEmail());
        attached.setTelephone(formCustomer.getTelephone());
        attached.setDateOfBirth(formCustomer.getDateOfBirth());
        if (formCustomer.getHomeAddress() != null && attached.getHomeAddress() != null) {
            attached.getHomeAddress().setStreet1(formCustomer.getHomeAddress().getStreet1());
            attached.getHomeAddress().setStreet2(formCustomer.getHomeAddress().getStreet2());
            attached.getHomeAddress().setCity(formCustomer.getHomeAddress().getCity());
            attached.getHomeAddress().setState(formCustomer.getHomeAddress().getState());
            attached.getHomeAddress().setZipcode(formCustomer.getHomeAddress().getZipcode());
            if (countryId != null) {
                attached.getHomeAddress().setCountry(countryService.findById(countryId));
            }
        }
        customerService.updateCustomer(attached);
        model.addAttribute("infoMessage", "Account updated");
        return "redirect:/showaccount";
    }

    /** Simple form-binding DTO for the sign-on form (used only by the view). */
    public static class Credentials {
        private String username;
        private String password;
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }
}
