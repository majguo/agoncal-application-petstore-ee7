package org.agoncal.application.petstore;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end cart flow exercised through MockMvc with a shared session:
 *
 * <ol>
 *   <li>POST {@code /cart/add?itemId=1000} as an authenticated user → redirect to {@code /shopping/showcart}.</li>
 *   <li>GET {@code /shopping/showcart} reusing the same session → 200 with the
 *       seeded item name ("Large") rendered in the cart table.</li>
 * </ol>
 *
 * Verifies session-scoped {@link org.agoncal.application.petstore.web.mvc.shopping.support.ShoppingCart}
 * state is preserved across requests (t2 §3.3).
 */
@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@ActiveProfiles("test")
class CartFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void addItemToCartThenShowCartIncludesItem() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/cart/add")
                        .param("itemId", "1000")
                        .with(user("user").roles("USER"))
                        .with(csrf())
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/shopping/showcart"));

        mockMvc.perform(get("/shopping/showcart")
                        .with(user("user").roles("USER"))
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("shopping/showcart"))
                // Item 1000 in data.sql is "Large" (a Fish/Angelfish item).
                .andExpect(content().string(containsString("Large")));
    }

    @Test
    void cartAddRequiresAuthentication() throws Exception {
        // /cart/** is authenticated per SecurityConfig; anonymous POST must be
        // rejected (302 to signon).
        mockMvc.perform(post("/cart/add")
                        .param("itemId", "1000")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/signon"));
    }
}
