# User 模块规格

管理用户基础信息的增删改查；不包含登录鉴权、密码管理与软删除。

## 1. 数据模型

```sql
CREATE TABLE public.test_user (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,                     -- 主键
    username varchar(50) NOT NULL UNIQUE CHECK (username ~ '[^[:space:]]'), -- 用户名（非空白、全局唯一）
    email varchar(255),                                                     -- 邮箱（可空，允许多用户共用）
    age integer CHECK (age >= 0),                                           -- 年龄（可空，非负整数）
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,              -- 创建时间（不可修改）
    updated_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP               -- 更新时间（数据变更时刷新）
);
```

## 2. 接口契约

成功响应统一返回 HTTP `200`。

| Method | Path | 说明 |
| --- | --- | --- |
| `GET` | `/api/users` | 分页查询用户列表 |
| `GET` | `/api/users/{id}` | 查询用户详情 |
| `POST` | `/api/users` | 新增用户 |
| `PUT` | `/api/users/{id}` | 完整更新用户 |
| `DELETE` | `/api/users/{id}` | 删除用户 |

### `GET /api/users` 分页查询用户列表

```http
GET /api/users?page=1&size=20&username=alice
```

```json
{
  "items": [
    {
      "id": 1,
      "username": "alice",
      "email": "alice@example.com",
      "age": 20,
      "createdAt": "2026-11-20T02:00:00Z",
      "updatedAt": "2026-11-20T02:00:00Z"
    }
  ],
  "page": 1,
  "size": 20,
  "total": 1
}
```

### `GET /api/users/{id}` 查询用户详情

```http
GET /api/users/1
```

```json
{
  "id": 1,
  "username": "alice",
  "email": "alice@example.com",
  "age": 20,
  "createdAt": "2026-11-20T02:00:00Z",
  "updatedAt": "2026-11-20T02:00:00Z"
}
```

### `POST /api/users` 新增用户

```http
POST /api/users

{
  "username": "alice",
  "email": "alice@example.com",
  "age": 20
}
```

```json
{
  "id": 1,
  "username": "alice",
  "email": "alice@example.com",
  "age": 20,
  "createdAt": "2026-11-20T02:00:00Z",
  "updatedAt": "2026-11-20T02:00:00Z"
}
```

### `PUT /api/users/{id}` 完整更新用户

```http
PUT /api/users/1

{
  "username": "alice2",
  "email": null,
  "age": null
}
```

```json
{
  "id": 1,
  "username": "alice2",
  "email": null,
  "age": null,
  "createdAt": "2026-11-20T02:00:00Z",
  "updatedAt": "2026-11-20T02:05:00Z"
}
```

### `DELETE /api/users/{id}` 删除用户

```http
DELETE /api/users/1
```

```json
true
```

## 3. 业务规则

- **邮箱**：可选且允许多用户共用；传 `""` 视为非法格式，仅 `null` 或省略表示清空。
- **更新语义**：`PUT` 为完整覆盖，省略或传 `null` 会清空 `email`/`age`；允许保留自身 `username`；重复提交相同内容不刷新 `updatedAt`。
- **列表筛选**：按 `id` 升序分页；`username` 忽略空白串，非空时先去首尾空格、**区分大小写**包含匹配，并转义 `%`、`_`、`\`。
- **业务异常**（统一返回 HTTP `400`）：
  - `用户名已存在`（新增或更新为他人用户名）
  - `用户不存在`（查询 / 更新 / 删除目标不存在）
