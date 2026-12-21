# Sudee 数据模型（v0.1）

> 相关文档：[产品规范](./product-spec.md) ｜ [接口契约](./api-contract.yaml) ｜ [术语表](../../GLOSSARY.md)

## 1. 总体约定

- 数据库：MySQL 8，数据库名 `sudee`，字符集 `utf8mb4`，排序规则 `utf8mb4_0900_ai_ci`，表引擎 InnoDB。
- 权威 SQL 脚本由后端维护在 `sql/`：`sql/01_schema.sql`（建库、应用账号、建表）与 `sql/02_seed.sql`（种子数据）；两个脚本都必须可重复执行。`tmp/schema.sql` 不再作为权威来源。
- 应用账号 `sudee_app`，默认密码 `sudee261220`（与现有 `.env` 一致），只授予 `sudee.*` 的 `SELECT, INSERT, UPDATE, DELETE`；建库建表由管理员账号执行。
- 后端数据源默认值：URL `jdbc:mysql://127.0.0.1:3306/sudee?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true`，用户名 `${DB_USERNAME:sudee_app}`，密码 `${DB_PASSWORD:sudee261220}`，可用环境变量覆盖。`.env` 仅作为本地记录，后端不直接读取。
- 主键均为 `BIGINT` 自增整数，JSON 中以整数返回。
- 所有时间列使用 `DATETIME`，统一按 Asia/Shanghai 本地时间存储与展示；接口时间格式为 `yyyy-MM-dd HH:mm:ss`。
- 金额列均为整数“分”（`INT`），不使用浮点数。
- 枚举以字符串 `UPPER_SNAKE_CASE` 存入 `VARCHAR(20)`，不使用数字编码。
- 表名使用小写复数：`users`、`districts`、`orders`。

## 2. ER 关系

```mermaid
erDiagram
    USERS ||--o{ ORDERS : "sends (sender_id)"
    USERS |o--o{ ORDERS : "delivers (rider_id)"
    DISTRICTS ||--o{ ORDERS : "pickup (pickup_district_id)"
    DISTRICTS ||--o{ ORDERS : "delivery (delivery_district_id)"
```

一条订单必须属于一名寄件人，最多属于一名骑手；取件区域与收件区域各引用一个区域。管理员不直接关联订单，仅在取消订单时通过 `cancelled_by` 记录操作人。

## 3. 枚举字典

| 枚举 | 取值 |
|---|---|
| `Role` | `SENDER`、`RIDER`、`ADMIN` |
| `SenderType` | `INDIVIDUAL`、`MERCHANT` |
| `RiderStatus` | `PENDING`、`APPROVED`、`REJECTED` |
| `UserStatus` | `ACTIVE`、`DISABLED` |
| `OrderStatus` | `PENDING_PAYMENT`、`WAITING_RIDER`、`ACCEPTED`、`PICKED_UP`、`DELIVERED`、`COMPLETED`、`CANCELLED` |
| `PaymentStatus` | `UNPAID`、`PAID`、`REFUNDED` |
| `ItemCategory` | `DOCUMENT`、`FOOD`、`DAILY`、`OTHER` |

## 4. 表结构

### 4.1 `users`（账号）

| 列 | 类型 | 可空 | 默认 | 说明 |
|---|---|---|---|---|
| `id` | `BIGINT` | 否 | 自增 | 主键 |
| `phone` | `VARCHAR(20)` | 否 | — | 登录手机号，全局唯一 |
| `password_hash` | `VARCHAR(100)` | 否 | — | BCrypt 密码哈希 |
| `nickname` | `VARCHAR(50)` | 否 | — | 昵称 / 展示名 |
| `role` | `VARCHAR(20)` | 否 | — | `Role` |
| `sender_type` | `VARCHAR(20)` | 是 | NULL | 仅寄件人有值：`SenderType` |
| `rider_status` | `VARCHAR(20)` | 是 | NULL | 仅骑手有值：`RiderStatus` |
| `status` | `VARCHAR(20)` | 否 | `ACTIVE` | `UserStatus` |
| `created_at` | `DATETIME` | 否 | — | 创建时间 |
| `updated_at` | `DATETIME` | 否 | — | 更新时间 |

约束与索引：

