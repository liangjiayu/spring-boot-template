# 开发规范

- Java 改动完成后，运行 `node scripts/format.mjs` 仅对 `src/` 下本次新增或修改的文件应用 Spotless 和 google-java-format（支持 `--all`），再运行相关编译或测试；完整后端收尾验证运行 `node scripts/check.mjs`（封装 `./mvnw verify`，覆盖 Error Prone 编译期检查、测试与 `spotless:check`）。
- 后端接口变更且需要验证或更新客户端时，运行 `node scripts/sync-openapi-client.mjs`（本机服务未启动时会自动临时启停后端，完成生成与类型校验）。
- 验证功能需要启动或重启本地服务时，直接使用 `./mvnw spring-boot:run`，无需确认。

## 提交规范

- 除非用户明确要求，否则不自动执行 commit 或 push
- 暂存区已有变更时，优先提交暂存区文件
- 优先使用中文，表述精简，聚焦改动重点，不写实现细节
- 单一改动仅写标题；多个独立改动用简短列表补充，每条一句话
- 格式：`<type>: <简要说明>`
- `type` 可选值：
  - `feat`：新功能
  - `fix`：修复 Bug
  - `refactor`：不涉及功能变化的重构
  - `style`：不影响逻辑的样式调整
  - `chore`：构建、依赖、配置等杂项
  - `docs`：文档变更
  - `test`：测试相关变更
  - `perf`：性能优化