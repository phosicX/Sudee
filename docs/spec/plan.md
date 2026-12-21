# Sudee 开发计划（v0.1）

> 相关文档：[产品规范](./product-spec.md) ｜ [数据模型](./data-model.md) ｜ [接口契约](./api-contract.yaml) ｜ [术语表](../../GLOSSARY.md)

## 1. 分工

| 成员 | 负责范围 | 说明 |
|---|---|---|
| phosicX | 后端（`backend/`、`sql/`） | 数据源与 SQL、鉴权、全部后端接口、后端单元测试 |
| q-u123 | 前端（`frontend/`） | 页面、路由守卫、请求封装、Mock、联调 |
| 双方 | `docs/spec/`、验收 | 契约变更必须双方确认；最终联调与验收共同完成 |

## 2. 前后端并行开发机制

### 2.1 契约先行

- `docs/spec/api-contract.yaml`（OpenAPI 3.1）与 `docs/spec/data-model.md` 是接口的唯一事实源，先冻结契约再开发。
- 后端按契约实现接口；前端基于 Mock.js 按契约实现内存 Mock。联调前双方互不阻塞。
- 前端 Mock 必须覆盖全部 22 个接口，包括状态流转与错误码；请求路径、请求体、响应包装与契约完全一致。
- 联调时关闭 Mock，前端通过 Vite 代理访问真实后端；数据库表结构与种子数据由后端在 `sql/` 维护，前端不直连数据库。

### 2.2 契约变更流程

1. 提出变更：说明要改的接口 / 字段 / 错误码及原因、影响的前端页面与后端实现。
2. 双方确认后，修改 `docs/spec/api-contract.yaml`；必要时同步修改 `product-spec.md`、`data-model.md` 与 `GLOSSARY.md`。
3. 先改契约，再改后端实现与前端 Mock / 请求模块；不兼容变更必须在双方各自完成改动后再关闭对应 issue。
4. 契约文件的修改在提交信息中注明，并同步通知对方。

### 2.3 代码协作

- 默认直接向 `main` 小步提交（前后端目录隔离，冲突很少）；每次推送前 `git pull --rebase`。
- 不强制每个任务开分支或走 PR；契约文件变更需要双方确认后再提交。
- 每个任务在自测通过、满足对应 issue 的验收标准后关闭。

### 2.4 任务跟踪

- 任务以 GitHub issues 跟踪（仓库 `phosicX/Sudee`），标签为 `backend`、`frontend`、`docs`。
- 依赖关系用 GitHub 的 blocked-by 表达（见下方任务表的“依赖”列）；被阻塞的任务不要提前开始。
- 每个任务的“完成”标准：实现符合契约、自测通过、必要时更新文档；联调任务完成后再进行整体验收。

## 3. 阶段与任务

项目按阶段推进，不绑定具体日期；前一阶段的关键任务完成后进入下一阶段，阶段内可以并行。

| 编号 | 阶段 | 任务 | 负责 | 依赖 |
|---|---|---|---|---|
| T01 | 阶段 0：契约冻结与骨架 | 规范文档与接口契约落盘（已完成） | 双方 | — |
| T02 | 阶段 0 | 后端：Maven 依赖、数据源配置、SQL 脚本与种子数据 | 后端 | T01 |
| T03 | 阶段 0 | 后端：统一响应 / 异常、JWT 鉴权与角色控制 | 后端 | T02 |
| T04 | 阶段 0 | 后端：注册 / 登录 / 当前用户与区域接口 | 后端 | T03 |
| T05 | 阶段 0 | 前端：工程骨架、请求封装、路由守卫与 Mock 基础设施 | 前端 | T01 |
| T06 | 阶段 0 | 前端：登录 / 注册页面与认证 Mock | 前端 | T05 |
| T07 | 阶段 1：订单主链路 | 后端：订单询价与创建接口 | 后端 | T04 |
| T08 | 阶段 1 | 后端：订单查询、支付、取消与签收接口 | 后端 | T07 |
| T09 | 阶段 1 | 后端：大厅、抢单、取件、送达与收益接口 | 后端 | T07 |
| T10 | 阶段 1 | 后端：计价公式与订单状态机单元测试 | 后端 | T08、T09 |
| T11 | 阶段 1 | 前端：寄件人下单到签收页面与 Mock | 前端 | T06 |
| T12 | 阶段 1 | 前端：骑手大厅、抢单、取件、送达与收益页面及 Mock | 前端 | T06 |
| T13 | 阶段 2：管理端与统计 | 后端：管理端用户、骑手审核、订单与统计接口 | 后端 | T08 |
| T14 | 阶段 2 | 前端：管理端页面与 Mock | 前端 | T06 |
| T15 | 阶段 3：联调与验收 | 文档：README 启动说明与演示账号 | 后端 | T05 |
| T16 | 阶段 3 | 联调与验收（关闭 Mock、端到端走查） | 双方 | T10、T11、T12、T13、T14、T15 |

