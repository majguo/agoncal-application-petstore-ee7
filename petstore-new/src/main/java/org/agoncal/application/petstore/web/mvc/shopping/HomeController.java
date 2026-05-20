package org.agoncal.application.petstore.web.mvc.shopping;

import org.agoncal.application.petstore.aop.Loggable;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Root redirect → {@code /shopping/main} (REQ-001).
 */
@Controller
@Loggable
public class HomeController {

    @GetMapping("/")
    public String index() {
        return "redirect:/shopping/main";
    }
}
