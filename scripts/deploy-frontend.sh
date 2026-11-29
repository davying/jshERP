#!/usr/bin/env bash
# 前端一键打包并发布到生产机
# 用法：./scripts/deploy-frontend.sh
# 可选：SKIP_BUILD=1 ./scripts/deploy-frontend.sh
# 可选环境变量：DEPLOY_HOST / DEPLOY_PORT / DEPLOY_USER / DEPLOY_PAGE_DIR / DEPLOY_SSH_PASS

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
WEB_DIR="$ROOT_DIR/ysld-web-new"
LOCAL_DIST="$WEB_DIR/dist"

DEPLOY_HOST="${DEPLOY_HOST:-121.41.100.77}"
DEPLOY_PORT="${DEPLOY_PORT:-6022}"
DEPLOY_USER="${DEPLOY_USER:-root}"
DEPLOY_PAGE_DIR="${DEPLOY_PAGE_DIR:-/data/jsh/page}"
SKIP_BUILD="${SKIP_BUILD:-0}"

# nvm + Node 14
export NVM_DIR="${NVM_DIR:-$HOME/.nvm}"
if [[ -s "$NVM_DIR/nvm.sh" ]]; then
  # shellcheck disable=SC1090
  . "$NVM_DIR/nvm.sh"
else
  echo "未找到 nvm：$NVM_DIR/nvm.sh"
  exit 1
fi
echo "==> nvm use 14"
nvm use 14
echo "==> node $(node -v) / npm $(npm -v)"

if [[ -z "${DEPLOY_SSH_PASS:-}" ]]; then
  printf "请输入服务器密码: "
  read -r -s DEPLOY_SSH_PASS
  echo ""
  if [[ -z "${DEPLOY_SSH_PASS}" ]]; then
    echo "密码不能为空"
    exit 1
  fi
  export DEPLOY_SSH_PASS
fi

if ! command -v expect >/dev/null 2>&1; then
  echo "需要 expect（macOS 一般自带）。未找到 expect，退出。"
  exit 1
fi

if [[ "$SKIP_BUILD" != "1" ]]; then
  echo "==> 前端打包"
  cd "$WEB_DIR"
  if [[ -f yarn.lock ]] && command -v yarn >/dev/null 2>&1; then
    yarn build
  else
    npm run build
  fi
else
  echo "==> 跳过打包（SKIP_BUILD=1）"
fi

if [[ ! -d "$LOCAL_DIST" || ! -f "$LOCAL_DIST/index.html" ]]; then
  echo "找不到打包产物: $LOCAL_DIST/index.html"
  exit 1
fi

TS="$(date +%Y%m%d%H%M%S)"
REMOTE_BAK="dist.${TS}"
TMP_TGZ="/tmp/jsh-page-dist.${TS}.tgz"
REMOTE_SCRIPT="/tmp/jsh-page-deploy-${TS}.sh"

echo "==> 压缩本地 dist"
tar -C "$LOCAL_DIST" -czf "/tmp/jsh-page-dist-local.tgz" .

# 远端脚本：备份 dist -> dist.时间戳，再解压新包
cat > /tmp/jsh-page-deploy-local.sh << REMOTE
#!/bin/bash
set -e
PAGE_DIR='${DEPLOY_PAGE_DIR}'
cd "\$PAGE_DIR"
if test -d dist; then
  mv dist '${REMOTE_BAK}'
  echo "backed_up=${REMOTE_BAK}"
else
  echo "no_old_dist"
fi
mkdir -p dist
tar -xzf '${TMP_TGZ}' -C dist
rm -f '${TMP_TGZ}'
ls -la dist | head -20
test -f dist/index.html && echo "deploy_ok=index.html"
REMOTE

echo "==> 上传 dist 包 + 远端脚本"
expect <<EOF
set timeout 600
spawn scp -o StrictHostKeyChecking=no -o PreferredAuthentications=password -o PubkeyAuthentication=no -P ${DEPLOY_PORT} /tmp/jsh-page-dist-local.tgz /tmp/jsh-page-deploy-local.sh ${DEPLOY_USER}@${DEPLOY_HOST}:/tmp/
expect {
  -re "(?i)password:" { send "${DEPLOY_SSH_PASS}\r" }
  timeout { puts "SCP 超时"; exit 1 }
}
expect {
  eof {}
  timeout { puts "SCP 等待结束超时"; exit 1 }
}
EOF

echo "==> 远端备份 dist 并替换"
expect <<EOF
set timeout 180
spawn ssh -o StrictHostKeyChecking=no -o PreferredAuthentications=password -o PubkeyAuthentication=no -p ${DEPLOY_PORT} ${DEPLOY_USER}@${DEPLOY_HOST} "mv -f /tmp/jsh-page-dist-local.tgz ${TMP_TGZ}; mv -f /tmp/jsh-page-deploy-local.sh ${REMOTE_SCRIPT}; bash ${REMOTE_SCRIPT}; rm -f ${REMOTE_SCRIPT}"
expect {
  -re "(?i)password:" { send "${DEPLOY_SSH_PASS}\r" }
  timeout { puts "SSH 超时"; exit 1 }
}
expect {
  eof {}
  timeout { puts "SSH 等待结束超时"; exit 1 }
}
EOF

rm -f /tmp/jsh-page-dist-local.tgz /tmp/jsh-page-deploy-local.sh
echo "==> 前端发布完成: ${DEPLOY_PAGE_DIR}/dist （备份 ${DEPLOY_PAGE_DIR}/${REMOTE_BAK}）"
