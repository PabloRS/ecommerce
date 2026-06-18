@echo off
setlocal

cd /d "%~dp0"

call mvnj17.cmd clean install %*
