#!/bin/bash

# Build the project
echo "Building MockDateTime Agent..."
mvn clean package -q

if [ $? -ne 0 ]; then
    echo "Build failed!"
    exit 1
fi

# Run the example
echo -e "\n=== Running Example with Mocked Time ==="
echo "Mocked time: 2024-12-25T15:30:45"
echo "======================================="

java -javaagent:target/mock-datetime-agent-1.0.0.jar \
     -Dmock.datetime=2024-12-25T15:30:45 \
     -cp target/test-classes \
     com.mockdatetime.agent.Example
