#!/bin/sh
cd "$(dirname "$0")" || exit 1
mkdir -p out
echo "Compilando..."
javac -encoding UTF-8 -d out src/studystack/*.java || { echo "Erro de compilacao."; exit 1; }
echo "Iniciando o servidor em http://localhost:8080"
java -Dfile.encoding=UTF-8 -cp out studystack.Servidor
