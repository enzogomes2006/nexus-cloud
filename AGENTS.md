# Nexus Cloud — contexto e orientações para o Codex

## Projeto e objetivo

- Repositório: https://github.com/enzogomes2006/nexus-cloud
- Plataforma pessoal de armazenamento em nuvem inspirada no Google Drive e Dropbox.
- Autor: Enzo Gomes, estudante de Engenharia da Computação do IFMT, entrando no quinto semestre na criação do projeto.
- Conhecimentos prévios: Java, programação orientada a objetos, banco de dados, Vue, ESP32 e transmissão de dados.
- Objetivo: aprender progressivamente e construir um projeto avançado para o portfólio no GitHub.
- Atue como mentor técnico. Desenvolva somente a etapa solicitada; não implemente todo o projeto automaticamente.

## Comunicação e aprendizado

- Responda em português brasileiro.
- Use inglês nos nomes de classes, métodos, variáveis e demais identificadores de código.
- Explique conceitos novos desde o básico e relacione-os com conhecimentos de POO.
- Explique decisões de arquitetura, suas consequências e as boas práticas aplicadas.
- Ao utilizar um padrão de projeto, explique o problema que ele resolve. Não introduza padrões sem necessidade.
- Proponha exercícios pequenos para o autor programar; não resolva antecipadamente todas as atividades.
- Revise os códigos do autor, explique erros e mostre como verificar a correção.
- Priorize código limpo, testável e de fácil manutenção.
- Trabalhe em etapas curtas e verificáveis. Registre resultados e pendências para facilitar a retomada após desconexões.
- Após a organização inicial do backend, aguarde um comando explícito antes de iniciar a primeira funcionalidade da API.

## Ambiente e tecnologias

Ambiente informado: Windows 10, VS Code, GitHub Desktop, JDK 25, Maven 3.9.16, PostgreSQL 17 e Node.js 24.

Base atual do backend, gerada pelo Spring Initializr:

- Java 25 e Spring Boot 4.2.0.
- Maven; empacotamento JAR, padrão do Maven quando `packaging` é omitido.
- Group: `io.github.enzogomes2006`.
- Artifact: `nexus-cloud`.
- Pacote base: `io.github.enzogomes2006.nexuscloud`.
- Configuração em `application.properties`.
- Dependências: Spring Web MVC, Validation, Spring Boot DevTools e os starters de teste gerados pelo Initializr.
- Classe principal: `NexusCloudApplication`.
- Maven Wrapper 3.3.4, tipo `only-script`, com distribuição Maven 3.10.2 definida em `backend/.mvn/wrapper/maven-wrapper.properties`.
- O Maven do Wrapper é independente do Maven instalado no Windows. Prefira o Wrapper para reproduzir a compilação.

Tecnologias planejadas, ainda não necessariamente configuradas: Spring Data JPA, Spring Security, PostgreSQL, Vue 3, TypeScript, Docker, Redis, RabbitMQ, JUnit e GitHub Actions.

Não adicione dependências futuras antes da etapa que precisa delas. Confirme a compatibilidade em documentação oficial antes de alterar versões. Não substitua Spring Boot 4.2.0 ou Java 25 por versões antigas com base em exemplos desatualizados.

## Estrutura e limites da arquitetura

```text
nexus-cloud/
├── AGENTS.md
├── README.md
├── .gitignore
├── backend/          # Projeto Maven/Spring Boot
├── frontend/         # Frontend futuro em Vue 3 e TypeScript
├── docs/             # Documentação
└── infrastructure/   # Infraestrutura futura
```

- O `pom.xml` fica em `backend/`; a raiz do repositório não é um projeto Maven.
- Preserve o projeto do Initializr e os pacotes iniciados por `io.github.enzogomes2006`.
- O exemplo antigo em `br.com.nexus` foi removido intencionalmente para desenvolver as funcionalidades do zero. Não restaure sua API de upload/download por padrão.
- Mantenha a base enxuta. Introduza camadas, abstrações e integrações conforme a funcionalidade exigir e explique a decisão.
- Não coloque segredos, senhas, arquivos enviados, caches ou artefatos de compilação no Git.
- Preserve o README.md e o .gitignore da raiz. Só os altere quando houver autorização específica para essa mudança.
- Não descarte alterações pessoais ou arquivos de origem incerta. Antes de remover arquivos, confirme sua origem e preserve uma cópia de segurança fora da árvore versionada.
- O backup anterior à organização foi salvo nos arquivos de saída da sessão de 14/12/2026. Preserve esse backup e confirme sua localização antes de qualquer restauração.

## Verificação e execução

