#!/bin/sh
set -eu

echo "Starting Nginx..."
nginx &
sleep 1

if ! pgrep nginx > /dev/null; then
    echo "ERROR: Nginx failed to start"
    exit 1
fi
echo "Nginx started successfully"

echo "Starting Java application..."
exec java -Xms512m -Xmx512m -XX:+UseContainerSupport \
    -Dfile.encoding=UTF-8 \
    -jar /app/app.jar
