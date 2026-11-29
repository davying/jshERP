#!/usr/bin/env bash
# 后端一键打包并发布到生产机
# 用法：./scripts/deploy-backend.sh
# 可选：SKIP_BUILD=1 ./scripts/deploy-backend.sh
# 可选环境变量：DEPLOY_HOST / DEPLOY_PORT / DEPLOY_USER / DEPLOY_DIR / DEPLOY_SSH_PASS

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
BOOT_DIR="$ROOT_DIR/jshERP-boot"
LOCAL_JAR="$BOOT_DIR/target/jshERP.jar"

DEPLOY_HOST="${DEPLOY_HOST:-121.41.100.77}"
DEPLOY_PORT="${DEPLOY_PORT:-6022}"
DEPLOY_USER="${DEPLOY_USER:-root}"
DEPLOY_DIR="${DEPLOY_DIR:-/data/jsh/back}"
REMOTE_JAR_NAME="jshERP.jar"
SKIP_BUILD="${SKIP_BUILD:-0}"

# 强制 JDK 8（项目 Lombok / Spring Boot 2.3 不兼容高版本 JDK）
if [[ -z "${JAVA_HOME:-}" || ! -x "${JAVA_HOME}/bin/java" ]]; then
  if [[ -d "/Library/Java/JavaVirtualMachines/jdk1.8.0_351.jdk/Contents/Home" ]]; then
    export JAVA_HOME="/Library/Java/JavaVirtualMachines/jdk1.8.0_351.jdk/Contents/Home"
  elif [[ -d "/Library/Java/JavaVirtualMachines/jdk1.8.0_211.jdk/Contents/Home" ]]; then
    export JAVA_HOME="/Library/Java/JavaVirtualMachines/jdk1.8.0_211.jdk/Contents/Home"
  elif command -v /usr/libexec/java_home >/dev/null 2>&1; then
    export JAVA_HOME="$(/usr/libexec/java_home -v 1.8 2>/dev/null || true)"
  fi
fi
if [[ -z "${JAVA_HOME:-}" || ! -x "${JAVA_HOME}/bin/java" ]]; then
  echo "未找到 JDK 1.8，请安装或手动 export JAVA_HOME=.../jdk1.8..."
  exit 1
fi
export PATH="$JAVA_HOME/bin:$PATH"
echo "==> 使用 JAVA_HOME=$JAVA_HOME"
java -version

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
  echo "==> Maven 打包（JDK 1.8）"
  (cd "$BOOT_DIR" && mvn -DskipTests clean package)
else
  echo "==> 跳过打包（SKIP_BUILD=1）"
fi

if [[ ! -f "$LOCAL_JAR" ]]; then
  echo "找不到打包产物: $LOCAL_JAR"
  exit 1
fi

TS="$(date +%Y%m%d%H%M%S)"
REMOTE_BAK="${REMOTE_JAR_NAME}.${TS}"
TMP_REMOTE="/tmp/jshERP.${TS}.jar"
REMOTE_SCRIPT="/tmp/jshERP-deploy-${TS}.sh"

# 远端脚本单独生成，避免 expect/Tcl 把 [ -f ... ] 当命令解析
cat > /tmp/jshERP-deploy-local.sh << REMOTE
#!/bin/bash
set -e
cd '${DEPLOY_DIR}'
if test -f '${REMOTE_JAR_NAME}'; then
  cp -a '${REMOTE_JAR_NAME}' '${REMOTE_BAK}'
  echo "backed_up=${REMOTE_BAK}"
else
  echo "no_old_jar"
fi
mv -f '${TMP_REMOTE}' '${REMOTE_JAR_NAME}'
ls -lh '${REMOTE_JAR_NAME}' || true
test -f '${REMOTE_BAK}' && ls -lh '${REMOTE_BAK}' || true
sh start.sh restart
sleep 2
sh start.sh status || true
ps aux | grep jshERP.jar | grep -v grep | head -3
REMOTE

echo "==> 上传 jar + 远端脚本"
expect <<EOF
set timeout 600
spawn scp -o StrictHostKeyChecking=no -o PreferredAuthentications=password -o PubkeyAuthentication=no -P ${DEPLOY_PORT} "${LOCAL_JAR}" /tmp/jshERP-deploy-local.sh ${DEPLOY_USER}@${DEPLOY_HOST}:/tmp/
expect {
  -re "(?i)password:" { send "${DEPLOY_SSH_PASS}\r" }
  timeout { puts "SCP 超时"; exit 1 }
}
expect {
  eof {}
  timeout { puts "SCP 等待结束超时"; exit 1 }
}
EOF

# scp 多文件到 /tmp/ 后，jar 名仍是 jshERP.jar，需再改成带时间戳的临时名；远端脚本也改名
echo "==> 远端执行备份/替换/重启"
expect <<EOF
set timeout 180
spawn ssh -o StrictHostKeyChecking=no -o PreferredAuthentications=password -o PubkeyAuthentication=no -p ${DEPLOY_PORT} ${DEPLOY_USER}@${DEPLOY_HOST} "mv -f /tmp/jshERP.jar ${TMP_REMOTE}; mv -f /tmp/jshERP-deploy-local.sh ${REMOTE_SCRIPT}; bash ${REMOTE_SCRIPT}; rm -f ${REMOTE_SCRIPT}"
expect {
  -re "(?i)password:" { send "${DEPLOY_SSH_PASS}\r" }
  timeout { puts "SSH 超时"; exit 1 }
}
expect {
  eof {}
  timeout { puts "SSH 等待结束超时"; exit 1 }
}
EOF

rm -f /tmp/jshERP-deploy-local.sh
echo "==> 发布完成: ${DEPLOY_DIR}/${REMOTE_JAR_NAME}（备份 ${REMOTE_BAK}）"
