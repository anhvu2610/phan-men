@echo off
setlocal
cd /d "%~dp0"
set "WRAPPER_JAR=.mvn\wrapper\maven-wrapper.jar"
if not exist "%WRAPPER_JAR%" (
  if not exist ".mvn\wrapper" mkdir ".mvn\wrapper"
  curl.exe -fsSLo "%WRAPPER_JAR%.tmp" "https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.3.2/maven-wrapper-3.3.2.jar"
  if errorlevel 1 (
    echo Failed to download the pinned Maven Wrapper bootstrap JAR. 1>&2
    exit /b 1
  )
  move /y "%WRAPPER_JAR%.tmp" "%WRAPPER_JAR%" >nul
  if errorlevel 1 exit /b 1
)
java -Dmaven.multiModuleProjectDirectory="%CD%" -classpath "%WRAPPER_JAR%" org.apache.maven.wrapper.MavenWrapperMain %*
exit /b %ERRORLEVEL%
