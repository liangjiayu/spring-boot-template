# 用户 CRUD 示例

## 技术栈

| 用途 | 技术 | 说明 |
| --- | --- | --- |
| 后端 | Java 21、Spring Boot 4.1.2、Spring MVC | 提供 REST 接口 |
| 数据访问 | Spring Data JPA、Spring JDBC | JPA 实现用户 CRUD，JDBC 用于准备集成测试数据 |
| 数据库 | PostgreSQL、Flyway | 为应用开发和集成测试分别提供独立数据库，启动时自动执行版本化迁移 |
| 接口文档 | springdoc-openapi 3.2.0、Swagger UI | 生成 OpenAPI 规范并提供接口调试 |
| API 客户端 | TypeScript、`@umijs/openapi` | 从 OpenAPI 规范生成请求代码 |
| 构建与格式化 | Maven Wrapper、Spotless 3.1.0、google-java-format 1.28.0 | 构建项目并统一 Java 代码风格 |
| 集成测试 | Spring Boot Test | 通过真实 HTTP 请求验证接口 |

## 本地启动与热更新

准备 JDK 21 和 PostgreSQL。首次启动前，在本机 PostgreSQL 中创建 `spring_boot_template` 数据库：

```sh
createdb -h localhost -U postgres spring_boot_template
```

应用启动时会通过 Flyway 自动执行 `src/main/resources/db/migration/` 下的迁移脚本。默认连接配置见 `.env.example`，需要覆盖时在启动环境中设置 `DB_URL`、`DB_USERNAME` 和 `DB_PASSWORD`。VS Code 启动调试时会继承编辑器进程的环境变量。

### VS Code

安装 Extension Pack for Java，用 VS Code 打开仓库根目录。等待 Maven 项目导入后，在「运行和调试」中选择 **Spring Boot 本地调试**，按 F5 启动。保存 Java 文件后，VS Code 会自动编译，Spring Boot DevTools 会在同一个 JVM 内重启应用上下文，应用的内存状态会随之重建。

### 命令行

在仓库根目录运行 `./mvnw spring-boot:run`。修改源码或应用配置后，在另一个终端执行 `./mvnw compile`，更新编译输出并触发 DevTools 重启。

应用启动后可访问 `http://localhost:8080/swagger-ui.html` 调试接口。

## 运行集成测试

首次运行前，在本机 PostgreSQL 中创建专用测试库。测试会自动建表。

```sh
createdb -h 127.0.0.1 -U postgres spring_boot_template_test
```

在仓库根目录运行 `./mvnw test`，也可以从 VS Code 的「测试」面板运行。两种方式都会自动加载 `src/test/resources/application-test.yaml`，默认连接 `jdbc:postgresql://127.0.0.1:5432/spring_boot_template_test`，用户名为 `postgres`，密码为空。需要覆盖时，在启动测试的环境中设置 `TEST_DB_URL`、`TEST_DB_USERNAME` 和 `TEST_DB_PASSWORD`。

用户接口测试会在每条用例开始前清空 `public.test_user` 表数据，涉及表结构变更的用例会在结束后通过 Flyway 重建 schema。请使用专用测试库，库名须为 `test` 或以 `spring_boot_template_test` 开头。同一个测试库一次只运行一轮测试。

## 常用脚本

`scripts/` 下提供零外部依赖的 Node.js（`.mjs`）辅助脚本，跨平台支持 macOS / Linux / Windows（均支持 `--help` 查看参数）：

| 脚本 | 说明 |
| --- | --- |
| `node scripts/doctor.mjs` | 检查本地开发工具版本（JDK 21、Node、pnpm、psql、Docker），不连接数据库 |
| `node scripts/format.mjs` | 仅对 Git 新增或修改的 `.java` 文件应用 Spotless（支持 `--staged`、`--all`） |
| `node scripts/check.mjs` | 执行后端校验门禁（封装 `./mvnw verify`，支持透传 Maven 参数） |
| `node scripts/sync-openapi-client.mjs` | 同步并类型校验 `openapi-client`（支持 `--check`；本机服务未启动时自动临时启停后端） |

## 同步 OpenAPI 客户端

后端接口变更后，在仓库根目录执行：

```sh
node scripts/sync-openapi-client.mjs
```

脚本会优先探测 `OPENAPI_SCHEMA_URL`（默认 `http://localhost:8080/v3/api-docs`）；若目标为本机地址且服务未运行，将自动在随机端口临时拉起后端并等待 `/actuator/health` 就绪，完成后自动停服。生成前会清理 `openapi-client/src/services/api/` 旧文件、按需安装依赖，并执行 `tsc --noEmit` 类型校验；CI 中可加 `--check` 校验客户端无未提交变更。

## Docker 打包与 Compose 启动

根目录提供多阶段 `Dockerfile`（JDK 21 构建、精简 JRE 21 非 root 运行、内置 `/actuator/health` 健康检查）和 `compose.yaml`（同时编排 `app` 与 `postgres`，`postgres` 仅在容器内网通信，不占用宿主机 `5432` 端口）。

一键构建镜像并启动整套服务：

```sh
docker compose up -d --build
```

启动后可直接访问 `http://localhost:8080/swagger-ui.html` 或 `http://localhost:8080/actuator/health`。默认可通过环境变量覆盖端口和密码（未设置 `DB_PASSWORD` 时默认使用 `postgres`，上线部署建议通过 `.env` 或环境变量设置强密码）：

```sh
APP_PORT=18080 DB_PASSWORD=your-strong-password docker compose up -d --build
```

停止并清理容器：

```sh
docker compose down      # 保留数据库卷
docker compose down -v   # 同时删除数据库卷
```

如果只需单独构建应用镜像用于推送镜像仓库或接入外部数据库：

```sh
docker build -t spring-boot-template .
```
