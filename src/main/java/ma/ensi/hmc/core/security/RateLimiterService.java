package ma.ensi.hmc.core.security;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimiterService {

    @Value("${app.security.rate-limit-requests:150}")
    private int rateLimitRequests;

    @Value("${app.security.rate-limit-duration-hours:1}")
    private int rateLimitDurationHours;

    private final Map<String, Bucket> cache = new ConcurrentHashMap<>();

    public Bucket resolveBucket(String clientIp) {
        return cache.computeIfAbsent(clientIp, this::newBucket);
    }

    private Bucket newBucket(String clientIp) {
        Bandwidth limit = Bandwidth.classic(rateLimitRequests, Refill.intervally(rateLimitRequests, Duration.ofHours(rateLimitDurationHours)));
        return Bucket.builder()
                .addLimit(limit)
                .build();
    }
}