### 3.1 阶段 0：契约冻结与骨架

- 后端：补齐 Maven 依赖（`spring-boot-starter-data-jpa`、MySQL 驱动、Spring Security、Validation、JWT 库）；配置数据源；编写 `sql/01_schema.sql` 与 `sql/02_seed.sql`；实现统一响应 `{ code, message, data }`、统一异常处理与错误码；实现 JWT 签发/校验、BCrypt 与角色校验；实现注册、登录、当前用户、区域列表接口。
- 前端：建立 `src/api/`、`src/stores/`、`src/views/`、`src/mock/` 目录与约定；实现 axios 实例、请求/响应拦截器、Pinia auth store、路由守卫与基础布局；实现 Mock.js 基础设施与登录 / 注册接口 Mock；完成登录、注册页面。
- 完成标志：前端在 `VITE_USE_MOCK=true` 时可完成登录 / 注册演示；后端 `POST /auth/register`、`POST /auth/login`、`GET /auth/me`、`GET /districts` 按契约可用。

### 3.2 阶段 1：订单主链路

- 后端：询价与创建；订单列表/详情、支付、寄件人取消、签收；大厅、抢单、取件、送达、骑手收益；条件更新与幂等；计价与状态机单元测试。
- 前端：寄件人工作台、下单页（区域选择、询价、创建、支付）、我的订单与详情（取消、签收）；骑手工作台（审核状态、收益）、订单大厅、我的配送与详情（抢单、取件、送达）；对应 Mock 覆盖完整状态流转。
- 完成标志：Mock 模式下三种角色各自完成演示流程；后端主链路接口按契约可用，并发抢单与错误码有测试或手动验证记录。

### 3.3 阶段 2：管理端与统计

- 后端：用户列表与筛选、启用 / 禁用、骑手审核、管理员订单列表与取消、统计看板。
- 前端：统计看板、骑手审核、用户管理、订单管理、订单详情；对应 Mock。
- 完成标志：管理员在 Mock 模式与真实后端下都能完成治理流程，统计口径与产品规范一致。

### 3.4 阶段 3：联调与验收

- 关闭前端 Mock（`VITE_USE_MOCK=false`），使用真实后端完成产品规范第 10 节的验收清单。
- 修复联调问题；补齐 README（数据库初始化、启动命令、端口、演示账号、Mock 开关）。
- 完成标志：验收清单全部勾选，代码与文档提交到 `main`。

## 4. 前端实现约定

- 技术栈：Vue 3 + Vite + Pinia + Vue Router + axios + Mock.js（已在 `frontend/package.json` 中）；UI 组件库由前端按需要选择，不影响接口契约。
- 目录：`src/api/`（`request.js`、`auth.js`、`orders.js`、`riders.js`、`admin.js`、`districts.js`）、`src/stores/`、`src/router/index.js`、`src/views/`（按 `auth`、`sender`、`rider`、`admin` 分目录）、`src/mock/`。
- axios 实例 `baseURL` 为 `/api/v1`；请求拦截器附加 `Authorization: Bearer <token>`；收到 401 时清除登录态并跳转 `/login`。token 存入 `localStorage`，键为 `sudee_token`；启动时若有 token，调用 `GET /api/v1/auth/me` 恢复用户。
- Mock 通过 `VITE_USE_MOCK=true` 开启（建议放在 `.env.development`），联调时改为 `false`；Mock.js 拦截 XHR，`src/mock/` 用内存数据实现全部接口与状态流转，错误响应也遵循 `{ code, message, data: null }`。
- 路由与守卫见产品规范第 8 节；页面需在 375px 宽度下可用。

