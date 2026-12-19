package com.toda.todoservice.client;

import com.toda.todoservice.dto.response.CheckTokenResponse;
import com.toda.todoservice.exception.AuthServiceUnavailableException;
import com.toda.todoservice.exception.InvalidTokenException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserAuthClientTest {

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private UserAuthClient userAuthClient;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(userAuthClient, "userServiceBaseUrl", "http://localhost:8081");
    }

    @Test
    void checkTokenShouldReturnResponseWhenValid() {
        CheckTokenResponse expected = CheckTokenResponse.builder()
                .valid(true)
                .userId(3L)
                .email("omar@test.com")
                .role("USER")
                .build();
        when(restTemplate.exchange(
                eq("http://localhost:8081/api/v1/auth/checkToken"),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                eq(CheckTokenResponse.class)
        )).thenReturn(ResponseEntity.ok(expected));

        CheckTokenResponse actual = userAuthClient.checkToken("Bearer valid-token");

        assertTrue(actual.isValid());
        assertEquals(3L, actual.getUserId());
        assertEquals("omar@test.com", actual.getEmail());
    }

    @Test
    void checkTokenShouldThrowInvalidTokenWhenUnauthorized() {
        when(restTemplate.exchange(
                eq("http://localhost:8081/api/v1/auth/checkToken"),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                eq(CheckTokenResponse.class)
        )).thenThrow(new HttpClientErrorException(HttpStatus.UNAUTHORIZED));

        assertThrows(InvalidTokenException.class, () -> userAuthClient.checkToken("Bearer bad-token"));
    }

    @Test
    void checkTokenShouldThrowServiceUnavailableWhenUserServiceIsDown() {
        when(restTemplate.exchange(
                eq("http://localhost:8081/api/v1/auth/checkToken"),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                eq(CheckTokenResponse.class)
        )).thenThrow(new ResourceAccessException("Connection refused"));

        assertThrows(AuthServiceUnavailableException.class, () -> userAuthClient.checkToken("Bearer token"));
    }
}
