# BoraFazer: documento de análise do projeto

**Disciplina:** Tecnologia em Desenvolvimento de Sistemas, UTFPR Campus Santa Helena, 2026/2\
**Professor:** Giuvane Conti\
**Autor:** Fernando Buligon Antunes, RA 2677172, turma CC27B

## 1. Visão geral

O BoraFazer é uma aplicação web para organizar tarefas, compromissos e obrigações pessoais. Ela reúne em um único lugar o registro, a consulta e o acompanhamento de prazos, e destaca o que está atrasado ou perto de vencer.

O público-alvo são pessoas que querem organizar a própria rotina de forma simples. Cada pessoa tem sua conta e vê somente os próprios dados.

O sistema tem duas aplicações: uma API REST em Spring Boot e um frontend em Angular que a consome. Os dados ficam em um banco MySQL.

## 2. Atores

| Ator | O que faz |
| --- | --- |
| Visitante | Cria uma conta e entra no sistema |
| Usuário | Gerencia as próprias tarefas, compromissos, categorias e perfil |
| Administrador | Faz tudo o que o usuário faz, lista os usuários e ativa ou desativa contas |

## 3. Requisitos funcionais

| Código | Requisito | Onde está no frontend |
| --- | --- | --- |
| RF01 | Cadastrar conta com nome, email e senha | Criar conta |
| RF02 | Entrar com email e senha, e sair | Entrar, botão Sair |
| RF03 | Alterar os dados da conta e excluí-la | Meu perfil |
| RF04 | Cadastrar, consultar, editar e excluir tarefas e compromissos | Tarefas |
| RF05 | Marcar uma atividade como concluída e reabri-la | Tarefas |
| RF06 | Cadastrar, listar, editar e excluir categorias | Categorias |
| RF07 | Filtrar atividades por título, status, prioridade, tipo, categoria e período, com paginação | Tarefas |
| RF08 | Destacar atividades atrasadas e com prazo nos próximos 3 dias | Tarefas |
| RF09 | Listar usuários e ativar ou desativar contas (administrador) | Usuários |

## 4. Requisitos não funcionais

| Código | Requisito | Como é atendido |
| --- | --- | --- |
| RNF01 | Frontend e backend separados | Angular consome a API REST por HTTP e JSON |
| RNF02 | Acesso autenticado | OAuth 2 (password flow) com JWT |
| RNF03 | Senhas protegidas | O banco guarda somente o hash BCrypt |
| RNF04 | Banco versionado | Migrations do Flyway, aplicadas ao iniciar a API |
| RNF05 | Erros padronizados | `application/problem+json`, sem detalhes internos |
| RNF06 | Uso em computador e celular | Layout responsivo |
| RNF07 | Verificação automatizada | Testes unitários, de integração e coleção Postman |

## 5. Regras de negócio

| Código | Regra |
| --- | --- |
| RN01 | O email é único no sistema |
| RN02 | O nome da categoria é único para cada usuário |
| RN03 | Cada usuário acessa somente os próprios dados; o administrador acessa os de todos |
| RN04 | A categoria da tarefa é opcional e deve pertencer ao mesmo usuário |
| RN05 | Tarefas e categorias não podem ser transferidas para outro usuário |
| RN06 | Uma categoria em uso não pode ser excluída |
| RN07 | Um usuário com tarefas ou categorias não pode ser excluído |
| RN08 | Um usuário inativo não consegue entrar nem salvar tarefas |
| RN09 | A senha tem de 8 a 72 caracteres e no máximo 72 bytes |
| RN10 | Uma atividade está atrasada quando não foi concluída e o prazo passou; sem horário, o prazo vale até o fim do dia |

As regras RN01 a RN09 são garantidas pela API. Parte delas também é garantida por restrições do banco, como a RN04, que usa uma chave estrangeira composta. A RN10 é calculada no frontend, no fuso horário do navegador.

## 6. Arquitetura

```mermaid
flowchart LR
    N[Navegador] --> F["Frontend Angular<br/>porta 4200"]
    F -->|"HTTP e JSON"| S["Spring Security<br/>CORS e JWT"]
    subgraph API["API Spring Boot, porta 8081"]
        S --> C[Controllers]
        C --> V["Services<br/>regras e transações"]
        V --> R["Repositories<br/>Spring Data JPA"]
    end
    R --> B[("MySQL 8.4")]
    W[Flyway] -->|"migrations V1 a V5"| B
```

### Backend

O pacote base é `br.edu.utfpr.borafazer`.

| Pacote | Responsabilidade |
| --- | --- |
| `controller` | Rotas, códigos HTTP e validação das entradas |
| `service` | Regras de negócio e transações |
| `repository` | Acesso ao banco com Spring Data JPA |
| `model` | Entidades JPA e enums |
| `dto` | Formatos de entrada e saída; as entidades não são expostas |
| `security` | Autenticação, tokens, permissões, CORS e isolamento entre usuários |
| `event` | Evento de criação, que preenche o cabeçalho `Location` |
| `exception` | Tratamento centralizado dos erros |

### Frontend

| Pasta em `frontend/src/app` | Responsabilidade |
| --- | --- |
| `core` | Sessão, interceptor, guards, serviços HTTP, modelos e cálculo de prazo |
| `pages` | Telas, carregadas sob demanda pelas rotas |
| `shared` | Janela modal, confirmação e validadores |

### Tecnologias

| Camada | Tecnologias |
| --- | --- |
| Backend | Java 21, Spring Boot 4.1, Spring Security, Spring Data JPA, Bean Validation |
| Frontend | Angular 22, TypeScript, RxJS |
| Banco | MySQL 8.4, Flyway |
| Testes | JUnit, Mockito, MockMvc, Vitest, Postman |
| Ambiente | Docker Compose, Conda, Maven Wrapper, npm |

