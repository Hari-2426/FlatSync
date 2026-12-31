package com.flatsync.admin.authentication.serviceimpl;

import com.flatsync.admin.authentication.constants.AdminAuthConstants;
import com.flatsync.admin.authentication.entity.AdminSession;
import com.flatsync.admin.authentication.service.AdminJwtService;
import com.flatsync.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdminJwtServiceImpl implements AdminJwtService {

    private final JwtEncoder jwtEncoder;

    @Value("${app.security.jwt.issuer:https://api.flatsync.in}")
    private String issuer;

    @Value("${app.security.admin.jwt.audience:flatsync-admin}")
    private String adminAudience;

    @Value("${app.security.admin.jwt.access-token-expiration-seconds:600}")
    private long accessTokenExpirationSeconds;

    @Override
    public String generateAccessToken(User admin, AdminSession session) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(accessTokenExpirationSeconds);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .audience(List.of(adminAudience))
                .issuedAt(now)
                .expiresAt(expiresAt)
                .id(UUID.randomUUID().toString())
                .subject(admin.getId().toString())
                .claim("email", admin.getEmail())
                .claim("role", admin.getRole().name())
                .claim("token_use", AdminAuthConstants.TOKEN_USE_ADMIN_ACCESS)
                .claim("sid", session.getId().toString())
                .claim("tv", session.getTokenVersion())
                .claim("mcp", admin.isMustChangePassword())
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    @Override
    public long getAccessTokenExpirationSeconds() {
        return accessTokenExpirationSeconds;
    }

    @Override
    public String getAdminAudience() {
        return adminAudience;
    }
}
