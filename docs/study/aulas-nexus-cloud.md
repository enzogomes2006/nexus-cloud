# Nexus Cloud • Caderno de estudo e apresentação

**Edição 2 | Aulas 01–17 | Engenharia de software e modelagem de dados**

Use este caderno para explicar o projeto de memória. Leia cada pergunta, responda em voz alta e depois confira o texto. A numeração organiza os temas estudados em sequência.

## O que consigo demonstrar hoje

- **Implementado** — backend em Java 25 com Spring Boot, endpoint GET /api/health, retorno JSON, teste de contexto e teste HTTP simulado. O status e a versão são constantes.
- **Verificado no histórico do projeto** — execução local, falha intencional do teste, integração do backend e da documentação na develop e execução bem-sucedida do Backend CI.
- **Projetado** — armazenamento em nuvem, regras de acesso e modelo conceitual de 13 entidades. Cadastro, PostgreSQL, armazenamento real e frontend ainda são etapas futuras neste registro.

## Como interpretar este registro

As aulas 01–13 foram importadas do material de estudo fornecido e preservadas. Seus relatos de experimentos anteriores pertencem a esse registro; não foram reexecutados nem independentemente confirmados nesta etapa documental. As aulas 14–17 descrevem a modelagem atual e identificam exemplos teóricos. Não acrescente dados pessoais, caminhos locais, conversas ou segredos ao caderno público.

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

## Roteiro de apresentação de um minuto

O Nexus Cloud começou com uma API Java, um contrato JSON pequeno e testes automatizados. O caderno registra o aprendizado desse backend e da integração contínua. Nesta etapa documentei o núcleo de 13 entidades, suas chaves e relações, tipos de dados, normalização e estratégias propostas para concorrência, cota e recuperação de falhas. Separei arquivo lógico, versão e conteúdo físico para planejar histórico e deduplicação sem misturar permissões. Também registrei o que ainda depende de aprovação e o que não foi implementado. Posso demonstrar os documentos e diagramas; ainda não posso demonstrar essas tabelas em execução. A próxima implementação prevista é ROLE e ACCOUNT com PostgreSQL e Flyway, após validar o desenho.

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