- 唯一索引 `uk_users_phone (phone)`；普通索引 `idx_users_role (role)`、`idx_users_rider_status (rider_status)`。
- `role = SENDER` 时 `sender_type` 必填、`rider_status` 必须为空；`role = RIDER` 时 `rider_status` 必填、`sender_type` 必须为空；`role = ADMIN` 时两者都为空。
- 手机号全局唯一；管理员账号只能由种子数据写入。

### 4.2 `districts`（区域）

| 列 | 类型 | 可空 | 默认 | 说明 |
|---|---|---|---|---|
| `id` | `BIGINT` | 否 | 自增 | 主键，种子数据固定为 1–8 |
| `name` | `VARCHAR(50)` | 否 | — | 区域名称，唯一 |
| `latitude` | `DECIMAL(10,6)` | 否 | — | 模拟纬度 |
| `longitude` | `DECIMAL(10,6)` | 否 | — | 模拟经度 |

唯一索引 `uk_districts_name (name)`。

种子区域（坐标为模拟值，不指向真实地点）：

| id | name | latitude | longitude |
|---|---|---|---|
| 1 | 中心区 | 30.260000 | 120.160000 |
| 2 | 东城区 | 30.260000 | 120.210000 |
| 3 | 西城区 | 30.260000 | 120.110000 |
| 4 | 南湖区 | 30.210000 | 120.160000 |
| 5 | 北站区 | 30.310000 | 120.160000 |
| 6 | 大学城 | 30.230000 | 120.220000 |
| 7 | 高新区 | 30.300000 | 120.210000 |
| 8 | 空港区 | 30.330000 | 120.100000 |

### 4.3 `orders`（订单）

**关联与区域**

| 列 | 类型 | 可空 | 默认 | 说明 |
|---|---|---|---|---|
| `id` | `BIGINT` | 否 | 自增 | 主键 |
| `sender_id` | `BIGINT` | 否 | — | 寄件人账号，外键 `users.id` |
| `rider_id` | `BIGINT` | 是 | NULL | 接单骑手账号，外键 `users.id` |
| `pickup_district_id` | `BIGINT` | 否 | — | 取件区域，外键 `districts.id` |
| `delivery_district_id` | `BIGINT` | 否 | — | 收件区域，外键 `districts.id` |

**取件与收件信息**

| 列 | 类型 | 可空 | 默认 | 说明 |
|---|---|---|---|---|
| `pickup_address` | `VARCHAR(200)` | 否 | — | 取件地址详情 |
| `pickup_contact` | `VARCHAR(50)` | 否 | — | 取件联系人 |
| `pickup_phone` | `VARCHAR(20)` | 否 | — | 取件联系电话 |
| `delivery_address` | `VARCHAR(200)` | 否 | — | 收件地址详情 |
| `receiver_name` | `VARCHAR(50)` | 否 | — | 收件人姓名 |
| `receiver_phone` | `VARCHAR(20)` | 否 | — | 收件人电话 |
| `expected_pickup_time` | `DATETIME` | 是 | NULL | 预约取件时间；NULL 表示尽快取件 |

**物品信息**

| 列 | 类型 | 可空 | 默认 | 说明 |
|---|---|---|---|---|
| `item_category` | `VARCHAR(20)` | 否 | — | `ItemCategory` |
| `item_description` | `VARCHAR(200)` | 否 | — | 物品描述 |
| `weight_kg` | `DECIMAL(5,2)` | 否 | — | 重量（kg），0.10–50.00 |
| `note` | `VARCHAR(200)` | 是 | NULL | 备注 |

**报价**

| 列 | 类型 | 可空 | 默认 | 说明 |
|---|---|---|---|---|
| `distance_km` | `INT` | 否 | — | 模拟距离（整公里，最小 1） |
| `distance_fee` | `INT` | 否 | — | 距离费（分） |
| `weight_fee` | `INT` | 否 | — | 重量费（分） |
| `total_amount` | `INT` | 否 | — | 订单金额（分），= `distance_fee + weight_fee` |

**状态与时间**

