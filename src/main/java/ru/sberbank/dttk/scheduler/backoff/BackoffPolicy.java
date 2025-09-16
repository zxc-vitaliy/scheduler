package ru.sberbank.dttk.scheduler.backoff;

import lombok.Builder;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Exponential backoff with optional jitter.
 */
@Builder
public final class BackoffPolicy {

    private final Duration minDelay;
    private final Duration maxDelay;
    private final double factor;
    private final double jitter;

    /**
     * Calculates the next delay based on attempts.
     *
     * @param attemptsAlreadyMade number of attempts already made
     * @return delay duration
     */
    public Duration computeDelay(int attemptsAlreadyMade) {
        if (attemptsAlreadyMade < 0) {
            throw new IllegalArgumentException("attemptsAlreadyMade must be >= 0");
        }

        double baseMillis = minDelay.toMillis() * Math.pow(factor, attemptsAlreadyMade);
        long cappedMillis = (long) Math.min(baseMillis, maxDelay.toMillis());

        if (jitter > 0.0) {
            double sign = ThreadLocalRandom.current().nextBoolean() ? 1.0 : -1.0;
            double delta = cappedMillis * jitter * sign * ThreadLocalRandom.current().nextDouble();
            long withJitter = Math.max(0L, Math.round(cappedMillis + delta));
            return Duration.ofMillis(withJitter);
        }
        return Duration.ofMillis(cappedMillis);
    }

    /**
     * Calculates next visibility time.
     *
     * @param now current time
     * @param attemptsAlreadyMade number of attempts already made
     * @return next visibility timestamp
     */
    public OffsetDateTime nextVisibleAt(OffsetDateTime now, int attemptsAlreadyMade) {
        Objects.requireNonNull(now, "now");
        return now.plus(computeDelay(attemptsAlreadyMade));
    }
}
