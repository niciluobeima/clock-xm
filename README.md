# Clock 时钟设备管理平台

基于 **RuoYi-Vue 3.9.2** 二次开发的时钟/设备管理平台：后端在若依脚手架基础上增加了自研业务模块
`clockcenter`（设备接入、指令下发、MQTT 通讯），前端为若依标准 Vue 工程改造。

## 一、组成

| 模块 | 技术栈 | 说明 |
|---|---|---|
| `RuoYi-Vue/` | Java 17 · Spring Boot 4.1.0 · MyBatis · MySQL | 后端。`ruoyi-admin` 为启动模块 |
| `RuoYi-Vue/clockcenter/` | Spring Boot | **自研业务模块**：设备管理、指令动作、MQTT 规格定义 |
| `fronted/` | Vue 3 · Vite · Element Plus | 管理端前端（`npm run dev` 开发，`build:prod` 打包） |
| `tools/` | Python | `license_tool.py` + PyInstaller spec，授权码生成工具 |
| `firmware/TandR-lcd-box/` | Keil C51（8051） | 设备端固件：温湿度采集、时钟、Modbus/JSON 上报、数码管与点阵显示 |
| `deploy/` | SQL | `ry-vue_20260901.sql`，数据库结构与基础数据导出 |
| `device-app/` | — | 仅含 IDE 配置，暂空 |

## 二、环境要求

- JDK 17、Maven 3.8+
- MySQL 8.0+（库名 `ry-vue`，字符集 utf8mb4）
- Node.js 16+（前端）
- MQTT Broker（默认 `127.0.0.1:1883`，设备接入用；不接设备可暂不启动）
- Redis（若依默认启用，`127.0.0.1:6379`）

## 三、快速开始

**1. 建库**

```bash
mysql -uroot -p -e "CREATE DATABASE \`ry-vue\` DEFAULT CHARACTER SET utf8mb4;"
mysql -uroot -p ry-vue < deploy/ry-vue_20260901.sql
```

**2. 改配置**

`RuoYi-Vue/ruoyi-admin/src/main/resources/application-druid.yml` —— 数据库地址与账号：

```yaml
url: jdbc:mysql://localhost:3306/ry-vue?...
username: root
password: 123456          # 本地默认值，部署前必须改
```

`RuoYi-Vue/ruoyi-admin/src/main/resources/application.yml` —— Redis、MQTT、JWT：

- `spring.redis.host / port / password`
- `mqtt.broker-host / broker-port`（第 154 行附近）
- `token.secret`、`clock.token-signing-key` —— **当前是开发默认值，上线前务必换成随机长串**

**3. 启动后端**

```bash
cd RuoYi-Vue
mvn -DskipTests clean package
java -jar ruoyi-admin/target/ruoyi-admin.jar
# 默认 http://localhost:8080
```

**4. 启动前端**

```bash
cd fronted
npm install
npm run dev
```

## 四、与上游 RuoYi-Vue 的关系

- 基线：`https://gitee.com/y_project/RuoYi-Vue.git`，分支 `master`，基线提交 `a6ea55ec`（v3.9.2）。
- 相对上游的改动：新增 `clockcenter` 模块；移除公告（`SysNotice`）相关的实体、Mapper、Service 与控制器；
  调整 `SecurityConfig`、`GlobalExceptionHandler`、`SysUser`、`mybatis-config.xml` 及各 `pom.xml`。
- 上游的完整 Git 历史未纳入本仓库；需要对比上游时重新 clone 上述地址即可。

## 五、设备端固件（`firmware/TandR-lcd-box/`）

液晶温湿度采集盒的下位机工程，原目录 `调屏和项目\液晶app温湿度采集盒\dev_V1.0`。

| 项 | 说明 |
|---|---|
| 工程文件 | `TandR.uvproj`（Keil uVision C51），`TandR.uvopt` 为工程选项 |
| 芯片 | STC12C5A60S2，24 MHz（Keil 工程 Device 仍沿用 AT89C51 模板，以实际芯片为准） |
| 感知 | DS18B20 温度、DHT21 温湿度、清源卡 / 水分（`QY.c`、`Moisture content.c`） |
| 时钟 | DS1302（`DS1302.c`） |
| 显示 | 数码管（`SMG.c`）、3.75 点阵（`Led3.75.c`）、点阵驱动（`Dot_matrix_display.c`） |
| 通讯 | `Modbus.c` / `ModbusRTU.c` 从站应答，`json.c` 组包，`IR.c` 红外 |
| 按键 | `Key_Scan.c` |
| 编译 | 用 Keil 打开 `TandR.uvproj` 直接 Build；产物 `TandR.hex` |
| 文档 | `说明书/说明书.doc` |

> 编译产物（`.obj` `.lst` `.M51` `.plg` `.uvgui.*` 等）已由 `.gitignore` 排除。
> `Header File/json.h` 里有硬编码的 `SENSOR_SECRET`（上报签名用），私有用可，**若要公开仓库需先剥离**。

## 六、不纳入版本库的内容

`.gitignore` 已排除，克隆后需自行生成：

| 内容 | 生成方式 |
|---|---|
| `fronted/node_modules/` | `npm install` |
| `fronted/dist/` | `npm run build:prod` |
| `RuoYi-Vue/**/target/` | `mvn package` |
| `tools/build/`、`tools/dist/`、`*.pkg` | PyInstaller 打包产物 |
| `license.key`、`*.key` | 授权文件，按需向负责人索取 |
| 各类 `.log`、`.idea/`、`.workbuddy/` | 运行/IDE 产生 |
