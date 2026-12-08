#!/usr/bin/env node

import { runMvnw } from './lib/common.mjs';

function printHelp() {
  console.log(`用法: node scripts/check.mjs [选项] [Maven 参数...]

执行后端完整只读校验门禁 ./mvnw verify（含 Error Prone、测试、打包与 spotless:check，不自动格式化）。
未识别的参数将透传给 Maven（如 -Dtest=ArticleApiTest）。

选项:
  -h, --help  显示帮助信息`);
}

function main() {
  const args = process.argv.slice(2);
  const mavenArgs = [];

  for (const arg of args) {
    if (arg === '-h' || arg === '--help') {
      printHelp();
      return;
    }
    mavenArgs.push(arg);
  }

  runMvnw(['verify', ...mavenArgs]);
}

main();
