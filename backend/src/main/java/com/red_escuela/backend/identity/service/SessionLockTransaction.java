package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.repository.RefreshTokenRepository;
import com.red_escuela.backend.identity.specialist.SessionRelockPolicy;
import com.red_escuela.backend.identity.util.TokenHashUtil;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SessionLockTransaction {
    private final RefreshTokenRepository refreshTokenRepository;
    private final SessionRelockPolicy sessionRelockPolicy;

    public SessionLockTransaction(RefreshTokenRepository refreshTokenRepository, SessionRelockPolicy sessionRelockPolicy) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.sessionRelockPolicy = sessionRelockPolicy;
    }

    @Transactional
    public void lock(String rawRefreshToken) {
        String hash = TokenHashUtil.sha256Hex(rawRefreshToken);
        refreshTokenRepository.findStateByTokenHash(hash)
                .filter(token -> sessionRelockPolicy.appliesTo(token.getPerson().getId()))
                .ifPresent(token -> refreshTokenRepository.lockIfActive(hash, ApplicationTime.now()));
    }
}
