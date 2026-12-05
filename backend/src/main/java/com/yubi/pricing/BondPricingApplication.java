package com.yubi.pricing;

import com.yubi.pricing.sample.SampleRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot entry point for the deterministic bond pricing engine.
 *
 * Modes:
 *  * `java -jar bond-pricing-engine.jar`              -> starts the REST API on :8080
 *  * `java -jar bond-pricing-engine.jar --sample`     -> prices the sample bond set and exits
 */
@SpringBootApplication
public class BondPricingApplication {

    public static void main(String[] args) {
        if (sampleRequested(args)) {
            SampleRunner.runSample();
            return;
        }
        SpringApplication.run(BondPricingApplication.class, args);
    }

    private static boolean sampleRequested(String[] args) {
        for (String a : args) {
            if ("--sample".equals(a)) {
                return true;
            }
        }
        return false;
    }
}