A partir da raiz do repositório, no PowerShell:

```powershell
.\backend\mvnw.cmd --version
.\backend\mvnw.cmd -f backend/pom.xml clean verify
.\backend\mvnw.cmd -f backend/pom.xml spring-boot:run
```

Ou execute `sh ./mvnw clean verify` dentro de `backend/` em um ambiente com shell compatível. A validação inicial foi realizada no Windows com `mvnw.cmd`.

- `clean` remove os resultados de compilações anteriores em `target/`.
- `verify` percorre o ciclo de compilação, testes, empacotamento e verificações configuradas.
- O teste inicial `contextLoads` verifica se o contexto do Spring consegue ser criado; ainda não valida funcionalidades de negócio.
- Por enquanto, uma resposta HTTP 404 em `/` é esperada: não há controller para essa rota.
- Confirme a inicialização pelos logs e por uma requisição HTTP. Encerre o processo criado para o teste ao terminar.
- Execute as verificações apropriadas à alteração e relate resultados reais. Não afirme que um teste passou se ele não foi executado.
- Se uma restrição de rede ou permissão impedir um comando, diferencie essa falha de um defeito do projeto.

## Git e colaboração

- Branches existentes: `main`, `develop` e `feature/backend-setup`.
- A organização inicial acontece em `feature/backend-setup`; confira a branch atual e `git status` ao retomar.
- Não faça commits, pushes ou merges sem autorização explícita do autor.
- Não reescreva o histórico, faça reset destrutivo, descarte alterações ou force push sem autorização explícita.
- Use Conventional Commits quando um commit for autorizado, por exemplo: `chore(backend): clean up initial project structure`.
- Oriente o versionamento pelo GitHub Desktop: selecionar o repositório e a branch, revisar cada mudança na aba Changes e só então executar a ação autorizada.
- Revise o diff antes de concluir e explique o que mudou, por quê, como foi validado e o que ainda está pendente.

## Funcionalidades futuras

Cadastro e autenticação de usuários; upload e download; pastas; compartilhamento; versionamento; upload fragmentado; deduplicação com SHA-256; armazenamento distribuído; monitoramento de desempenho.

Essa lista é uma direção de aprendizado e não uma autorização para implementar todas as funcionalidades. Aguarde a escolha da próxima etapa pelo autor.

## Caderno de estudos após cada etapa

- Ao concluir uma etapa, atualize `docs/study/aulas-nexus-cloud.md` e confira as aulas existentes antes de numerar a próxima; não duplique temas nem reescreva o histórico sem evidência.
- Preserve as aulas anteriores. Registre objetivo, teoria desde o básico, exemplo do Nexus Cloud, decisão e justificativa, arquivos e evidências disponíveis, exercícios resolvidos e perguntas de entrevista com respostas.
- Registre erros reais, suas causas e correções quando observados; não invente falhas, testes, execuções, aprovações ou resultados. Distinga relatos importados, cenários teóricos, planejamento e implementação executada.
- Explique como demonstrar a funcionalidade ou o documento e quais limitações permanecem. Mantenha o índice das aulas e o roteiro final coerentes com o estado do projeto.
- Escreva o caderno em português e a documentação técnica em inglês. O repositório é público: não acrescente dados pessoais, caminhos locais, credenciais ou conversas.
- A atualização didática não autoriza novas funcionalidades, mudanças de escopo, commit ou publicação além do pedido da sessão. As demais instruções deste arquivo continuam válidas.

## Estado após a persistência inicial (2026-12-15)

- A sincronização main → develop ocorreu pelo PR #5, com CI aprovada. A implementação de persistência ocorre em `feature/database-setup`; confira o estado real do Git ao retomar.
- Spring Data JPA, driver PostgreSQL e Flyway estão configurados. V1/V2 criam somente ROLE/ACCOUNT; as demais 11 entidades são planejamento.
- D01 e D05 foram aprovadas: unidades decimais (5.000.000.000 bytes de cota; 100.000.000 bytes por arquivo futuro) e e-mail ASCII normalizado em minúsculas, sem espaços externos e preservando pontos/+tags.
- Consulte `docs/database/setup.md` para variáveis de ambiente, perfis, Windows/VS Code, testes isolados e limites de segurança. Não use o banco de desenvolvimento nos testes.
- Flyway gerencia o esquema; Hibernate usa `ddl-auto=validate`. Não altere migrations já aplicadas em ambientes compartilhados; acrescente versões revisadas.
- O endpoint health permanece estático. Ainda não existem cadastro, hashing de senhas, login, JWT, arquivos ou autorização por perfil.
- Aulas 01–17 foram preservadas e 18–27 registram a implementação. Atualize a documentação com resultados reais, distinguindo validação local e execução remota.
- A autorização desta etapa inclui commits locais na feature e somente o merge inicial de sincronização. Push/PR/merge da feature exigem autorização futura.

