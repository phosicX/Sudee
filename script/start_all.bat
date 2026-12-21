@echo off
setlocal
set "ROOT=%~dp0.."

echo Starting Sudee backend on http://127.0.0.1:1221 ...
start "Sudee Backend" /D "%ROOT%\backend" cmd /k call mvnw.cmd spring-boot:run

if not exist "%ROOT%\frontend\node_modules" (
  echo Installing frontend dependencies ...
  pushd "%ROOT%\frontend"
  call npm install
  popd
)
echo Starting Sudee frontend on http://127.0.0.1:1220 ...
start "Sudee Frontend" /D "%ROOT%\frontend" cmd /k npm run dev

echo Both windows are starting. Wait for 1221 and 1220 to become ready, then open http://127.0.0.1:1220
endlocal
