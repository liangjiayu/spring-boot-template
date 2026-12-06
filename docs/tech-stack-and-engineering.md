# 技术选型与工程化建议

本文档面向轻量级、无重型中间件的 Spring Boot 后端基座（Java 21 + Spring Boot 4.1.2 + PostgreSQL），沉淀基础技术栈选型原则与工程化规范，供后续完善模板和扩展业务时参考。

## 一、技术选型

### 总览

| 类别 | 推荐选型 | 状态 | 说明与取舍 |
| --- | --- | --- | --- |
| 运行时与框架 | Java 21 + Spring Boot 4.1.2 + Spring MVC | 已有 | 配合 Virtual Threads，不引入 WebFlux |
| 语言与映射 | 纯 Java 21 `record` | 已有 | 不引入 Lombok、MapStruct，保持编译链路干净 |
| 数据库 | PostgreSQL | 已有 | 覆盖关系数据、JSONB 与基础全文检索，暂不引入 NoSQL |
| 数据访问 | Spring Data JPA + Spring JDBC（`JdbcClient`） | 已有 | 常规 CRUD 用 JPA，复杂查询/批量写用 `JdbcClient` |
| Schema 迁移 | Flyway（`spring-boot-starter-flyway` + `flyway-database-postgresql`） | 已有 | 纯 SQL 版本化迁移，配合 `ddl-auto: validate` |
| 参数校验 | Jakarta Validation | 已有 | 处理基础字段校验，业务规则放 Service 层 |
| 接口文档与 SDK | springdoc-openapi + `@umijs/openapi` | 已有 | 服务端代码即唯一契约源，自动生成 TS 客户端 |
| 健康检查 | Spring Boot Actuator | 已有 | 仅暴露 `/actuator/health`（liveness/readiness） |
| 日志与链路 | SLF4J + Logback + `RequestIdFilter`（MDC） | 已有 | 串联单次请求日志，生产按需切 JSON 格式 |
| 代码规范与检查 | Spotless + google-java-format + Error Prone | 已有 | `spotless:check` 已绑定 `verify`；Error Prone 仅作用于 `src/main` 编译期 |
| 测试 | Spring Boot Test（+ 可选 Testcontainers） | 已有 | 以真实 PostgreSQL 集成测试为主 |
| 认证鉴权 | Spring Security（Session / JWT / OAuth2） | 按需引入 | 依赖具体业务形态，基座阶段不预埋 |
| 缓存与异步 | Caffeine / `@Async` → Redis / MQ | 按需引入 | 单机能力优先，量级上来再上分布式中间件 |
| 对象存储 | S3 协议（MinIO / R2 / OSS） | 按需引入 | 有文件上传需求时再接入 |

### 1. 核心框架与语言特性

- **Web 框架**：坚持 **Spring MVC（Servlet）** + **Java 21 Virtual Threads**（`spring.threads.virtual.enabled=true`），兼顾编程直观性与高并发 I/O，不引入 WebFlux。
- **代码风格**：使用纯 **Java 21 `record`** 定义 DTO 与配置绑定，**不引入 Lombok 和 MapStruct**，保持编译链路干净、与 IDE 和 Spotless 零冲突。

### 2. 数据持久层

- **数据库**：**PostgreSQL** 作为单一主库，覆盖关系数据、JSONB 与基础全文检索，轻量阶段不引入 MongoDB / Elasticsearch。
- **访问方式**：**Spring Data JPA + Spring JDBC（`JdbcClient`）**
  - 常规 CRUD 走 JPA，保持 `spring.jpa.open-in-view: false`。
  - 复杂查询、报表统计、批量写入直接使用 `JdbcClient`，避免复杂 ORM 映射与 N+1 调优成本。
- **Schema 迁移**：接入 **Flyway**（`spring-boot-starter-flyway` + `flyway-database-postgresql`），以纯 SQL 脚本版本化管理表结构，配合 `ddl-auto: validate`，替代手工执行建表脚本。

### 3. 接口契约与校验

- **参数校验**：使用 **Jakarta Validation**（`spring-boot-starter-validation`）处理基础字段校验，跨字段或业务规则校验放在 Service 层。
- **接口文档与客户端**：沿用 **springdoc-openapi + `@umijs/openapi`**，以服务端代码为唯一契约源，自动生成 TypeScript 客户端。

### 4. 可观测性与运维底座

- **健康探针**：引入 **Spring Boot Actuator**，生产环境仅暴露 `/actuator/health`（开启 liveness / readiness），不暴露敏感端点。
- **日志与链路**：沿用 **SLF4J + Logback**，通过 `RequestIdFilter` 生成或透传 `X-Request-Id` 并写入 MDC 与响应头；生产环境按需切换结构化 JSON 日志。

### 5. 暂不预埋、按需引入的组件

- **认证鉴权**：Spring Security（具体采用 Session、JWT 或 OAuth2 依赖业务形态，基座阶段不写死）。
- **缓存与异步**：单机缓存优先 Caffeine，轻量异步优先 `@Async` + Virtual Threads；量级增长后再引入 Redis 或消息队列。
- **对象存储**：有文件上传需求时按 S3 协议对接（兼容 MinIO / R2 / OSS）。

---

## 二、工程化规范

### 1. 仓库根目录与代码包结构

- **根目录布局**：面向纯后端基座 + OpenAPI 生成的 TS 客户端，保持 Maven 工程位于根目录，容器与环境文件平铺，跨工具脚本收敛在 `scripts/`。

