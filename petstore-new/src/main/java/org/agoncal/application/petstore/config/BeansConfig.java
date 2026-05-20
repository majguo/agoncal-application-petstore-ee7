package org.agoncal.application.petstore.config;

import java.text.NumberFormat;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Replacement for the legacy CDI producers in {@code util/} (t2 §4.6).
 * Logging now uses per-class {@code LoggerFactory}; DataSource comes from Spring Boot
 * auto-config; config keys are bound via {@code @Value("${petstore.*}")}.
 * {@link #usCurrencyFormatter()} mirrors {@code util/NumberProducer.createUSCurrency()}.
 * Legacy {@code Discount}/{@code Vat} were empty qualifiers — dropped.
 */
@Configuration
public class BeansConfig {

    @Value("${petstore.app-name:Petstore}")
    private String appName;

    @Value("${petstore.app-version:1.0.0}")
    private String appVersion;

    @Bean
    public NumberFormat usCurrencyFormatter() {
        return NumberFormat.getCurrencyInstance(Locale.US);
    }

    public String getAppName() { return appName; }
    public String getAppVersion() { return appVersion; }
}
