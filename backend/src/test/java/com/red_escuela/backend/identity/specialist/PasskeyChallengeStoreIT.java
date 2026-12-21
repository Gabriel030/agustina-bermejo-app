package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.PasskeyChallengePurpose;
import com.red_escuela.backend.identity.util.TokenHashUtil;
import com.red_escuela.backend.shared.time.MutableClock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class PasskeyChallengeStoreIT extends AbstractIntegrationTest {

    @Autowired
    private PasskeyChallengeStore passkeyChallengeStore;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("delete from passkey_challenge");
    }

    @Test
    void issuedChallengeIsStoredOnlyAsHashWithItsOptionsAndExpiry() {
        IssuedPasskeyChallenge issued = passkeyChallengeStore.issue(PasskeyChallengePurpose.LOGIN, null, "{\"challenge\":\"abc\"}", "10.0.0.1");

        assertThat(issued.challengeId()).isNotBlank();
        assertThat(issued.expiresInSeconds()).isEqualTo(120);
        assertThat(jdbcTemplate.queryForObject("select count(*) from passkey_challenge where token_hash = ?", Integer.class,
                TokenHashUtil.sha256Hex(issued.challengeId()))).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("select count(*) from passkey_challenge where token_hash = ?", Integer.class, issued.challengeId())).isZero();
        assertThat(jdbcTemplate.queryForObject("select options_json from passkey_challenge", String.class)).isEqualTo("{\"challenge\":\"abc\"}");
    }

    @Test
    void validChallengeIsConsumedOnceAndReturnsItsOptions() {
        IssuedPasskeyChallenge issued = passkeyChallengeStore.issue(PasskeyChallengePurpose.LOGIN, null, "{\"k\":1}", null);

        Optional<ConsumedPasskeyChallenge> first = passkeyChallengeStore.consume(issued.challengeId(), PasskeyChallengePurpose.LOGIN);
        Optional<ConsumedPasskeyChallenge> second = passkeyChallengeStore.consume(issued.challengeId(), PasskeyChallengePurpose.LOGIN);

        assertThat(first).isPresent();
        assertThat(first.get().optionsJson()).isEqualTo("{\"k\":1}");
        assertThat(first.get().personId()).isNull();
        assertThat(second).isEmpty();
    }

    @Test
    void challengeIsConsumedAtomicallyUnderConcurrentVerify() throws Exception {
        IssuedPasskeyChallenge issued = passkeyChallengeStore.issue(PasskeyChallengePurpose.LOGIN, null, "{}", null);
        int attempts = 8;
        ExecutorService executor = Executors.newFixedThreadPool(attempts);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Optional<ConsumedPasskeyChallenge>>> results = new ArrayList<>();
            for (int i = 0; i < attempts; i++) {
                Callable<Optional<ConsumedPasskeyChallenge>> attempt = () -> {
                    start.await();
                    return passkeyChallengeStore.consume(issued.challengeId(), PasskeyChallengePurpose.LOGIN);
                };
                results.add(executor.submit(attempt));
            }
            start.countDown();
            long winners = 0;
            for (Future<Optional<ConsumedPasskeyChallenge>> result : results) {
                if (result.get().isPresent()) {
                    winners++;
                }
            }
            assertThat(winners).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void expiredChallengeIsRejected() {
        IssuedPasskeyChallenge issued = passkeyChallengeStore.issue(PasskeyChallengePurpose.LOGIN, null, "{}", null);

        MutableClock.INSTANCE.advance(Duration.ofSeconds(121));

        assertThat(passkeyChallengeStore.consume(issued.challengeId(), PasskeyChallengePurpose.LOGIN)).isEmpty();
    }

    @Test
    void challengeJustBeforeExpiryIsStillAccepted() {
        IssuedPasskeyChallenge issued = passkeyChallengeStore.issue(PasskeyChallengePurpose.LOGIN, null, "{}", null);

        MutableClock.INSTANCE.advance(Duration.ofSeconds(119));

        assertThat(passkeyChallengeStore.consume(issued.challengeId(), PasskeyChallengePurpose.LOGIN)).isPresent();
    }

    @Test
    void challengeIsRejectedForAnotherPurposeAndStaysUsable() {
        IssuedPasskeyChallenge issued = passkeyChallengeStore.issue(PasskeyChallengePurpose.REGISTER, null, "{}", null);

        assertThat(passkeyChallengeStore.consume(issued.challengeId(), PasskeyChallengePurpose.LOGIN)).isEmpty();
        assertThat(passkeyChallengeStore.consume(issued.challengeId(), PasskeyChallengePurpose.REGISTER)).isPresent();
    }

    @Test
    void unknownOrBlankChallengeIsRejected() {
        assertThat(passkeyChallengeStore.consume("does-not-exist", PasskeyChallengePurpose.LOGIN)).isEmpty();
        assertThat(passkeyChallengeStore.consume(" ", PasskeyChallengePurpose.LOGIN)).isEmpty();
        assertThat(passkeyChallengeStore.consume(null, PasskeyChallengePurpose.LOGIN)).isEmpty();
    }
}
