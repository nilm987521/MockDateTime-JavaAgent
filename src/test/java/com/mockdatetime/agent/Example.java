package com.mockdatetime.agent;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Date;

/**
 * Example class to demonstrate the MockDateTime Agent.
 * <p>
 * To run this example with FIXED time (time is frozen):
 * 1. Build the agent: mvn clean package
 * 2. Compile this class: javac -d target/test-classes src/test/java/com/mockdatetime/agent/Example.java
 * 3. Run with agent:
 *    java -javaagent:target/mock-datetime-agent-1.0.0.jar \
 *         -Dmock.datetime=2024-12-25T15:30:45 \
 *         -cp target/test-classes \
 *         com.mockdatetime.agent.Example
 * <p>
 * To run this example with FLOWING time (time flows from starting point):
 *    java -javaagent:target/mock-datetime-agent-1.0.0.jar \
 *         -Dmock.datetime=2024-12-25T15:30:45 \
 *         -Dmock.datetime.flowing=true \
 *         -cp target/test-classes \
 *         com.mockdatetime.agent.Example
 */
public class Example {

    public static void main(String[] args) {
        System.out.println("\n========== Testing Time Mocking ==========");

        // Test new Date() - will be mocked!
        Date date = new Date();
        System.out.println("new Date(): " + date);

        // Test LocalDateTime
        LocalDateTime dateTime = LocalDateTime.now();
        System.out.println("LocalDateTime.now(): " + dateTime);

        // Test LocalDate
        LocalDate localDate = LocalDate.now();
        System.out.println("LocalDate.now(): " + localDate);

        // Test LocalTime
        LocalTime localTime = LocalTime.now();
        System.out.println("LocalTime.now(): " + localTime);

        // Test System.currentTimeMillis()
        long currentTimeMillis = System.currentTimeMillis();
        System.out.println("System.currentTimeMillis(): " + currentTimeMillis);

        // Test Date with millis
        Date dateFromMillis = new Date(System.currentTimeMillis());
        System.out.println("new Date(System.currentTimeMillis()): " + dateFromMillis);

        System.out.println("\n========== Multiple Calls Test ==========");
        System.out.println("First call:  " + LocalDateTime.now());
        System.out.println("Second call: " + LocalDateTime.now());
        System.out.println("Third call:  " + LocalDateTime.now());

        System.out.println("\n========== Date Test ==========");
        Date date1 = new Date();
        Date date2 = new Date();
        System.out.println("new Date() call 1: " + date1);
        System.out.println("new Date() call 2: " + date2);
        System.out.println("Both should show the mocked time: 2024-12-25 15:30:45");

        System.out.println("\n========== Flowing Time Test ==========");
        System.out.println("Note: Time will only flow if -Dmock.datetime.flowing=true is set");
        System.out.println("Otherwise, all calls will show the same fixed time.\n");

        for (int i = 1; i <= 5; i++) {
            System.out.println("Call " + i + ":");
            System.out.println("  LocalDateTime.now(): " + LocalDateTime.now());
            System.out.println("  System.currentTimeMillis(): " + System.currentTimeMillis());

            if (i < 5) {
                try {
                    Thread.sleep(500); // Sleep for 500ms
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }

        System.out.println("\nIn FIXED mode: All times should be identical");
        System.out.println("In FLOWING mode: Each time should be ~500ms later than the previous");
    }
}
