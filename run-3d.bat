@echo off
cd /d "%~dp0prototype-3d"
start "" http://localhost:5173
npm run dev -- --port 5173 --strictPort
