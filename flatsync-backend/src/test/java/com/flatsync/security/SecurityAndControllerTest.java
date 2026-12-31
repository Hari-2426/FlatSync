package com.flatsync.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flatsync.admin.authentication.repository.AdminSessionRepository;
import com.flatsync.authentication.controller.AuthenticationController;
import com.flatsync.authentication.service.AuthenticationService;
import com.flatsync.config.CorsConfig;
import com.flatsync.config.SecurityConfig;
import com.flatsync.exception.GlobalExceptionHandler;
import com.flatsync.security.handler.CustomAccessDeniedHandler;
import com.flatsync.security.handler.CustomAuthenticationEntryPoint;
import com.flatsync.security.serviceimpl.JwtServiceImpl;
import com.flatsync.user.controller.UserController;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.enums.Role;
import com.flatsync.user.repository.UserRepository;
import com.flatsync.user.responsedtos.UserResponseDTO;
import com.flatsync.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AuthenticationController.class, UserController.class})
@Import({
        SecurityConfig.class,
        CorsConfig.class,
        CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        GlobalExceptionHandler.class,
        JwtServiceImpl.class
})
@TestPropertySource(properties = {
        "app.security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "app.security.jwt.issuer=https://api.flatsync.in",
        "app.security.jwt.audience=flatsync-web",
        "app.security.jwt.access-token-expiration-seconds=900",
        "app.cors.allowed-origins=http://localhost:5173"
})
class SecurityAndControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JwtEncoder jwtEncoder;
    @Autowired private JwtServiceImpl jwtService;

    @MockitoBean private AuthenticationService authenticationService;
    @MockitoBean private AdminSessionRepository adminSessionRepository;
    @MockitoBean private UserRepository userRepository;
    @MockitoBean private UserService userService;

    @Test
    void signup_rejectsShortPasswordAndInvalidEmail() throws Exception {
        String body = """
                {
                  "fullName": "A",
                  "email": "not-an-email",
                  "password": "short"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.fullName").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void usersMe_returns401WithoutToken() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void usersMe_returnsProfileWithValidBearerJwt() throws Exception {
        UUID userId = UUID.randomUUID();
        User user = User.builder()
                .fullName("Ananya Sharma")
                .email("ananya@flatsync.in")
                .role(Role.USER)
                .accountStatus(AccountStatus.ACTIVE)
                .emailVerified(true)
                .build();
        user.setId(userId);

        when(userService.getCurrentUser(userId)).thenReturn(
                UserResponseDTO.builder()
                        .id(userId)
                        .fullName("Ananya Sharma")
                        .email("ananya@flatsync.in")
                        .role(Role.USER)
                        .accountStatus(AccountStatus.ACTIVE)
                        .emailVerified(true)
                        .build()
        );

        String token = jwtService.generateAccessToken(user);

        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value("ananya@flatsync.in"))
                .andExpect(jsonPath("$.data.role").value("USER"));
    }

    @Test
    void usersMe_rejectsExpiredJwt() throws Exception {
        Instant past = Instant.now().minusSeconds(120);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("https://api.flatsync.in")
                .audience(List.of("flatsync-web"))
                .issuedAt(past.minusSeconds(60))
                .expiresAt(past)
                .subject(UUID.randomUUID().toString())
                .claim("role", "USER")
                .claim("token_use", "access")
                .build();
        String expired = jwtEncoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();

        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + expired))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void usersMe_rejectsWrongAudienceJwt() throws Exception {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("https://api.flatsync.in")
                .audience(List.of("wrong-audience"))
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .subject(UUID.randomUUID().toString())
                .claim("role", "USER")
                .claim("token_use", "access")
                .build();
        String token = jwtEncoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();

        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refresh_rejectsDisallowedCrossOrigin() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .header("Origin", "https://evil.example.com"))
                .andExpect(status().isForbidden());
    }

    @Test
    void session_isPublicAndRestoresWithValidSessionCookie() throws Exception {
        UUID userId = UUID.randomUUID();
        when(authenticationService.restoreSession("valid-session-cookie")).thenReturn(
                com.flatsync.authentication.responsedtos.RefreshTokenResponseDTO.builder()
                        .accessToken("restored-access-jwt")
                        .tokenType("Bearer")
                        .expiresIn(900L)
                        .user(com.flatsync.authentication.responsedtos.LoginResponseDTO.AuthUserSummaryDTO.builder()
                                .id(userId)
                                .fullName("Ananya Sharma")
                                .email("ananya@flatsync.in")
                                .role(Role.USER)
                                .build())
                        .build()
        );

        mockMvc.perform(post("/api/v1/auth/session")
                        .cookie(new jakarta.servlet.http.Cookie("flatsync_session", "valid-session-cookie")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").value("restored-access-jwt"));
    }

    @Test
    void changePassword_requiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"OldPass123456\",\"newPassword\":\"NewPass123456\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }
}
