# Article 模块规格

管理文章基础信息的增删改查；不包含条件筛选、作者/分类关联与软删除。

## 1. 数据模型

```sql
CREATE TABLE public.test_article (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,             -- 主键
    slug varchar(64) NOT NULL UNIQUE CHECK (slug ~ '^[a-z0-9-]+$'), -- 文章标识（全局唯一，创建后不可修改）
    title varchar(120) NOT NULL CHECK (title ~ '[^[:space:]]'),     -- 文章标题（非空白）
    summary varchar(300),                                           -- 文章摘要（可空）
    content text NOT NULL CHECK (content ~ '[^[:space:]]'),         -- 文章正文（非空白）
    status varchar(16) NOT NULL DEFAULT 'draft'
        CHECK (status IN ('draft', 'published', 'archived')),       -- 文章状态（默认 draft）
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,      -- 创建时间（不可修改）
    updated_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP       -- 更新时间（数据变更时刷新）
);
```

## 2. 接口契约

成功响应统一返回 HTTP `200`。

| Method | Path | 说明 |
| --- | --- | --- |
| `GET` | `/api/articles` | 分页查询文章列表 |
| `GET` | `/api/articles/{id}` | 查询文章详情 |
| `POST` | `/api/articles` | 新增文章 |
| `PUT` | `/api/articles/{id}` | 完整更新文章 |
| `DELETE` | `/api/articles/{id}` | 删除文章 |

### `GET /api/articles` 分页查询文章列表

```http
GET /api/articles?page=1&size=20
```

```json
{
  "items": [
    {
      "id": 1,
      "slug": "spring-boot-guide",
      "title": "Spring Boot 模板实践",
      "summary": "介绍项目模板的基础架构与 CRUD 规范",
      "content": "这是一篇示例文章的正文内容。",
      "status": "draft",
      "createdAt": "2026-11-20T02:00:00Z",
      "updatedAt": "2026-11-20T02:00:00Z"
    }
  ],
  "page": 1,
  "size": 20,
  "total": 1
}
```

### `GET /api/articles/{id}` 查询文章详情

```http
GET /api/articles/1
```

```json
{
  "id": 1,
  "slug": "spring-boot-guide",
  "title": "Spring Boot 模板实践",
  "summary": "介绍项目模板的基础架构与 CRUD 规范",
  "content": "这是一篇示例文章的正文内容。",
  "status": "draft",
  "createdAt": "2026-11-20T02:00:00Z",
  "updatedAt": "2026-11-20T02:00:00Z"
}
```

### `POST /api/articles` 新增文章

```http
POST /api/articles

{
  "slug": "spring-boot-guide",
  "title": "Spring Boot 模板实践",
  "summary": "介绍项目模板的基础架构与 CRUD 规范",
  "content": "这是一篇示例文章的正文内容。",
  "status": "draft"
}
```

```json
{
  "id": 1,
  "slug": "spring-boot-guide",
  "title": "Spring Boot 模板实践",
  "summary": "介绍项目模板的基础架构与 CRUD 规范",
  "content": "这是一篇示例文章的正文内容。",
  "status": "draft",
  "createdAt": "2026-11-20T02:00:00Z",
  "updatedAt": "2026-11-20T02:00:00Z"
}
```

### `PUT /api/articles/{id}` 完整更新文章

```http
PUT /api/articles/1

{
  "title": "Spring Boot 模板实践（修订版）",
  "summary": null,
  "content": "更新后的文章正文内容。",
  "status": "published"
}
```

```json
{
  "id": 1,
  "slug": "spring-boot-guide",
  "title": "Spring Boot 模板实践（修订版）",
  "summary": null,
  "content": "更新后的文章正文内容。",
  "status": "published",
  "createdAt": "2026-11-20T02:00:00Z",
  "updatedAt": "2026-11-20T02:05:00Z"
}
```

### `DELETE /api/articles/{id}` 删除文章

```http
DELETE /api/articles/1
```

```json
true
```

## 3. 业务规则

- **文章标识**：`slug` 仅在新增时指定（仅允许小写字母、数字和连字符），创建后不可修改；`PUT` 请求体不包含该字段（传入时忽略）。
- **文章状态**：枚举值严格区分大小写，仅接受 `draft`、`published`、`archived`；新增时省略或传 `null` 默认设为 `draft`，更新时必填；允许在三种状态间任意切换。
- **更新语义**：`PUT` 为完整覆盖，省略或传 `null` 会清空 `summary`；重复提交相同内容不刷新 `updatedAt`。
- **列表查询**：按 `id` 升序分页，默认 `page=1`、`size=20`（`page >= 1`，`1 <= size <= 200`），无筛选条件；列表项返回含 `content` 在内的完整记录。
- **业务异常**（统一返回 HTTP `400`）：
  - `文章标识已存在`（新增时 `slug` 冲突）
  - `文章不存在`（查询 / 更新 / 删除目标不存在）
