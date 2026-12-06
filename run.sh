#!/bin/sh
# Compiles the application and starts it (Linux / macOS).
cd "$(dirname "$0")"
mkdir -p out
javac -d out src/*.java && java -cp out KochariApp
