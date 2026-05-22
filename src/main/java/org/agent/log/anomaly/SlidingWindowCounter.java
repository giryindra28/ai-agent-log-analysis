package org.agent.log.anomaly;

import java.time.Instant;
import java.util.Deque;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * Thread-safe sliding window counter for tracking event occurrences
 * within a configurable time window.
 */
public class SlidingWindowCounter {

    private final Deque<Instant> events = new ConcurrentLinkedDeque<>();
    private final long windowSeconds;

    public SlidingWindowCounter(long windowSeconds) {
        this.windowSeconds = windowSeconds;
    }

    /**
     * Record a new event occurrence.
     */
    public void recordEvent() {
        events.addLast(Instant.now());
        evict();
    }

    /**
     * Get the current count of events within the window.
     */
    public int getCount() {
        evict();
        return events.size();
    }

    /**
     * Remove events that have fallen outside the time window.
     */
    private void evict() {
        Instant cutoff = Instant.now().minusSeconds(windowSeconds);
        while (!events.isEmpty() && events.peekFirst().isBefore(cutoff)) {
            events.pollFirst();
        }
    }

    /**
     * Clear all recorded events.
     */
    public void clear() {
        events.clear();
    }
}
