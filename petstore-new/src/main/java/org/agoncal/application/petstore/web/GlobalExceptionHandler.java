package org.agoncal.application.petstore.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.agoncal.application.petstore.exception.ValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.view.RedirectView;

/**
 * Server-side HTML exception handler for non-REST controllers (REQ-111, t2 §3.10).
 *
 * <p>Scoped via {@code annotations = Controller.class} so it never overrides
 * {@link org.agoncal.application.petstore.web.rest.RestExceptionHandler} for JSON endpoints.
 */
@ControllerAdvice(annotations = Controller.class)
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * {@link ValidationException} → flash message + redirect back to the referer (mirrors the
     * legacy {@code @CatchException} interceptor on backing beans). Falls through to {@code /}
     * if no referer is available.
     */
    @ExceptionHandler(ValidationException.class)
    public RedirectView handleValidation(ValidationException ex,
                                         HttpServletRequest request,
                                         RedirectAttributes redirectAttributes) {
        log.warn("Validation exception: {}", ex.getMessage());
        redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        String referer = request.getHeader("Referer");
        return new RedirectView(referer != null ? referer : "/");
    }

    /**
     * Jakarta {@link ConstraintViolationException} mapped to the same flash + redirect flow.
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public RedirectView handleConstraintViolation(ConstraintViolationException ex,
                                                  HttpServletRequest request,
                                                  RedirectAttributes redirectAttributes) {
        log.warn("Constraint violations: {}", ex.getConstraintViolations());
        StringBuilder sb = new StringBuilder();
        ex.getConstraintViolations().forEach(v ->
                sb.append(v.getPropertyPath()).append(": ").append(v.getMessage()).append("; "));
        redirectAttributes.addFlashAttribute("errorMessage", sb.toString());
        String referer = request.getHeader("Referer");
        return new RedirectView(referer != null ? referer : "/");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ModelAndView handleAccessDenied(AccessDeniedException ex) {
        ModelAndView mav = new ModelAndView("error");
        mav.addObject("errorMessage", "Access denied");
        mav.setStatus(org.springframework.http.HttpStatus.FORBIDDEN);
        return mav;
    }

    /**
     * Catch-all fallback → friendly error page (status 500). The error template path is owned
     * by the frontend role; if the template is missing Spring falls back to its default page.
     */
    @ExceptionHandler(Throwable.class)
    public ModelAndView handleAny(Throwable ex) {
        log.error("Unhandled exception", ex);
        ModelAndView mav = new ModelAndView("error");
        mav.addObject("errorMessage", ex.getMessage());
        mav.setStatus(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR);
        return mav;
    }
}
