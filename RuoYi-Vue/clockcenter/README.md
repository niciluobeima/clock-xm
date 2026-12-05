# ClockCenter 智能时钟信息发布平台 — Java 移植模块

本模块将原 `.NET 8` 版 **ClockCenter**（`E:/ClockCenter`，已迁移至 `E:/Clock_xm/ClockCenter`）完整移植为 **Java + Spring Boot**，并作为 `RuoYi-Vue`（若依）的一个业务模块运行。

## 一、技术栈对照

| 项 | .NET 原版 | Java 移植版 |
|----|-----------|-------------|
| 框架 | ASP.NET Core 8 Web API | Spring Boot 4.1.0（RuoYi-Vue 3.9.2，Java 17） |
| 数据访问 | EF Core 8 | MyBatis + MyBatis XML |
| 数据库 | SQL Server | MySQL（`clockcenter` 库） |
| 鉴权 | AppKey+AppSecret → HMAC-SHA256 Token | 相同（无状态 HMAC Token） |
| 后台任务 | BackgroundService | `@Scheduled` 定时任务 |
| 前端 | 原生 HTML/JS（wwwroot） | Vue 3 + Element Plus（`E:/Clock_xm/fronted/src/views/clockcenter`） |

## 二、目录结构

```
clockcenter/
├── pom.xml                                    # Maven 模块定义
├── sql/clockcenter.sql                        # MySQL 建库 + 种子数据脚本
└── src/main/
    ├── java/com/ruoyi/clock/
    │   ├── common/                            # ErrorCode / ApiResult / SecretHasher / DeviceIdGenerator / MqttSpec / CommandStatus / CommandAction
    │   ├── domain/                            # 10 张表实体
    │   ├── domain/dto/ClockDto.java           # 全部 DTO（请求/响应）
    │   ├── mapper/                            # 10 个 MyBatis Mapper 接口
    │   ├── service/                           # Auth / Device / Template / Command / SysLog
    │   ├── controller/                        # 13 个 REST 控制器（/api/**）
    │   └── config/                            # 鉴权过滤器 / 定时任务 / 种子数据 / Web 配置
    └── resources/mapper/clock/*Mapper.xml     # 10 个 Mapper XML
```

## 三、接口契约（与 .NET 版完全一致）

所有接口路径、请求/响应字段、错误码（`0` 成功，`1xxxx~5xxxx` 分段错误码）均与 .NET 版保持一致，**已有设备/集成方无需改动**。

- 鉴权：`POST /api/auth/token`（AppKey+AppSecret 换 Token）→ 后续请求带 `Authorization: Bearer {token}`
- 设备直连（不走 Token）：`POST /api/device/{id}/heartbeat`、`GET /api/command/poll`、`POST /api/command/{id}/ack`，用 Header `X-Device-Id` / `X-Device-Secret`
- 其余 10 张表 CRUD、广播、场景、固件升级、日志、凭证、授时/天气等见 `README.md`（原版）接口一览

## 四、部署步骤

1. **建库**：执行 `sql/clockcenter.sql`（MySQL）。
2. **配置**：`ruoyi-admin/src/main/resources/application.yml` 中 `clock` 节点可改：
   - `clock.auth.token-signing-key`：Token 签名密钥（生产务必修改）
   - `clock.device.offline-threshold-seconds`：设备离线阈值（默认 30 秒）
   - `clock.upload-dir`：素材上传目录
3. **启动**：`ruoyi-admin` 模块（端口 8080），首次启动自动写入种子凭证（`admin / 123456`）与示例模板。
4. **前端**：`E:/Clock_xm/fronted` 启动 Vite，访问 `/clock/login` 登录，进入 `/clock/dashboard`。

## 五、关键实现说明

- **HMAC Token**：`{base64url(payload)}.{base64url(signature)}`，payload 含 `appKey / exp / nonce`，无状态签名（`AuthService`）。
- **鉴权过滤器**：`ClockAuthFilter`（`OncePerRequestFilter`）对所有 `/api/**` 生效，仅放行 4 个匿名/设备直连接口；`SecurityConfig` 已对 `/api/**`、`/uploads/**` 放行。
- **定时任务**：`ClockTask` 每 30 秒扫描命令超时（`pending/delivered → timeout`）与设备心跳超时（置离线 + 生成告警）。
- **种子数据**：`ClockInitializer`（`ApplicationRunner`）首次启动写入管理员凭证 + 5 个示例模板。
- **MyBatis 驼峰映射**：已在 `mybatis-config.xml` 开启 `mapUnderscoreToCamelCase`（表字段 snake_case ↔ 实体 camelCase 自动映射）。
