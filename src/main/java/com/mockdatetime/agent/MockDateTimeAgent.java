package com.mockdatetime.agent;

import java.lang.instrument.Instrumentation;
import java.util.jar.JarFile;

/**
 * Java Agent entry point for mocking Date and LocalDateTime.
 * <p>
 * Usage:
 * java -javaagent:mock-datetime-agent-1.0.0.jar -Dmock.datetime=2024-01-01T10:30:00 -jar your-app.jar
 */
public class MockDateTimeAgent {

    public static void premain(String agentArgs, Instrumentation inst) {
        System.out.println("========================================");
        System.out.println("MockDateTime Agent Starting...");
        System.out.println("========================================");

        // Add agent jar to bootstrap classloader to make MockTimeConfig accessible from JDK classes
        try {
            String agentPath = MockDateTimeAgent.class.getProtectionDomain()
                .getCodeSource().getLocation().getPath();
            inst.appendToBootstrapClassLoaderSearch(new JarFile(agentPath));
            System.out.println("[MockDateTime] Added agent to bootstrap classloader");
        } catch (Exception e) {
            System.err.println("[MockDateTime] Warning: Could not add agent to bootstrap classloader");
            e.printStackTrace();
        }

        // Initialize configuration
        MockTimeConfig.initialize();

        // Register transformer
        inst.addTransformer(new DateTimeTransformer(), true);

        System.out.println("[MockDateTime] Agent successfully installed");
        System.out.println("[MockDateTime] Will intercept:");
        System.out.println("[MockDateTime]   - LocalDateTime.now()");
        System.out.println("[MockDateTime]   - LocalDate.now()");
        System.out.println("[MockDateTime]   - LocalTime.now()");
        System.out.println("[MockDateTime]   - System.currentTimeMillis()");
        System.out.println("[MockDateTime]   - Clock.millis() / Clock.instant()");
        System.out.println("[MockDateTime] ");
        System.out.println("[MockDateTime] NOTE: new Date() is NOT intercepted due to JVM limitations.");
        System.out.println("[MockDateTime] Use LocalDateTime or System.currentTimeMillis() instead.");
        System.out.println("========================================");
    }

    public static void agentmain(String agentArgs, Instrumentation inst) {
        premain(agentArgs, inst);
    }
}
