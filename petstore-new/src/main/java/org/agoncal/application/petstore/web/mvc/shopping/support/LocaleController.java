package org.agoncal.application.petstore.web.mvc.shopping.support;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Locale;
import org.agoncal.application.petstore.aop.Loggable;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.support.RequestContextUtils;

/**
 * Locale switch link target: {@code GET /locale/{lang}} sets the session locale to {@code lang}
 * and redirects to the {@code Referer} header (or {@code /} as fallback). Replaces the legacy
 * {@code LocaleBean.setLanguage(...)} (t2 §3.3 / REQ-112).
 */
@Controller
@Loggable
public class LocaleController {

    @GetMapping("/locale/{lang}")
    public String setLocale(@PathVariable("lang") String lang,
                            HttpServletRequest request,
                            HttpServletResponse response) {
        LocaleResolver resolver = RequestContextUtils.getLocaleResolver(request);
        if (resolver != null) {
            resolver.setLocale(request, response, Locale.forLanguageTag(lang));
        }
        String referer = request.getHeader("Referer");
        return "redirect:" + (referer != null ? referer : "/");
    }
}