## 7. Modelo de dados

```mermaid
erDiagram
    usuarios ||--o{ categorias : possui
    usuarios ||--o{ tarefas : possui
    categorias |o--o{ tarefas : classifica
    usuarios ||--o{ usuario_permissao : recebe
    permissoes ||--o{ usuario_permissao : concede
    usuarios {
        bigint id PK
        varchar nome
        varchar email UK
        varchar senha_hash
        boolean ativo
    }
    categorias {
        bigint id PK
        bigint usuario_id FK
        varchar nome
    }
    tarefas {
        bigint id PK
        bigint usuario_id FK
        bigint categoria_id FK
        varchar titulo
        text descricao
        varchar tipo
        date data_prazo
        time horario
        varchar prioridade
        varchar status
    }
    permissoes {
        bigint id PK
        varchar descricao UK
    }
    usuario_permissao {
        bigint usuario_id PK, FK
        bigint permissao_id PK, FK
    }
```

`usuarios`, `categorias` e `tarefas` também têm `criado_em` e `atualizado_em`. Tarefas e compromissos têm os mesmos campos, por isso ficam na mesma tabela e são diferenciados por `tipo`.

| Campo | Valores |
| --- | --- |
| `tipo` | `TAREFA`, `COMPROMISSO` |
| `prioridade` | `BAIXA`, `MEDIA`, `ALTA` |
| `status` | `PENDENTE`, `EM_ANDAMENTO`, `CONCLUIDA` |

| Migration | Conteúdo |
| --- | --- |
| V1 | Tabela `usuarios` |
| V2 | Tabela `categorias` |
| V3 | Tabela `tarefas`, com restrições e índices para os filtros |
| V4 | Coluna `ativo` em `usuarios` |
| V5 | Tabelas `permissoes` e `usuario_permissao`, com as permissões iniciais |

## 8. Segurança

```mermaid
sequenceDiagram
    participant F as Frontend
    participant A as API
    participant B as Banco
    F->>A: POST /oauth/token (email e senha)
    A->>B: Busca usuário e permissões
    A-->>F: Access token no JSON e refresh token em cookie HttpOnly
    F->>A: GET /api/tarefas com Bearer
    A-->>F: 200, somente dados do usuário
    Note over F,A: O access token expira em 30 minutos
    F->>A: GET /api/tarefas com Bearer expirado
    A-->>F: 401
    F->>A: POST /oauth/token (refresh token no cookie)
    A-->>F: Novos tokens
    F->>A: Repete a requisição
```

- O access token vale 30 minutos e fica somente na memória do navegador.
- O refresh token vale 24 horas e fica em cookie `HttpOnly`, que o JavaScript não consegue ler.
- Cada operação com categorias e tarefas exige uma permissão, verificada com `@PreAuthorize`. Depois, o serviço confere se o dado pertence ao usuário.
- Recursos de outro usuário consultados por ID retornam `404`, para não revelar que existem.
- O profile `basic-security` troca o JWT por HTTP Basic, para demonstração. O frontend usa o modo padrão, com JWT.

## 9. Endpoints

| Método | Caminho | Acesso |
| --- | --- | --- |
| GET | `/api/status` | Público |
| POST | `/oauth/token` | Público, com credenciais do cliente OAuth |
| DELETE | `/tokens/revoke` | Autenticado |
| POST | `/api/usuarios` | Público |
| GET | `/api/usuarios` | Administrador |
| GET, PUT, DELETE | `/api/usuarios/{id}` | Próprio usuário ou administrador |
| PATCH | `/api/usuarios/{id}/ativo` | Administrador |
| GET, POST | `/api/categorias` | Permissão de categoria e dados próprios |
| GET, PUT, DELETE | `/api/categorias/{id}` | Permissão de categoria e dados próprios |
| GET, POST | `/api/tarefas` | Permissão de tarefa e dados próprios |
| GET, PUT, DELETE | `/api/tarefas/{id}` | Permissão de tarefa e dados próprios |
| PATCH | `/api/tarefas/{id}/status` | Permissão de tarefa e dados próprios |

Exemplos de requisição estão no `README.md`, e a coleção completa, em `postman/BoraFazer.postman_collection.json`.

## 10. Telas principais

Lista de atividades, com os destaques de prazo e os filtros:

![Tela de tarefas](imagens/tarefas.png)

Formulário de atividade:

![Formulário de atividade](imagens/formulario.png)

## 11. Testes

| Conjunto | Quantidade | O que verifica |
| --- | --- | --- |
| Unitários do backend | 34 | Modelos, regras de negócio, autenticação e permissões |
| Integração com MySQL | 28 | Endpoints, migrations, restrições e isolamento entre usuários |
| Unitários do frontend | 8 | Sessão, renovação do token e cálculo de prazo |
| Coleção Postman | 42 requisições, 68 verificações | Todos os 20 endpoints, com casos de sucesso e de erro |

## 12. Diferenças em relação à proposta inicial

- O banco previsto era PostgreSQL, e o projeto usa MySQL 8.4. A persistência continua com JPA e Flyway.
- Foram acrescentados o perfil de administrador, a ativação de contas e as permissões por recurso.

## 13. Limitações conhecidas

- O logout remove o cookie do navegador, mas não invalida tokens já copiados, que valem até expirar.
- A alteração do perfil exige informar a senha, e a API não confere a senha anterior.
- O sistema não envia notificações nem recupera senha por email.
