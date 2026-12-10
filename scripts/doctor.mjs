#!/usr/bin/env node

import path from 'node:path';
import { IS_WINDOWS, captureCommand, getPnpmCommand } from './lib/common.mjs';

const REQUIRED_JDK_MAJOR = 21;
const MIN_NODE_MAJOR = 18;

function printHelp() {
  console.log(`用法: node scripts/doctor.mjs

检查本地开发工具版本（JDK ${REQUIRED_JDK_MAJOR}、PostgreSQL、Node、pnpm、Docker），不连接数据库。

选项:
  -h, --help  显示帮助信息`);
}

function firstNonEmptyLine(text) {
  return (
    text
      .split(/\r?\n/)
      .map((line) => line.trim())
      .find(Boolean) || ''
  );
}

function resolveJavaCommand() {
  const javaHome = process.env.JAVA_HOME?.trim();
  if (javaHome) {
    return {
      command: path.join(javaHome, 'bin', IS_WINDOWS ? 'java.exe' : 'java'),
      source: 'JAVA_HOME',
    };
  }
  return { command: 'java', source: 'PATH' };
}

function checkJdk() {
  const { command, source } = resolveJavaCommand();
  const result = captureCommand(command, ['-version']);
  if (result.error || result.status !== 0) {
    const detail =
      source === 'JAVA_HOME'
        ? `JAVA_HOME 指向的 java 不可用（${command}），请检查 JAVA_HOME 或安装 JDK ${REQUIRED_JDK_MAJOR}`
        : `未检测到 java 命令，请安装 JDK ${REQUIRED_JDK_MAJOR}`;
    return { name: 'JDK', status: 'FAIL', detail };
  }

  const output = `${result.stderr || ''}\n${result.stdout || ''}`;
  const firstLine = firstNonEmptyLine(output);
  const match = output.match(/version\s+"(\d+)(?:\.(\d+))?/);
  const major = match ? Number(match[1]) : null;
  const suffix = source === 'JAVA_HOME' ? ' [JAVA_HOME]' : '';

  if (major !== REQUIRED_JDK_MAJOR) {
    return {
      name: 'JDK',
      status: 'FAIL',
      detail: `${firstLine || '未知版本'}${suffix}（需要 JDK ${REQUIRED_JDK_MAJOR}）`,
    };
  }

  return {
    name: 'JDK',
    status: 'OK',
    detail: `${firstLine}${suffix}`,
  };
}

function checkPostgreSql() {
  const result = captureCommand('psql', ['--version']);
  if (result.error || result.status !== 0) {
    return {
      name: 'PostgreSQL',
      status: 'FAIL',
      detail: '未检测到 psql 命令，请安装 PostgreSQL 并确保 psql 在 PATH 中',
    };
  }
  const output = `${result.stdout || ''}\n${result.stderr || ''}`;
  return {
    name: 'PostgreSQL',
    status: 'OK',
    detail: firstNonEmptyLine(output) || '已安装',
  };
}

function checkNode() {
  const version = process.versions.node;
  const major = Number(version.split('.')[0]);
  if (Number.isNaN(major) || major < MIN_NODE_MAJOR) {
    return {
      name: 'Node',
      status: 'FAIL',
      detail: `v${version}（需要 Node >= ${MIN_NODE_MAJOR}）`,
    };
  }
  return {
    name: 'Node',
    status: 'OK',
    detail: `v${version}`,
  };
}

function checkOptionalTool({ name, command, args, hint }) {
  const result = captureCommand(command, args);
  if (result.error || result.status !== 0) {
    return {
      name,
      status: 'WARN',
      detail: `未安装（${hint}）`,
    };
  }
  const output = `${result.stdout || ''}\n${result.stderr || ''}`;
  return {
    name,
    status: 'OK',
    detail: firstNonEmptyLine(output) || '已安装',
  };
}

function main() {
  const args = process.argv.slice(2);
  if (args.includes('-h') || args.includes('--help')) {
    printHelp();
    return;
  }
  if (args.length > 0) {
    console.error(`未知参数: ${args[0]}`);
    printHelp();
    process.exit(1);
  }

  const results = [
    checkJdk(),
    checkPostgreSql(),
    checkNode(),
    checkOptionalTool({
      name: 'pnpm',
      command: getPnpmCommand(),
      args: ['--version'],
      hint: '同步 openapi-client 时需要',
    }),
    checkOptionalTool({
      name: 'Docker',
      command: 'docker',
      args: ['--version'],
      hint: '构建镜像或使用 compose.yaml 时需要',
    }),
  ];

  const labelWidth = Math.max(...results.map((item) => item.name.length));
  let failCount = 0;
  let warnCount = 0;

  for (const item of results) {
    const tag = `[${item.status}]`.padEnd(6);
    const label = item.name.padEnd(labelWidth);
    console.log(`${tag} ${label} ${item.detail}`);
    if (item.status === 'FAIL') {
      failCount += 1;
    } else if (item.status === 'WARN') {
      warnCount += 1;
    }
  }

  console.log('');
  if (failCount > 0) {
    console.error(`体检未通过：${failCount} 项失败，${warnCount} 项警告。`);
    process.exit(1);
  }
  console.log(
    warnCount > 0
      ? `体检通过（含 ${warnCount} 项可选工具未安装）。`
      : '体检全部通过。'
  );
}

main();
