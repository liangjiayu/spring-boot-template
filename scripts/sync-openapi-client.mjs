#!/usr/bin/env node

import { spawn } from 'node:child_process';
import fs from 'node:fs';
import net from 'node:net';
import path from 'node:path';
import {
  IS_WINDOWS,
  ROOT_DIR,
  captureCommand,
  getMvnwCommand,
  getPnpmCommand,
  prepareCommand,
  runCommand,
  runPnpm,
} from './lib/common.mjs';

const DEFAULT_SCHEMA_URL = 'http://localhost:8080/v3/api-docs';
const PROBE_TIMEOUT_MS = 3000;
const STARTUP_TIMEOUT_MS = 90000;
const POLL_INTERVAL_MS = 500;
const CLIENT_DIR = path.join(ROOT_DIR, 'openapi-client');

function printHelp() {
  console.log(`用法: node scripts/sync-openapi-client.mjs [选项]

生成并类型校验 openapi-client 的 TypeScript 客户端代码。
默认访问 OPENAPI_SCHEMA_URL（默认 ${DEFAULT_SCHEMA_URL}）；
当目标为本机地址且未启动时，自动使用随机端口临时拉起后端服务，完成后自动停服。

选项:
  -h, --help  显示帮助信息`);
}

function isLocalHostname(hostname) {
  return (
    hostname === 'localhost' ||
    hostname === '127.0.0.1' ||
    hostname === '::1' ||
    hostname === '[::1]'
  );
}

async function isUrlReachable(url, timeoutMs = PROBE_TIMEOUT_MS) {
  try {
    const response = await fetch(url, {
      signal: AbortSignal.timeout(timeoutMs),
    });
    return response.ok;
  } catch {
    return false;
  }
}

function getFreePort() {
  return new Promise((resolve, reject) => {
    const server = net.createServer();
    server.unref();
    server.on('error', reject);
    server.listen(0, '127.0.0.1', () => {
      const address = server.address();
      const port = typeof address === 'object' && address ? address.port : null;
      server.close((closeErr) => {
        if (closeErr) {
          reject(closeErr);
          return;
        }
        if (!port) {
          reject(new Error('无法获取可用随机端口'));
          return;
        }
        resolve(port);
      });
    });
  });
}

