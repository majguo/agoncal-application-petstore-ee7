package org.agoncal.application.petstore;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Smoke tests for the Thymeleaf MVC controllers and the form-login security
 * configuration (t2 §7, REQ-080).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void rootRedirectsToShoppingMain() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/shopping/main"));
    }

    @Test
    void shoppingMainRendersHtmlForAnonymousUser() throws Exception {
        mockMvc.perform(get("/shopping/main"))
                .andExpect(status().isOk())
                .andExpect(view().name("shopping/main"))
                .andExpect(content().string(containsString("petstoremap")));
    }

    @Test
    void adminAreaRedirectsAnonymousToSignon() throws Exception {
        // /admin/** requires ROLE_ADMIN; form-login chain redirects anonymous
        // requests to the configured loginPage (/signon).
        mockMvc.perform(get("/admin/category/search"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/signon"));
    }

    @Test
    void adminAreaForbiddenForNonAdminUser() throws Exception {
        mockMvc.perform(get("/admin/category/search").with(user("user").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminAreaAccessibleForAdminUser() throws Exception {
        mockMvc.perform(get("/admin/category/search").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
    }
}