## Fluxo simplificado e encerramento das tarefas

- Não gere relatórios externos em Markdown, PDF ou outros arquivos ao finalizar tarefas, salvo solicitação explícita do autor. Relatórios completos somente mediante pedido explícito.
- Continue mantendo a documentação técnica do projeto, este AGENTS.md quando necessário, o caderno de estudos e o registro das aulas, os testes automatizados e as boas práticas de desenvolvimento.
- Ao finalizar, apresente apenas um resumo objetivo no próprio chat: o que foi implementado, resultado dos testes, commit realizado (ou informe se não houve), link do Pull Request quando existir, pendências relevantes e próximo passo recomendado.
- Evite repetir informações já conhecidas. A manutenção da documentação do projeto não deve gerar um relatório externo adicional.
- Continue usando Conventional Commits nos commits autorizados. Esta preferência não amplia a autorização para commits, pushes, Pull Requests ou merges.

## Ambiente local de desenvolvimento (2026-12-17)

- Instância exclusiva do Nexus Cloud em 127.0.0.1:5433, PostgreSQL 17.12, banco `nexus_cloud_dev` e usuário `nexus_dev` sem privilégios administrativos. A instância preexistente da porta 5432 foi preservada.
- Credenciais ficam fora do repositório, em `%LOCALAPPDATA%\NexusCloud\development.env`, com acesso local restrito. Use Import-Env.ps1 com -Path; nunca imprima o conteúdo.
- Use `backend/scripts/Start-DevDatabase.ps1` para iniciar o cluster existente após reiniciar o Windows. Não há serviço Windows instalado. Consulte docs/database/setup.md.
- A instância permanente e o runner nativo de testes usam SCRAM-SHA-256. Não troque a autenticação por trust para solucionar falhas de senha.
- O autor autorizou posteriormente commits adicionais, push da feature e PR para develop; merge e cadastro de usuários continuam fora do escopo autorizado.

## Revisão do PR #6 e próxima branch

- O autor autorizou corrigir o fallback dev para 5433, testar, publicar e integrar o PR #6 exclusivamente na develop após todas as verificações aprovadas. A main deve permanecer inalterada.
- Depois do merge, atualizar a develop local e criar `feature/user-registration`. A criação dessa branch não autoriza implementar cadastro; aguarde o próximo comando.
- Preserve as portas independentes dos testes e da CI. DB_URL explícita prevalece sobre o fallback do profile dev.

## Estado da etapa de cadastro de usuários (2026-12-17)

- A branch de trabalho é `feature/user-registration`, criada a partir da `develop` atualizada após o PR #6.
- O cadastro inicial está implementado em `POST /api/auth/register`, sem habilitar login, JWT, filtros de autenticação, autorização ou frontend.
- A separação atual é `AuthController` → `RegistrationService` → repositories/entities. `RegisterRequest` e `RegisterResponse` são DTOs; a resposta nunca expõe entidade, senha ou hash.
- E-mails são ASCII, aparados nas extremidades, convertidos para minúsculas com `Locale.ROOT`, preservando pontos e `+tags`. Duplicidade é protegida por `uq_accounts_email`, inclusive em concorrência.
- O servidor atribui role `USER`, status `ACTIVE`, UUID, cota decimal inicial de 5.000.000.000 bytes e contadores zero. Senhas aceitam espaços/especiais e têm 15–128 caracteres; o armazenamento usa Argon2id via `spring-security-crypto` e Bouncy Castle.
- `GlobalExceptionHandler` usa ProblemDetail: 400 para entrada inválida, 409 para e-mail duplicado e 500 genérico para falhas não classificadas. Somente a constraint de e-mail é traduzida para conflito.
- A cobertura inclui testes unitários, MVC e integração PostgreSQL. A execução mais recente na CI passou em 55 testes, e o smoke test iniciou o JAR duas vezes com as migrations V1/V2 e o health endpoint.
- A documentação técnica está em `docs/api/user-registration.md`; as aulas 29–38 registram DTOs, validação, normalização, Argon2id, transações, concorrência, ProblemDetail, testes e demonstração segura. As aulas anteriores foram preservadas.
- Commits, push e Pull Request desta etapa estão autorizados pelo pedido atual; merge continua proibido. Não altere `main` nem migrations aplicadas. Ao finalizar, apresente apenas resumo no chat.
