@echo off
title TalentSync Microservices Stopper
echo ====================================================================
echo             STOPPING ALL TALENTSYNC MICROSERVICES
echo ====================================================================
echo.
echo Terminating running Spring Boot Java processes...
taskkill /F /IM java.exe 2>nul
echo.
echo All microservices have been stopped cleanly!
echo.
pause
