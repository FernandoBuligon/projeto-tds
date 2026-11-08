# BoraFazer API

API do sistema de gerenciamento de tarefas e compromissos pessoais. Java 21, Spring Boot, JPA, MySQL 8.4 e Flyway.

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

O Checkpoint 2 amplia a base existente com CRUD de usuários, categorias e tarefas/compromissos, validação de entradas, tratamento centralizado de erros, eventos de criação, atualização parcial, filtros e paginação. Mantém Java 21, Spring Boot 4.1.0 e MySQL 8.4; nenhuma dependência foi adicionada. O relatório das 18 atividades está em [CHECKPOINT_2.md](CHECKPOINT_2.md).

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
  -d '{"nome":"Ana","email":"ana@example.com","senhaHash":"HASH_PREVIAMENTE_CALCULADO"}'
```

O contrato de `Usuario` do Checkpoint 1 foi preservado: `senhaHash` recebe um hash calculado previamente pelo chamador, nunca uma senha em texto puro. O hash não aparece nas respostas. Autenticação, cálculo de hash e JWT não foram implementados neste checkpoint; `usuarioId` representa o vínculo de dados e não autenticação/autorização.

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

No PUT, envie o mesmo conjunto de campos do POST do recurso. Usuário exige `nome`, `email` e `senhaHash`; seu estado ativo é preservado. Categoria exige `nome` e `usuarioId`. Tarefa exige `titulo`, `tipo`, `prioridade`, `status` e `usuarioId`; `descricao`, `dataPrazo`, `horario` e `categoriaId` são opcionais e aceitam `null`. No PUT, a ausência de um campo opcional limpa seu valor. IDs, datas de auditoria e relacionamentos completos não fazem parte dos corpos de entrada.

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
