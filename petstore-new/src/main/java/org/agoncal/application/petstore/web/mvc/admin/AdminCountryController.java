package org.agoncal.application.petstore.web.mvc.admin;

import org.agoncal.application.petstore.aop.Loggable;
import org.agoncal.application.petstore.model.Country;
import org.agoncal.application.petstore.service.CountryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin/country")
@Loggable
public class AdminCountryController {

    private final CountryService countryService;

    public AdminCountryController(CountryService countryService) {
        this.countryService = countryService;
    }

    @GetMapping("/search")
    public String search(@ModelAttribute("example") Country example, Model model) {
        model.addAttribute("items", countryService.page(example, 0, 100));
        return "admin/country/search";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        if (!model.containsAttribute("entity")) {
            model.addAttribute("entity", new Country());
        }
        return "admin/country/create";
    }

    @PostMapping("/create")
    public String create(@ModelAttribute("entity") Country entity) {
        countryService.persist(entity);
        return "redirect:/admin/country/search";
    }

    @GetMapping("/view/{id}")
    public String view(@PathVariable("id") Long id, Model model) {
        model.addAttribute("entity", countryService.findById(id));
        return "admin/country/view";
    }

    @GetMapping("/update/{id}")
    public String updateForm(@PathVariable("id") Long id, Model model) {
        model.addAttribute("entity", countryService.findById(id));
        return "admin/country/create";
    }

    @PostMapping("/update")
    public String update(@ModelAttribute("entity") Country entity) {
        countryService.merge(entity);
        return "redirect:/admin/country/view/" + entity.getId();
    }

    @PostMapping("/delete/{id}")
    public String delete(@PathVariable("id") Long id) {
        Country attached = countryService.findById(id);
        if (attached != null) {
            countryService.remove(attached);
        }
        return "redirect:/admin/country/search";
    }
}
