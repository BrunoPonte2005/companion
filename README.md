# Companion

Rede social acadêmica para estudantes de Ciência da Computação da Universidade de Fortaleza. Reúne dúvidas por matéria, respostas, perfis, moderação e um painel de administração.

## Tecnologias

- **Backend:** Java 21, Spring Boot 4, Spring Security (JWT), Spring Data JPA, Gradle.
- **Frontend:** React 19, Vite, Tailwind.
- **Banco:** MySQL 8.4, com migrações pelo Flyway.
- **Login:** Firebase Authentication (e-mail e senha, verificação de e-mail e recuperação de senha).

## Como funciona

O frontend autentica a pessoa no Firebase e envia o token para a API. O backend valida esse token, exige um e-mail `@edu.unifor.br` verificado e devolve o JWT do Companion, usado nas demais chamadas. Perfis, papéis e publicações ficam no MySQL; as senhas ficam somente no Firebase.

### Programação orientada a aspectos (POA)

Dois interesses transversais ficam em aspectos (Spring AOP com AspectJ), em `backend/src/main/java/com/companion/aspects`, sem código espalhado pelos services e controllers:

- **`ServiceTimingAspect`**: mede o tempo de todo método público dos services. Chamadas acima de 1000 ms (`SLOW_THRESHOLD_MS`) geram um aviso `Operação lenta` no log, para acompanhar a meta de respostas abaixo de 2 s. Com `LOGGING_LEVEL_COM_COMPANION_ASPECTS=DEBUG`, o log mostra o tempo de todas as chamadas.
- **`AuditAspect`**: registra na tabela `audit_logs` cada ação marcada com `@Audited` (alterar papel ou status de alunos, excluir contas e conteúdos, analisar denúncias, responder tickets, editar o FAQ e exportar dados), com quem fez, o item, os dados enviados, o resultado e o tempo. Ações que falham também são registradas. Os registros aparecem na aba **Auditoria** do painel admin.

### Banco de dados e migrações

A estrutura do banco é versionada pelo Flyway, em `backend/src/main/resources/db/migration`. Ao subir, o backend aplica as migrações que faltam e o Hibernate só confere se as tabelas batem com as entidades (`ddl-auto=validate`); ele não cria nem altera tabelas.

- Num banco vazio, a `V1__estrutura_inicial.sql` cria todas as tabelas.
- Num banco que já tinha as tabelas de antes do Flyway, ele marca a V1 como aplicada (baseline) sem executá-la.
- **Mudou uma entidade?** Crie junto uma nova migração, `V2__descricao.sql`, `V3__...`, com o `ALTER TABLE` ou `CREATE TABLE`. Nunca altere uma migração que já foi aplicada.

O histórico da estrutura fica em `flyway_structure_history`. Os dados de exemplo (perfil `seed`, em `db/seed`) têm o histórico próprio, em `flyway_schema_history`.

## Estrutura

| Caminho | Conteúdo |
|---|---|
| `backend/` | API em Spring Boot |
| `frontend/` | Aplicação React ([guia de componentes](frontend/GUIA_COMPONENTES.txt)) |
| `docs/modelo-entidades.puml` | Modelo de entidades |
| `docker-compose.yml` | MySQL, backend e frontend para desenvolvimento |

## Como rodar

Com Docker Desktop:

1. Crie um projeto no [Firebase](https://console.firebase.google.com), ative o login por **E-mail/senha**, autorize o domínio `localhost` e registre um app Web.
2. Copie `.env.example` para `.env` e preencha os valores, seguindo os comentários do arquivo.
3. Na raiz do projeto, execute `docker compose up --build`.

O frontend fica em `http://localhost:5173` e a API em `http://localhost:8080/api`.

Para carregar dados de exemplo em um projeto Firebase de desenvolvimento, defina `SPRING_PROFILES_ACTIVE=seed` e `SEED_USER_PASSWORD` no `.env`.

Todo cadastro começa com o papel `USER`. O primeiro administrador é definido direto no banco: `UPDATE users SET role='ADMIN' WHERE id=X;`.

## Testes

Na pasta `backend`, execute `.\gradlew.bat test`. Os testes não precisam de MySQL nem de um projeto no Firebase.

O `FlywayMigrationIntegrationTest` confere as migrações num MySQL de verdade e só roda com a variável `MYSQL_TEST_URL` apontando para um banco vazio (instruções no próprio arquivo).
