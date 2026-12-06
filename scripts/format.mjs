#!/usr/bin/env node

import fs from 'node:fs';
import path from 'node:path';
import {
  ROOT_DIR,
  captureCommand,
  escapeRegex,
  runMvnw,
} from './lib/common.mjs';

function printHelp() {
  console.log(`用法: node scripts/format.mjs [选项]

仅对新增或修改的 Java 文件应用 Spotless（google-java-format）。

选项:
  --staged    仅格式化 Git 暂存区中的新增/修改 .java 文件
  --all       对全项目 Java 文件执行 spotless:apply
  -h, --help  显示帮助信息`);
}

function getGitNullPaths(args) {
  const result = captureCommand('git', args);
  if (result.error || result.status !== 0) {
    const detail = result.error?.message || result.stderr?.trim() || '未知错误';
    console.error(`读取 Git 变更文件失败: ${detail}`);
    process.exit(1);
  }
  return result.stdout.split('\0').filter(Boolean);
}

function collectChangedJavaFiles({ stagedOnly }) {
  const files = new Set();

  for (const file of getGitNullPaths([
    'diff',
    '--cached',
    '--name-only',
    '--diff-filter=ACMR',
    '-z',
  ])) {
    files.add(file);
  }

  if (!stagedOnly) {
    for (const file of getGitNullPaths([
      'diff',
      '--name-only',
      '--diff-filter=ACMR',
      '-z',
    ])) {
      files.add(file);
    }
    for (const file of getGitNullPaths([
      'ls-files',
      '--others',
      '--exclude-standard',
      '-z',
    ])) {
      files.add(file);
    }
  }

  return [...files]
    .filter((relPath) => relPath.endsWith('.java'))
    .filter((relPath) => fs.existsSync(path.join(ROOT_DIR, relPath)))
    .sort();
}

function toSpotlessFileRegex(relPath) {
  const normalized = relPath.replace(/\\/g, '/');
  const escaped = normalized
    .split('/')
    .map((segment) => escapeRegex(segment))
    .join('[\\\\/]');
  return `.*${escaped}$`;
}

function main() {
  const args = process.argv.slice(2);
  let all = false;
  let stagedOnly = false;

  for (const arg of args) {
    if (arg === '-h' || arg === '--help') {
      printHelp();
      return;
    }
    if (arg === '--all') {
      all = true;
      continue;
    }
    if (arg === '--staged') {
      stagedOnly = true;
      continue;
    }
    console.error(`未知参数: ${arg}`);
    printHelp();
    process.exit(1);
  }

  if (all && stagedOnly) {
    console.error('--all 与 --staged 不能同时使用。');
    process.exit(1);
  }

  if (all) {
    console.log('对全项目 Java 文件执行 Spotless 格式化...');
    runMvnw(['spotless:apply']);
    return;
  }

  const javaFiles = collectChangedJavaFiles({ stagedOnly });
  if (javaFiles.length === 0) {
    console.log(
      stagedOnly
        ? '暂存区没有需要格式化的 .java 文件。'
        : '当前工作区没有需要格式化的 .java 文件。'
    );
    return;
  }

  console.log(`即将格式化 ${javaFiles.length} 个 Java 文件:`);
  for (const file of javaFiles) {
    console.log(`  - ${file}`);
  }

  const spotlessFiles = javaFiles.map(toSpotlessFileRegex).join(',');
  runMvnw(['spotless:apply', `-DspotlessFiles=${spotlessFiles}`]);
}

main();
