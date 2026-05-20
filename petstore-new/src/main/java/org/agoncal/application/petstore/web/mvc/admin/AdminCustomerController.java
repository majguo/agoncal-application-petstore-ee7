package org.agoncal.application.petstore.web.mvc.admin;

import org.agoncal.application.petstore.aop.Loggable;
import org.agoncal.application.petstore.model.Customer;
import org.agoncal.application.petstore.service.CountryService;
import org.agoncal.application.petstore.service.CustomerService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin/customer")
@Loggable
public class AdminCustomerController {

    private final CustomerService customerService;
    private final CountryService countryService;

    public AdminCustomerController(CustomerService customerService, CountryService countryService) {
        this.customerService = customerService;
        this.countryService = countryService;
    }

    @GetMapping("/search")
    public String search(@ModelAttribute("example") Customer example, Model model) {
        model.addAttribute("items", customerService.page(example, 0, 100));
        return "admin/customer/search";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        if (!model.containsAttribute("entity")) {
            model.addAttribute("entity", new Customer());
        }
        model.addAttribute("countries", countryService.listAll());
        return "admin/customer/create";
    }

    @PostMapping("/create")
    public String create(@ModelAttribute("entity") Customer entity,
                         @RequestParam(value = "countryId", required = false) Long countryId) {
        if (countryId != null && entity.getHomeAddress() != null) {
            entity.getHomeAddress().setCountry(countryService.findById(countryId));
        }
        customerService.createCustomer(entity);
        return "redirect:/admin/customer/search";
    }

    @GetMapping("/view/{id}")
    public String view(@PathVariable("id") Long id, Model model) {
        model.addAttribute("entity", customerService.findById(id));
        return "admin/customer/view";
    }

    @GetMapping("/update/{id}")
    public String updateForm(@PathVariable("id") Long id, Model model) {
        model.addAttribute("entity", customerService.findById(id));
        model.addAttribute("countries", countryService.listAll());
        return "admin/customer/create";
    }

    @PostMapping("/update")
    public String update(@ModelAttribute("entity") Customer entity,
                         @RequestParam(value = "countryId", required = false) Long countryId) {
        if (countryId != null && entity.getHomeAddress() != null) {
            entity.getHomeAddress().setCountry(countryService.findById(countryId));
        }
        customerService.updateCustomer(entity);
        return "redirect:/admin/customer/view/" + entity.getId();
    }

    @PostMapping("/delete/{id}")
    public String delete(@PathVariable("id") Long id) {
        Customer attached = customerService.findById(id);
        if (attached != null) {
            customerService.removeCustomer(attached);
        }
        return "redirect:/admin/customer/search";
    }
}
