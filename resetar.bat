@echo off
rem Volta o EmiteJa ao estado inicial: apaga os dados gravados.
rem Na proxima execucao, o sistema recria as motos e os clientes de demonstracao.
chcp 65001 >nul
cd /d "%~dp0"

if exist dados\emiteja.json del /q dados\emiteja.json
if exist dados\emiteja.json.tmp del /q dados\emiteja.json.tmp
if exist dados\demonstracao.json del /q dados\demonstracao.json
echo Dados apagados. Rode rodar.bat para comecar do zero.
pause
