import { spawnSync } from 'node:child_process';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));

export const ROOT_DIR = path.resolve(__dirname, '..', '..');
export const IS_WINDOWS = process.platform === 'win32';

export function getMvnwCommand() {
  return path.join(ROOT_DIR, IS_WINDOWS ? 'mvnw.cmd' : 'mvnw');
}

export function getPnpmCommand() {
  return IS_WINDOWS ? 'pnpm.cmd' : 'pnpm';
}

export function needsShell(command) {
  return IS_WINDOWS && /\.(cmd|bat)$/i.test(command);
}

function quoteCmdArg(arg) {
  if (arg.length === 0) {
    return '""';
  }
  if (/^[A-Za-z0-9_./:\\-]+$/.test(arg)) {
    return arg;
  }
  const escaped = arg
    .replace(/(\\*)"/g, '$1$1\\"')
    .replace(/(\\+)$/, '$1$1');
  return `"${escaped}"`;
}

export function prepareCommand(command, args = []) {
  if (!needsShell(command)) {
    return { command, args, options: {} };
  }
  const commandLine = [quoteCmdArg(command), ...args.map(quoteCmdArg)].join(
    ' '
  );
  return {
    command: process.env.ComSpec || 'cmd.exe',
    args: ['/d', '/s', '/c', `"${commandLine}"`],
    options: { windowsVerbatimArguments: true },
  };
}

export function runCommand(command, args, options = {}) {
  const {
    cwd = ROOT_DIR,
    env = process.env,
    stdio = 'inherit',
    allowFailure = false,
  } = options;

  const prepared = prepareCommand(command, args);
  const result = spawnSync(prepared.command, prepared.args, {
    cwd,
    env,
    stdio,
    ...prepared.options,
  });

  if (result.error) {
    if (allowFailure) {
      return result;
    }
    console.error(`执行命令失败: ${command} (${result.error.message})`);
    process.exit(1);
  }

  if (result.status !== 0 && !allowFailure) {
    process.exit(result.status ?? 1);
  }

  return result;
}

export function captureCommand(command, args, options = {}) {
  const { cwd = ROOT_DIR, env = process.env } = options;
  const prepared = prepareCommand(command, args);
  return spawnSync(prepared.command, prepared.args, {
    cwd,
    env,
    encoding: 'utf8',
    stdio: ['ignore', 'pipe', 'pipe'],
    ...prepared.options,
  });
}

export function runMvnw(args, options = {}) {
  return runCommand(getMvnwCommand(), args, options);
}

export function runPnpm(args, options = {}) {
  return runCommand(getPnpmCommand(), args, options);
}

export function escapeRegex(value) {
  return value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}
