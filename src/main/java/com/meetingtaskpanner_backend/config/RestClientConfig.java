
package com.meetingtaskpanner_backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    public RestClient fastApiRestClient() {
        return RestClient.builder()
                .baseUrl("http://127.0.0.1:8001")
                .build();
    }
}
