@echo off
title TalentSync Automated Security & RBAC Test Suite
echo ====================================================================
echo        RUNNING LIVE GATEWAY, DISCOVERY & RBAC VERIFICATION
echo ====================================================================
echo.
powershell -ExecutionPolicy Bypass -File "%~dp0run_all_security_tests.ps1"
echo.
pause
