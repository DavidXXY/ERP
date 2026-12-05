#!/bin/bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
BUILD_TIME="$(date '+%Y-%m-%d %H:%M:%S')"

# 统一使用 JDK 17：本机默认 JDK 过新会让 Mockito/Byte Buddy 无法 mock
if [[ -z "${JAVA_HOME:-}" ]] && command -v /usr/libexec/java_home >/dev/null 2>&1; then
  JAVA_HOME="$(/usr/libexec/java_home -v 17 2>/dev/null || true)"
  export JAVA_HOME
fi

echo "═══════════════════════════════════════════"
echo "  工程运维 ERP — 生产构建"
echo "  构建时间: $BUILD_TIME"
echo "═══════════════════════════════════════════"
echo ""

# ── 全量发布门禁 ──
echo "▸ 校验前端、移动端与测试 ……"
cd "$ROOT_DIR"
npm run verify

# ── 后端构建 ──
echo "▸ 构建后端 (Spring Boot + Maven) ……"
cd "$ROOT_DIR/services/api"

mvn clean verify -q
BACKEND_JAR="$ROOT_DIR/services/api/target/ops-erp-api-0.1.0.jar"

if [ -f "$BACKEND_JAR" ]; then
  JAR_SIZE=$(du -h "$BACKEND_JAR" | cut -f1)
  echo "  ✅ 后端构建完成: $JAR_SIZE"
else
  echo "  ❌ 后端 JAR 未生成，构建失败"
  exit 1
fi

echo ""

FRONTEND_DIST="$ROOT_DIR/apps/admin/dist"
SUPPLIER_DIST="$ROOT_DIR/apps/supplier-portal/dist"
MOBILE_H5_DIST="$ROOT_DIR/apps/mobile/dist/build/h5"
for pair in "管理后台:$FRONTEND_DIST" "供应商门户:$SUPPLIER_DIST" "移动端 H5:$MOBILE_H5_DIST"; do
  name="${pair%%:*}"
  dist="${pair#*:}"
  if [ -d "$dist" ]; then
    DIST_SIZE=$(du -sh "$dist" | cut -f1)
    echo "  ✅ $name 构建完成: $DIST_SIZE"
  else
    echo "  ❌ $name dist/ 未生成，构建失败"
    exit 1
  fi
done

echo ""
echo "═══════════════════════════════════════════"
echo "  构建产物"
echo "═══════════════════════════════════════════"
echo "  后端 JAR: $BACKEND_JAR"
echo "  管理后台: $FRONTEND_DIST/"
echo "  供应商门户: $SUPPLIER_DIST/"
echo "  移动端 H5: $MOBILE_H5_DIST/"
echo "  后端配置: services/api/src/main/resources/application-prod.yml"
echo "  Nginx 配置: deploy/ops-erp.nginx.conf / deploy/ops-erp-ports.nginx.conf"
echo "  Systemd 单元: deploy/ops-erp-api.service"
echo "  Docker 环境: deploy/docker-compose.yml"
echo ""
echo "  部署方式选择:"
echo "    1) docker compose up -d    — Docker 一键部署（推荐）"
echo "    2) 手动部署                  — 复制 JAR + dist/ 到服务器"
echo "═══════════════════════════════════════════"
