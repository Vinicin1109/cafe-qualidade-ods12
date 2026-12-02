#!/bin/sh
# Compila e inicia a aplicação Web (Linux/macOS)
cd "$(dirname "$0")"
mkdir -p build
javac -encoding UTF-8 -d build src/web/*.java && java -cp "build:lib/*" web.Servidor config.properties
