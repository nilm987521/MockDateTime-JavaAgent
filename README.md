# Mock DateTime Agent

一個輕量級的 Java Agent，用於在系統整合測試中模擬時間。透過字節碼轉換技術，可以模擬 `Date`、`LocalDateTime`、`LocalDate`、`LocalTime` 以及 `System.currentTimeMillis()` 等時間 API，讓測試能夠在固定或流動的時間點執行，無需修改原有程式碼。

## 功能特性

- ✅ 支援 `LocalDateTime.now()` 模擬
- ✅ 支援 `LocalDate.now()` 模擬
- ✅ 支援 `LocalTime.now()` 模擬
- ✅ 支援 `System.currentTimeMillis()` 模擬
- ✅ 支援 `Clock.millis()` 和 `Clock.instant()` 模擬
- ✅ 時間精準度到秒
- ✅ 支援環境變數設定，靈活方便
- ✅ 支援固定時間和流動時間兩種模式
- ✅ 不需要修改原有程式碼

## 快速開始

### 1. 構建專案

```bash
mvn clean package
```

構建完成後，會在 `target` 目錄下生成 `mock-datetime-agent-1.0.0.jar`。

### 2. 基本使用

設定 `MOCK_DATETIME` 環境變數來指定模擬的時間，然後在啟動 Java 應用程式時加上 `-javaagent` 參數：

```bash
# 設定模擬時間
export MOCK_DATETIME=2024-12-25T15:30:45

# 啟動應用程式
java -javaagent:path/to/mock-datetime-agent-1.0.0.jar \
     -jar your-application.jar
```

**提示**：如果不設定環境變數，Agent 會載入但使用真實系統時間，不會進行模擬。

### 3. 時間格式

時間格式使用 ISO-8601 標準格式：`yyyy-MM-ddTHH:mm:ss`

範例：
- `2024-01-01T10:30:00` - 2024年1月1日 10:30:00
- `2024-12-25T15:30:45` - 2024年12月25日 15:30:45
- `2023-06-15T08:00:00` - 2023年6月15日 08:00:00

## 使用範例

### 範例 1：執行本專案的測試程式

```bash
# 構建 agent
mvn clean package

# 編譯範例程式
javac -d target/test-classes src/test/java/com/mockdatetime/agent/Example.java

# 使用模擬時間執行
export MOCK_DATETIME=2024-12-25T15:30:45
java -javaagent:target/mock-datetime-agent-1.0.0.jar \
     -cp target/test-classes \
     com.mockdatetime.agent.Example
```

### 範例 2：在 Spring Boot 應用程式中使用

```bash
export MOCK_DATETIME=2024-01-01T09:00:00
java -javaagent:mock-datetime-agent-1.0.0.jar \
     -jar your-spring-boot-app.jar
```

### 範例 3：整合到 Maven 測試

在 `pom.xml` 的 `maven-surefire-plugin` 中加入設定：

```xml
<build>
    <plugins>
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-surefire-plugin</artifactId>
            <version>3.0.0-M5</version>
            <configuration>
                <!-- 設定 Java Agent -->
                <argLine>
                    -javaagent:${project.basedir}/lib/mock-datetime-agent-1.0.0.jar
                </argLine>
                <!-- 設定環境變數 -->
                <environmentVariables>
                    <MOCK_DATETIME>2024-01-01T10:00:00</MOCK_DATETIME>
                    <!-- 可選：啟用流動時間模式 -->
                    <!-- <MOCK_DATETIME_FLOWING>true</MOCK_DATETIME_FLOWING> -->
                </environmentVariables>
            </configuration>
        </plugin>
    </plugins>
</build>
```

執行測試：`mvn test`

### 範例 4：整合到 Gradle 測試

在 `build.gradle` 中加入設定：

```gradle
test {
    // 設定 Java Agent
    jvmArgs "-javaagent:${projectDir}/lib/mock-datetime-agent-1.0.0.jar"

    // 設定環境變數
    environment 'MOCK_DATETIME', '2024-01-01T10:00:00'
    // environment 'MOCK_DATETIME_FLOWING', 'true'  // 可選：流動時間模式
}
```

