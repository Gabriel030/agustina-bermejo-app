package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.RefreshToken;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RefreshTokenRepository;
import com.red_escuela.backend.identity.dto.AuthTokens;
import com.red_escuela.backend.identity.util.TokenHashUtil;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class AuthTokenIssuer {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final SecureTokenGenerator secureTokenGenerator;
    private final long refreshTokenExpirationDays;
    private final SessionRelockPolicy sessionRelockPolicy;

    public AuthTokenIssuer(RefreshTokenRepository refreshTokenRepository, JwtService jwtService, SecureTokenGenerator secureTokenGenerator,
                            @Value("${jwt.refresh-token-expiration-days}") long refreshTokenExpirationDays,
                            SessionRelockPolicy sessionRelockPolicy) {
        this.sessionRelockPolicy = sessionRelockPolicy;
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtService = jwtService;
        this.secureTokenGenerator = secureTokenGenerator;
        this.refreshTokenExpirationDays = refreshTokenExpirationDays;
    }

    public AuthTokens issueTokens(Person person) {
        return issueTokens(person, null);
    }

    public AuthTokens issueTokens(Person person, Long parentTokenId) {
        return issueTokens(person, parentTokenId, null);
    }

    public AuthTokens issueTokens(Person person, Long parentTokenId, String activeRole) {
        String accessToken = jwtService.generateAccessToken(person, activeRole);
        String refreshToken = issueRefreshToken(person, parentTokenId);
        long expiresIn = Duration.ofMinutes(jwtService.getAccessTokenExpirationMinutes()).toSeconds();
        return new AuthTokens(accessToken, refreshToken, expiresIn, person.isMustChangePassword(),
                sessionRelockPolicy.appliesTo(person.getId()));
    }

    private String issueRefreshToken(Person person, Long parentTokenId) {
        String rawToken = secureTokenGenerator.generate();

        RefreshToken entity = new RefreshToken();
        entity.setPerson(person);
        entity.setTokenHash(TokenHashUtil.sha256Hex(rawToken));
        entity.setExpiresAt(ApplicationTime.now().plusDays(refreshTokenExpirationDays));
        entity.setRevoked(false);
        entity.setParentId(parentTokenId);
        entity.setCreatedAt(ApplicationTime.now());
        refreshTokenRepository.save(entity);

        return rawToken;
    }
}
