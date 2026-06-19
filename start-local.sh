#!/bin/bash
# 校园自习室预约系统 - 本地启动脚本
# 用法: bash start-local.sh

echo "=========================================="
echo "  校园自习室预约系统 (CSRS) 本地启动"
echo "=========================================="

BASE_DIR="$(cd "$(dirname "$0")" && pwd)"
BACKEND_DIR="$BASE_DIR/backend"
FRONTEND_DIR="$BASE_DIR/frontend"

# 1. 启动后端服务
echo ""
echo "[1/3] 启动后端微服务..."
echo "  需要先启动: MySQL(3306), Redis(6379), RabbitMQ(5672), Nacos(8848)"
echo "  或使用 docker-compose 只启动基础设施:"
echo "  cd $BASE_DIR/deploy/docker-compose"
echo "  docker compose up -d mysql redis rabbitmq nacos"
echo ""

# 2. 如果没有 Docker，直接用 java -jar 启动
echo "[2/3] 后端服务 JAR 包位置:"
ls -la "$BACKEND_DIR/csrs-services/"*/target/*.jar 2>/dev/null | awk '{print "  " $NF}'

echo ""
echo "[3/3] 前端启动:"
echo "  cd $FRONTEND_DIR && npm run dev"
echo ""
echo "=========================================="
echo "  启动命令示例 (需要先启动基础设施):"
echo "=========================================="
echo ""
echo "# 启动认证服务 (端口随机):"
echo 'java -jar backend/csrs-services/csrs-auth/target/csrs-auth-1.0.0-SNAPSHOT.jar'
echo ""
echo "# 启动前端开发服务器 (端口5173):"
echo "cd frontend && npm run dev"
