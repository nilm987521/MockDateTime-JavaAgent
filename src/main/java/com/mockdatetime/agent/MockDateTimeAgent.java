package com.mockdatetime.agent;

import java.lang.instrument.Instrumentation;
import java.util.jar.JarFile;

/**
 * Java Agent entry point for mocking Date and LocalDateTime.
 * <p>
 * Usage:
 * export MOCK_DATETIME=2024-01-01T10:30:00
 * java -javaagent:mock-datetime-agent-1.0.0.jar -jar your-app.jar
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

        // Initialize configuration BEFORE registering transformer
        // This ensures MockTimeConfig is loaded and available when Date class is transformed
        MockTimeConfig.initialize();

        // Force load MockTimeConfig class to bootstrap classloader
        try {
            Class.forName("com.mockdatetime.agent.MockTimeConfig", true, null);
            System.out.println("[MockDateTime] Pre-loaded MockTimeConfig to bootstrap classloader");
        } catch (ClassNotFoundException e) {
            // Already loaded, ignore
        }

        // Register transformer
        inst.addTransformer(new DateTimeTransformer(), true);

        System.out.println("[MockDateTime] Agent successfully installed");
        System.out.println("[MockDateTime] Will intercept:");
        System.out.println("[MockDateTime]   - new Date() (indirectly via System.currentTimeMillis())");
        System.out.println("[MockDateTime]   - LocalDateTime.now()");
        System.out.println("[MockDateTime]   - LocalDate.now()");
        System.out.println("[MockDateTime]   - LocalTime.now()");
        System.out.println("[MockDateTime]   - System.currentTimeMillis()");
        System.out.println("[MockDateTime]   - Clock.millis() / Clock.instant()");
        System.out.println("========================================");
    }

    public static void agentmain(String agentArgs, Instrumentation inst) {
        premain(agentArgs, inst);
    }
}
