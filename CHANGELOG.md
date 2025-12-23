# 變更日誌

## [1.0.0] - 2025-12-23

### 重要變更

#### 移除 new Date() 的直接攔截

**原因**: 嘗試攔截 `new Date()` 構造函數會導致 JVM 崩潰（SIGSEGV）。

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
