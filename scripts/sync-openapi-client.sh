#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
OPENAPI_SCHEMA_URL="${OPENAPI_SCHEMA_URL:-http://localhost:8080/v3/api-docs}"

for cmd in curl pnpm; do
  if ! command -v "$cmd" >/dev/null 2>&1; then
    echo "缺少必要命令: $cmd" >&2
    exit 1
  fi
done

if ! curl -fsS "$OPENAPI_SCHEMA_URL" >/dev/null; then
  echo "无法访问 OpenAPI 文档: $OPENAPI_SCHEMA_URL" >&2
  echo "请先启动后端服务（./mvnw spring-boot:run）或通过 OPENAPI_SCHEMA_URL 指定地址。" >&2
  exit 1
fi

export OPENAPI_SCHEMA_URL
pnpm --dir "$ROOT_DIR/openapi-client" generate
pnpm --dir "$ROOT_DIR/openapi-client" typecheck
