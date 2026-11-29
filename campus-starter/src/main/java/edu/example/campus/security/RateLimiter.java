package edu.example.campus.security;

import edu.example.campus.rest.ApiProblem;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Small in-memory limiter: at most "max" recorded events per key inside a time window.
 * Used against password guessing (key = username + address) and sign-up spam (key = address).
 * Counters are kept in this server only and are cleared when it restarts.
 */
@ApplicationScoped
public class RateLimiter {
    private final ConcurrentHashMap<String, Deque<Long>> events = new ConcurrentHashMap<>();

    /** Throws 429 when the key already has "max" events inside the window. */
    public void assertAllowed(String key, int max, long windowMillis) {
        Deque<Long> deque = events.get(key);
        if (deque == null) return;
        synchronized (deque) {
            prune(deque, windowMillis);
            if (deque.size() >= max)
                throw ApiProblem.tooManyRequests("TOO_MANY_ATTEMPTS", "Too many attempts. Please wait a few minutes and try again.");
        }
    }

    public void record(String key) {
        Deque<Long> deque = events.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (deque) { deque.addLast(System.currentTimeMillis()); }
    }

    public void clear(String key) { events.remove(key); }

    private static void prune(Deque<Long> deque, long windowMillis) {
        long cutoff = System.currentTimeMillis() - windowMillis;
        while (!deque.isEmpty() && deque.peekFirst() < cutoff) deque.removeFirst();
    }
}
