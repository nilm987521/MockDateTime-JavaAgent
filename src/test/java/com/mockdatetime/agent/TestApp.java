package com.mockdatetime.agent;

/**
 * Test application launcher that ensures Example class is loaded
 * after the agent is installed.
 */
public class TestApp {
    public static void main(String[] args) throws Exception {
        // Sleep a bit to ensure agent is fully installed
        Thread.sleep(100);

        // Load and run Example class dynamically
        Class.forName("com.mockdatetime.agent.Example")
            .getDeclaredMethod("main", String[].class)
            .invoke(null, (Object) new String[0]);
    }
}