function sleep(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

function waitForExit(child, timeoutMs) {
  if (child.exitCode !== null || child.signalCode !== null) {
    return Promise.resolve(true);
  }
  return new Promise((resolve) => {
    const timer = setTimeout(() => {
      child.off('exit', onExit);
      resolve(false);
    }, timeoutMs);
    function onExit() {
      clearTimeout(timer);
      resolve(true);
    }
    child.once('exit', onExit);
  });
}

async function stopProcessTree(child) {
  if (!child || child.exitCode !== null || child.signalCode !== null) {
    return;
  }

  if (IS_WINDOWS) {
    runCommand('taskkill', ['/pid', String(child.pid), '/t', '/f'], {
      stdio: 'ignore',
      allowFailure: true,
    });
    await waitForExit(child, 5000);
    return;
  }

  try {
    process.kill(-child.pid, 'SIGTERM');
  } catch {
    try {
      child.kill('SIGTERM');
    } catch {
      return;
    }
  }

  const exited = await waitForExit(child, 8000);
  if (!exited) {
    try {
      process.kill(-child.pid, 'SIGKILL');
    } catch {
      try {
        child.kill('SIGKILL');
      } catch {
        // ignore
      }
    }
    await waitForExit(child, 3000);
  }
}

async function startTempBackend(parsedUrl, onSpawn) {
  const port = await getFreePort();
  const baseUrl = `http://127.0.0.1:${port}`;
  const healthUrl = `${baseUrl}/actuator/health`;
  const schemaUrl = `${baseUrl}${parsedUrl.pathname}${parsedUrl.search}`;
  const mvnw = getMvnwCommand();

  console.log(
    `未检测到运行中的本地服务，正在使用临时端口 ${port} 启动后端...`
  );

  const recentLogs = [];
  const pushLogs = (chunk) => {
    const lines = chunk.toString('utf8').split(/\r?\n/).filter(Boolean);
    recentLogs.push(...lines);
    if (recentLogs.length > 80) {
      recentLogs.splice(0, recentLogs.length - 80);
    }
  };

  const prepared = prepareCommand(mvnw, [
    'spring-boot:run',
    `-Dspring-boot.run.arguments=--server.port=${port}`,
  ]);
  const child = spawn(prepared.command, prepared.args, {
    cwd: ROOT_DIR,
    env: process.env,
    detached: !IS_WINDOWS,
    stdio: ['ignore', 'pipe', 'pipe'],
    ...prepared.options,
  });
  onSpawn?.(child);

  let spawnError = null;
  child.once('error', (error) => {
    spawnError = error;
  });
  child.stdout?.on('data', pushLogs);
  child.stderr?.on('data', pushLogs);

  const deadline = Date.now() + STARTUP_TIMEOUT_MS;
  while (Date.now() < deadline) {
    if (spawnError) {
      throw new Error(`启动临时后端服务失败: ${spawnError.message}`);
    }

    if (child.exitCode !== null || child.signalCode !== null) {
      console.error('临时后端服务启动失败，最近日志如下：');
      if (recentLogs.length > 0) {
        console.error(recentLogs.join('\n'));
      }
      throw new Error(
        `后端服务异常退出（code=${child.exitCode}, signal=${child.signalCode}）`
      );
    }

    if (
      (await isUrlReachable(healthUrl, 1500)) &&
      (await isUrlReachable(schemaUrl, 3000))
    ) {
      console.log(`临时后端服务已就绪: ${schemaUrl}`);
      return { child, schemaUrl };
    }

    await sleep(POLL_INTERVAL_MS);
  }

  console.error('等待临时后端服务就绪超时，最近日志如下：');
  if (recentLogs.length > 0) {
    console.error(recentLogs.join('\n'));
  }
  throw new Error(`临时后端服务在 ${STARTUP_TIMEOUT_MS / 1000}s 内未就绪`);
}

function runPnpmOrFail(args, options = {}) {
  const result = runPnpm(args, { ...options, allowFailure: true });
  if (result.error) {
    console.error(`执行命令失败: ${getPnpmCommand()} (${result.error.message})`);
    process.exitCode = 1;
    return false;
  }
  if (result.status !== 0) {
    process.exitCode = result.status ?? 1;
    return false;
  }
  return true;
}

function ensurePnpmReady() {
  const probe = captureCommand(getPnpmCommand(), ['--version']);
  if (probe.error || probe.status !== 0) {
    console.error('缺少必要命令: pnpm（请先安装 pnpm 后再同步 OpenAPI 客户端）');
    process.exit(1);
  }

  const nodeModulesDir = path.join(CLIENT_DIR, 'node_modules');
  if (!fs.existsSync(nodeModulesDir)) {
    console.log('检测到 openapi-client/node_modules 缺失，正在安装依赖...');
    runPnpm(['--dir', CLIENT_DIR, 'install', '--frozen-lockfile']);
  }
}

async function main() {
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

  const configuredUrl = process.env.OPENAPI_SCHEMA_URL || DEFAULT_SCHEMA_URL;
  let parsedUrl;
  try {
    parsedUrl = new URL(configuredUrl);
  } catch {
    console.error(`OPENAPI_SCHEMA_URL 格式无效: ${configuredUrl}`);
    process.exit(1);
  }

  ensurePnpmReady();

  let effectiveSchemaUrl = configuredUrl;
  let tempBackend = null;
  let cleanupPromise = null;

  const cleanup = () => {
    if (cleanupPromise) {
      return cleanupPromise;
    }
    if (
      !tempBackend ||
      tempBackend.exitCode !== null ||
      tempBackend.signalCode !== null
    ) {
      tempBackend = null;
      return Promise.resolve();
    }
    const target = tempBackend;
    cleanupPromise = (async () => {
      console.log('正在停止临时后端服务...');
      await stopProcessTree(target);
      tempBackend = null;
    })();
    return cleanupPromise;
  };

  const handleSignal = (signal) => {
    cleanup().finally(() => {
      process.exit(signal === 'SIGINT' ? 130 : 143);
    });
  };

  process.on('SIGINT', handleSignal);
  process.on('SIGTERM', handleSignal);

  try {
    const reachable = await isUrlReachable(effectiveSchemaUrl);
    if (!reachable) {
      if (!isLocalHostname(parsedUrl.hostname)) {
        console.error(`无法访问 OpenAPI 文档: ${effectiveSchemaUrl}`);
        process.exitCode = 1;
        return;
      }
      const started = await startTempBackend(parsedUrl, (child) => {
        tempBackend = child;
      });
      effectiveSchemaUrl = started.schemaUrl;
    }

    const generateEnv = {
      ...process.env,
      OPENAPI_SCHEMA_URL: effectiveSchemaUrl,
    };
    if (!runPnpmOrFail(['--dir', CLIENT_DIR, 'generate'], { env: generateEnv })) {
      return;
    }
    runPnpmOrFail(['--dir', CLIENT_DIR, 'typecheck']);
  } finally {
    process.off('SIGINT', handleSignal);
    process.off('SIGTERM', handleSignal);
    await cleanup();
  }
}

main().catch((error) => {
  console.error(error instanceof Error ? error.message : String(error));
  process.exit(1);
});
