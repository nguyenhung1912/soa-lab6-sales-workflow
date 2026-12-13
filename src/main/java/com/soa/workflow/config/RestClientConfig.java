package com.soa.workflow.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * RestClient configuration.
 */
@Configuration
public class RestClientConfig {

    /**
     * Creates RestClient bean.
     */
    @Bean
    public RestClient restClient() {
        return RestClient.builder().build();
    }
}
