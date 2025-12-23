package com.mockdatetime.agent;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Date;

/**
 * Example class to demonstrate the MockDateTime Agent.
 * <p>
 * To run this example with mocked time:
 * 1. Build the agent: mvn clean package
 * 2. Compile this class: javac -d target/test-classes src/test/java/com/mockdatetime/agent/Example.java
 * 3. Run with agent:
 *    java -javaagent:target/mock-datetime-agent-1.0.0.jar \
 *         -Dmock.datetime=2024-12-25T15:30:45 \
 *         -cp target/test-classes \
 *         com.mockdatetime.agent.Example
 */
public class Example {

    public static void main(String[] args) {
        System.out.println("\n========== Testing Time Mocking ==========");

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

        // Convert to Date using currentTimeMillis (this WILL be mocked)
        Date dateFromMillis = new Date(System.currentTimeMillis());
        System.out.println("new Date(System.currentTimeMillis()): " + dateFromMillis);

        System.out.println("\n========== Multiple Calls Test ==========");
        System.out.println("First call:  " + LocalDateTime.now());
        System.out.println("Second call: " + LocalDateTime.now());
        System.out.println("Third call:  " + LocalDateTime.now());

        System.out.println("\n========== Important Note ==========");
        System.out.println("new Date() without parameters is NOT mocked (JVM limitation)");
        System.out.println("Use new Date(System.currentTimeMillis()) instead!");

        Date unmockedDate = new Date();
        System.out.println("new Date() (NOT mocked): " + unmockedDate);
        System.out.println("This shows the real current time, not the mocked time.");
    }
}
