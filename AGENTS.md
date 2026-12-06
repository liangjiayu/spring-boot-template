# 开发规范

- Java 改动完成后，运行 `node scripts/format.mjs` 仅对本次新增或修改的文件应用 Spotless 和 google-java-format（支持 `--staged` / `--all`），再运行相关编译或测试；完整后端收尾验证运行 `node scripts/check.mjs`（封装 `./mvnw verify`，覆盖 Error Prone 编译期检查、测试与 `spotless:check`）。
- 后端接口变更且需要验证或更新客户端时，运行 `node scripts/sync-openapi-client.mjs`（支持 `--check` 校验同步状态，本机服务未启动时会自动临时启停后端）。
- 验证功能需要启动或重启本地服务时，直接使用 `./mvnw spring-boot:run`，无需确认。

## 提交规范

- 优先使用中文，标题用一句话概括改动重点
- 单文件且改动单一时，可以只写标题
- 涉及多文件或多个改动点时，优先使用列表描述主要改动
- 如果暂存区有内容，则优先提交暂存区的文件
- 除非用户明确要求提交，否则不要自动执行 commit/push
- 格式：`<type>: <简要说明>`
- type 可使用：
  - `feat`：新功能
  - `fix`：修复 Bug
  - `refactor`：不涉及功能变化的重构
  - `style`：不影响逻辑的样式调整
  - `chore`：构建、依赖、配置等杂项
  - `docs`：文档变更
  - `test`：测试相关变更
  - `perf`：性能优化
