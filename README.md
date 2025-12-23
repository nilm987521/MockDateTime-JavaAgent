# Mock DateTime Agent

這是一個用於系統整合測試的 Java Agent，可以模擬 `Date`、`LocalDateTime`、`LocalDate`、`LocalTime` 以及 `System.currentTimeMillis()` 的時間，讓測試能夠在固定的時間點執行。

## 功能特性

- ✅ 支援 `LocalDateTime.now()` 模擬
- ✅ 支援 `LocalDate.now()` 模擬
- ✅ 支援 `LocalTime.now()` 模擬
- ✅ 支援 `System.currentTimeMillis()` 模擬
- ✅ 支援 `Clock.millis()` 和 `Clock.instant()` 模擬
- ✅ 時間精準度到秒
- ✅ 使用 System Property 設定，簡單方便
- ✅ 不需要修改原有程式碼
- ⚠️ **重要限制**: `new Date()` 無法直接模擬（JVM 技術限制），請使用 `new Date(System.currentTimeMillis())` 代替

## 快速開始

### 1. 構建專案

```bash
mvn clean package
```

構建完成後，會在 `target` 目錄下生成 `mock-datetime-agent-1.0.0.jar`。

### 2. 使用方式

在啟動 Java 應用程式時，加上 `-javaagent` 參數和 `-Dmock.datetime` 系統屬性：

```bash
java -javaagent:path/to/mock-datetime-agent-1.0.0.jar \
     -Dmock.datetime=2024-12-25T15:30:45 \
     -jar your-application.jar
```

### 3. 時間格式

時間格式使用 ISO-8601 標準格式：`yyyy-MM-ddTHH:mm:ss`

範例：
- `2024-01-01T10:30:00` - 2024年1月1日 10:30:00
- `2024-12-25T15:30:45` - 2024年12月25日 15:30:45
- `2023-06-15T08:00:00` - 2023年6月15日 08:00:00

## 重要說明：Date 類的使用

由於 JVM 字節碼的技術限制，**`new Date()` 無法被攔截**。嘗試攔截會導致 JVM 崩潰。

### 正確的用法

```java
// ❌ 錯誤：無法模擬
Date date = new Date();

// ✅ 正確：使用 currentTimeMillis
Date date = new Date(System.currentTimeMillis());

// ✅ 更好：使用 LocalDateTime
LocalDateTime dateTime = LocalDateTime.now();
```

### 為什麼不能攔截 new Date()？

攔截構造函數需要修改複雜的字節碼序列（NEW, DUP, INVOKESPECIAL），這會導致：
- 未初始化對象引用殘留在堆棧上
- JVM 驗證器錯誤
- 運行時 SIGSEGV 崩潰

因此，我們選擇了更安全的方法：只攔截靜態方法和已初始化對象的方法調用。

## 使用範例

### 範例 1：執行測試應用程式

```bash
# 構建 agent
mvn clean package

# 編譯範例程式
javac -d target/test-classes src/test/java/com/mockdatetime/agent/Example.java

# 使用模擬時間執行
java -javaagent:target/mock-datetime-agent-1.0.0.jar \
     -Dmock.datetime=2024-12-25T15:30:45 \
     -cp target/test-classes \
     com.mockdatetime.agent.Example
```

### 範例 2：在 Spring Boot 應用程式中使用

```bash
java -javaagent:mock-datetime-agent-1.0.0.jar \
     -Dmock.datetime=2024-01-01T09:00:00 \
     -jar your-spring-boot-app.jar
```

### 範例 3：在 Maven 測試中使用

在 `pom.xml` 中配置：

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-surefire-plugin</artifactId>
    <version>3.0.0-M5</version>
    <configuration>
        <argLine>
            -javaagent:${project.basedir}/lib/mock-datetime-agent-1.0.0.jar
            -Dmock.datetime=2024-01-01T10:00:00
        </argLine>
    </configuration>
</plugin>
```

### 範例 4：在 Gradle 測試中使用

在 `build.gradle` 中配置：

```gradle
test {
    jvmArgs "-javaagent:${projectDir}/lib/mock-datetime-agent-1.0.0.jar"
    systemProperty 'mock.datetime', '2024-01-01T10:00:00'
}
```

## 測試程式碼範例

```java
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.Date;

public class MyService {

