# spring-boot-template

![Java 21](https://img.shields.io/badge/Java-21-007396)
![Spring Boot 4.1.2](https://img.shields.io/badge/Spring%20Boot-4.1.2-6DB33F)
![PostgreSQL 17](https://img.shields.io/badge/PostgreSQL-17-4169E1)

开箱即用的 Spring Boot 后端项目模板，内置分层示例、数据库迁移、接口文档与客户端生成、静态检查门禁及 Docker 编排，可直接用于启动新项目。

## 特性

- **清晰分层与示例模块**：内置 `user` 与 `article` 两个完整 CRUD 模块，配套通用分页、统一异常响应与 `RequestId` 日志追踪。
- **版本化数据库迁移**：基于 PostgreSQL + Flyway，启动时自动执行迁移，Hibernate 仅做 schema 校验（`ddl-auto: validate`）。
- **契约驱动接口协作**：集成 springdoc-openapi / Swagger UI，并通过脚本一键同步生成与校验 TypeScript 请求客户端。
- **编译期与格式门禁**：内置 Error Prone 静态分析、Spotless（google-java-format）代码格式化与真实 HTTP 集成测试。
- **开箱即用容器化**：提供多阶段 `Dockerfile`（JRE 21 非 root 运行、内置健康检查）与 `compose.yaml` 一键编排。

## 技术栈

| 领域 | 选型 |
| --- | --- |
| 后端框架 | Java 21、Spring Boot 4.1.2、Spring MVC、Actuator |
| 数据层 | Spring Data JPA、Spring JDBC、PostgreSQL、Flyway |
| 接口与客户端 | springdoc-openapi 3.2.0、Swagger UI、TypeScript、`@umijs/openapi` |
| 质量与构建 | Maven Wrapper、Error Prone 2.53.0、Spotless 3.1.0（google-java-format 1.28.0） |
| 测试 | Spring Boot Test（真实 HTTP 集成测试） |

## 目录结构

```text
.
├── src/main/java/com/example/app/
│   ├── common/                  # 通用分页、业务异常与错误响应结构
│   ├── infra/                   # 全局异常处理、OpenAPI 配置、RequestId 过滤器
│   └── module/
│       ├── user/                # User 示例模块
│       └── article/             # Article 示例模块
├── src/main/resources/
│   ├── application.yaml         # 应用配置
│   └── db/migration/            # Flyway SQL 迁移脚本
├── src/test/                    # 集成测试与测试支持
├── docs/                        # 接口与数据模型规格文档
│   ├── user-spec.md
│   └── article-spec.md
├── openapi-client/              # 基于 OpenAPI 生成的 TypeScript 客户端
├── scripts/                     # 跨平台 Node.js（.mjs）辅助脚本
├── Dockerfile
└── compose.yaml
```

模块接口规格参见 [User 模块规格](docs/user-spec.md) 与 [Article 模块规格](docs/article-spec.md)。

## 快速开始

### 环境要求

- JDK 21、PostgreSQL
- Node.js 18+、pnpm（仅运行辅助脚本或生成 OpenAPI 客户端时需要）

可运行 `node scripts/doctor.mjs` 检查本地工具版本。

### 本地启动

1. 创建本地开发数据库：

```sh
createdb -h localhost -U postgres spring_boot_template
```

2. 启动应用（首次启动会自动执行 Flyway 迁移）：

```sh
./mvnw spring-boot:run
```

默认配置见 [application.yaml](src/main/resources/application.yaml)，可通过 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD` 覆盖数据库连接。

启动后可访问：

- Swagger UI：`http://localhost:8080/swagger-ui.html`
- OpenAPI JSON：`http://localhost:8080/v3/api-docs`
- 健康检查：`http://localhost:8080/actuator/health`

> 开发热更新：命令行模式下可在另一终端执行 `./mvnw compile` 触发 DevTools 重启；使用 VS Code（需安装 Extension Pack for Java）可直接通过「Spring Boot 本地调试」按 F5 启动并支持保存自动重载。

## 测试与常用脚本

### 运行集成测试

首次运行前创建专用测试库，随后执行测试：

```sh
createdb -h 127.0.0.1 -U postgres spring_boot_template_test
./mvnw test
```

测试配置见 [application-test.yaml](src/test/resources/application-test.yaml)，支持通过 `TEST_DB_URL`、`TEST_DB_USERNAME`、`TEST_DB_PASSWORD` 覆盖。为防止误清数据，测试启动时会执行 Flyway 重建并校验库名必须为 `test` 或以 `spring_boot_template_test` 开头；同一测试库请勿并发执行多轮测试。

### 常用脚本

`scripts/` 下提供零外部依赖的跨平台脚本（均支持 `--help`）：

| 命令 | 说明 |
| --- | --- |
| `node scripts/doctor.mjs` | 检查本地 JDK 21、Node、pnpm、Docker 版本 |
| `node scripts/format.mjs` | 格式化 `src/` 下 Git 变更的 Java 文件（支持 `--all` 全量格式化） |
| `node scripts/check.mjs` | 执行后端校验门禁 `./mvnw verify`（Error Prone、测试、Spotless 检查，支持透传 Maven 参数） |
| `node scripts/sync-openapi-client.mjs` | 从 OpenAPI 规范生成并类型校验 `openapi-client`（本机后端未启动时自动临时启停） |

## Docker

使用 Docker Compose 一键构建并启动应用与 PostgreSQL（数据库仅在容器内网通信，不占用宿主机 `5432` 端口）：

```sh
docker compose up -d --build
```

可通过环境变量覆盖对外端口与数据库密码（生产环境请设置强密码）：

```sh
APP_PORT=18080 DB_PASSWORD=your-strong-password docker compose up -d --build
```

停止与清理：

```sh
docker compose down      # 保留数据库卷
docker compose down -v   # 同时删除数据库卷
```

单独构建应用镜像（适用于推送仓库或连接外部数据库）：

```sh
docker build -t spring-boot-template .
```
