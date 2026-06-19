@echo off
chcp 65001 >/dev/null
echo ==========================================
echo   校园自习室预约系统 (CSRS) 本地启动
echo ==========================================
echo.
echo 后端 JAR 包:
dir /b backend\csrs-services\*-*\target\*.jar 2>/dev/null
echo.
echo 前端开发服务器:
echo   cd frontend ^&^& npm run dev
echo.
echo 基础设施 (需要Docker Desktop):
echo   cd deploy\docker-compose
echo   docker compose up -d mysql redis rabbitmq nacos
