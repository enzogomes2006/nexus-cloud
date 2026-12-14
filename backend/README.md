# Nexus Cloud • 0.1

API local de armazenamento em Java 21 e Spring Boot. A primeira etapa responde a uma pergunta prática. Como receber dois arquivos chamados prova.pdf sem perder nenhum deles?

Cada envio gera um UUID, um identificador usado tanto na URL como no disco. Guarde o ID retornado. A versão inicial ainda não mantém os nomes originais nem lista os arquivos. Os dados ficam em data/ e sobrevivem à reinicialização se você usar a mesma pasta de trabalho.

## Como executar

Use JDK 21 e Maven 3.9. Confira com `mvn -v`. Na pasta com pom.xml, execute em dois passos.

```powershell
mvn test
mvn spring-boot:run
```

No Eclipse, use File → Import → Maven → Existing Maven Projects e selecione a pasta com pom.xml. Execute NexusApplication como Java Application. Use apenas uma das formas de iniciar o servidor.

## Experimento de cinco minutos

Em outro PowerShell na pasta do projeto, envie o próprio README.

```powershell
$url = "http://127.0.0.1:8080/api/files"
$resposta = curl.exe -fsS -F "file=@README.md" $url | ConvertFrom-Json
$resposta.id
$destino = Join-Path $env:TEMP "nexus-$($resposta.id).md"
curl.exe -fsS "$url/$($resposta.id)" -o $destino
(Get-FileHash README.md).Hash -eq (Get-FileHash $destino).Hash
```

Espere True. O PowerShell comparou os hashes SHA-256 do original e da cópia. Repita o envio e compare os IDs. Por que o conteúdo é igual e os IDs são diferentes?

| Operação | Resultado |
|---|---|
| POST /api/files com campo multipart file | 201 com id e cabeçalho Location |
| GET /api/files/{id} | 200 com bytes do arquivo |
| Arquivo vazio ou ID malformado | 400 |
| UUID inexistente | 404 |

O limite por arquivo é 10 MiB. Use apenas arquivos de teste. A API escuta em 127.0.0.1, sem autenticação ou cota total. Não exponha a porta na internet. Pare com Ctrl+C.

## Leia o código nesta ordem

1. NexusApplication inicia o servidor. O método main é o ponto de entrada como nos exercícios de POO.
2. FileController recebe a requisição HTTP. O Spring cria o objeto FileStorage e o entrega pelo construtor. Esse mecanismo se chama injeção de dependência.
3. FileStorage grava primeiro em um arquivo temporário. O nome definitivo só aparece após a cópia. O bloco finally limpa o temporário.
4. FileControllerTest usa uma pasta temporária por teste. MockMvc permite simular requisições sem abrir a porta do servidor.

## Primeiro desafio

Inclua o tamanho em bytes na resposta do POST. Antes de alterar o controller, adicione ao teste de envio uma verificação de que $.sizeBytes é igual a bytes.length. Rode mvn test e observe a falha. Crie um record UploadResponse(UUID id, long sizeBytes), ajuste o retorno do método e use file.getSize(). Rode novamente. Os dois arquivos do teste devem indicar 3 e 1 bytes.

## Git

Na pasta do projeto, crie o primeiro commit antes do desafio.

```powershell
git init -b main
git add .
git status
git commit -m "feat: implement local file upload and download"
git switch -c feat/upload-size
```

Confira se data/ e target/ ficaram fora do commit. O fluxo do GitHub Actions executará os testes quando você publicar o repositório no GitHub.

## Próximas etapas

Registrar nome, tamanho e data no PostgreSQL. Depois implementar contas e autorização por arquivo, criar uma interface em Vue e estudar uploads retomáveis.
