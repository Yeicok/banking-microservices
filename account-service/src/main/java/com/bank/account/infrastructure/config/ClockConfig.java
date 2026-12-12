package com.bank.account.infrastructure.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Business clock. Movement dates are stored as local date-times and the statement report
 * filters by calendar day, so the zone must be the bank's business zone, not the host's.
 */
@Configuration
public class ClockConfig {

    @Bean
    Clock clock(@Value("${bank.time-zone:UTC}") ZoneId zone) {
        return Clock.system(zone);
    }
}
