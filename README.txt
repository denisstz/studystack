StudyStack - Java + front-end (tudo nesta pasta)
================================================

Estrutura
  src/studystack/   codigo Java (modelo do diagrama + Servidor.java + Json.java)
  web/index.html    front-end (conversa com o Java pela API /api)
  uploads/          criada sozinha; guarda os arquivos anexados
  rodar.bat         Windows: compila e inicia
  rodar.sh          Linux/Mac: compila e inicia

Como rodar
  Windows : de dois cliques em rodar.bat (ou execute no terminal da pasta)
  Terminal: javac -encoding UTF-8 -d out src/studystack/*.java
            java -cp out studystack.Servidor
  Depois abra  http://localhost:8080

Como rodar no VS Code
  1. File > Open Folder e abra ESTA pasta (a que contem src e web).
  2. Abra src/studystack/Servidor.java e clique em Run acima do main.
  3. Abra http://localhost:8080 no navegador.

Outra porta:  java -cp out studystack.Servidor 9090

Observacoes
  - Requer JDK 17 ou superior. Nao usa bibliotecas externas.
  - Os dados ficam na memoria: ao parar o servidor, volta aos dados de exemplo.
  - O servidor aceita conexoes apenas deste computador (localhost).
