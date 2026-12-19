package com.toda.userservice.service;

import com.toda.userservice.entity.Role;
import com.toda.userservice.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private JwtService jwtService;
    private User user;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey",
                "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970");
        ReflectionTestUtils.setField(jwtService, "expirationTime", 60000L);

        user = User.builder()
                .id(1L)
                .name("Omar")
                .email("omar@test.com")
                .role(Role.USER)
                .enabled(true)
                .build();
    }

    @Test
    void createTokenShouldIncludeSubjectUserIdAndRole() {
        String token = jwtService.createToken(user);

        assertNotNull(token);
        assertEquals("omar@test.com", jwtService.extractEmail(token));
        assertEquals(1L, jwtService.extractUserId(token));
        assertEquals("USER", jwtService.extractRole(token));
        assertTrue(jwtService.isTokenValid(token, "omar@test.com"));
    }

    @Test
    void createTokenShouldGenerateUniqueTokensForSameUser() {
        String first = jwtService.createToken(user);
        String second = jwtService.createToken(user);

        assertNotEquals(first, second);
    }

    @Test
    void isTokenValidShouldReturnFalseForWrongEmailOrTamperedToken() {
        String token = jwtService.createToken(user);

        assertFalse(jwtService.isTokenValid(token, "other@test.com"));
        assertFalse(jwtService.isTokenValid(token + "tampered", "omar@test.com"));
    }

    @Test
    void isTokenValidShouldReturnFalseWhenExpired() {
        ReflectionTestUtils.setField(jwtService, "expirationTime", -1000L);
        String expiredToken = jwtService.createToken(user);

        assertFalse(jwtService.isTokenValid(expiredToken, "omar@test.com"));
    }
}
