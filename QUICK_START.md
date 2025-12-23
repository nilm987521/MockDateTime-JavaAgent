# Quick Start Guide

## 快速開始

### 1. 構建項目

```bash
mvn clean package
```

生成的 JAR 文件：`target/mock-datetime-agent-1.0.0.jar` (約 256KB)

### 2. 運行示例

```bash
./run-example.sh
```

或手動運行：

```bash
java -javaagent:target/mock-datetime-agent-1.0.0.jar \
     -Dmock.datetime=2024-12-25T15:30:45 \
     -cp target/test-classes \
     com.mockdatetime.agent.Example
```

### 3. 在你的應用程式中使用

```bash
java -javaagent:/path/to/mock-datetime-agent-1.0.0.jar \
     -Dmock.datetime=2024-01-01T10:00:00 \
     -jar your-application.jar
```

## 時間格式

使用 ISO-8601 格式：`yyyy-MM-ddTHH:mm:ss`

範例：
- `2024-01-01T10:30:00` - 2024年1月1日 10:30:00
- `2024-12-25T15:30:45` - 2024年12月25日 15:30:45

## 支援的時間類別

✅ `LocalDateTime.now()`
✅ `LocalDate.now()`
✅ `LocalTime.now()`
✅ `System.currentTimeMillis()`
✅ `Clock.millis()`
✅ `Clock.instant()`
✅ `new Date(System.currentTimeMillis())` - 使用模擬的毫秒數
❌ `new Date()` - **無法模擬**（JVM 技術限制）

## 重要：Date 類使用說明

```java
// ❌ 錯誤：這不會被模擬
Date date = new Date();

// ✅ 正確：使用 System.currentTimeMillis()
Date date = new Date(System.currentTimeMillis());

// ✅ 更好：直接使用 LocalDateTime
LocalDateTime dateTime = LocalDateTime.now();
```

## 在測試框架中使用

### JUnit + Maven

在 `pom.xml` 中配置：

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-surefire-plugin</artifactId>
    <configuration>
        <argLine>
            -javaagent:${project.basedir}/lib/mock-datetime-agent-1.0.0.jar
            -Dmock.datetime=2024-01-01T10:00:00
        </argLine>
    </configuration>
</plugin>
```

### JUnit + Gradle

在 `build.gradle` 中配置：

```gradle
test {
    jvmArgs "-javaagent:${projectDir}/lib/mock-datetime-agent-1.0.0.jar"
    systemProperty 'mock.datetime', '2024-01-01T10:00:00'
}
```

## 常見問題

### Q: 如何在 IDE 中使用？

A: 在 Run Configuration 的 VM options 中添加：
```
-javaagent:/path/to/mock-datetime-agent-1.0.0.jar
-Dmock.datetime=2024-01-01T10:00:00
```

### Q: 可以動態改變時間嗎？

A: 目前不支援。時間在 Agent 啟動時設定，整個 JVM 生命週期內保持不變。

### Q: 會影響性能嗎？

A: 有輕微的性能開銷（字節碼轉換），但在測試環境中可以忽略。

### Q: 可以不啟用模擬嗎？

A: 可以。不設定 `-Dmock.datetime` 參數，Agent 會載入但不模擬時間。

## 技術細節

- **Java 版本**: Java 8+
- **字節碼操作**: ASM 9.6
- **包大小**: 約 256KB
- **依賴**: 無運行時依賴（已打包所有依賴）

## 專案結構

```
MockDateTime/
├── src/main/java/com/mockdatetime/agent/
│   ├── MockDateTimeAgent.java      # Agent 入口
│   ├── MockTimeConfig.java         # 時間配置管理
│   └── DateTimeTransformer.java    # 字節碼轉換器
├── src/test/java/com/mockdatetime/agent/
│   ├── Example.java                # 使用示例
│   └── TestApp.java                # 測試啟動器
├── pom.xml                         # Maven 配置
├── README.md                       # 詳細文檔
└── QUICK_START.md                  # 本文件
```

## 更多資訊

詳細資訊請查看 [README.md](README.md)
