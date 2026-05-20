package org.agoncal.application.petstore.aop;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marker annotation that triggers method-level entry/exit logging via {@link LoggingAspect}.
 * Port of the legacy {@code util/Loggable} CDI interceptor binding (t2 §3.9 / §4.7).
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
@Documented
public @interface Loggable {
}
