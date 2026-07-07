@echo off
echo Setting up temporary environment variables...
set JAVA_HOME=C:\jdk-17.0.19+10
set PATH=%JAVA_HOME%\bin;C:\maven-mvnd-1.0.6-windows-amd64\bin;%PATH%

echo Starting Spring Boot Backend...
mvnd spring-boot:run