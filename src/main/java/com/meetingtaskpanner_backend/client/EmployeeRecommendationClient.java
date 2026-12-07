

package com.meetingtaskpanner_backend.client;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Component;

@Component
public class EmployeeRecommendationClient {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public EmployeeRecommendationClient(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;

        this.httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .build();
    }

    public Map<String, Object> recommendEmployees(List<String> requiredSkills) {

        try {
            Map<String, Object> requestBody = Map.of(
                    "required_skills", requiredSkills
            );

            String jsonBody = objectMapper.writeValueAsString(requestBody);

            byte[] requestBytes = jsonBody.getBytes(StandardCharsets.UTF_8);

            System.out.println("========== FASTAPI REQUEST ==========");
            System.out.println("JSON Body: " + jsonBody);
            System.out.println("Body Length: " + requestBytes.length);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://127.0.0.1:8001/api/employee-recommendation/recommend"
                    ))
                    .version(HttpClient.Version.HTTP_1_1)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(requestBytes))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            System.out.println("HTTP Version: " + response.version());
            System.out.println("FastAPI Status: " + response.statusCode());
            System.out.println("FastAPI Response: " + response.body());
            System.out.println("=====================================");

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new RuntimeException(
                        "FastAPI returned status " + response.statusCode()
                                + ": " + response.body()
                );
            }

            return objectMapper.readValue(
                    response.body(),
                    new TypeReference<Map<String, Object>>() {}
            );

        } catch (IOException e) {
            throw new RuntimeException(
                    "Error communicating with FastAPI.", e
            );
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(
                    "FastAPI request was interrupted.", e
            );
        }
    }
}
