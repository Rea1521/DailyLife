@echo off
rem Starts the API for local development (profile "local": DB 5440, API 8090, Mailpit).
set SPRING_PROFILES_ACTIVE=local
call "%~dp0mvnw.cmd" spring-boot:run %*
