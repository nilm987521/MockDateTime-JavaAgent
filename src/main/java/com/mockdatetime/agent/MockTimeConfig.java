package com.mockdatetime.agent;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Date;

/**
 * Configuration manager for mocked time.
 * Reads time from environment variable:
 * - Environment variable: MOCK_DATETIME=2024-01-01T10:30:00
 * - If not set, uses system time (no mocking)
 *
 * Supports two modes:
 * 1. Fixed time mode (default): Time is frozen at the specified moment
 * 2. Flowing time mode: Time flows from the specified starting point
 *    Enable with: MOCK_DATETIME_FLOWING=true
 */
public class MockTimeConfig {
    private static final String MOCK_DATETIME_ENV = "MOCK_DATETIME";
    private static final String MOCK_DATETIME_FLOWING_ENV = "MOCK_DATETIME_FLOWING";

    private static volatile LocalDateTime mockedDateTime = null;
    private static volatile boolean initialized = false;
    private static volatile boolean flowingMode = false;
    private static volatile long startTimeMillis = 0; // Real time when agent started

    // ThreadLocal to prevent re-entrancy when mock is disabled
    private static final ThreadLocal<Boolean> IN_MOCK_CONFIG = ThreadLocal.withInitial(() -> Boolean.FALSE);

    static {
        initialize();
    }

    public static void initialize() {
        if (initialized) {
            return;
        }

        // Read from environment variable
        String mockTimeStr = System.getenv(MOCK_DATETIME_ENV);

        if (mockTimeStr != null && !mockTimeStr.trim().isEmpty()) {
            try {
                mockedDateTime = parseDateTime(mockTimeStr.trim());

                // Check if flowing mode is enabled
                String flowingStr = System.getenv(MOCK_DATETIME_FLOWING_ENV);
                flowingMode = "true".equalsIgnoreCase(flowingStr);

                // Record the real start time for flowing mode
                if (flowingMode) {
                    startTimeMillis = System.currentTimeMillis();
                    System.out.println("[MockDateTime] Initialized with FLOWING time starting at: " + mockedDateTime);
                    System.out.println("[MockDateTime] Time will flow from this point forward");
                } else {
                    System.out.println("[MockDateTime] Initialized with FIXED time: " + mockedDateTime);
                }
            } catch (DateTimeParseException e) {
                System.err.println("[MockDateTime] Failed to parse environment variable MOCK_DATETIME: " + mockTimeStr);
                System.err.println("[MockDateTime] Expected format: yyyy-MM-ddTHH:mm:ss (e.g., 2024-01-01T10:30:00)");
                e.printStackTrace();
            }
        } else {
            System.out.println("[MockDateTime] No mock time configured. Using system time.");
        }

        initialized = true;
    }

    private static LocalDateTime parseDateTime(String dateTimeStr) {
        DateTimeFormatter formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
        return LocalDateTime.parse(dateTimeStr, formatter);
    }

    public static boolean isMockEnabled() {
        return mockedDateTime != null;
    }

    /**
     * Check if we're currently inside a MockTimeConfig method.
     * Used to prevent infinite recursion when mock is disabled.
     */
    public static boolean isInMockConfig() {
        return IN_MOCK_CONFIG.get();
    }

    /**
     * Get the current mocked LocalDateTime, accounting for flowing time if enabled.
     * In fixed mode: returns the configured static time
     * In flowing mode: returns configured time + elapsed time since start
     */
    private static LocalDateTime getCurrentMockedDateTime() {
        if (!isMockEnabled()) {
            return null;
        }

        if (!flowingMode) {
            // Fixed mode: return the static mocked time
            return mockedDateTime;
        }

        // Flowing mode: calculate elapsed time and add to mocked start time
        long currentRealTime = System.currentTimeMillis();
        long elapsedMillis = currentRealTime - startTimeMillis;
        long elapsedNanos = elapsedMillis * 1_000_000; // Convert to nanoseconds

        return mockedDateTime.plusNanos(elapsedNanos);
    }

    public static Date getMockedDate() {
        if (!isMockEnabled()) {
            return new Date();
        }
        LocalDateTime current = getCurrentMockedDateTime();
        return Date.from(current.atZone(ZoneId.systemDefault()).toInstant());
    }

    public static LocalDateTime getMockedLocalDateTime() {
        if (!isMockEnabled()) {
            return LocalDateTime.now();
        }
        return getCurrentMockedDateTime();
    }

    public static LocalDate getMockedLocalDate() {
        if (!isMockEnabled()) {
            return LocalDate.now();
        }
        return getCurrentMockedDateTime().toLocalDate();
    }

    public static LocalTime getMockedLocalTime() {
        if (!isMockEnabled()) {
            return LocalTime.now();
        }
        return getCurrentMockedDateTime().toLocalTime();
    }

    public static long getMockedCurrentTimeMillis() {
        if (!isMockEnabled()) {
            return System.currentTimeMillis();
        }
        LocalDateTime current = getCurrentMockedDateTime();
        return current.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    public static Instant getMockedInstant() {
        if (!isMockEnabled()) {
            // Use Instant.ofEpochMilli to avoid calling Instant.now() which would be intercepted
            // We need to get the real system time without going through our intercepted methods
            // Since we intercept System.currentTimeMillis(), we use a native approach
            try {
                // Call the native currentTimeMillis via reflection to bypass our interception
                long realTime = getNativeCurrentTimeMillis();
                return Instant.ofEpochMilli(realTime);
            } catch (Exception e) {
                // Fallback: this might cause recursion but better than crashing
                throw new RuntimeException("Failed to get native time", e);
            }
        }
        LocalDateTime current = getCurrentMockedDateTime();
        return current.atZone(ZoneId.systemDefault()).toInstant();
    }

    /**
     * Get the real system time without interception.
     * Uses reflection to call the native method directly.
     */
    private static long getNativeCurrentTimeMillis() {
        try {
            java.lang.reflect.Method method = System.class.getDeclaredMethod("currentTimeMillis");
            method.setAccessible(true);
            // Invoke the native method directly through reflection
            // This bypasses bytecode transformation
            return (Long) method.invoke(null);
        } catch (Exception e) {
            // If reflection fails, return a fallback value
            // This shouldn't happen in normal circumstances
            return 0L;
        }
    }

    // For testing purposes
    public static void setMockedDateTime(LocalDateTime dateTime) {
        mockedDateTime = dateTime;
    }

    public static void reset() {
        mockedDateTime = null;
        initialized = false;
    }
}
