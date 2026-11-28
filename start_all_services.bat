@echo off
title TalentSync Microservices Launcher
setlocal

set "MVN=C:\Users\%USERNAME%\.m2\wrapper\dists\apache-maven-3.9.14\ed7edd442f634ac1c1ef5ba2b61b6d690b5221091f1a8e1123f5fadcc967520d\bin\mvn.cmd"
if not exist "%MVN%" set "MVN=mvn"

if exist "C:\Program Files\Java\jdk-24" (
    set "JAVA_HOME=C:\Program Files\Java\jdk-24"
) else if exist "C:\Program Files\Java\jdk-21" (
    set "JAVA_HOME=C:\Program Files\Java\jdk-21"
)

echo ====================================================================
echo        TALENTSYNC: 1-CLICK MICROSERVICES REVIEW LAUNCHER
echo ====================================================================
echo.
echo [1/6] Launching Eureka Server (Service Registry: Port 8761)...
start "EUREKA-SERVER (Port 8761)" cmd /k "cd /d D:\SOA_Project\Backend\eureka-server && "%MVN%" spring-boot:run"

echo Waiting 15 seconds for Eureka Server to initialize...
timeout /t 15 /nobreak >nul

echo [2/6] Launching API Gateway (Central Gateway: Port 8080)...
start "API-GATEWAY (Port 8080)" cmd /k "cd /d D:\SOA_Project\Backend\api-gateway && "%MVN%" spring-boot:run"

echo [3/6] Launching Auth Service (JWT Auth: Port 8084)...
start "AUTH-SERVICE (Port 8084)" cmd /k "cd /d D:\SOA_Project\Backend\auth-service && "%MVN%" spring-boot:run"

echo [4/6] Launching Job Service (Jobs: Port 8081)...
start "JOB-SERVICE (Port 8081)" cmd /k "cd /d D:\SOA_Project\Backend\job-service && "%MVN%" spring-boot:run"

echo [5/6] Launching Application Service (Applications: Port 8082)...
start "APPLICATION-SERVICE (Port 8082)" cmd /k "cd /d D:\SOA_Project\Backend\application-service && "%MVN%" spring-boot:run"

echo [6/6] Launching Recruitment Service (Recruitment: Port 8083)...
start "RECRUITMENT-SERVICE (Port 8083)" cmd /k "cd /d D:\SOA_Project\Backend\recruitment-service && "%MVN%" spring-boot:run"

echo.
echo ====================================================================
echo  ALL 6 MICROSERVICES ARE STARTING UP!
echo  Opening Eureka Dashboard (http://localhost:8761) in your browser...
echo ====================================================================
echo.
timeout /t 5 /nobreak >nul
start http://localhost:8761

echo Keep all terminal windows open during your review demo.
echo When finished, double-click stop_all_services.bat to shut them down.
echo.
pause