## 5. 后端实现约定

- 技术栈：Java 21、Spring Boot 4.2.1、Maven（使用 `backend/mvnw`）、Spring Data JPA、MySQL 8、Spring Security + JWT（建议 jjwt）、Validation；端口沿用 `1221`。
- 配置：`backend/src/main/resources/application.properties` 中配置端口、数据源（默认值与 `data-model.md` 一致，密码可用 `${DB_PASSWORD:sudee261220}` 覆盖）、JWT 密钥（可用 `${JWT_SECRET:...}`，本地默认值仅用于开发）与时区。
- 数据库：`sql/01_schema.sql`、`sql/02_seed.sql` 可重复执行；种子数据密码以 BCrypt 哈希写入。
- 接口实现严格遵守 `api-contract.yaml`；成功与失败均使用统一响应包装；错误码使用产品规范 7.2 节表格。
- 鉴权：Spring Security 无状态会话；除注册、登录、区域列表外都需要有效 JWT；服务端校验角色与数据归属。
- 并发：状态流转使用条件更新并检查受影响行数；支付幂等按数据模型第 6 节实现。
- 日志与异常：统一异常处理，不向客户端暴露堆栈；关键状态变化可记录日志。
- 测试：至少覆盖计价公式（距离、重量、边界值）与订单状态流转（合法与非法流转、抢单冲突、重复支付、取消退款）。

## 6. 完成定义与验收

每个任务完成前自测：

- 请求 / 响应与 `api-contract.yaml` 一致（字段名、类型、状态码、错误码、分页结构）。
- 权限与数据归属检查生效；校验规则覆盖产品规范 6.6 节。
- 前端任务在 Mock 开启时可独立演示，不依赖后端；后端任务在无前端的情况下可用 curl / Postman 走通。
- 涉及契约的修改已先更新文档并同步对方。

阶段 3 完成后，按产品规范第 10 节逐项验收，关闭全部 issues。

## 7. GitHub issues

在 [phosicX/Sudee](https://github.com/phosicX/Sudee) 的 Issues 中按 T01–T16 创建，标签为 `backend` / `frontend` / `docs`，并用 blocked-by 关联依赖。

| 任务 | Issue | 任务 | Issue |
|---|---|---|---|
| T01 规范文档与接口契约 | [#1](https://github.com/phosicX/Sudee/issues/1)（已完成） | T09 后端：大厅 / 抢单 / 取件 / 送达 / 收益 | [#9](https://github.com/phosicX/Sudee/issues/9) |
| T02 后端：依赖、数据源与 SQL | [#2](https://github.com/phosicX/Sudee/issues/2) | T10 后端：计价与状态机单元测试 | [#10](https://github.com/phosicX/Sudee/issues/10) |
| T03 后端：统一响应与 JWT 鉴权 | [#3](https://github.com/phosicX/Sudee/issues/3) | T11 前端：寄件人页面与 Mock | [#11](https://github.com/phosicX/Sudee/issues/11) |
| T04 后端：认证与区域接口 | [#4](https://github.com/phosicX/Sudee/issues/4) | T12 前端：骑手页面与 Mock | [#12](https://github.com/phosicX/Sudee/issues/12) |
| T05 前端：工程骨架与 Mock 基础设施 | [#5](https://github.com/phosicX/Sudee/issues/5) | T13 后端：管理端接口 | [#13](https://github.com/phosicX/Sudee/issues/13) |
| T06 前端：登录 / 注册页与认证 Mock | [#6](https://github.com/phosicX/Sudee/issues/6) | T14 前端：管理端页面与 Mock | [#14](https://github.com/phosicX/Sudee/issues/14) |
| T07 后端：订单询价与创建 | [#7](https://github.com/phosicX/Sudee/issues/7) | T15 文档：README 与演示账号 | [#15](https://github.com/phosicX/Sudee/issues/15) |
| T08 后端：订单查询 / 支付 / 取消 / 签收 | [#8](https://github.com/phosicX/Sudee/issues/8) | T16 联调与验收 | [#16](https://github.com/phosicX/Sudee/issues/16) |
