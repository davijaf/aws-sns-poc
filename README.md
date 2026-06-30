# AWS SNS · POC Publisher → Topic → Subscriber

POC de mensageria com **Amazon SNS** usando **Java 21 + Spring Boot** e **AWS SDK for Java v2**,
com um front-end web que demonstra **ao vivo** o fluxo *Publisher → Topic → Subscriber*:
você publica uma mensagem e acompanha a notificação chegar no subscriber HTTP, com o
envelope técnico real do SNS.

> Projeto de estudo (treinamento AWS, trilha Java → AWS).

## ✨ Funcionalidades

- **Publicar** mensagens num tópico SNS (com `MessageAttributes`).
- Inscrição por **e-mail**, por **endpoint HTTP** e envio de **SMS**.
- **Subscriber HTTP** que confirma a inscrição automaticamente e armazena as notificações recebidas.
- **Front-end** (servido pelo próprio Spring Boot em `/`) com publicação, painel do tópico,
  subscriber ao vivo e linha do tempo — atualização automática via polling.

## 🧱 Stack

- Java 21 · Spring Boot 3.5
- AWS SDK for Java v2 (`sns`)
- HTML/CSS/JS sem build, em `src/main/resources/static`

## 🚀 Endpoints

| Método | Rota | Função |
|---|---|---|
| `GET`  | `/health`, `/actuator/health` | Health check |
| `POST` | `/sns/publish?message=` | Publica no tópico |
| `POST` | `/sns/subscribe?email=` | Inscreve um e-mail |
| `POST` | `/sns/subscribe-app?endpointUrl=` | Inscreve endpoint HTTP(S) |
| `POST` | `/sns/sms?phoneNumber=&message=` | Envia SMS |
| `POST` | `/sns/receiver` | Recebe confirmação/notificação do SNS |
| `POST` | `/api/publish` | Publish da POC (JSON, com atributos) |
| `GET`  | `/api/state` | Estado da POC (consumido pelo front) |
| `POST` | `/api/reset` | Limpa o estado da demonstração |
| `POST` | `/sns/subscriber` | Subscriber visual (armazena notificações) |

## ⚙️ Configuração

Copie o template e preencha com seus valores:

```bash
cp .env.example .env
```

```dotenv
AWS_REGION=us-east-2
# Deixe em branco para usar a IAM role da EC2 ou o profile ~/.aws:
AWS_ACCESS_KEY_ID=
AWS_SECRET_ACCESS_KEY=
SNS_TOPIC_ARN=arn:aws:sns:<region>:<account-id>:AWS-CLASS-SNS
SERVER_PORT=8080
DEMO_PUBLIC_BASE_URL=http://<ip-publico-da-ec2>:8080
```

> O `.env` é **gitignored** — segredos nunca vão para o repositório.
> Credenciais AWS preferencialmente via **IAM role** (na EC2) ou **profile `~/.aws`** (local).

## ▶️ Rodando local

```bash
set -a; source .env; set +a
mvn spring-boot:run
# abre em http://localhost:8080
```

> Local, o `DEMO_PUBLIC_BASE_URL` fica vazio: o SNS não alcança `localhost`, então o
> subscriber HTTP não é auto-inscrito (publish e os demais endpoints funcionam normalmente).

## ☁️ Deploy (EC2)

```bash
mvn -DskipTests package        # gera target/class3-0.0.1-SNAPSHOT.jar
```

- Rode como serviço `systemd` com `EnvironmentFile` apontando para o `.env`/`app.env`.
- A **IAM role da instância** precisa de permissão de SNS (ex.: `AmazonSNSFullAccess`).
- Defina `DEMO_PUBLIC_BASE_URL=http://<ip>:8080` para o app auto-inscrever o `/sns/subscriber`.

## 🗂️ Estrutura

```
src/main/java/com/aws/class3
├── sns/        # config, controllers e services do SNS
├── demo/       # POC: /api/*, subscriber visual, auto-inscrição
└── health/     # health check
src/main/resources/static   # front-end (index.html, styles.css, app.js)
```

## 📋 Testes manuais

Exemplos de `curl` em [`curl.md`](curl.md), [`exemplo-ec2-curl.md`](exemplo-ec2-curl.md)
e [`resumo-curls.sh`](resumo-curls.sh). Os valores (IP, conta, e-mail, telefone) são
**fictícios** — substitua pelos seus.

## 🔒 Segurança

Nenhum dado sensível é versionado: valores reais ficam apenas no `.env` (gitignored).
Exemplos usam IP de documentação (`203.0.113.10`), account id de exemplo (`123456789012`),
e-mails `@exemplo.com` e telefone fictício.
