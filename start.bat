@echo off
chcp 65001 >nul
echo ==========================================
echo   校园自习室预约系统 (CSRS) 一键启动
echo ==========================================
echo.

cd /d "%~dp0deploy\docker-compose"

echo [1/2] 启动所有容器...
docker compose up -d
if %ERRORLEVEL% NEQ 0 (
    echo 启动失败！请检查 Docker Desktop 是否在运行。
    pause
    exit /b 1
)

echo.
echo [2/2] 等待服务就绪（约60秒）...
timeout /t 60 /nobreak >nul

echo.
echo ==========================================
echo   启动完成！访问地址：
echo ==========================================
echo   前端页面：  http://localhost
echo   Nacos控制台：http://localhost:8848/nacos
echo   Grafana：   http://localhost:3000
echo   Prometheus：http://localhost:9090
echo ==========================================
echo.
echo 查看容器状态：docker ps
echo 查看服务日志：docker logs 容器名 --tail 50
echo 停止所有服务：docker compose down
echo.

pause
