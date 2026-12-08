# BoraFazer

Sistema web para organizar tarefas, compromissos e obrigações pessoais. Cada usuário cria sua conta, registra atividades com categoria, prazo, horário, prioridade e status, filtra a lista e vê em destaque o que está atrasado ou perto de vencer. Um administrador pode ativar e desativar contas.

O projeto tem uma API REST em Spring Boot, na raiz do repositório, e um frontend em Angular, em `frontend/`.

## Tecnologias

| Camada | Tecnologias |
| --- | --- |
| Backend | Java 21, Spring Boot 4.1, Spring Security, Spring Data JPA, Bean Validation |
| Frontend | Angular 22, TypeScript, RxJS |
| Banco de dados | MySQL 8.4, Flyway |
| Autenticação | OAuth 2 (password flow), JWT, BCrypt |
| Testes | JUnit, Mockito, MockMvc, Vitest, Postman |

## Documentos e testes de API

- [Documento de análise](docs/analise-do-projeto.md), também em [PDF](docs/analise-do-projeto.pdf)
- [Coleção Postman](postman/BoraFazer.postman_collection.json) com todos os endpoints
- [Migrations do Flyway](src/main/resources/db/migration)

## Vídeo de apresentação

[Assistir à apresentação](https://drive.google.com/file/d/1V1o1mtwrrvjdpRBnny6O8pRmaYGa3NHJ/view?usp=sharing). Os três vídeos pedidos na entrega estão reunidos em um só:

- arquitetura, configuração e implementação;
- testes dos endpoints e debug;
- sistema em funcionamento.

## Início rápido

Com o ambiente Conda criado (seção [Ambiente](#ambiente)), na raiz do projeto:

```bash
conda activate "$PWD/.conda/borafazer"
cp -n .env.example .env
docker pull mysql:8.4
docker compose up -d --wait
./mvnw spring-boot:run
```

Em outro terminal, também na raiz:

```bash
conda activate "$PWD/.conda/borafazer"
cd frontend
npm ci
npm start
```

Acesse `http://localhost:4200`.

## Usuário inicial

A API cria o administrador na primeira inicialização, com os dados de `ADMIN_EMAIL` e `ADMIN_SENHA` do `.env`. Com os valores de `.env.example`:

| Email | Senha |
| --- | --- |
| `admin@borafazer.local` | `troque-esta-senha` |

Usuários comuns são criados pela tela de cadastro.

## Autenticação

A API usa OAuth 2 com JWT. O login em `POST /oauth/token` devolve um access token de 30 minutos, enviado no cabeçalho `Authorization: Bearer`, e grava um refresh token de 24 horas em cookie `HttpOnly`. Há também um modo HTTP Basic, ativado pelo profile `basic-security`. Permissões, configuração e exemplos estão em [Checkpoint 3](#checkpoint-3).

## Ambiente

O JDK e os downloads do Maven ficam em um ambiente Conda dedicado, incluindo os caches. O Wrapper exige esse ambiente ativo.

Para criar o ambiente:

```bash
CONDA_PKGS_DIRS="$PWD/.conda/borafazer/.cache/conda-pkgs" \
XDG_CACHE_HOME="$PWD/.conda/borafazer/.cache" \
conda env create --prefix "$PWD/.conda/borafazer" --file environment.yml --no-default-packages
```

Para ativar:

```bash
conda activate "$PWD/.conda/borafazer"
```

## Executar

Na primeira configuração, copie `.env.example` para `.env` e ajuste as credenciais. A API usa a porta 8081 e o banco usa 3306.

```bash
cp -n .env.example .env
./mvnw spring-boot:run
```

Para iniciar o MySQL pelo Compose:

```bash
docker compose up -d --wait
```

A imagem `mysql:8.4` precisa existir no contexto Docker selecionado; o Compose não faz downloads. Docker Desktop e Docker Engine podem usar contextos diferentes. Com o banco já disponível, basta iniciar a API.

Após a inicialização, consulte em outro terminal:

```bash
curl -i http://localhost:8081/api/status
```

Resposta com a conexão disponível:

```json
{"aplicacao":"BoraFazer","status":"UP","banco":"MySQL"}
```

`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` e `SERVER_PORT` são definidos em `.env`. `DB_URL` permite substituir a URL JDBC completa.

## Frontend

A interface web fica em `frontend/` e usa Angular 22. O Node.js 24 faz parte do ambiente Conda; se o ambiente foi criado antes do frontend, atualize-o:

```bash
conda env update --prefix "$PWD/.conda/borafazer" --file environment.yml
```

Com o ambiente ativo e a API em execução na porta 8081:

```bash
cd frontend
npm ci
npm start
```

Acesse `http://localhost:4200`. Crie uma conta pela tela de cadastro ou entre com o [usuário inicial](#usuário-inicial).

O endereço da API e as credenciais do cliente OAuth ficam em `frontend/src/app/core/configuracao.ts` e devem corresponder ao `.env`. O código do frontend é público, portanto `OAUTH_CLIENT_SECRET` apenas identifica a aplicação e não protege dados.

| Tela | Funcionalidades |
| --- | --- |
| Entrar / Criar conta | Login e cadastro |
| Tarefas | Cadastro, edição, conclusão, exclusão, filtros, paginação e destaque de atividades atrasadas ou com prazo nos próximos 3 dias |
| Categorias | Cadastro, edição e exclusão |
| Meu perfil | Alteração de dados e exclusão da conta |
| Usuários | Ativação e desativação, somente para administradores |

O access token fica somente em memória. Quando ele expira ou a página é recarregada, a sessão é renovada pelo cookie do refresh token.

Para testar e gerar a versão de produção, em `frontend/dist`:

```bash
npm test -- --watch=false
npm run build
```

## Banco de dados

O Compose cria o banco `borafazer`. Para um MySQL instalado separadamente, use `database/criar-banco.sql` como administrador, ajustando a senha antes da execução.

As migrations em `src/main/resources/db/migration` criam as tabelas:

| Tabela | Dados |
| --- | --- |
| `usuarios` | Nome, email e hash de senha |
| `categorias` | Nome e usuário proprietário |
| `tarefas` | Título, descrição, tipo, prazo, horário, prioridade, status, usuário e categoria |

Tarefas e compromissos são diferenciados pelo campo `tipo`. A categoria é opcional e deve pertencer ao mesmo usuário da atividade.

O Flyway aplica as migrations na inicialização. O Hibernate valida as tabelas com `ddl-auto=validate`.

## STS

Abra o STS a partir do terminal com o ambiente Conda ativo.

1. Configure o JDK do ambiente em `Preferences > Java > Installed JREs`.
2. Selecione `.mvn/settings.xml` em `Preferences > Maven > User Settings` para usar o cache do ambiente.
3. Importe a pasta em `File > Import > Maven > Existing Maven Projects` e execute `BoraFazerApplication` como `Spring Boot App`.

Use a raiz do projeto como diretório de trabalho para carregar `.env`. No Windows, o comando do Wrapper é `mvnw.cmd`.

## Testes

```bash
./mvnw test
```

Os testes de integração usam um banco temporário separado, na porta 3307:

```bash
export MYSQL_TEST_PASSWORD=borafazer_teste_local
docker compose -f compose.test.yaml up -d --wait
./mvnw -Pmysql-it verify
docker compose -f compose.test.yaml down
```

Os avisos e a licença dos scripts Maven Wrapper estão em [NOTICE](NOTICE) e [licenses/Apache-2.0.txt](licenses/Apache-2.0.txt).

## Checkpoint 2

O Checkpoint 2 amplia a base existente com CRUD de usuários, categorias e tarefas/compromissos, validação de entradas, tratamento centralizado de erros, eventos de criação, atualização parcial, filtros e paginação. Mantém Java 21, Spring Boot 4.1.0 e MySQL 8.4; nenhuma dependência foi adicionada.

A migration `V4__adicionar_usuario_ativo.sql` adiciona `ativo`, com valor inicial `true` inclusive para os usuários existentes. As migrations V1–V3 permanecem intactas. Faça a atualização iniciando normalmente a aplicação, com o banco já disponível.

### Endpoints

Todos os caminhos abaixo usam o prefixo `/api`.

| Método | Caminho | Comportamento |
| --- | --- | --- |
| GET | `/status` | Verifica a conexão com o banco (Checkpoint 1) |
| GET, POST | `/usuarios` | Lista ou cadastra usuários |
| GET, PUT, DELETE | `/usuarios/{id}` | Consulta, substitui os dados editáveis ou exclui |
| PATCH | `/usuarios/{id}/ativo` | Altera somente o estado ativo |
| GET | `/categorias?usuarioId=1` | Lista categorias do usuário, por nome |
| POST | `/categorias` | Cadastra categoria |
| GET, PUT, DELETE | `/categorias/{id}` | Consulta, atualiza ou exclui |
| GET | `/tarefas?usuarioId=1` | Pesquisa paginada por usuário |
| POST | `/tarefas` | Cadastra tarefa ou compromisso |
| GET, PUT, DELETE | `/tarefas/{id}` | Consulta, atualiza ou exclui |
| PATCH | `/tarefas/{id}/status` | Altera somente o status |

POST retorna `201` e o cabeçalho `Location`, preenchido por um listener do evento de criação. PUT retorna `200`. PATCH e DELETE retornam `204`. Consultas de registros inexistentes retornam `404`; listas sem resultados retornam `200` com coleção vazia.

### Exemplos de uso

Com o ambiente ativo e o MySQL iniciado, execute `./mvnw spring-boot:run`. Utilize os IDs retornados em cada criação nas requisições seguintes; `1` é apenas um exemplo.

Cadastro de usuário:

```bash
curl -i -X POST http://localhost:8081/api/usuarios \
  -H 'Content-Type: application/json' \
  -d '{"nome":"Ana","email":"ana@example.com","senha":"senha-forte-123"}'
```

A partir do Checkpoint 3, o cadastro recebe `senha` (8 a 72 caracteres) e a API grava somente o hash BCrypt. O hash não aparece nas respostas. Com exceção do cadastro e do status, as requisições exigem autenticação; veja a seção Checkpoint 3.

Cadastro de categoria:

```bash
curl -i -X POST http://localhost:8081/api/categorias \
  -H 'Content-Type: application/json' \
  -d '{"nome":"Estudos","usuarioId":1}'
```

Cadastro de tarefa (use `"tipo":"COMPROMISSO"` para compromisso):

```bash
curl -i -X POST http://localhost:8081/api/tarefas \
  -H 'Content-Type: application/json' \
  -d '{"titulo":"Estudar Java","descricao":"Revisar exercícios","tipo":"TAREFA","dataPrazo":"2026-11-10","horario":"14:30:00","prioridade":"ALTA","status":"PENDENTE","usuarioId":1,"categoriaId":1}'
```

No PUT, envie o mesmo conjunto de campos do POST do recurso. Usuário exige `nome`, `email` e `senha`; seu estado ativo é preservado. Categoria exige `nome` e `usuarioId`. Tarefa exige `titulo`, `tipo`, `prioridade`, `status` e `usuarioId`; `descricao`, `dataPrazo`, `horario` e `categoriaId` são opcionais e aceitam `null`. No PUT, a ausência de um campo opcional limpa seu valor. IDs, datas de auditoria e relacionamentos completos não fazem parte dos corpos de entrada.

Os valores de enum são: `TAREFA`/`COMPROMISSO`, `BAIXA`/`MEDIA`/`ALTA` e `PENDENTE`/`EM_ANDAMENTO`/`CONCLUIDA`. Datas usam `yyyy-MM-dd`, horários usam `HH:mm:ss`. A API permite atividades sem prazo e datas passadas, conforme o modelo existente.

Atualizações parciais:

```bash
curl -i -X PATCH http://localhost:8081/api/tarefas/1/status \
  -H 'Content-Type: application/json' -d '{"status":"CONCLUIDA"}'
curl -i -X PATCH http://localhost:8081/api/usuarios/1/ativo \
  -H 'Content-Type: application/json' -d '{"ativo":false}'
```

Usuários inativos não podem criar, atualizar ou alterar o status de tarefas; podem consultar e excluir atividades existentes. Uma categoria deve pertencer ao mesmo usuário da tarefa. A API não permite transferir categorias ou tarefas para outro usuário. Exclusões de usuários/categorias referenciados e duplicidades (email ou nome de categoria por usuário) retornam `409` sem apagar os registros relacionados.

### Pesquisa e paginação

```bash
curl -G http://localhost:8081/api/tarefas \
  --data-urlencode 'usuarioId=1' \
  --data-urlencode 'titulo=java' \
  --data-urlencode 'status=PENDENTE' \
  --data-urlencode 'prioridade=ALTA' \
  --data-urlencode 'tipo=TAREFA' \
  --data-urlencode 'categoriaId=1' \
  --data-urlencode 'dataPrazoDe=2026-11-01' \
  --data-urlencode 'dataPrazoAte=2026-11-30' \
  --data-urlencode 'page=0' --data-urlencode 'size=20'
```

Somente `usuarioId` é obrigatório. Os demais filtros são combinados com AND. `titulo` busca um trecho sem distinguir maiúsculas/minúsculas e trata `%`, `_` e `!` como texto literal. O intervalo de prazo é inclusivo e, quando utilizado, não seleciona atividades sem prazo. Intervalos invertidos são rejeitados.

A primeira página é `0`, o tamanho padrão é `20` e o limite é `100`. A ordenação é fixa por `id` crescente. A resposta inclui `content`, `number`, `size`, `totalElements` e `totalPages`; cada tarefa inclui usuário e categoria, sem hash nem proxies JPA. Páginas além do total têm `content` vazio. O JSON de paginação utiliza a representação `Page` do Spring Data na versão atual.

### Validação e erros

A API rejeita atributos desconhecidos no JSON, campos obrigatórios ausentes/nulos, textos em branco, limites excedidos, emails inválidos, IDs de referência não positivos, enums e datas inválidos. Bean Validation é aplicada nos contratos de entrada e nos modelos persistidos. Regras de negócio ficam nos services, executados em transações.

Erros usam `application/problem+json` com `status`, `title`, `detail` e `instance`. Erros de Bean Validation incluem `erros`, com `campo` e `mensagem`. Entradas inválidas e regras de negócio retornam `400`; referências ausentes retornam `404`; conflitos de integridade retornam `409`. SQL e detalhes internos da persistência não são expostos nos erros tratados.

### Build e testes do Checkpoint 2

Com o ambiente Conda ativo:

```bash
./mvnw test
./mvnw package
```

`test` executa os testes de modelos, regras de negócio e status, sem exigir banco. `package` também gera `target/borafazer-api-0.0.1-SNAPSHOT.jar`.

Para validar migrations, relacionamentos, constraints, filtros, paginação e os endpoints com MySQL real:

```bash
export MYSQL_TEST_PASSWORD=borafazer_teste_local
docker compose -f compose.test.yaml up -d --wait
./mvnw -Pmysql-it verify
docker compose -f compose.test.yaml down
```

O perfil Maven `mysql-it` inclui `DatabaseIT` e `ApiIT`. Os testes HTTP usam MockMvc com o contexto completo da aplicação e persistência MySQL; as alterações dos testes sofrem rollback. O Compose de testes usa armazenamento temporário em memória e banco separado do desenvolvimento. Para outro banco de testes, defina `MYSQL_TEST_URL`, `MYSQL_TEST_USERNAME` e `MYSQL_TEST_PASSWORD`; nunca aponte esse perfil para dados de uso real. Relatórios ficam em `target/surefire-reports` e `target/failsafe-reports`.

## Checkpoint 3

O Checkpoint 3 adiciona segurança com Spring Security 7: autenticação de usuários gravados no banco, OAuth 2 com password flow, JWT, refresh token em cookie, CORS, permissões de acesso e logout.

| Tópico | Implementação |
| --- | --- |
| Basic Auth | `BasicSecurityConfig`, ativada pelo profile `basic-security` |
| Troca do tipo de segurança | Sem profile (padrão): OAuth 2 + JWT (`OAuthSecurityConfig`). Com `--spring.profiles.active=basic-security`: HTTP Basic |
| OAuth 2 / password flow | `POST /oauth/token` com `grant_type=password`; o cliente se autentica com Basic (`OAUTH_CLIENT_ID`/`OAUTH_CLIENT_SECRET`) |
| JWT | Access token assinado com HMAC-SHA256 (`JWT_SECRET`, mínimo de 32 bytes), com `usuario_id`, `nome` e `authorities` |
| Access e refresh token | Access token de 30 min e refresh token de 24 h (`JWT_ACCESS_VALIDADE`, `JWT_REFRESH_VALIDADE`); a API rejeita refresh tokens usados como access token |
| Refresh token no cookie | O refresh token não vai no JSON; segue em cookie `refreshToken` `HttpOnly`, `SameSite=Strict`, restrito ao caminho `/oauth/token` |
| Refresh token na requisição | `grant_type=refresh_token` lê o cookie, recarrega o usuário (permissões atuais, conta ativa) e renova os dois tokens |
| CORS | Origens permitidas em `CORS_ORIGENS` (padrão `http://localhost:4200`), com credenciais habilitadas para o cookie |
| Usuários no banco | `AppUserDetailsService` carrega usuário e permissões; senhas com BCrypt; usuário inativo não autentica |
| Permissões de acesso | Migration `V5__criar_permissoes.sql` e `@PreAuthorize` nos endpoints |
| Desafio: permissões do projeto final | Permissões por recurso (abaixo) e isolamento: cada usuário acessa somente os próprios dados |
| Logout | `DELETE /tokens/revoke` remove o cookie do refresh token |

### Configuração

Copie as novas variáveis de `.env.example` para o seu `.env` (`JWT_SECRET`, `OAUTH_CLIENT_SECRET` etc.). Sem `JWT_SECRET` e `OAUTH_CLIENT_SECRET`, a aplicação não inicia no modo padrão. Gere segredos próprios, por exemplo com `openssl rand -base64 48`. Em produção, use HTTPS e `COOKIE_SEGURO=true`.

Quando `ADMIN_EMAIL` e `ADMIN_SENHA` estão definidos, a aplicação cria esse administrador na inicialização, caso ele ainda não exista.

Usuários cadastrados antes do Checkpoint 3 têm em `senha_hash` um valor que não é BCrypt. Eles recebem as permissões padrão pela migration, mas só conseguem autenticar depois que a senha for redefinida pelo `PUT /api/usuarios/{id}`, feito pelo administrador.

### Permissões

| Permissão | Libera |
| --- | --- |
| `ROLE_PESQUISAR_CATEGORIA` / `ROLE_PESQUISAR_TAREFA` | GET de categorias / tarefas |
| `ROLE_CADASTRAR_CATEGORIA` / `ROLE_CADASTRAR_TAREFA` | POST, PUT e PATCH |
| `ROLE_REMOVER_CATEGORIA` / `ROLE_REMOVER_TAREFA` | DELETE |
| `ROLE_ADMINISTRAR` | Listar usuários, ativar/desativar usuários e acessar dados de qualquer usuário |

Todo usuário cadastrado recebe as seis primeiras permissões. Sem `ROLE_ADMINISTRAR`, o usuário só acessa os próprios dados: um `usuarioId` alheio em cadastros ou filtros retorna `403`, e um recurso alheio consultado por ID retorna `404`. Sem token, a resposta é `401`.

| Endpoint | Acesso |
| --- | --- |
| `GET /api/status`, `POST /api/usuarios`, `POST /oauth/token` | Público |
| `GET /api/usuarios`, `PATCH /api/usuarios/{id}/ativo` | `ROLE_ADMINISTRAR` |
| `GET`, `PUT`, `DELETE /api/usuarios/{id}` | Próprio usuário ou administrador |
| `/api/categorias/**`, `/api/tarefas/**` | Permissão correspondente + dados próprios |
| `DELETE /tokens/revoke` | Autenticado |

### Exemplos

Login (password flow). O `-c` guarda o cookie do refresh token:

```bash
curl -i -c cookies.txt -u borafazer-web:troque-este-segredo-do-cliente \
  -d grant_type=password -d username=ana@example.com -d password=senha-forte-123 \
  http://localhost:8081/oauth/token
```

```json
{"access_token":"eyJ...","token_type":"bearer","expires_in":1800,"usuario_id":1,"nome":"Ana"}
```

Uso do access token:

```bash
curl -H "Authorization: Bearer $TOKEN" 'http://localhost:8081/api/tarefas?usuarioId=1'
```

Novo access token a partir do cookie:

```bash
curl -i -b cookies.txt -c cookies.txt -u borafazer-web:troque-este-segredo-do-cliente \
  -d grant_type=refresh_token http://localhost:8081/oauth/token
```

Logout:

```bash
curl -i -X DELETE -H "Authorization: Bearer $TOKEN" http://localhost:8081/tokens/revoke
```

Com o profile Basic, as credenciais vão em cada requisição:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=basic-security
curl -u ana@example.com:senha-forte-123 'http://localhost:8081/api/tarefas?usuarioId=1'
```

Erros do endpoint de token seguem a RFC 6749: `{"error":"invalid_grant","error_description":"..."}`, com `400`, ou `401` com `invalid_client`.

### Limitações conhecidas

Os tokens são stateless: o logout remove o cookie, mas um refresh token copiado antes continua válido até expirar, e o access token também vale até expirar. A revogação no servidor exigiria guardar os tokens ou uma lista de bloqueio. O password flow segue o conteúdo da disciplina; a OAuth 2.1 o desaconselha em favor do Authorization Code com PKCE.

### Testes

`./mvnw test` inclui `OAuthSecurityTest` (login, refresh, cookie, logout, CORS, 401/403), `BasicSecurityTest` e `AcessoTest`, sem precisar de banco. `ApiIT` e `DatabaseIT`, no perfil `mysql-it`, cobrem o cadastro com BCrypt, o login real, o isolamento entre usuários e a migration V5.
