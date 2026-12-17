# Nexus Cloud • Caderno de estudo e apresentação

**Edição 5 | Aulas 01–38 | Cadastro de usuários**

Use este caderno para explicar o projeto de memória. Leia cada pergunta, responda em voz alta e depois confira o texto. A numeração organiza os temas estudados em sequência.

## O que consigo demonstrar hoje

- **Implementado** — backend em Java 25 com Spring Boot, endpoint GET /api/health e cadastro HTTP em POST /api/auth/register.
- **Persistência** — migrations V1/V2, entidades e repositories para ROLE/ACCOUNT; migrations existentes foram preservadas.
- **Cadastro** — e-mail ASCII normalizado com pontos e +tags preservados, role USER, status ACTIVE, cota inicial de 5 bilhões de bytes e senha armazenada com Argon2id.
- **Verificação registrada** — 49 testes passaram na execução isolada anterior; a CI do PR #7 passou. Esta revisão acrescenta testes e requer nova execução da CI.
- **Ainda futuro** — login, JWT, arquivos e frontend. O modelo conceitual tem 13 entidades, mas somente ROLE e ACCOUNT estão persistidas.

## Como interpretar este registro

As aulas 01–28 foram preservadas. As aulas 01–13 vieram do material de estudo anterior; seus relatos de experimentos pertencem àquele registro. As aulas 14–17 preservam a etapa de modelagem e seus exemplos teóricos; decisões então pendentes foram aprovadas posteriormente quando indicado nas aulas 18–27. As aulas 29–38 documentam a implementação e validação do cadastro. Não acrescente dados pessoais, caminhos locais, conversas ou segredos ao caderno público.

## Índice das aulas

- 01 — Como o Maven sabe o que construir?
- 02 — Por que há dependências e plugins?
- 03 — Por que um servidor funcionando pode responder 404?
- 04 — Como a URL chega ao método Java?
- 05 — Por que devolver um DTO?
- 06 — O que os dois testes verificam?
- 07 — Como interpretar uma regressão?
- 08 — O que o Git registrou?
- 09 — Para que serve o Pull Request?
- 10 — O que o GitHub Actions automatizou?
- 11 — Como transformar requisitos em testes?
- 12 — Como identificar o dono de um arquivo na raiz?
- 13 — Por que separar arquivo, versão e conteúdo?
- 14 — Modelo lógico, chaves e integridade
- 15 — Normalização e redundâncias conscientes
- 16 — Dicionário de dados e significado das colunas
- 17 — Índices, transações, concorrência e migrations
- 18 — Configuração do PostgreSQL
- 19 — Variáveis de ambiente e credenciais
- 20 — Spring Data JPA e Hibernate
- 21 — Flyway e migrations
- 22 — Implementação da tabela roles
- 23 — Implementação da tabela accounts
- 24 — Entidades Java e ORM
- 25 — Repositories e persistência
- 26 — Testes de integração
- 27 — Integração do PostgreSQL com GitHub Actions
- 28 — Instância permanente e autenticação local

## Aula 01 — Como o Maven sabe o que construir?

O pom.xml identifica o projeto com groupId, artifactId e version. O parent do Spring Boot fornece configurações e versões de bibliotecas. A propriedade java.version aponta para 25. A versão 0.0.1-SNAPSHOT identifica uma edição em desenvolvimento do Nexus Cloud. O número do Spring Boot identifica o framework.

**Demonstração.** Abra backend/pom.xml e encontre io.github.enzogomes2006, nexus-cloud e a versão do projeto. Explique por que trocar o nome de uma classe não altera a versão do Maven.

## Aula 02 — Por que há dependências e plugins?

O starter Web MVC oferece a camada HTTP. Validation dá suporte a restrições sobre dados. DevTools facilita reinícios no desenvolvimento. As dependências com escopo test atendem aos testes. O plugin do Spring Boot executa e empacota a aplicação. O Wrapper padroniza a versão do Maven usada por quem clona o projeto.

**Erro real.** O PowerShell abriu na raiz do repositório e não encontrou mvnw.cmd. Dentro de backend, use o prefixo de caminho local. A partir da raiz, execute uma linha por vez.

