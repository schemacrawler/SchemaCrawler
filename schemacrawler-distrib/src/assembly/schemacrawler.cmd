@java -XX:-UseBASE64Intrinsics -Xss16m -XX:MaxRAMPercentage=50 %SCHCRWLR_JAVA_OPTS% "-Djava.library.path=%~dp0/../lib/" -classpath "%~dp0/../lib/*";"%~dp0/../config";. schemacrawler.Main %*