    public void processOrder() {
        // 這些調用都會返回模擬的時間
        LocalDateTime processTime = LocalDateTime.now();  // ✅ 會被模擬
        LocalDate deliveryDate = LocalDate.now();         // ✅ 會被模擬

        // Date 的正確用法
        Date orderDate = new Date(System.currentTimeMillis());  // ✅ 會被模擬
        // Date orderDate = new Date();  // ❌ 不會被模擬

        System.out.println("Order Date: " + orderDate);
        System.out.println("Process Time: " + processTime);
        System.out.println("Delivery Date: " + deliveryDate);

        // 所有時間都會是 2024-12-25T15:30:45
    }
}
```

## 工作原理

MockDateTime Agent 使用 Java Instrumentation API 和 ASM 字節碼操作框架：

1. **Java Agent**: 在 JVM 啟動時載入，獲得修改類的能力
2. **字節碼轉換**: 攔截時間相關的方法調用
3. **替換實現**: 將原始的時間調用替換為返回配置的模擬時間

被攔截的方法：
- `LocalDateTime.now()` → `MockTimeConfig.getMockedLocalDateTime()`
- `LocalDate.now()` → `MockTimeConfig.getMockedLocalDate()`
- `LocalTime.now()` → `MockTimeConfig.getMockedLocalTime()`
- `System.currentTimeMillis()` → `MockTimeConfig.getMockedCurrentTimeMillis()`
- `Clock.millis()` → `MockTimeConfig.getMockedCurrentTimeMillis()`
- `Clock.instant()` → `MockTimeConfig.getMockedInstant()`

**注意**: `new Date()` 不被攔截。請使用 `new Date(System.currentTimeMillis())` 代替。

## 注意事項

1. **new Date() 限制**: `new Date()` 無法被攔截（JVM 技術限制）。請使用 `new Date(System.currentTimeMillis())` 代替
2. **不模擬其他重載方法**: 目前只模擬無參數的 `now()` 方法，帶 `ZoneId` 參數的版本不會被攔截
3. **線程安全**: 模擬時間是固定的，所有線程都會看到相同的時間
4. **性能影響**: 字節碼轉換會有輕微的性能開銷，但對測試環境影響可忽略
5. **不影響真實時間**: 只攔截應用程式碼，JVM 內部時間不受影響

## 系統需求

- Java 8 或更高版本
- Maven 3.6 或更高版本（用於構建）

## 授權

MIT License

## 疑難排解

### Agent 沒有生效

檢查是否正確設定了 `-javaagent` 和 `-Dmock.datetime` 參數：

```bash
# 正確的順序
java -javaagent:mock-datetime-agent-1.0.0.jar \
     -Dmock.datetime=2024-01-01T10:00:00 \
     -jar your-app.jar

# 錯誤：System property 要在 -jar 之前
java -jar your-app.jar -Dmock.datetime=2024-01-01T10:00:00
```

### 時間格式錯誤

確保時間格式正確：
- ✅ 正確：`2024-01-01T10:30:00`
- ❌ 錯誤：`2024/01/01 10:30:00`
- ❌ 錯誤：`2024-01-01 10:30:00`

### 查看日誌

Agent 啟動時會輸出日誌：

```
========================================
MockDateTime Agent Starting...
========================================
[MockDateTime] Initialized with mocked time: 2024-12-25T15:30:45
[MockDateTime] Agent successfully installed
[MockDateTime] Will intercept:
[MockDateTime]   - new Date()
[MockDateTime]   - LocalDateTime.now()
[MockDateTime]   - LocalDate.now()
[MockDateTime]   - LocalTime.now()
[MockDateTime]   - System.currentTimeMillis()
========================================
```

如果沒有看到這些日誌，說明 Agent 沒有正確載入。

## 進階使用

### 不啟用模擬

如果不設定 `-Dmock.datetime` 參數，Agent 會載入但不會模擬時間：

```bash
java -javaagent:mock-datetime-agent-1.0.0.jar -jar your-app.jar
```

這樣可以用同一個命令，通過是否設定參數來控制是否啟用模擬。

### 在 IDE 中使用

在 IntelliJ IDEA 或 Eclipse 中，可以在 Run Configuration 的 VM options 中添加：

```
-javaagent:/path/to/mock-datetime-agent-1.0.0.jar
-Dmock.datetime=2024-01-01T10:00:00
```

## 貢獻

歡迎提交 Issue 和 Pull Request！
