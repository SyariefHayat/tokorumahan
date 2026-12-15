package com.tokorumahan.api.auth.infrastructure;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Menyediakan jam server UTC agar mudah diuji secara deterministik (CON-13). */
@Configuration
public class AuthTimeConfiguration {

    @Bean
    Clock utcClock() {
        return Clock.systemUTC();
    }
}
