# 變更日誌

## [1.0.2] - 2025-12-26

### 破壞性變更

#### 移除 System Properties 支援 ⚠️

**變更原因**：簡化配置方式，統一使用環境變數。

**移除的功能**：
- 不再支援 `-Dmock.datetime` 系統屬性
- 不再支援 `-Dmock.datetime.flowing` 系統屬性

**新的使用方式**：
```bash
# 舊方式（不再支援）
java -javaagent:mock-datetime-agent-1.0.0.jar \
     -Dmock.datetime=2024-01-01T10:00:00 \
     -jar your-app.jar

# 新方式（唯一支援的方式）
export MOCK_DATETIME=2024-01-01T10:00:00
java -javaagent:mock-datetime-agent-1.0.0.jar \
     -jar your-app.jar
```

**升級指南**：
1. 將所有使用 `-Dmock.datetime` 的地方改為環境變數 `MOCK_DATETIME`
2. 將所有使用 `-Dmock.datetime.flowing` 的地方改為環境變數 `MOCK_DATETIME_FLOWING`
3. Maven/Gradle 配置需更新為使用 `environmentVariables` 或 `environment`

**優勢**：
- ✅ 更適合容器化環境（Docker, Kubernetes）
- ✅ 配置更簡單直觀
- ✅ 符合 12-factor app 原則
- ✅ 減少命令行參數複雜度

## [1.0.1] - 2025-12-26

### 新功能

#### 支援環境變數配置 🎉

**功能**：新增環境變數支援，提供更靈活的配置方式。

**配置優先順序**：
1. 環境變數 `MOCK_DATETIME` (最高優先級)
2. 系統屬性 `-Dmock.datetime`
3. 如果都未設定，使用真實系統時間（不模擬）

**環境變數**：
- `MOCK_DATETIME` - 設定模擬時間，格式：`yyyy-MM-ddTHH:mm:ss`
- `MOCK_DATETIME_FLOWING` - 設定流動時間模式，值：`true` 或 `false`

**使用範例**：
```bash
# 使用環境變數（推薦用於容器環境）
export MOCK_DATETIME=2024-12-25T15:30:45
export MOCK_DATETIME_FLOWING=true
java -javaagent:mock-datetime-agent-1.0.0.jar -jar your-app.jar

# 使用系統屬性（傳統方式）
java -javaagent:mock-datetime-agent-1.0.0.jar \
     -Dmock.datetime=2024-12-25T15:30:45 \
     -Dmock.datetime.flowing=true \
     -jar your-app.jar

# 不設定任何配置 - 使用真實系統時間
java -javaagent:mock-datetime-agent-1.0.0.jar -jar your-app.jar
```

**Docker 環境優勢**：
```bash
docker run -e MOCK_DATETIME=2024-01-01T10:00:00 \
           -e MOCK_DATETIME_FLOWING=true \
           your-image
```

### 重要修復

#### 修復了無模擬配置時的 StackOverflowError 問題 🔧

**問題**：當不設定模擬時間時（使用真實系統時間），出現無限遞迴錯誤：
```
java.lang.StackOverflowError
    at java.time.Instant.now(Instant.java:273)
    at com.mockdatetime.agent.MockTimeConfig.getMockedInstant(MockTimeConfig.java:155)
```

**根本原因**：
- 當 mock 未啟用時，`getMockedInstant()` 調用 `Instant.now()` 獲取真實時間
- 但 `Instant.now()` 被我們的 agent 攔截，重定向回 `getMockedInstant()`
- 導致無限遞迴循環

**解決方案**：
- 使用反射調用 `System.currentTimeMillis()` 的原生實現
- 繞過字節碼攔截，直接獲取真實系統時間
- 使用 `Instant.ofEpochMilli()` 構造 Instant 對象

**修改內容**：
```java
private static long getNativeCurrentTimeMillis() {
    try {
        java.lang.reflect.Method method = System.class.getDeclaredMethod("currentTimeMillis");
        method.setAccessible(true);
        return (Long) method.invoke(null);
    } catch (Exception e) {
        return 0L;
    }
}
```

### 改進

- 日誌訊息現在會顯示配置來源（環境變數或系統屬性）
- 更好的錯誤處理和回退機制
- 完善的文檔和使用範例

## [1.0.0] - 2025-12-23

### 重要修復

#### 修復了 NoClassDefFoundError 問題 🔧

**問題**：在單元測試環境中運行時出現：
```
Exception in thread "main" java.lang.NoClassDefFoundError: com/mockdatetime/agent/MockTimeConfig
    at java.util.Date.<init>(Date.java:165)
```

**根本原因分析**：
1. 我們的轉換器無意中轉換了 `java.util.Date` 類
2. `Date()` 構造函數內部調用 `System.currentTimeMillis()`
3. 轉換後的 Date 類依賴 `MockTimeConfig`，但在某些 classloader 環境下找不到

**解決方案**：
- 明確跳過 `java/util/*` 包下的所有類
- 保留 `java/time/*` 包的轉換（Clock, Instant 等）- 這些對 LocalDateTime.now() 是必需的
- 確保不轉換可能引起 classloader 問題的 JDK 核心類

**修改內容**：
```java
// 新增：跳過 java/util/* 避免轉換 Date 類
if (className.startsWith("java/util/")) {
    return null;
}
```

### 重要變更

#### new Date() 的行為說明

**事實**：`new Date()` 確實可以被間接模擬（因為它內部調用 `System.currentTimeMillis()`），但這會導致穩定性問題。

**技術細節**:
- 攔截構造函數需要修改複雜的字節碼序列：`NEW` → `DUP` → `INVOKESPECIAL <init>`
- 簡單的 POP 操作無法正確處理堆棧上的未初始化對象引用
- 會導致 JVM 驗證器錯誤和運行時崩潰

**解決方案**:
使用 `new Date(System.currentTimeMillis())` 代替 `new Date()`，因為 `System.currentTimeMillis()` 會被正確攔截。

```java
// ❌ 不支持
Date date = new Date();

// ✅ 支持
Date date = new Date(System.currentTimeMillis());
```

### 支援的功能

✅ **完全支援**:
- `LocalDateTime.now()` - Java 8+ 日期時間 API
- `LocalDate.now()` - 日期
- `LocalTime.now()` - 時間
- `System.currentTimeMillis()` - 毫秒時間戳
- `Clock.millis()` - Clock API
- `Clock.instant()` - Instant API
- `new Date(System.currentTimeMillis())` - 使用模擬時間戳創建 Date

❌ **不支援**:
- `new Date()` - 無參數構造函數（JVM 限制）
- `new Date(long millis)` 如果 millis 不是來自 `System.currentTimeMillis()`

### 建議

對於新代碼，推薦使用 Java 8+ 的 `java.time` API：
- 更現代、更安全
- 完全被 Agent 支援
- 不可變對象，線程安全

```java
// 推薦
LocalDateTime now = LocalDateTime.now();
LocalDate today = LocalDate.now();

// 不推薦但支援
Date date = new Date(System.currentTimeMillis());
```

### 已知問題

1. 帶參數的 `now()` 方法不被攔截（如 `LocalDateTime.now(ZoneId)`）
2. `Instant.now()` 目前不被直接攔截，但可以通過 `Clock.instant()` 間接支援

### 測試環境

- Java 8 (OpenJDK 1.8.0_462)
- macOS 15.1 (Darwin 25.1.0)
- 測試框架: Spring Boot 2.5.12, Log4j2
