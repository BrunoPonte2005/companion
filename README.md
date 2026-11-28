# Companion

Rede social acadêmica para estudantes de Ciência da Computação da Universidade de Fortaleza. Reúne dúvidas por matéria, respostas, perfis, moderação e um painel de administração.

## Tecnologias

- **Backend:** Java 21, Spring Boot 4, Spring Security (JWT), Spring Data JPA, Gradle.
- **Frontend:** React 19, Vite, Tailwind.
- **Banco:** MySQL 8.4.
- **Login:** Firebase Authentication (e-mail e senha, verificação de e-mail e recuperação de senha).
- **Mensageria:** RabbitMQ (Spring AMQP), para gerar as notificações a partir de eventos.

## Como funciona

O frontend autentica a pessoa no Firebase e envia o token para a API. O backend valida esse token, exige um e-mail `@edu.unifor.br` verificado e devolve o JWT do Companion, usado nas demais chamadas. Perfis, papéis e publicações ficam no MySQL; as senhas ficam somente no Firebase.

### Notificações e mensageria

Quando alguém responde uma dúvida, comenta numa resposta, curte uma dúvida ou passa a seguir outra pessoa, o service publica um evento depois que a ação é salva. O evento vai para a exchange `companion.events` do RabbitMQ (routing keys `post.answered`, `reply.commented`, `post.liked` e `user.followed`), cai na fila `companion.notifications` e o `NotificationConsumer` grava a notificação, que aparece na tela **Notificações** com o contador de não lidas.

- Mensagens que falham 3 vezes vão para a dead-letter queue `companion.notifications.dlq`.
- O consumo é idempotente: cada evento tem um id, e uma mensagem repetida não duplica a notificação.
- Se o RabbitMQ estiver fora do ar, ou com `MESSAGING_ENABLED=false`, o backend continua funcionando e cria a notificação direto.

O código fica em `backend/src/main/java/com/companion/messaging`.

## Estrutura

| Caminho | Conteúdo |
|---|---|
| `backend/` | API em Spring Boot |
| `frontend/` | Aplicação React ([guia de componentes](frontend/GUIA_COMPONENTES.txt)) |
| `docs/modelo-entidades.puml` | Modelo de entidades |
| `docker-compose.yml` | MySQL, RabbitMQ, backend e frontend para desenvolvimento |

## Como rodar

Com Docker Desktop:

1. Crie um projeto no [Firebase](https://console.firebase.google.com), ative o login por **E-mail/senha**, autorize o domínio `localhost` e registre um app Web.
2. Copie `.env.example` para `.env` e preencha os valores, seguindo os comentários do arquivo.
3. Na raiz do projeto, execute `docker compose up --build`.

O frontend fica em `http://localhost:5173`, a API em `http://localhost:8080/api` e o painel do RabbitMQ em `http://localhost:15672` (usuário e senha de `RABBITMQ_USER` e `RABBITMQ_PASSWORD`).

Para carregar dados de exemplo em um projeto Firebase de desenvolvimento, defina `SPRING_PROFILES_ACTIVE=seed` e `SEED_USER_PASSWORD` no `.env`.

Todo cadastro começa com o papel `USER`. O primeiro administrador é definido direto no banco: `UPDATE users SET role='ADMIN' WHERE id=X;`.

## Testes

Na pasta `backend`, execute `.\gradlew.bat test`. Os testes não precisam de MySQL, RabbitMQ nem de um projeto no Firebase.
