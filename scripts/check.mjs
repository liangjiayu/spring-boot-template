#!/usr/bin/env node

import { runMvnw } from './lib/common.mjs';

function printHelp() {
  console.log(`用法: node scripts/check.mjs [选项] [Maven 参数...]

执行后端只读校验门禁（不自动格式化）。
未识别的参数将透传给 Maven（如 -Dtest=ArticleApiTest）。

选项:
  --fast      仅执行编译、Error Prone 与测试，跳过打包与格式检查（./mvnw test）
  -h, --help  显示帮助信息

默认（无选项）执行完整校验 ./mvnw verify（含 Error Prone、集成测试、打包与 spotless:check）。`);
}

function main() {
  const args = process.argv.slice(2);
  let fast = false;
  const mavenArgs = [];

  for (const arg of args) {
    if (arg === '-h' || arg === '--help') {
      printHelp();
      return;
    }
    if (arg === '--fast') {
      fast = true;
      continue;
    }
    mavenArgs.push(arg);
  }

  runMvnw([fast ? 'test' : 'verify', ...mavenArgs]);
}

main();