```text
spring-boot-template/
├── .mvn/                  # Maven Wrapper
├── .vscode/               # VS Code 调试与推荐插件配置
├── docs/                  # 工程规范与架构文档
├── openapi-client/        # 基于 OpenAPI 自动生成的 TypeScript 客户端
├── scripts/               # 跨工具自动化脚本（format / check / sync-openapi-client / doctor）
├── src/                   # Spring Boot 源码、资源与集成测试
├── .dockerignore
├── .editorconfig
├── .env.example           # 环境变量说明模板
├── compose.yaml           # 容器化一键启动（app + postgres）
├── Dockerfile             # 多阶段构建镜像
├── AGENTS.md
├── pom.xml
└── README.md
```

- **Package-by-Feature**：按功能模块分包，避免全局按 `controller / service / repository` 横向分层。

```text
src/main/java/com/example/app/
├── AppApplication.java
├── common/          # 纯跨模块通用契约（PageQuery、PageResponse、ApiException、ApiErrorResponse）
├── infra/           # 技术底座（OpenApiConfig、RequestIdFilter、ApiExceptionHandler，后续按能力拆子包）
└── module/          # 业务模块（按特性内聚：Controller / Service / Repository / Entity / DTO）
    └── <feature>/
```

- **最小可见性**：特性包内的 Entity、Repository、Service 优先使用 package-private（默认包可见），减少跨模块耦合。
- **统一响应边界**：
  - 成功响应直接返回业务 DTO（不强行包裹通用外层信封），保持 OpenAPI 与前端 TS 类型简洁。
  - 异常统一由 `ApiExceptionHandler` 处理，支持自定义 HTTP 状态码并透出 `requestId`。
  - 列表接口统一使用 `PageResponse<T>`（`items`、`page`、`size`、`total`），避免返回无界列表。

### 2. 配置与环境管理

- **环境变量优先**：数据库连接、第三方密钥等环境差异通过环境变量注入，仓库可提供 `.env.example` 作为配置说明。
- **单一安全默认配置，按需拆 Profile**：当前阶段保持单一 `application.yaml` 并以生产安全值为默认（`open-in-view: false`、`ddl-auto: validate`、仅暴露 `health`），测试使用 `application-test.yaml`；待后续出现多项环境差异时，再按需拆分 `application-dev.yaml` / `application-prod.yaml`。
- **CORS 按需配置**：本地开发代理或生产同域反代场景无需后端配置 CORS；仅当存在独立域名浏览器直连 API 时，再新增基于环境变量的 `CorsConfig`（接入 Spring Security 后统一走 `CorsConfigurationSource`）。

### 3. 测试策略

- **集成测试为主**：基于真实 PostgreSQL 发起 HTTP 请求，端到端验证路由、参数校验、序列化、SQL 与事务；纯算法逻辑补充单元测试，减少低价值 Mock 测试。
- **测试库隔离方案（二选一）**：
  - 轻量方案：独立测试库 + Flyway，CI 中使用 PostgreSQL service container。
  - 零前置依赖方案：引入 **Testcontainers**，本地与 CI 只要有 Docker 即可一条 `./mvnw test` 通过。

### 4. 代码质量与 CI 门禁

- **格式化门禁**：沿用 Spotless + `google-java-format`，并将 `spotless:check` 绑定到 Maven `verify` 阶段，使 `./mvnw verify` 统一覆盖编译、静态检查、测试与格式校验。
- **编译期静态检查**：在 `maven-compiler-plugin` 的 `default-compile` 阶段启用 **Error Prone**（默认规则，仅作用于 `src/main`，测试代码保持无额外约束），零注解侵入即可在编译期拦截常见逻辑隐患。
- **CI 流水线**：后续按需通过 GitHub Actions 在 PR 与主分支自动执行 `./mvnw verify`，并在接口变更时校验前端 OpenAPI SDK 是否同步。

### 5. 本地开发与交付打包

- **容器化编排**：提供 `compose.yaml` 一键构建并启动 `app` + `postgres`（数据库仅走容器内网，不占用宿主机 `5432` 端口），兼顾本地镜像验证与单机部署参考。
- **容器化构建**：提供多阶段 `Dockerfile`（JDK 21 构建 + 精简 JRE 21 运行、非 root 用户运行、内置 `HEALTHCHECK` 指向 `/actuator/health`）与 `.dockerignore`。
- **仓库元信息与文档**：清理 `pom.xml` 空标签；在 `README.md` 固定维护「本地启动 / 运行测试 / 同步 SDK / Docker 打包与启动」标准流程。

---

## 三、TODO

### 基础底座

- [x] 接入 Flyway，将建表脚本迁入 `src/main/resources/db/migration/`（`V1__create_test_user.sql`、`V2__create_test_article.sql`）
- [x] 引入 Actuator，仅暴露 `/actuator/health`（含 liveness / readiness）
- [x] 新增 `RequestIdFilter`，透传/生成 `X-Request-Id` 并写入 MDC 与响应头
- [x] 完善 `common/`：新增 `PageResponse<T>`，用户列表接口改造为分页与筛选查询（`ApiException` 保持固定 `400`）

### 工程化

- [x] 新增 `compose.yaml`（`app` + `postgres`）、多阶段 `Dockerfile`、`.dockerignore` 与 `.env.example`
- [x] 新增 `.editorconfig`、`.vscode/extensions.json` 与 `scripts/` 辅助脚本（`format.mjs`、`check.mjs`、`sync-openapi-client.mjs`、`doctor.mjs`）
- [x] 更新 `README.md`，补齐启动、同步 SDK 与 Docker Compose 打包启动流程
- [x] 清理 `pom.xml` 空标签，将 `spotless:check` 绑定到 `verify` 阶段，并在 `src/main` 编译期接入 Error Prone
- [ ] （按需）新增 GitHub Actions CI（`.github/workflows/ci.yml`），自动运行 `./mvnw verify`
- [ ] （可选）集成测试改用 Testcontainers，实现零手工建库
