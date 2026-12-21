# Sudee - 速递

Sudee（速递）是一个同城即时配送平台 MVP：寄件人发布配送需求并完成模拟支付，骑手在订单大厅抢单、取件、送达，寄件人确认签收后订单完成；管理员负责账号启停、骑手审核、订单治理与平台统计。

项目包含 Vue 3 前端与 Spring Boot 后端，按 [接口契约](docs/spec/api-contract.yaml) 并行开发，支持 Mock 演示与真实后端联调两种模式。

## 技术栈

| 端 | 技术 |
|---|---|
| 后端 | Java 21、Spring Boot 4.2.1、Maven、Spring Web MVC、Spring Data JPA（Hibernate 7）、MySQL 8、Spring Security + JWT（jjwt）、Bean Validation |
| 前端 | Vue 3、Vite、Pinia、Vue Router、axios、Mock.js |
| 测试 | 后端 JUnit 6（Jupiter）/ Mockito / MockMvc / H2；前端 `node --test` |
| 数据库 | MySQL 8，`utf8mb4`，时区 Asia/Shanghai |

## 目录结构

```text
Sudee/
├─ backend/                     Spring Boot 后端
│  ├─ src/main/java/com/sudee/backend/
│  │  ├─ auth/                  注册、登录、当前用户
│  │  ├─ user/                  账号实体与用户响应
│  │  ├─ district/              区域
│  │  ├─ order/                 计价、订单、订单状态机
│  │  ├─ rider/                 订单大厅、抢单、配送、收益
│  │  ├─ admin/                 管理端接口与统计
│  │  ├─ security/              JWT 过滤器、认证入口与 401/403 响应
│  │  ├─ common/                统一响应、错误码、全局异常处理
│  │  └─ config/                Spring Security 与配置属性
│  └─ src/test/java/            后端测试
├─ frontend/                    Vue 3 + Vite 前端
│  ├─ src/api/                  接口请求模块
│  ├─ src/views/                寄件人 / 骑手 / 管理员页面
│  ├─ src/mock/                 Mock.js 内存 Mock
│  └─ tests/                    前端测试
├─ sql/
│  ├─ 01_schema.sql             建库、应用账号、建表
│  └─ 02_seed.sql               预置区域与演示账号
├─ script/                      本地启动辅助脚本
├─ docs/spec/                   产品规范、数据模型、接口契约、开发计划
├─ docs/adr/                    架构决策记录
├─ GLOSSARY.md                  领域术语
└─ README.md
```

## 数据库初始化

前置条件：本机已安装并启动 MySQL 8（默认 `127.0.0.1:3306`）。

使用 MySQL **管理员账号**在仓库根目录依次执行两个脚本（脚本可重复执行）：

```bash
mysql -u root -p --default-character-set=utf8mb4 < sql/01_schema.sql
mysql -u root -p --default-character-set=utf8mb4 < sql/02_seed.sql
```

Windows 的 cmd / Git Bash 可直接执行上述命令；PowerShell 不支持 `<` 重定向，可在 cmd、Git Bash 中执行，或用 MySQL Workbench 等客户端运行 SQL 文件，也可以使用：

```bash
mysql -u root -p --default-character-set=utf8mb4 -e "source sql/01_schema.sql"
mysql -u root -p --default-character-set=utf8mb4 -e "source sql/02_seed.sql"
```

脚本内容：

- `sql/01_schema.sql`：创建数据库 `sudee`（`utf8mb4` / `utf8mb4_0900_ai_ci`）、应用账号 `'sudee_app'@'localhost'`（密码 `sudee261220`，仅授予 `sudee.*` 的 `SELECT, INSERT, UPDATE, DELETE`）以及 `users`、`districts`、`orders` 三张表、索引、外键与校验约束。
- `sql/02_seed.sql`：写入 8 个预置区域（id 1–8）与 5 个演示账号（密码均为 `123456`，以 BCrypt 哈希保存）。

后端默认数据源配置见 `backend/src/main/resources/application.properties`：

```properties
spring.datasource.url=jdbc:mysql://127.0.0.1:3306/sudee?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
spring.datasource.username=${DB_USERNAME:sudee_app}
spring.datasource.password=${DB_PASSWORD:sudee261220}
```

可使用环境变量 `DB_USERNAME`、`DB_PASSWORD` 覆盖默认连接账号；`JWT_SECRET` 可覆盖本地开发用 JWT 密钥（默认密钥仅供本地开发使用，生产环境请务必替换）。JWT 有效期 24 小时。

## 一键启动前后端

完成数据库初始化后，可以使用仓库脚本同时启动后端与前端。

Windows（在仓库根目录执行）：

```powershell
script\start_all.bat
```

macOS / Linux（在仓库根目录执行）：

```bash
./script/start_all.sh
```

