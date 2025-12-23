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
 * Reads time from system property: -Dmock.datetime=2024-01-01T10:30:00
 */
public class MockTimeConfig {
    private static final String MOCK_DATETIME_PROPERTY = "mock.datetime";
    private static volatile LocalDateTime mockedDateTime = null;
    private static volatile boolean initialized = false;

    static {
        initialize();
    }

    public static void initialize() {
        if (initialized) {
            return;
        }

        String mockTimeStr = System.getProperty(MOCK_DATETIME_PROPERTY);
        if (mockTimeStr != null && !mockTimeStr.trim().isEmpty()) {
            try {
                mockedDateTime = parseDateTime(mockTimeStr.trim());
                System.out.println("[MockDateTime] Initialized with mocked time: " + mockedDateTime);
            } catch (DateTimeParseException e) {
                System.err.println("[MockDateTime] Failed to parse mock.datetime: " + mockTimeStr);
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

    public static Date getMockedDate() {
        if (!isMockEnabled()) {
            return new Date();
        }
        return Date.from(mockedDateTime.atZone(ZoneId.systemDefault()).toInstant());
    }

    public static LocalDateTime getMockedLocalDateTime() {
        if (!isMockEnabled()) {
            return LocalDateTime.now();
        }
        return mockedDateTime;
    }

    public static LocalDate getMockedLocalDate() {
        if (!isMockEnabled()) {
            return LocalDate.now();
        }
        return mockedDateTime.toLocalDate();
    }

    public static LocalTime getMockedLocalTime() {
        if (!isMockEnabled()) {
            return LocalTime.now();
        }
        return mockedDateTime.toLocalTime();
    }

    public static long getMockedCurrentTimeMillis() {
        if (!isMockEnabled()) {
            return System.currentTimeMillis();
        }
        return mockedDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    public static Instant getMockedInstant() {
        if (!isMockEnabled()) {
            return Instant.now();
        }
        return mockedDateTime.atZone(ZoneId.systemDefault()).toInstant();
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
