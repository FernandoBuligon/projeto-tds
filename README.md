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