| 列 | 类型 | 可空 | 默认 | 说明 |
|---|---|---|---|---|
| `status` | `VARCHAR(20)` | 否 | — | `OrderStatus` |
| `payment_status` | `VARCHAR(20)` | 否 | — | `PaymentStatus` |
| `paid_at` | `DATETIME` | 是 | NULL | 支付时间 |
| `refunded_at` | `DATETIME` | 是 | NULL | 退款时间 |
| `accepted_at` | `DATETIME` | 是 | NULL | 抢单时间 |
| `picked_up_at` | `DATETIME` | 是 | NULL | 取件时间 |
| `delivered_at` | `DATETIME` | 是 | NULL | 送达时间 |
| `completed_at` | `DATETIME` | 是 | NULL | 签收完成时间 |
| `cancelled_at` | `DATETIME` | 是 | NULL | 取消时间 |
| `cancelled_by` | `BIGINT` | 是 | NULL | 取消操作人账号，外键 `users.id` |
| `cancel_reason` | `VARCHAR(200)` | 是 | NULL | 取消原因 |
| `created_at` | `DATETIME` | 否 | — | 创建时间 |
| `updated_at` | `DATETIME` | 否 | — | 更新时间 |

约束与索引：

- 外键：`sender_id`、`rider_id`、`cancelled_by` 引用 `users(id)`；`pickup_district_id`、`delivery_district_id` 引用 `districts(id)`；均为 `ON DELETE RESTRICT`。
- 普通索引：`idx_orders_sender_created (sender_id, created_at)`、`idx_orders_rider_created (rider_id, created_at)`、`idx_orders_status_created (status, created_at)`、`idx_orders_payment_status (payment_status)`。
- `total_amount = distance_fee + weight_fee`；金额与距离在创建订单时写入后不再修改。
- `rider_id` 在抢单成功后写入；之后即使订单被管理员取消也保留，用于审计。
- 各事件时间列在对应流转发生时写入，之后不清空；`completed_at` 仅在 `status = COMPLETED` 时非空，`cancelled_at` / `cancelled_by` / `cancel_reason` 仅在 `status = CANCELLED` 时非空（`cancel_reason` 在寄件人未填写时可为空）。
- `payment_status` 只能按 `UNPAID → PAID → REFUNDED` 前进（不支付直接取消则保持 `UNPAID`）；`paid_at` 在首次变为 `PAID` 时写入，退款后保留；`refunded_at` 仅在 `REFUNDED` 时非空。

## 5. 种子数据

### 5.1 演示账号

所有演示账号 `status = ACTIVE`，初始密码均为 `123456`，在 `sql/02_seed.sql` 中以 BCrypt 哈希写入：

| role | phone | 昵称（建议） | sender_type | rider_status |
|---|---|---|---|---|
| `ADMIN` | `13800000000` | 平台管理员 | NULL | NULL |
| `SENDER` | `13800000001` | 张三 | `INDIVIDUAL` | NULL |
| `SENDER` | `13800000002` | 李四便利店 | `MERCHANT` | NULL |
| `RIDER` | `13800000003` | 骑手小王 | NULL | `APPROVED` |
| `RIDER` | `13800000004` | 骑手待审核 | NULL | `PENDING` |

### 5.2 区域

按 4.2 节的 8 个区域写入，固定 id 1–8，供前后端 Mock 与演示共用。

## 6. 并发与一致性约定

- 所有状态流转都在数据库事务中执行，并使用条件更新（JPA `@Modifying` 更新语句）：`UPDATE orders SET status = :next, ... WHERE id = :id AND status = :expected`，检查受影响行数；为 0 时返回冲突（抢单返回 `ORDER_ALREADY_TAKEN`，其余返回 `ORDER_STATE_CONFLICT`）。
- 抢单示例：

  ```sql
  UPDATE orders
  SET rider_id = :riderId, status = 'ACCEPTED', accepted_at = :now, updated_at = :now
  WHERE id = :orderId AND status = 'WAITING_RIDER';
  ```

- 支付按订单加条件更新：仅在 `status = 'PENDING_PAYMENT' AND payment_status = 'UNPAID'` 时更新为 `status = 'WAITING_RIDER'`、`payment_status = 'PAID'` 并写入 `paid_at`；若订单已处于 `PAID`，直接返回当前订单（幂等）；若已退款 / 已取消，返回 `ORDER_STATE_CONFLICT`。
- 取消在事务内同时更新订单状态、支付状态（如需退款）、时间与取消信息；管理员取消未支付订单时支付状态保持 `UNPAID`。
- 查询订单详情时，取件 / 收件区域名称通过关联 `districts` 补充；订单大厅只查询摘要字段，避免返回地址与联系方式。