```powershell
Set-Location backend
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

## Aula 03 — Por que um servidor funcionando pode responder 404?

O método main chama SpringApplication.run. O servidor embutido recebe a requisição na porta configurada. O log mostrou o Tomcat na porta 8080. O navegador recebeu 404 em / porque nenhum recurso atendia à raiz. Uma resposta HTTP prova que houve comunicação. Uma conexão recusada indica outro problema.

**Demonstração.** Com o servidor ativo, compare / com /api/health. Uma rota pode existir independentemente da outra. Encerre o processo com Ctrl+C no terminal do servidor.

## Aula 04 — Como a URL chega ao método Java?

HealthController fica em um subpacote da aplicação. @RestController identifica o controlador que escreve a resposta HTTP. @RequestMapping("/api") e @GetMapping("/health") compõem GET /api/health. A primeira implementação devolvia uma String.

**Erros reais.** A classe principal foi renomeada por engano. A correção foi manter NexusCloudApplication.java e criar controller/HealthController.java separadamente. Um D solto depois da última chave também impedia a compilação.

## Aula 05 — Por que devolver um DTO?

Um DTO define os dados que cruzam a fronteira da API. HealthResponse é um record Java com três componentes. O método de acesso ao status é status(). O conversor JSON com Jackson serializa o objeto retornado pelo controller.

```json
{"application":"Nexus Cloud","status":"UP","version":"0.0.1-SNAPSHOT"}
```

**Pergunta de entrevista.** Esse UP prova que o banco está operacional? Não. O endpoint responde com um valor fixo. Uma verificação de dependências exigirá sondagens específicas.

## Aula 06 — O que os dois testes verificam?

NexusCloudApplicationTests verifica a inicialização do contexto. HealthControllerTest usa @WebMvcTest e MockMvc para exercitar a rota sem abrir uma porta HTTP. O teste exige HTTP 200 e valida application, status e version por JsonPath. Os arquivos de teste ficam em src/test/java. A lógica da aplicação fica em src/main/java.

**Revisão.** Se o controller responder 200 com o campo version ausente, o teste deve falhar. O código HTTP sozinho não garante o formato do JSON.

## Aula 07 — Como interpretar uma regressão?

Durante o experimento o controller passou a retornar DOWN. A expectativa continuou UP. O resultado foi dois testes, uma falha e zero erros. A mensagem indicou HealthControllerTest, método shouldReturnApplicationHealth e caminho $.status. O valor foi restaurado para UP.

**Como explicar.** A resposta continuava sendo JSON válido, mas quebrou o comportamento esperado. Uma asserção detectou a diferença. Alterar a expectativa apenas para obter verde esconderia a regressão.

## Aula 08 — O que o Git registrou?

Um commit registra um conjunto de mudanças localmente. Push envia os commits. No GitHub Desktop, Changes mostra alterações pendentes e History mostra commits. Antes de registrar, confira a branch e os arquivos selecionados. Artefatos gerados em target e credenciais ficam fora do histórico.

**Exemplo.** A branch feature/backend-setup reuniu a preparação do backend e o health check. Os prefixos chore, feat, ci e docs comunicam a intenção da mudança.

## Aula 09 — Para que serve o Pull Request?

O PR compara a origem com a base. No primeiro PR, a origem foi feature/backend-setup e a base foi develop. O merge incorporou os commits à develop. A main permaneceu separada. Para iniciar trabalho seguinte, atualizar develop e criar a nova branch a partir dela.

**Pergunta de entrevista.** Sem conflitos significa testes aprovados? Não. A possibilidade de combinar o histórico e o resultado dos testes são verificações independentes.

## Aula 10 — O que o GitHub Actions automatizou?

O arquivo .github/workflows/backend-ci.yml fica na raiz do repositório. O runner Ubuntu obtém o código, prepara Java 25, configura o cache, concede execução ao Wrapper Linux e roda ./mvnw --batch-mode clean verify em backend. A primeira execução observada terminou com sucesso em 25 segundos.

**Erro real.** O workflow foi criado dentro do pacote Java. A correção foi movê-lo à raiz. O filtro de push não inclui docs/**. Um PR de documentação destinado à develop pode disparar o workflow pelo evento pull_request. A automação existente verifica o backend, sem validar a qualidade dos textos.

## Aula 11 — Como transformar requisitos em testes?

O levantamento contém 52 requisitos funcionais, 15 de qualidade, 18 regras e 13 cenários. RF011 permite enviar arquivos. RN006 impede exceder a cota. UC06 exige que, com 50 MB livres, dois uploads simultâneos de 40 MB não sejam ambos aceitos. Reservar espaço de forma atômica evita que ambos usem a mesma leitura de saldo.

**Decisões.** Cadastro livre, usuário e administrador, UUID, 5 GB por conta, 100 MB por arquivo no MVP, disco local, 30 dias de lixeira, confirmação em conflitos de nomes, português e inglês, temas claro e escuro. A conversão exata das unidades em bytes continua proposta.

## Aula 12 — Como identificar o dono de um arquivo na raiz?

ACCOUNT representa a conta. FILE representa o item lógico. FOLDER representa o diretório. Cada item tem um proprietário. O vínculo com uma pasta é opcional porque pode estar na raiz. Uma pasta pode ter várias filhas e no máximo uma pasta superior.

**Exemplo.** Faculdade contém Sistemas Digitais, que contém Slides. Mover Faculdade para dentro de Slides criaria um ciclo. Uma chave estrangeira simples verifica a existência do pai, mas não exclui ciclos longos.

## Aula 13 — Por que separar arquivo, versão e conteúdo?

| Área | Entidades | Pergunta que o modelo responde |
|---|---|---|
| Identidade | ROLE, ACCOUNT, SESSION, AUDIT_LOG | Quem acessou e qual ação ocorreu? |
| Organização | FOLDER, FILE | Quem é o dono e onde está o item? |
| Conteúdo | FILE_VERSION, STORAGE_OBJECT | Qual revisão aponta para quais bytes? |
| Compartilhamento | FILE_SHARE, FOLDER_SHARE, SHARE_LINK | Quem recebeu acesso e quando expira? |
| Transferência | UPLOAD_SESSION, UPLOAD_CHUNK | Quais partes faltam e quanto foi reservado? |

**Exemplo para apresentar.** Duas contas enviam PDFs idênticos de 20 MB. Com deduplicação futura, dois arquivos e duas versões podem apontar para um único objeto físico. Cada conta utiliza 20 MB lógicos. Ao excluir uma cópia, preservamos os bytes enquanto houver outra referência. O hash identifica conteúdo e não concede permissão.

**Exercício.** Um arquivo de 100 MB tem vinte partes de 5 MB. Quinze chegaram. Restam 25 MB. Uma parte retransmitida deve ser reconhecida pelo índice dentro da sessão sem consumir espaço duas vezes. Isso recupera o conceito de sequência do projeto RF 433 MHz, agora aplicado a transferências HTTP.

## Aula 14 — Modelo lógico, chaves e integridade

**Objetivo.** Transformar conceitos como conta, arquivo e versão em relações com identidade e vínculos verificáveis.

**Teoria do zero.** Uma tabela representa um conjunto de fatos do mesmo tipo. Uma linha representa uma ocorrência; uma coluna, uma característica. A chave primária (PK) identifica a linha. Uma chave candidata é qualquer conjunto mínimo de colunas que também a identifica de forma única. A chave estrangeira (FK) liga valores de uma tabela a uma chave válida de outra. Diferentemente de uma referência Java que aponta para um objeto em memória, a FK armazena um identificador persistente e permite ao banco verificar a existência do vínculo.

Ter UUID não dispensa outras regras. Duas contas podem receber UUIDs diferentes e ainda usar o mesmo e-mail. Por isso, além da PK, precisamos da unicidade do e-mail canônico. Uma chave composta usa mais de uma coluna: `(file_id, version_number)` permite versão 1 em vários arquivos, mas impede duas versões 1 no mesmo arquivo. Uma FK composta também pode provar que a pasta pai pertence ao mesmo dono.

**Exemplo teórico do Nexus Cloud.** O arquivo F seleciona a versão V por `current_version_id`. A combinação `(id, current_version_id)` deve existir em `file_versions(file_id, id)`. Assim, uma versão de outro arquivo não pode virar a versão atual de F. O identificador atual é obrigatório e a FK é adiada até o commit: criamos os dois UUIDs, inserimos arquivo e versão na mesma transação e só depois confirmamos. Uma transação é um grupo de alterações que se confirma inteiro ou é desfeito inteiro.

**Decisão e justificativa.** IDs UUID são aprovados. O mecanismo de FK composta e adiada é uma proposta técnica para manter a consistência sem um arquivo incompleto publicado. A comparação de e-mail sem distinguir maiúsculas ainda é D05; a opção decimal para a cota é D01. Não tratamos essas propostas como decisões do produto já aprovadas.

**Arquivos e evidências.** [Modelo lógico](../database/logical-model.md), [conceitual](../database/conceptual-model.md) e [decisões](../database/decisions.md). Os documentos e diagramas foram preparados nesta etapa; não existe migration dessas tabelas no backend.

**Exercício resolvido, no papel.** F1 tem a revisão V1 e F2 tem V2. Podemos apontar F1 para V2? Não: `(F1,V2)` não existe na chave referenciada. F1 e F2 podem ter ambos `version_number = 1`? Sim: `(F1,1)` e `(F2,1)` são pares diferentes. Esses são resultados esperados para testes futuros, não comandos executados.

**Perguntas de entrevista.**

- PK e UNIQUE são a mesma coisa? Não. A PK é a identidade principal, única e não nula. Outras restrições UNIQUE expressam chaves alternativas ou regras de unicidade; campos nulos exigem atenção.
- A FK de uma pasta impede ciclos? Uma FK simples só verifica a referência. Um ciclo indireto exige percorrer ancestrais e coordenar movimentos concorrentes.
- Por que não marcar `is_current` em todas as versões? Isso repete o fato de seleção e exige garantir exatamente um marcador. Um ponteiro obrigatório com pertencimento composto expressa a escolha em um lugar.

**Como demonstrar e limitações.** Abra os dois documentos e siga FILE → FILE_VERSION → STORAGE_OBJECT. Explique um vínculo aceito e um rejeitado. Ainda falta provar as constraints em PostgreSQL, especialmente criação e exclusão com FK adiada. Não houve execução SQL nesta aula.

## Aula 15 — Normalização e redundâncias conscientes

**Objetivo.** Reconhecer dados repetidos que podem se contradizer, mesmo em tabelas com UUID.

**Teoria do zero.** Dependência funcional significa que um valor determina outro: `role_id → code` quer dizer que o mesmo papel tem um código definido. Na 1FN, separamos grupos repetidos em linhas identificáveis. Na 2FN, um fato não deve depender só de uma parte de uma chave candidata composta. Na 3FN, evitamos que um atributo não chave determine outro atributo não chave sem uma justificativa de modelagem. A análise considera todas as chaves candidatas; adicionar um ID artificial não apaga dependências que já existiam.

Pense em POO: copiar o nome do papel para todos os objetos de conta cria vários lugares para atualizar o mesmo fato. A separação de responsabilidades também ajuda a organizar os dados, embora classe e tabela não sejam a mesma coisa.

**Exemplo teórico do Nexus Cloud.** Uma tabela de partes com `(upload_session_id, part_number, session_expiry, chunk_hash)` repete o prazo da sessão em cada parte. O prazo depende apenas da sessão: deve ficar em UPLOAD_SESSION. O hash da parte depende da combinação sessão/número: fica em UPLOAD_CHUNK. Da mesma forma, tamanho e hash dos bytes ficam em STORAGE_OBJECT, não repetidos em cada FILE_VERSION.

**Decisão e justificativa.** Mantivemos alguns dados redundantes de propósito. Cada filho guarda o dono, mesmo que a pasta pai também o determine, para permitir FKs compostas de mesmo proprietário e representar a raiz. Os contadores de cota na conta resumem versões e reservas para consultar o saldo rapidamente. Isso exige manutenção transacional e reconciliação; não significa que toda a estrutura seja estritamente livre de desnormalização. A política de cobrar versões antigas ainda depende de D04.

**Arquivos e evidências.** [Normalização](../database/normalization.md), [modelo lógico](../database/logical-model.md) e [planejamento físico](../database/physical-design.md). A análise inclui antes/depois, dependências e exceções intencionais. É uma revisão documental.

**Exercício resolvido, no papel.** Considere `versions(id, file_id, version_number, owner_email, storage_object_id, object_size)`. O UUID resolve a duplicação? Não. O e-mail deve ser obtido por FILE → ACCOUNT; o tamanho, por STORAGE_OBJECT. Mantemos na versão sua identidade, arquivo, número, objeto e instante de criação. Se quisermos copiar algum desses dados para otimização futura, será necessária uma justificativa e um protocolo de atualização.

**Perguntas de entrevista.**

- Normalizar é criar o maior número possível de tabelas? Não. É separar fatos conforme suas dependências para reduzir anomalias de inserção, atualização e exclusão.
- Um contador derivado é sempre um erro? Não. Pode ser uma otimização consciente, mas precisa de fonte autoritativa, atualização consistente e forma de detectar divergências.
- JSON elimina a necessidade de modelagem? Não. Usamos JSON limitado para contexto de auditoria; permissões, versões e vínculos importantes continuam em colunas e relações explícitas.

**Como demonstrar e limitações.** Explique por que um mesmo objeto físico pode servir duas versões sem duplicar seus metadados. Depois mostre a redundância intencional do dono e diga como a FK evita divergência. Nenhum ganho de desempenho foi medido; normalização não substitui testes de carga.

## Aula 16 — Dicionário de dados e significado das colunas

**Objetivo.** Fazer com que outra pessoa saiba exatamente o que cada coluna representa e como pode ser preenchida.

**Teoria do zero.** O dicionário registra nome, finalidade, tipo, unidade, obrigatoriedade, valor padrão, restrições, referências e exemplo. O tipo limita os valores possíveis, mas não define sozinho as regras do negócio. `bigint` é um inteiro de 64 bits, adequado para bytes; no Java, o tipo inteiro correspondente usual é `long`. `uuid` guarda um identificador e pode ser representado por `java.util.UUID`. `timestamptz` representa um instante; ele não preserva automaticamente o nome do fuso que foi informado. A interface pode exibir esse instante no fuso desejado.

NULL significa ausência de valor. Em `folder_id`, indica raiz; em `revoked_at`, indica que ainda não houve revogação. O significado depende da coluna. Um campo pode aceitar NULL em geral e ser obrigatório em um estado: `result_version_id` deve estar preenchido quando a sessão de upload está COMPLETED.

**Exemplo teórico do Nexus Cloud.** `expected_size_bytes` é o tamanho declarado do arquivo inteiro; `upload_chunks.size_bytes` é o tamanho verificado de uma parte; `accounts.reserved_bytes` é a soma reservada por tentativas abertas. Não são três nomes para o mesmo fato. Um arquivo com vinte partes de 5 MB reserva seu tamanho total uma vez. Reenviar uma parte idêntica não reserva mais espaço.

**Decisão e justificativa.** Propusemos bytes como unidade interna e instantes com `timestamptz`. A tradução exata de 5 GB e 100 MB para bytes permanece D01. O padrão `CURRENT_TIMESTAMP` só preenche a criação: não atualiza sozinho `updated_at`. O desenho prevê um trigger BEFORE UPDATE para esse campo. Hashes de senha são adaptativos e salgados; hashes de tokens aleatórios e de conteúdo têm funções diferentes e não devem ser confundidos.

**Arquivos e evidências.** [Dicionário](../database/data-dictionary.md), [decisões](../database/decisions.md) e [modelo lógico](../database/logical-model.md). As 13 entidades têm suas colunas descritas. Exemplos com domínio `example.invalid`, UUIDs e hashes sintéticos não são credenciais nem dados reais.

**Exercício resolvido, no papel.** Descreva `files.deleted_at`: tipo `timestamptz`, opcional, padrão NULL, finalidade registrar entrada na lixeira, restrição de não anteceder criação. Quando preenchido, o arquivo continua consumindo cota. O padrão NULL não significa exclusão definitiva. Descreva `files.owner_account_id`: UUID obrigatório, FK para ACCOUNT, sem valor padrão arbitrário; o serviço deriva o dono da autenticação.

**Perguntas de entrevista.**

- Por que não armazenar tamanho em texto como “20 MB”? Isso mistura apresentação e cálculo, permite unidades diferentes e dificulta comparação. Armazenamos bytes e formatamos na UI.
- DEFAULT é uma regra de atualização? Não. É um valor para inserção quando apropriado; mudanças posteriores precisam de operação explícita ou trigger.
- Por que não guardar o token de sessão diretamente? Um token roubado pode autenticar. O servidor guarda o digest de um token aleatório forte e evita registrá-lo em logs.

**Como demonstrar e limitações.** Escolha uma coluna e explique seus nove itens do dicionário, incluindo um valor inválido. Os tipos e defaults ainda são propostas; nada foi criado no PostgreSQL. O dicionário é um contrato a validar, não evidência de execução.

## Aula 17 — Índices, transações, concorrência e migrations

**Objetivo.** Planejar como manter os dados corretos com acessos simultâneos e como evoluir o esquema em etapas.

**Teoria do zero.** Um índice ajuda a localizar linhas, como o índice de um livro, mas custa espaço e trabalho nas escritas. Uma PK ou UNIQUE já fornece seu índice; repetir esse índice sem motivo só adiciona custo. Uma transação confirma um conjunto de alterações de forma atômica. Um lock coordena acessos concorrentes a um recurso. Uma migration é uma mudança versionada do esquema; Flyway acompanha a ordem de aplicação. Número de migration e versão de release são conceitos diferentes.

Em POO, dois métodos podem alterar o mesmo objeto compartilhado. No banco, duas requisições podem observar o mesmo saldo. Cada uma estar correta isoladamente não garante que a combinação seja correta. Precisamos serializar a decisão de reservar cota e gravar a reserva na mesma transação.

**Exemplo teórico resolvido.** Há 50 MB livres e chegam A e B, cada um com 40 MB. A bloqueia a linha da conta, verifica o saldo e reserva 40 MB. Após o commit, B obtém o lock e vê somente 10 MB livres: é rejeitado. Se A for cancelado, uma transação libera seus 40 MB e marca a sessão terminal. Uma segunda tentativa de cancelamento não libera mais 40 MB. Os números seguem a hipótese decimal ainda não aprovada em D01.

**Decisão e justificativa.** O desenho propõe bloquear a conta dona para mudanças de cota e árvore inicialmente, aceitar menor paralelismo por simplicidade e adquirir locks em ordem consistente. A sessão de upload persistente foi antecipada como proposta D12: se existisse só na memória, um processo encerrado perderia a informação de reserva. As partes fragmentadas continuam para uma etapa posterior. A modelagem completa não autoriza criar as 13 tabelas de uma vez.

**Outro exercício resolvido.** Dois arquivos apontam para um objeto físico. Ao excluir um deles, podemos apagar os bytes? Não. Removemos a referência lógica e a cobrança correspondente; o objeto continua necessário ao segundo arquivo. O coletor de lixo deve coordenar lock, estado, referências e operações de I/O. Uma FK protege a linha no banco, mas não impede alguém de apagar um arquivo no disco por fora do protocolo.

**Arquivos e evidências.** [Planejamento físico](../database/physical-design.md), [rastreabilidade](../database/traceability.md), [decisões](../database/decisions.md) e [diagramas](../database/conceptual-model.md). Os cenários T01–T12 estão descritos. Os seis diagramas Mermaid foram renderizados nesta etapa, o que verifica sua sintaxe; isso não comprova as transações.

**Perguntas de entrevista.**

- Consultar saldo e depois atualizar sem coordenação é suficiente? Não. Outra requisição pode usar a mesma leitura. A verificação e a reserva precisam de uma operação atômica com coordenação.
- Por que disco e PostgreSQL precisam de recuperação? Um commit do banco não torna a escrita do disco parte da mesma transação. Usamos estágios, resultados idempotentes e reconciliação de falhas.
- É necessário um índice novo em toda FK? Nem sempre. A FK não cria esse índice automaticamente; avalie consultas e se um índice composto já atende ao prefixo usado.
- Podemos alterar uma migration já aplicada? A proposta é adicionar outra versão para preservar um histórico reproduzível, validando a evolução e o plano de recuperação.

**Como demonstrar e limitações.** Mostre a simulação dos dois uploads e as fases de publicação no documento físico. Aponte V1/V2 para ROLE/ACCOUNT e explique por que FOLDER e compartilhamento entram depois. Não executamos SQL, migration, benchmark ou teste de concorrência real. A próxima etapa depende da revisão do desenho e ocorrerá em outra branch.

## Aula 18 — Configuração do PostgreSQL

**Objetivo e teoria.** Entender a diferença entre instalar o programa e ter um servidor em execução. PostgreSQL é o processo que recebe comandos SQL e mantém dados. Um cluster é um conjunto de bancos administrado por uma instância; não significa necessariamente várias máquinas. A porta identifica onde o processo atende conexões. Ter `psql.exe` instalado não prova que um servidor esteja ligado.

**Prática e código.** O script `backend/scripts/Test-Postgres.ps1` usa `initdb` para criar um cluster novo, `pg_ctl` para iniciar/parar e `createdb` para criar bancos vazios. `try/finally` garante a tentativa de encerramento mesmo quando um teste falha. O script escolhe uma porta livre, usa somente loopback e guarda logs em um diretório temporário exclusivo. `-SmokeTest` acrescenta a execução HTTP. Nenhum banco existente é apagado.

**Comando e finalidade.** Da raiz, execute `.\backend\scripts\Test-Postgres.ps1 -SmokeTest`. Se necessário, informe `-PostgresBin '<pasta bin do PostgreSQL>'`. No psql, `SHOW server_version;` consulta a versão do servidor conectado, enquanto `postgres --version` identifica o executável instalado.

**Decisão e alternativa.** Usamos PostgreSQL real para validar tipos, triggers e constraints reais. H2 teria diferenças de dialeto. Testcontainers seria uma alternativa reproduzível com Docker; nesta etapa usamos os binários locais e um serviço Docker somente no runner da CI. Isso evita exigir Docker local antes dessa etapa de aprendizado.

**Erro real e solução.** A execução capturada de `pg_ctl` no Windows manteve os canais de saída abertos pelos processos filhos. O script não avançava. A solução foi iniciar o auxiliar com `Start-Process`, janela oculta e arquivos de saída separados, aguardando especificamente o auxiliar. O servidor temporário anterior foi encerrado; seus arquivos foram preservados.

**Exercício resolvido.** `pg_isready` responde na porta 5432, mas `psql` pede senha. O servidor está indisponível? Não: disponibilidade e autenticação são verificações diferentes. A versão da instância existente permaneceu sem confirmação autenticada; a instância isolada retornou 17.12.

**Entrevista.** Por que separar banco de teste? Para impedir que fixtures, migrations experimentais e execuções concorrentes afetem dados de desenvolvimento. **Apresentação.** Mostre o script, a versão consultada e o encerramento do cluster. O banco de desenvolvimento permanente ainda precisa das credenciais e do provisionamento local descritos em [setup](../database/setup.md).

## Aula 19 — Variáveis de ambiente e credenciais

**Objetivo e teoria.** Separar configuração de código. Uma variável de ambiente é um valor disponível ao processo e herdado por seus filhos. Ela não é automaticamente um cofre criptografado. Um profile do Spring seleciona configurações para um contexto, como desenvolvimento ou teste; não é um perfil de usuário USER/ADMIN.

**Prática e código.** `${DB_PASSWORD}` em `application.properties` pede o valor externo. O profile `dev` fornece apenas URL convencional e tamanho do pool. O profile `test` usa `TEST_DB_*`, sem reaproveitar `DB_*`. `.env.example` contém exemplos fictícios; `.env` permanece ignorado pelo Git. Spring Boot não carrega dotenv sozinho. `Import-Env.ps1` separa cada linha somente no primeiro `=` e usa `SetEnvironmentVariable` no processo atual, sem executar o conteúdo.

**Comandos e exemplo.** Copie o exemplo somente se `.env` ainda não existir, preencha valores locais e rode `.\backend\scripts\Import-Env.ps1`. Depois, dentro de `backend`, use `.\mvnw.cmd spring-boot:run`. O arquivo usa `NAME=value`, sem aspas ou interpolação. No VS Code, `envFile` da configuração Java aponta para `${workspaceFolder}/backend/.env`; a configuração pessoal fica em `.vscode`, já ignorada.

**Decisão e alternativa.** Não adicionamos uma biblioteca dotenv: o Spring já lê ambiente, e o script resolve o carregamento local. Credenciais fixas no código vinculariam o projeto a uma máquina e seriam publicadas. Em produção, a entrega de segredos e permissões precisa de uma solução própria; a configuração de teste não é um modelo de produção.

**Limitação real.** A consulta autenticada ao servidor existente falhou por falta de senha. Não redefinimos senha nem alteramos sua autenticação. Para esta validação, criamos instâncias descartáveis locais com autenticação trust limitada ao loopback e dados sintéticos. O script restaura as variáveis anteriores ao terminar.

**Exercício resolvido.** A senha fictícia é `abc=123`. Separar em todos os `=` perderia parte do valor; dividir apenas em dois campos preserva `abc=123`. **Entrevista.** Por que ignorar `.env` não basta? Segredos ainda podem vazar por logs, histórico de comandos ou arquivos já rastreados. **Apresentação.** Mostre somente `.env.example` e os nomes das propriedades; nunca projete valores reais.

## Aula 20 — Spring Data JPA e Hibernate

**Objetivo e teoria.** JPA é uma especificação de persistência de objetos; Hibernate implementa essa especificação. Spring Data JPA cria implementações de repositories e reduz código repetitivo. JDBC é a base de comunicação com o banco; o driver PostgreSQL entende seu protocolo. Essas ferramentas têm papéis diferentes.

**Relação com POO.** Em Java, uma conta possui uma referência para um objeto `Role`. No banco, a linha de `accounts` guarda `role_id`. O ORM faz esse mapeamento sem transformar o banco em uma coleção de objetos em memória. Identidade, transações e constraints continuam necessárias.

**Prática e código.** O `pom.xml` recebeu os starters JPA e Flyway, driver PostgreSQL, módulo PostgreSQL do Flyway e starter de teste JPA. As versões vêm do parent Spring Boot 4.2.0. `@Entity` identifica classes persistentes e `@Table` indica a tabela. `spring.jpa.hibernate.ddl-auto=validate` manda o Hibernate conferir o esquema criado pelo Flyway. `open-in-view=false` evita manter a sessão de persistência aberta para serializar respostas HTTP.

**Decisão e alternativa.** JDBC manual permitiria controle explícito de cada consulta, mas exigiria mais mapeamento repetitivo. JPA atende bem ao domínio atual. `ddl-auto=update` foi evitado porque alteraria o esquema sem uma migration revisável. Não incluímos Security, Redis ou RabbitMQ antes de precisar deles.

**Comando e evidência.** `.\mvnw.cmd --batch-mode clean verify` resolve dependências, compila, testa e empacota. A resolução e a validação do esquema funcionaram com Java 25; não houve erro de compatibilidade nessa execução. Hibernate resolveu para 7.4.15.Final, sob o gerenciamento do parent.

**Exercício resolvido.** Trocar apenas `@Column(name = "email")` por um nome inexistente altera o banco? Não. Com `validate`, a aplicação deve falhar na inicialização: primeiro é necessário planejar uma migration correspondente. É um exemplo teórico, não uma alteração executada.

**Entrevista.** Spring Data JPA substitui Hibernate? Não; ele oferece abstrações sobre JPA, usando um provedor como Hibernate. **Apresentação.** Abra o POM, uma entidade e uma migration e explique qual parte resolve dependências, qual mapeia objetos e qual realmente cria a tabela.

## Aula 21 — Flyway e migrations

**Objetivo e teoria.** Uma migration é uma alteração versionada no banco. Flyway registra versões e checksums em `flyway_schema_history`. O checksum ajuda a detectar mudanças em scripts já aplicados. O número `V2` é uma sequência do esquema, não a versão comercial da aplicação.

**Prática e código.** Criamos `V1__create_roles.sql` e `V2__create_accounts.sql` em `src/main/resources/db/migration`. Os dois sublinhados separam versão e descrição. O starter Flyway habilita a integração com Spring Boot; `flyway-database-postgresql` fornece suporte ao banco. Na inicialização, Flyway aplica scripts pendentes e depois o Hibernate valida as entidades.

**Decisão e alternativa.** Flyway é o único responsável por criar o esquema. Desabilitamos a inicialização por `schema.sql`/`data.sql`, o clean do Flyway e o baseline automático. Assim, um banco inesperado exige investigação. Liquibase seria outra ferramenta válida, mas introduzir duas não traria benefício. Em ambiente compartilhado, corrija uma migration aplicada por meio de uma nova versão.

**Comandos e evidência.** `.\backend\scripts\Test-Postgres.ps1 -SmokeTest` aplicou V1/V2 em um banco novo e iniciou o JAR duas vezes contra esse mesmo banco. A segunda inicialização reutilizou o histórico sem duplicar os perfis. Uma consulta a `flyway_schema_history` confirmou as duas versões com sucesso. Não houve falha SQL nas migrations desta validação.

**Exercício resolvido.** Depois de compartilhar V2, queremos adicionar `last_login_at`. Devemos editar V2? Não: criar uma migration futura revisada, com um nome/versão compatível com o planejamento, e decidir como tratar linhas existentes. Não adicionamos essa coluna agora.

**Entrevista.** Flyway prova que todos os comportamentos estão corretos? Não. Ele controla aplicação e integridade do histórico; testes verificam regras, e procedimentos operacionais cuidam de recuperação. **Apresentação.** Mostre os dois arquivos e o histórico após a segunda inicialização. A tabela de histórico é infraestrutura, não uma terceira entidade de negócio.

## Aula 22 — Implementação da tabela roles

**Objetivo e teoria.** Evitar repetir fatos sobre o perfil em cada conta. Uma chave primária identifica uma linha; UNIQUE impede repetição de outra chave candidata; CHECK limita valores aceitos. Um UUID é um identificador de 128 bits, não uma permissão ou segredo.

**Prática e SQL.** V1 cria `roles(id uuid PRIMARY KEY, code varchar(16), created_at timestamptz)` com campos obrigatórios, UNIQUE em `code` e CHECK para USER/ADMIN. Insere exatamente os dois perfis usando UUIDs v4 estáveis. Esses UUIDs são dados de referência; seu conhecimento não concede acesso. O trigger rejeita alterações de ID e data de criação.

**Prática em POO.** `Role` é uma entidade com construtor protegido para o ORM, getters e `@Immutable`. `RoleCode` é um enum armazenado com `EnumType.STRING`, evitando depender da posição numérica dos itens. `RoleRepository` expõe apenas `findByCode`; não oferece métodos para criar ou remover perfis. `@Immutable` orienta Hibernate, mas não é um mecanismo de autorização do banco.

**Decisão e alternativa.** Poderíamos colocar somente um enum na conta. A tabela separada mantém o relacionamento aprovado e uma referência explícita. Uma associação de múltiplos perfis por conta seria desnecessária: o modelo atual exige exatamente um. Não criamos contas ADMIN nem endpoint de gerenciamento.

**Comando e resultado.** A consulta `SELECT code FROM roles ORDER BY code;` retornou ADMIN e USER após as migrations. O teste rejeitou `OWNER` pelo CHECK; isso é uma falha esperada de entrada inválida, não um defeito descoberto na migration. A repetição da inicialização não duplicou os seeds.

**Exercício resolvido.** Duas contas USER precisam de duas linhas USER? Não; ambas referenciam a mesma linha. **Entrevista.** UNIQUE é igual a CHECK? Não: UNIQUE compara a unicidade entre linhas; CHECK valida uma condição da própria linha. **Apresentação.** Mostre os seeds, o enum e o repository; explique que autorização por perfil ainda será implementada na camada apropriada.

## Aula 23 — Implementação da tabela accounts

**Objetivo e teoria.** Transformar as decisões do modelo em invariantes executáveis. Uma FK garante existência da referência; NOT NULL garante presença; DEFAULT fornece um valor de inserção. Nenhum deles substitui autorização ou validação completa da API.

**Prática e decisões aprovadas.** V2 cria UUID, `role_id`, e-mail único, `password_hash`, nome, status, cota, uso, reserva e timestamps. D01 aprovou unidades decimais: a cota inicial é `5_000_000_000L` no Java e `5000000000` no SQL. D05 aprovou e-mail ASCII em minúsculas, removendo espaços externos e preservando pontos e `+tag`. O limite futuro de arquivo é 100.000.000 bytes, mas ainda não há upload.

**Código e justificativa.** `Account.canonicalizeEmail` usa `Locale.ROOT` para não depender do idioma da máquina. `@Email` verifica sintaxe na persistência; o banco exige a forma canônica e impõe UNIQUE. O FK usa RESTRICT para impedir remover um perfil referenciado. O CHECK de cota usa `reserved <= quota - used`, junto de contadores não negativos e `used <= quota`, evitando somar valores potencialmente grandes.

**Segurança e alternativa.** `password_hash` guarda o hash recebido, sem getter público. Ainda não criamos um codificador de senha nem autenticador: a fixture sintética testa armazenamento, não criptografia. Guardar a senha original ou usar SHA-256 simples para senhas não atenderia ao modelo de hash adaptativo. Só consultar se o e-mail existe antes de inserir também não impediria uma corrida; UNIQUE decide no banco.

**Comando e resultado.** A suíte executada por `clean verify` rejeitou órfãos, valores inválidos e excesso de cota. As rejeições foram esperadas e verificadas pelos códigos SQLSTATE. Não houve defeito de constraint nessa execução final.

**Exercício resolvido.** Com cota 10, usado 6 e reservado 5, restam 4 bytes; a reserva de 5 viola o CHECK. Com usado 9 e reservado 1, o limite exato é válido. **Entrevista.** Esse CHECK prova o total de bytes dos arquivos? Não; isso dependerá de operações transacionais futuras. **Apresentação.** Explique uma linha válida e uma inválida, sem exibir dados reais ou hashes de usuários.

## Aula 24 — Entidades Java e ORM

**Objetivo e teoria.** Relacionar objetos da POO a linhas sem perder encapsulamento. Uma entidade tem identidade persistente, mesmo quando diferentes instâncias Java representam a mesma linha em momentos distintos. Um DTO representa dados de uma fronteira, como uma resposta HTTP; não precisa carregar detalhes de persistência.

**Prática e anotações.** `Account` usa `@GeneratedValue(strategy = UUID)` para sua identidade; `@ManyToOne(fetch = LAZY, optional = false)` para o perfil; `@JoinColumn` aponta `role_id`. Não há cascade nem lista bidirecional de contas em `Role`: não precisamos carregar um grafo inteiro para classificar uma conta. `@Enumerated(STRING)` persiste o status por nome.

**Timestamps e decisões.** `Instant` representa um instante. `@Generated(event = INSERT)` pede ao Hibernate a data gerada pelo banco; para `updated_at`, INSERT e UPDATE são observados. As colunas são `insertable=false, updatable=false`: defaults e trigger controlam esses valores. A alternativa de callbacks Java funcionaria apenas para alterações feitas por esse código, deixando SQL administrativo sem atualização automática.

**Encapsulamento.** O construtor normal exige perfil e hash, normaliza o e-mail e valida o nome. O construtor protegido atende ao ORM. `changeDisplayName` preserva o limite de caracteres; não adicionamos setters livres para todos os campos. Não criamos uma superclasse genérica para duas entidades diferentes. A API continua devolvendo `HealthResponse`, não entidades.

**Comando e evidência.** `clean verify` salvou uma conta, limpou o contexto e a recarregou. O teste confirmou UUID v4, perfil, defaults e timestamps. Alterações por JPA e SQL avançaram `updated_at`; criação permaneceu igual. Não apareceu divergência de tipos na validação do Hibernate.

**Exercício resolvido.** Alterar o nome de uma conta deve alterar seu ID? Não: é o mesmo objeto de domínio com um atributo diferente. **Entrevista.** LAZY garante que nunca haverá consulta adicional? Não; acessar a associação pode disparar consulta e exige contexto adequado. **Apresentação.** Desenhe `Account.role` no Java e `accounts.role_id` no banco, e mostre por que não usamos um DTO como entidade.

## Aula 25 — Repositories e persistência

**Objetivo e teoria.** Repository é uma abstração para obter e persistir entidades, evitando espalhar acesso a dados nos controllers. Spring Data cria uma implementação em tempo de execução a partir da interface. Isso não elimina a necessidade de transações, SQL correto ou decisões de negócio.

**Prática e código.** `AccountRepository extends JpaRepository<Account, UUID>` declara tipo de entidade e tipo de ID. `findByEmail` retorna `Optional<Account>` para representar ausência explicitamente. O chamador usa e-mail canônico; não usamos uma consulta case-insensitive para esconder inconsistências de armazenamento. `RoleRepository` estende a interface básica e declara somente busca por `RoleCode`.

**Decisão e alternativa.** Escolhemos interfaces pequenas, sem criar um DAO manual paralelo. Um service de cadastro entrará quando essa funcionalidade for solicitada; chamar `save` não significa que já existe cadastro público. No teste, `saveAndFlush` envia a alteração ao banco antes da asserção. `save` sozinho pode adiar SQL até flush/commit; esse detalhe importa ao testar constraints.

**Comando e exemplo.** `.\mvnw.cmd --batch-mode clean verify` executou o teste que salva, limpa o `EntityManager` e busca por e-mail. Limpar o contexto força uma nova leitura, reduzindo o risco de testar somente o objeto ainda em memória. A associação retornou USER e o UUID permaneceu o mesmo.

**Erro real relacionado.** O teste novo de mailbox inválida esperava `ConstraintViolationException` como causa interna, mas ela foi lançada diretamente. Corrigimos a asserção para o tipo direto. A validação de e-mail continuou obrigatória; nenhum teste existente foi afrouxado para obter sucesso.

**Exercício resolvido.** `findByEmail` retornou vazio: devemos usar `.get()` sem verificar? Não; o futuro service precisa decidir entre ausência esperada e erro de domínio. No teste de uma fixture obrigatória, `orElseThrow()` evidencia que sua ausência é uma falha. **Entrevista.** Repository deve decidir a resposta HTTP 409? Não; tradução para o contrato HTTP pertence à aplicação/API. **Apresentação.** Mostre a interface e o teste, diferenciando persistência de fluxo de negócio.

## Aula 26 — Testes de integração

**Objetivo e teoria.** Um teste de integração verifica componentes trabalhando juntos. Aqui, Spring, Hibernate, Flyway, driver e PostgreSQL participam de verdade. MockMvc verifica a camada HTTP sem abrir uma porta; o smoke test do JAR usa HTTP real. São evidências complementares.

**Prática e anotações.** `@SpringBootTest` cria o contexto; `@ActiveProfiles("test")` escolhe configuração isolada; `@ContextConfiguration` instala o guard antes das migrations. `@Transactional` faz rollback das fixtures ao final. O teste de concorrência suspende essa transação externa e usa duas transações independentes para observar commits reais. Um latch libera as duas tentativas, e o UNIQUE permite exatamente uma.

**Isolamento e alternativas.** O initializer aceita apenas loopback, porta explícita e banco `nexus_cloud_test`, sem parâmetros adicionais. Cria um schema aleatório por JVM. Isso evita reaproveitar schemas anteriores e impede um engano comum com URL de desenvolvimento. O teste concorrente deixa somente dados sintéticos nesse schema; o cluster temporário é parado, não apagado automaticamente. Não usamos H2, mocks do banco ou testes desabilitados.

**Comando e resultados reais.** `.\backend\scripts\Test-Postgres.ps1 -SmokeTest` concluiu 36 testes: 28 de persistência, 6 de proteção da URL e os 2 testes anteriores. Zero falhas, erros ou testes ignorados; BUILD SUCCESS. As migrations e o health foram verificados em duas inicializações do JAR. Isso não comprova cadastro, login ou desempenho, ainda ausentes.

**Erro real e solução.** Na primeira execução completa, 35 verificações passaram e uma asserção nova falhou por procurar a exceção de validação no nível errado. O comportamento de rejeição estava correto; a asserção passou a exigir o tipo diretamente lançado. Reexecutamos a suíte inteira sem remover verificações.

**Exercício resolvido.** Duas threads recebem `Reader@example.invalid` e `reader@example.invalid`. Ambas normalizam para o mesmo valor. Resultado correto: um commit e uma violação UNIQUE, não duas contas. **Entrevista.** Por que rollback não basta para testar corrida de commits? Ele pode impedir observar o conflito real entre transações independentes. **Apresentação.** Mostre os relatórios Surefire, o teste concorrente e a distinção entre teste esperado de erro e falha da suíte.

## Aula 27 — Integração do PostgreSQL com GitHub Actions

**Objetivo e teoria.** CI executa verificações automaticamente em um ambiente reproduzível. Um service container fornece uma dependência ao job, como PostgreSQL. Um health check desse container espera o banco aceitar conexões; não é o endpoint `/api/health` da aplicação.

**Prática e YAML.** O workflow manteve `ubuntu-latest`, checkout, Temurin 25, cache Maven, `contents: read`, triggers, `chmod +x mvnw` e `./mvnw --batch-mode clean verify` dentro de `backend`. Acrescentamos `services.postgres` com `postgres:17`, banco `nexus_cloud_test`, porta publicada somente no loopback e `pg_isready` como verificação. `TEST_DB_*` conecta a suíte ao serviço.

**Decisão e alternativa.** A instância é descartável, contém apenas fixtures e usa trust no runner, sem segredo do repositório. Não é configuração para banco de desenvolvimento compartilhado ou produção. Usar o banco pessoal na CI tornaria as execuções dependentes da sua máquina e arriscaria seus dados. A imagem fica na linha 17; uma política futura pode fixar patch/digest e automatizar atualizações.

**Comandos e evidência.** `actionlint .github/workflows/backend-ci.yml` passou na validação estática local. A suíte Maven com PostgreSQL também passou localmente. O PR #5, usado exclusivamente para sincronizar main em develop, teve Backend CI aprovado e foi integrado. A nova configuração com PostgreSQL ainda não executou remotamente: a feature permanece local, conforme autorização.

**Limitação real.** YAML válido não garante execução remota bem-sucedida: disponibilidade da imagem, rede e ambiente do runner só serão observados após um push autorizado. Não registramos uma CI futura como já aprovada. Nenhum erro de sintaxe foi apontado pelo actionlint.

**Exercício resolvido.** Um build local passou e o workflow foi editado. Podemos dizer que a CI nova passou? Não: podemos afirmar validação local e aguardar a execução remota. **Entrevista.** Por que esperar a prontidão do banco? O container pode estar iniciado antes de aceitar conexões; começar os testes antes gera falhas de inicialização. **Apresentação.** Mostre o bloco de serviço e o comando Maven, explique o limite da evidência e use o GitHub Desktop para revisar os commits locais antes de solicitar a publicação.



## Aula 28 — Instância permanente e autenticação local

**Objetivo e teoria.** Diferenciar programa instalado, processo, serviço Windows e cluster. O executável PostgreSQL pode administrar vários diretórios de dados, em portas diferentes. Um processo não precisa estar registrado como serviço. O pgAdmin é um cliente: uma lista vazia de servidores cadastrados não comprova ausência de bancos no disco.

**Diagnóstico real.** A porta 5432 pertencia a um processo PostgreSQL 17 com diretório de outro ambiente. A consulta sem senha não autenticou, e o catálogo de bancos não pôde ser enumerado. A decisão foi preservar esse processo, seus arquivos e dados. Não redefinimos a senha nem relaxamos sua autenticação.

**Implementação.** Usamos os binários já instalados para criar um cluster exclusivo na porta 5433. `initdb -A scram-sha-256` estabeleceu autenticação por senha. O banco `nexus_cloud_dev` pertence ao login `nexus_dev`, sem superusuário, criação de bancos ou criação de perfis. A identidade administrativa é separada. SCRAM verifica a senha por um protocolo de desafio e resposta; não é o mecanismo de hashing de futuras senhas dos usuários da API.

**Configuração e comandos.** As credenciais geradas ficam fora do repositório, em `%LOCALAPPDATA%\NexusCloud`, com permissão de acesso limitada ao usuário Windows e SYSTEM. Da raiz, execute `.\backend\scripts\Start-DevDatabase.ps1`, depois `.\backend\scripts\Import-Env.ps1 -Path "$env:LOCALAPPDATA\NexusCloud\development.env"`. Dentro de backend, `.\mvnw.cmd spring-boot:run` inicia a API com essas variáveis. Em POO, as entidades continuam iguais: alterar a conexão não muda o significado de Account e Role.

**Decisão e alternativa.** Uma instância separada evita interferência no ambiente existente e reutiliza a instalação, sem reinstalar programas. Não criamos um serviço automático do Windows: após reiniciar o computador, o script deve iniciar novamente o banco. Os dados permanecem no disco. O runner nativo de testes também passou a gerar senha SCRAM em vez de usar trust; as aulas anteriores preservam o registro histórico da implementação inicial.

**Resultados observados.** Login com senha funcionou e sem senha foi rejeitado. Flyway aplicou V1/V2 no banco permanente; Hibernate validou as entidades. A aplicação iniciou duas vezes e respondeu ao health. Foram repetidos os 36 testes em banco isolado, com zero falhas, erros ou testes ignorados e BUILD SUCCESS. Nenhuma conta de negócio foi criada.

**Exercício resolvido.** Não existe serviço PostgreSQL em `sc query`, mas 5432 responde: isso é contraditório? Não. Um aplicativo pode ter iniciado postgres.exe diretamente. Identifique o PID e o argumento `-D` antes de escolher onde conectar. Não apague o diretório por desconhecer sua origem.

**Entrevista.** Por que a aplicação não usa o administrador do cluster? Para reduzir privilégios e o impacto de falhas. O proprietário do banco de desenvolvimento ainda pode migrar seu próprio esquema; produção deve separar migração e execução com permissões revisadas.

**Como apresentar e limites.** Mostre a conexão 5433 e as duas migrations, sem projetar o arquivo de credenciais. Explique que dados persistentes sobrevivem ao encerramento do processo, mas disponibilidade após reiniciar depende de iniciá-lo novamente. Cadastro e autenticação dos usuários da API continuam pendentes.

**Complemento das aulas 27–28 — publicação verificada.** Após autorização, publicamos a feature. O [Backend CI](https://github.com/enzogomes2006/nexus-cloud/actions/runs/49985973748) concluiu com sucesso no GitHub para o commit `2d6bd8e`, usando o serviço PostgreSQL. Isso acrescenta evidência remota à validação local; os relatos anteriores de CI ainda pendente pertencem à etapa anterior. O fluxo termina com PR para develop, sem merge automático.

**Revisão do PR #6 — fallback de desenvolvimento.** Foi identificado que o profile dev ainda apontava para 5432 quando DB_URL não estava definida, embora o banco exclusivo esteja em 5433. Corrigimos o valor padrão para 5433 e os comandos de inspeção na documentação. Fallback é o valor usado na ausência de uma configuração explícita; DB_URL continua tendo prioridade. Testes e CI mantêm seus próprios destinos: trocar todas as portas indiscriminadamente quebraria o isolamento. Exercício resolvido: sem DB_URL no profile dev, o destino agora é nexus_cloud_dev em 5433; com DB_URL informada, prevalece o endereço fornecido.

## Aula 29 — Arquitetura em camadas e Service

**Objetivo e teoria.** Uma aplicação separa responsabilidades para que mudanças em HTTP, regras de negócio e persistência não fiquem misturadas. O controller traduz a requisição; o service executa o caso de uso; repositories e entidades representam o acesso e o domínio.

**Exemplo no Nexus Cloud.** AuthController chama RegistrationService, que busca a role USER, codifica a senha e persiste uma conta. A injeção de dependências é feita pelo construtor, deixando claras as dependências necessárias.

**Decisão.** Mantivemos somente as camadas que resolvem responsabilidades distintas, sem criar interfaces ou fábricas sem necessidade. **Exercício resolvido:** HTTP pertence ao controller; regra de cadastro, ao service; SQL, ao repository. **Pergunta de entrevista:** por que não colocar a regra de cadastro no controller? **Resposta:** para manter o controller enxuto e permitir testar o caso de uso sem depender de HTTP.

## Aula 30 — DTOs de entrada e saída

**Objetivo e teoria.** DTO significa Data Transfer Object: um objeto que define os dados que cruzam a API. Ele evita que a entidade de banco vire contrato público e reduz exposição acidental.

**Exemplo.** RegisterRequest recebe nome, e-mail e senha; RegisterResponse devolve id, nome, e-mail, role, status, cota e uso. A senha não aparece na resposta, e RegisterRequest.toString() a oculta como [REDACTED], pois records geram toString() automaticamente.

**Decisão.** O cliente não controla role, status nem cota por meio da entidade. **Exercício resolvido:** hash e senha pertencem ao armazenamento interno e nunca à resposta. **Pergunta de entrevista:** qual risco de aceitar uma entidade JPA como JSON de entrada? **Resposta:** o cliente poderia tentar alterar campos internos e o contrato ficaria acoplado ao esquema do banco.

## Aula 31 — Bean Validation

**Objetivo e teoria.** Bean Validation verifica condições declarativas antes de executar a regra. @NotBlank, @NotNull e @Size descrevem limites; um validator customizado verifica o formato canônico do e-mail.

**Exemplo.** Nome é obrigatório e tem até 100 caracteres; e-mail precisa ser ASCII e válido; senha tem 15–128 caracteres. A senha não é aparada: espaços e caracteres especiais são aceitos.

**Decisão.** O DTO fornece retorno 400 rápido, enquanto o banco ainda protege invariantes persistentes. **Exercício resolvido:** senha de 14 caracteres falha; senha de 128 passa; senha de 129 falha. **Pergunta de entrevista:** por que validar também no banco? **Resposta:** outras rotas de escrita podem não passar pelo mesmo DTO.

## Aula 32 — Hash de senhas com Argon2id

**Objetivo e teoria.** Hash adaptativo é uma transformação não reversível que aumenta o custo de tentativas automatizadas. Salt individual impede que senhas iguais gerem o mesmo hash.

**Exemplo.** PasswordEncoderConfig usa Argon2PasswordEncoder de spring-security-crypto com Bouncy Castle. matches confere uma senha sem descriptografar o hash. Nenhum starter de segurança é habilitado, portanto não aparece autenticação automática antes do login.

**Decisão.** A senha recebida não é normalizada nem registrada. **Exercício resolvido:** dois hashes da mesma senha são diferentes e ambos validam com matches. **Pergunta de entrevista:** por que não usar SHA-256 diretamente para senha? **Resposta:** SHA-256 é rápido e facilita ataques por tentativa; Argon2id usa custo de memória e tempo.

## Aula 33 — Implementação do cadastro

**Objetivo e teoria.** Um endpoint conecta o contrato HTTP ao caso de uso e transforma o resultado em uma resposta estável.

**Exemplo.** POST /api/auth/register recebe displayName, email e password. Com sucesso, responde 201 Created com UUID e os dados públicos da conta.

**Decisão.** O servidor define UUID, role USER, status ACTIVE, cota de 5.000.000.000 bytes e contadores zero. O serviço normaliza o e-mail antes da consulta e preserva pontos e +tags. **Exercício resolvido:** " Reader+tag@EXAMPLE.invalid " vira "reader+tag@example.invalid". **Pergunta de entrevista:** por que devolver 201? **Resposta:** porque uma nova conta foi criada com sucesso.

## Aula 34 — Transações com @Transactional

**Objetivo e teoria.** Uma transação agrupa leituras e gravações; ou a operação conclui, ou o banco reverte suas alterações. Isso evita conta parcialmente criada.

**Exemplo.** RegistrationService.register está anotado com @Transactional. A consulta da role e a gravação da conta participam da operação. saveAndFlush envia a inserção ao PostgreSQL durante a chamada e permite traduzir a violação de unicidade no mesmo fluxo.

**Decisão.** O pre-check de e-mail melhora a mensagem, mas não substitui a constraint única, pois duas requisições simultâneas podem passar pela consulta. **Exercício resolvido:** se a inserção falhar, a conta não fica parcialmente persistida. **Pergunta de entrevista:** por que a transação não elimina a necessidade de UNIQUE? **Resposta:** transações isoladas ainda precisam de uma regra atômica no banco para garantir unicidade concorrente.

## Aula 35 — Tratamento global de exceções

**Objetivo e teoria.** Uma API deve traduzir erros internos para status e corpos previsíveis sem revelar detalhes de implementação.

**Exemplo.** GlobalExceptionHandler usa @RestControllerAdvice e ProblemDetail (RFC 9457): validação e JSON incorreto viram 400; e-mail repetido vira 409; falhas inesperadas viram 500 genérico.

**Decisão.** Somente SQLSTATE 23505 ligado à constraint uq_accounts_email é duplicidade. Outras falhas de integridade não são confundidas com e-mail repetido. **Exercício resolvido:** violação de chave estrangeira não deve responder 409 de e-mail. **Pergunta de entrevista:** por que não retornar a mensagem SQL? **Resposta:** ela pode expor esquema, dados e detalhes sensíveis do servidor.

## Aula 36 — Testes unitários com Mockito

**Objetivo e teoria.** Um teste unitário controla dependências para verificar uma regra isoladamente. Mockito cria substitutos para repositories e PasswordEncoder.

**Exemplo.** RegistrationServiceTest verifica role, normalização, rejeição antecipada de duplicidade e tratamento restrito da constraint única. O teste de RegisterRequest garante que toString() não contém a senha original.

**Decisão.** Mocks aceleram o teste do service, mas não provam que PostgreSQL ou migrations funcionam. **Exercício resolvido:** simule um e-mail já existente e confira que o encoder não é chamado. **Pergunta de entrevista:** o que um mock deixa de verificar? **Resposta:** o comportamento real de SQL, constraints e mapeamento JPA.

## Aula 37 — Testes de integração e concorrência

**Objetivo e teoria.** Teste de integração inicia componentes reais para verificar as fronteiras entre aplicação, JPA, Flyway e PostgreSQL. Concorrência precisa ser testada com transações e conexão reais.

**Exemplo.** RegistrationIntegrationTest executa migrations em PostgreSQL isolado, persiste a conta e confere role, defaults, hash e endpoint health. Duas threads tentam cadastrar variantes do mesmo e-mail; a constraint garante que apenas uma vence.

**Decisão.** Testes usam instância isolada e nunca o banco permanente de desenvolvimento. **Exercício resolvido:** duas chamadas simultâneas resultam em uma conta e um conflito. **Pergunta de entrevista:** por que um teste sequencial não prova concorrência? **Resposta:** porque não reproduz o intervalo em que ambas as requisições passam pelo pre-check.

## Aula 38 — Testando a API pelo Postman

**Objetivo e teoria.** Um cliente HTTP permite conferir contrato, status e serialização sem escrever uma interface web.

**Passos.** No Postman, crie uma requisição POST http://localhost:8080/api/auth/register, selecione Body > raw > JSON e envie:
{
  "displayName": "Reader",
  "email": "reader+demo@example.invalid",
  "password": "uma senha de demonstração"
}
O resultado esperado é 201 Created, role USER, status ACTIVE e cota 5000000000. Repetir o e-mail retorna 409; senha curta ou JSON inválido retorna 400. Não envie role ou quotaBytes para escolher privilégios: esses campos são definidos pelo servidor.

**Limite seguro.** Use apenas ambiente e dados sintéticos; não cole credenciais locais nem senhas reais em capturas ou exemplos públicos. **Exercício resolvido:** compare uma resposta 201 e uma 409 sem mostrar senha ou hash. **Pergunta de entrevista:** o que o Postman valida que um teste unitário do service não valida? **Resposta:** comunicação HTTP, parsing JSON, status e formato serializado da resposta.

## Roteiro de apresentação de um minuto

O Nexus Cloud começou com uma API Java, um contrato JSON e testes. Modelei 13 entidades, mas implementei apenas ROLE e ACCOUNT nesta fase. Flyway versiona o esquema PostgreSQL, Hibernate valida o mapeamento e repositories persistem os objetos. A cota inicial usa 5 bilhões de bytes; e-mails são normalizados e protegidos por unicidade no banco. O cadastro agora separa controller, DTO, service e entidade, usa Argon2id e traduz erros para ProblemDetail. Executei 49 testes, incluindo concorrência, constraints, cadastro e regressão do health, e iniciei o JAR duas vezes em uma instância isolada. Login, JWT e frontend continuam etapas futuras.

## Modelo para cada próxima aula

- Número, assunto e objetivo.
- Estado do trabalho e evidência disponível, como arquivo, teste, commit ou PR.
- Conceito explicado com um exemplo do Nexus Cloud.
- Decisão tomada, alternativa considerada e consequência.
- Passos para reproduzir e resultado realmente observado.
- Falha encontrada, causa e solução, se houver.
- Pergunta de entrevista com resposta e exercício de revisão.
- Pendências e próxima etapa.

## Índice futuro da documentação final

Visão do produto, ambiente reproduzível, arquitetura, dados, contrato HTTP, permissões, armazenamento, testes, CI, operação, experimentos de desempenho, limitações e demonstração. Atualizar o roteiro com evidências do que foi implementado em cada versão.
