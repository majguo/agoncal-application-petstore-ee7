# `spring.web.locale-resolver: session` is INVALID — use a `SessionLocaleResolver` bean

**When:** Porting a JSF/JSP app that used per-user (session) locale to Spring Boot
3 + Thymeleaf. There is a strong temptation to express the locale strategy in
`application.yml` because Spring Boot exposes a `spring.web.locale-resolver`
property.

**Trap:** `spring.web.locale-resolver` is an enum bound to
`org.springframework.boot.autoconfigure.web.WebProperties.LocaleResolver`,
whose only legal values are `accept_header` and `fixed`. Writing

```yaml
spring:
  web:
    locale-resolver: session   # ❌ invalid — no such enum constant
```

causes a `ConversionFailedException` at context startup:

```
Failed to convert from type [java.lang.String] to type
[org.springframework.boot.autoconfigure.web.WebProperties$LocaleResolver]
for value [session]
Caused by: IllegalArgumentException: No enum constant
  org.springframework.boot.autoconfigure.web.WebProperties.LocaleResolver.session
```

The application will not start — and because Spring Boot reports it as a
property-binding failure (not a missing-bean failure), the root cause is easy to
miss when the line is buried in a large YAML file.

**Correct pattern** (the only way to get session-scoped locale in Spring MVC):

```java
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Bean
    public LocaleResolver localeResolver() {
        SessionLocaleResolver resolver = new SessionLocaleResolver();
        resolver.setDefaultLocale(Locale.ENGLISH);
        return resolver;
    }

    @Bean
    public LocaleChangeInterceptor localeChangeInterceptor() {
        LocaleChangeInterceptor lci = new LocaleChangeInterceptor();
        lci.setParamName("lang");
        return lci;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(localeChangeInterceptor());
    }
}
```

…and **do not** set `spring.web.locale-resolver` at all. The bean wins because
Spring Boot's `WebMvcAutoConfiguration` only registers its default `LocaleResolver`
when no bean of that type already exists.

**Why it matters for migrations:** JSF's `f:view locale=` and the JSTL
`fmt.locale` session attribute both behaved like a per-user session locale.
The natural mental model "this is just a YAML property" is wrong — the
session-locale strategy is *bean-level* in Spring MVC.