執行測試：`./gradlew test`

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
        Date orderDate = new Date();                      // ✅ 會被模擬

        System.out.println("Order Date: " + orderDate);
        System.out.println("Process Time: " + processTime);
        System.out.println("Delivery Date: " + deliveryDate);

        // 所有時間都會是 2024-12-25T15:30:45
    }
}
```

## 工作原理

MockDateTime Agent 基於 **Java Instrumentation API** 和 **ASM 字節碼框架**實現：

### 運作流程

1. **Agent 載入**: JVM 啟動時載入 Agent，獲得修改類字節碼的能力
2. **字節碼轉換**: 當類被載入時，攔截並修改時間相關的方法調用
3. **調用替換**: 將原始的系統時間調用替換為自訂的模擬時間實現

### 被攔截和替換的方法

| 原始方法 | 替換為 |
|---------|--------|
| `LocalDateTime.now()` | `MockTimeConfig.getMockedLocalDateTime()` |
| `LocalDate.now()` | `MockTimeConfig.getMockedLocalDate()` |
| `LocalTime.now()` | `MockTimeConfig.getMockedLocalTime()` |
| `System.currentTimeMillis()` | `MockTimeConfig.getMockedCurrentTimeMillis()` |
| `Clock.millis()` | `MockTimeConfig.getMockedCurrentTimeMillis()` |
| `Clock.instant()` | `MockTimeConfig.getMockedInstant()` |

## 注意事項

1. **方法攔截範圍**: 目前只模擬無參數的 `now()` 方法（如 `LocalDateTime.now()`），帶時區參數的版本（如 `LocalDateTime.now(ZoneId)`）不會被攔截
2. **線程安全**: 在固定時間模式下，模擬時間是不變的，所有線程都會看到相同的時間
3. **性能影響**: 字節碼轉換會有輕微的啟動和運行時開銷，但對測試環境來說影響可忽略不計
4. **JVM 內部不受影響**: 只攔截應用程式碼的時間調用，JVM 內部的時間機制（如 GC、JIT）不受影響

## 系統需求

- Java 8 或更高版本
- Maven 3.6 或更高版本（用於構建）

## 免責聲明

**⚠️ 重要提醒**

1. **僅供測試使用**: 本工具專為測試環境設計，**不應在生產環境中使用**。在生產環境中使用可能導致不可預期的行為和嚴重問題。

2. **使用風險**: 使用者需自行承擔使用本工具的所有風險。作者不對因使用本工具而導致的任何直接或間接損失、數據損壞、系統故障或其他問題負責。

3. **無保證**: 本工具按「現況」提供，不提供任何明示或暗示的保證，包括但不限於適銷性、特定用途適用性及不侵權的保證。

4. **自行測試**: 在使用本工具前，請務必在安全的測試環境中進行充分測試，確保符合您的需求並了解其行為。

5. **時間敏感系統**: 對於時間敏感的關鍵系統（如金融交易、醫療系統、安全系統等），請格外謹慎，確保在隔離的測試環境中使用。

6. 此專案為 Viber Coding(Claude Code) 產物。

## 授權

MIT License

## 疑難排解

### Agent 沒有生效？

請依序檢查以下項目：

1. **確認 `-javaagent` 參數位置正確**（必須在 `-jar` 之前）
2. **確認 JAR 檔案路徑正確**
3. **確認環境變數已正確設定**

正確的使用方式：

```bash
# 方式 1: 先設定環境變數
export MOCK_DATETIME=2024-01-01T10:00:00
java -javaagent:mock-datetime-agent-1.0.0.jar -jar your-app.jar

# 方式 2: 同一行設定
MOCK_DATETIME=2024-01-01T10:00:00 \
  java -javaagent:mock-datetime-agent-1.0.0.jar -jar your-app.jar
```

### 時間格式錯誤

確保時間格式正確：
- ✅ 正確：`2024-01-01T10:30:00`
- ❌ 錯誤：`2024/01/01 10:30:00`
- ❌ 錯誤：`2024-01-01 10:30:00`

### 查看啟動日誌

Agent 成功載入時會在控制台輸出以下日誌：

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

**排查建議**：如果沒有看到上述日誌，表示 Agent 未正確載入，請檢查 `-javaagent` 參數和 JAR 路徑。

## 進階使用

### 時間模式

Agent 支援兩種時間模式，可以根據測試需求選擇：

#### 1. 固定時間模式（預設）

時間會**固定**在指定的時刻，不會流動。適合需要確保時間一致性的測試場景。

```bash
export MOCK_DATETIME=2024-01-01T10:00:00
java -javaagent:mock-datetime-agent-1.0.0.jar -jar your-app.jar

# 無論執行多久，所有時間調用都返回 2024-01-01T10:00:00
```

#### 2. 流動時間模式

時間會從指定的時刻開始**正常流動**，適合需要測試時間流逝的場景（如超時、過期等）。

```bash
export MOCK_DATETIME=2024-01-01T10:00:00
export MOCK_DATETIME_FLOWING=true
java -javaagent:mock-datetime-agent-1.0.0.jar -jar your-app.jar

# 時間從 2024-01-01T10:00:00 開始，隨著真實時間流逝
```

### 不啟用模擬（使用真實系統時間）

如果沒有設定 `MOCK_DATETIME` 環境變數，Agent 會載入但不會模擬時間，應用程式將使用真實的系統時間：

```bash
# 不設定環境變數，使用真實時間
java -javaagent:mock-datetime-agent-1.0.0.jar -jar your-app.jar
```

這樣可以用同一個啟動命令，只需要通過環境變數的有無來控制是否啟用模擬，方便在不同環境間切換。

### 在 IDE 中使用

#### IntelliJ IDEA 或 Eclipse

在 Run Configuration 的 VM options 中添加：

```
-javaagent:/path/to/mock-datetime-agent-1.0.0.jar
```

並在 Environment variables 中設定：

```
MOCK_DATETIME=2024-01-01T10:00:00
```

### 在 Docker 容器中使用

#### 方式 1: 使用環境變數和掛載

```bash
docker run \
  -e MOCK_DATETIME=2024-01-01T10:00:00 \
  -e MOCK_DATETIME_FLOWING=true \
  -v /path/to/mock-datetime-agent-1.0.0.jar:/app/agent.jar \
  your-image \
  java -javaagent:/app/agent.jar -jar /app/your-app.jar
```

#### 方式 2: 在 Dockerfile 中設定

```dockerfile
FROM openjdk:11-jre-slim

# 複製 Agent JAR
COPY mock-datetime-agent-1.0.0.jar /app/agent.jar
COPY your-app.jar /app/app.jar

# 設定環境變數（可在運行時覆蓋）
ENV MOCK_DATETIME=2024-01-01T10:00:00

# 使用 Agent 啟動應用
ENTRYPOINT ["java", "-javaagent:/app/agent.jar", "-jar", "/app/app.jar"]
```

## 貢獻

歡迎提交 Issue 和 Pull Request！