脚本会分别启动后端（端口 1221）与前端（端口 1220）；首次运行时如缺少前端 `node_modules`，会自动执行 `npm install`。首次后端启动时 Maven Wrapper 可能还需要下载 Maven 与依赖，请等待两个服务就绪后再访问 `http://127.0.0.1:1220`。也可以按下面步骤在两个终端中分别启动前后端。

## 启动后端

前置条件：JDK 21 及以上。项目自带 Maven Wrapper（`backend/mvnw.cmd` / `backend/mvnw`）。

Windows：

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

macOS / Linux：

```bash
cd backend
./mvnw spring-boot:run
```

也可以使用 IDE（IntelliJ IDEA / VS Code 等）打开 `backend` 并运行 `com.sudee.backend.BackendApplication`，或使用本机已安装的 Maven：`mvn spring-boot:run`。

- 后端默认端口：**1221**。启动后可访问 `http://127.0.0.1:1221/api/v1/districts` 验证服务是否正常。
- 运行后端测试（使用 H2，不需要本地 MySQL）：

  ```powershell
  cd backend
  .\mvnw.cmd test
  ```

## 启动前端

前置条件：Node.js `^20.19.0 || >=22.12.0`（推荐 Node 22 LTS 及以上）。

```bash
cd frontend
npm install
npm run dev
```

- 前端开发服务器默认端口：**1220**，打开 `http://127.0.0.1:1220`。
- Vite 已将 `/api` 代理到 `http://127.0.0.1:1221`（见 `frontend/vite.config.js`）。
- 前端测试：`npm test`；生产构建：`npm run build`。
- Windows 也可以使用 `script/frontend_startup.bat` 启动前端（在 `script` 目录中执行）。

### Mock 开关

前端通过 `VITE_USE_MOCK` 控制是否启用 Mock.js：

- `frontend/.env.development` 默认值为 `VITE_USE_MOCK=false`：通过 Vite 代理请求真实后端，联调与验收使用该模式。
- 如需纯前端演示（无需启动后端和数据库），将 `frontend/.env.development` 中的 `VITE_USE_MOCK` 改为 `true`，并重启 `npm run dev`。
- `frontend/.env.example` 是环境变量示例；Mock.js 在 `frontend/src/mock/` 中按接口契约实现了全部接口、状态流转与错误码。

## 端口与地址

| 服务 | 地址 |
|---|---|
| 前端开发服务器 | `http://127.0.0.1:1220` |
| 后端 API | `http://127.0.0.1:1221`（基础路径 `/api/v1`） |
| MySQL | `127.0.0.1:3306`，数据库 `sudee` |

## 演示账号

种子数据中的账号状态均为 `ACTIVE`，密码均为 `123456`：

| 角色 | 手机号 | 昵称 | 附加状态 | 说明 |
|---|---|---|---|---|
| 管理员 | `13800000000` | 平台管理员 | — | 仅种子数据预置，不能注册 |
| 寄件人 | `13800000001` | 张三 | `INDIVIDUAL`（个人） | 个人寄件人 |
| 寄件人 | `13800000002` | 李四便利店 | `MERCHANT`（商户） | 商户寄件人 |
| 骑手 | `13800000003` | 骑手小王 | `APPROVED` | 已通过审核，可浏览订单大厅并抢单 |
| 骑手 | `13800000004` | 骑手待审核 | `PENDING` | 可登录，但需管理员审核通过后才能进入订单大厅 |

新注册的骑手为 `PENDING`；管理员在“骑手审核”页面或接口中审核通过后，骑手即可进入订单大厅。

## 验收与测试

- 产品规范第 10 节验收清单见 [docs/spec/product-spec.md](docs/spec/product-spec.md#10-验收标准)。
- 后端测试覆盖：计价边界、订单状态流转、非法流转、并发抢单、支付幂等、取消退款、权限与越权、管理端筛选/启停/审核/统计。
- 前端测试覆盖：Mock 接口与状态流转、注册登录、订单完整闭环、计价边界、骑手与管理员流程。
- 完整联调步骤：按上文初始化 MySQL → 启动后端（1221）→ 保持 `VITE_USE_MOCK=false` 启动前端（1220）→ 使用演示账号分别在寄件人、骑手、管理员端完成流程。

## 规范与设计文档

- [产品规范](docs/spec/product-spec.md)
- [数据模型](docs/spec/data-model.md)
- [接口契约（OpenAPI 3.1）](docs/spec/api-contract.yaml)
- [开发计划](docs/spec/plan.md)
- [领域术语表](GLOSSARY.md)
- [ADR-0001：契约先行与前端 Mock](docs/adr/0001-contract-first-parallel-development.md)
- [ADR-0002：模拟支付与模拟距离](docs/adr/0002-mock-payment-and-simulated-distance.md)
