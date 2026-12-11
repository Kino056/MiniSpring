package edu.whu.minispring.core.factory;

/**
 * Immutable snapshot of external BeanFactory access counts.
 */
public record BeanAccessStats(
        long totalRequests,
        long successfulRequests,
        long failedRequests) {

    public BeanAccessStats {
        if (totalRequests < 0 || successfulRequests < 0 || failedRequests < 0) {
            throw new IllegalArgumentException("Bean access counters must not be negative");
        }
        if (totalRequests != successfulRequests + failedRequests) {
            throw new IllegalArgumentException("totalRequests must equal successfulRequests + failedRequests");
        }
    }
}

