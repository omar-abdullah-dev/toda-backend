package com.toda.todoservice.client;

import com.toda.todoservice.dto.response.CheckTokenResponse;
import com.toda.todoservice.exception.AuthServiceUnavailableException;
import com.toda.todoservice.exception.InvalidTokenException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

@Component
@RequiredArgsConstructor
public class UserAuthClient {

    private final RestTemplate restTemplate;

    @Value("${services.user-service.base-url}")
    private String userServiceBaseUrl;

    public CheckTokenResponse checkToken(String authHeader) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authHeader);
        HttpEntity<Void> requestEntity = new HttpEntity<>(headers);

        try {
            ResponseEntity<CheckTokenResponse> response = restTemplate.exchange(
                    userServiceBaseUrl + "/api/v1/auth/checkToken",
                    HttpMethod.GET,
                    requestEntity,
                    CheckTokenResponse.class
            );

            CheckTokenResponse body = response.getBody();
            if (body == null || !body.isValid()) {
                throw new InvalidTokenException("Invalid or expired token");
            }
            return body;
        } catch (HttpClientErrorException ex) {
            throw new InvalidTokenException("Invalid or expired token");
        } catch (ResourceAccessException | HttpServerErrorException ex) {
            throw new AuthServiceUnavailableException("Authentication service is unavailable");
        }
    }
}
