@echo off
setlocal

cd /d "%~dp0"

if not exist "data" mkdir data

echo Starting E-Commerce application...
call mvnj17.cmd spring-boot:run
