#!/usr/bin/env node

import { runMvnw } from './lib/common.mjs';

function printHelp() {
  console.log(`用法: node scripts/check.mjs [Maven 参数...]

执行后端校验门禁（当前封装 ./mvnw verify，覆盖 Error Prone、集成测试与 spotless:check）。
未识别的参数将透传给 ./mvnw verify。

选项:
  -h, --help  显示帮助信息`);
}

function main() {
  const args = process.argv.slice(2);
  if (args.includes('-h') || args.includes('--help')) {
    printHelp();
    return;
  }

  runMvnw(['verify', ...args]);
}

main();
