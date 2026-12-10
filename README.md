# spring-boot-template

![Java 21](https://img.shields.io/badge/Java-21-007396)
![Spring Boot 4](https://img.shields.io/badge/Spring%20Boot-4-6DB33F)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1)

开箱即用的 Spring Boot 后端项目模板，内置接口基础设施、OpenAPI 客户端同步、质量门禁与容器化编排。

## 特性

- **开箱即用**：依赖精简、无过度封装，拉取后即可直接开展业务开发。
- **接口规范**：统一异常与分页响应，内置请求追踪与访问日志。
- **契约同步**：一键从 OpenAPI 生成并类型校验 TypeScript 客户端。
- **质量门禁**：内置 Error Prone 静态检查、Spotless 格式化与真实 HTTP 集成测试。

## 技术栈

| 领域 | 选型 |
| --- | --- |
| 后端 | Java 21、Spring Boot 4 |
| 数据层 | Spring Data JPA、PostgreSQL、Flyway |
| 接口与客户端 | springdoc-openapi、TypeScript（`@umijs/openapi`） |
| 代码质量 | Error Prone、Spotless |

## 快速开始

### 环境要求

- JDK 21、PostgreSQL
- Node.js 18+、pnpm（仅运行辅助脚本或生成 OpenAPI 客户端时需要）

可运行 `node scripts/doctor.mjs` 检查本地工具版本。

### 本地启动

创建本地开发数据库并启动应用（首次启动会自动执行 Flyway 迁移）：

```sh
createdb -h localhost -U postgres spring_boot_template
./mvnw spring-boot:run
```

默认配置见 [application.yaml](src/main/resources/application.yaml)，可通过 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD` 覆盖数据库连接。

启动后可访问：

- Swagger UI：`http://localhost:8080/swagger-ui.html`
- OpenAPI JSON：`http://localhost:8080/v3/api-docs`
- 健康检查：`http://localhost:8080/actuator/health`

### 运行测试

首次运行前创建专用测试库，随后执行测试：

```sh
createdb -h localhost -U postgres spring_boot_template_test
./mvnw test
```

测试配置见 [application-test.yaml](src/test/resources/application-test.yaml)，支持通过 `TEST_DB_URL`、`TEST_DB_USERNAME`、`TEST_DB_PASSWORD` 覆盖。为防止误清数据，测试启动时会执行 Flyway 重建并校验库名必须为 `test` 或以 `spring_boot_template_test` 开头；同一测试库请勿并发执行多轮测试。

## 常用命令

### Maven 命令

以下为常用 Java / Maven 命令（Windows 请将 `./mvnw` 替换为 `mvnw.cmd`）：

| 命令 | 说明 |
| --- | --- |
| `./mvnw spring-boot:run` | 启动本地开发服务 |
| `./mvnw compile` | 编译代码（含 Error Prone 检查，运行中可触发 DevTools 热重启） |
| `./mvnw test` | 运行集成测试（支持 `-Dtest=ArticleApiTest` 指定单个测试） |
| `./mvnw package` | 打包可执行 JAR 到 `target/`（可加 `-DskipTests` 跳过测试） |
| `./mvnw clean` | 清理 `target/` 构建产物 |

### 辅助脚本

`scripts/` 下提供零外部依赖的跨平台脚本（均支持 `--help`）：

| 命令 | 说明 |
| --- | --- |
| `node scripts/doctor.mjs` | 检查本地 JDK 21、PostgreSQL、Node、pnpm、Docker 版本 |
| `node scripts/format.mjs` | 格式化 `src/` 下 Git 变更的 Java 文件（支持 `--all` 全量格式化） |
| `node scripts/check.mjs` | 执行后端校验 `./mvnw verify`（Error Prone、测试、Spotless 检查） |
| `node scripts/sync-openapi-client.mjs` | 生成并类型校验 `openapi-client`（后端未启动时自动临时启停） |

## Docker

使用 Docker Compose 构建并启动应用与 PostgreSQL（数据库仅在容器内网通信，不占用宿主机 `5432` 端口）：

```sh
docker compose up -d --build            # 构建并启动
docker compose down                     # 停止并保留数据卷
docker compose down -v                  # 停止并删除数据卷
docker build -t spring-boot-template .  # 单独构建应用镜像
```

配置见 [compose.yaml](compose.yaml)，可通过 `APP_PORT`、`DB_PASSWORD` 覆盖对外端口与数据库密码（生产环境请设置强密码）。
