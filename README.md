# Payments API

API de pagamentos para uma loja de produtos digitais (e-books, cursos, licenças). O cliente faz a compra, a API gera uma cobrança Pix no Pagsmile (sandbox), salva a transação no PostgreSQL e permite acompanhar o status do pagamento.

Desenvolvido para o desafio técnico de Desenvolvedor Back-end Júnior.

## Objetivo

Criar e consultar pagamentos através de uma API documentada, integrada a um gateway real em ambiente de testes. O foco foi manter os dados consistentes (o status do pagamento segue regras fixas de transição) e tratar bem as falhas da integração, devolvendo códigos HTTP que façam sentido para quem consome a API.

## Tecnologias

- Java 17 e Spring Boot 4.2 (Web MVC, Data JPA, Validation, Actuator)
- PostgreSQL 16 com migrations no Flyway
- `RestClient` do Spring para chamar o gateway
- springdoc-openapi para o Swagger
- JUnit 5, Mockito e MockMvc nos testes
- Docker e Docker Compose

## Arquitetura

Separei o projeto em camadas:

```
com.seliprin.payments
├── controller             endpoints REST
├── dto                    requests e responses da API
├── service                regras de negócio
├── domain                 entidade Payment e os status
├── repository             acesso ao banco e filtros da listagem
├── integration/pagsmile   cliente HTTP do Pagsmile
├── config                 configurações (Pagsmile e OpenAPI)
└── exception              exceções e tratamento global de erros
```

Algumas decisões que tomei:

- O status do pagamento não tem setter. Ele só muda pelos métodos `markPaid`, `markFailed`, `markExpired` e `cancel`. Depois que o pagamento chega em um status final (PAID, FAILED, EXPIRED ou CANCELED), ele não muda mais. Se a mesma transição acontecer duas vezes, nada acontece; se for uma transição inválida, a API responde 409.
- Tudo que é específico do Pagsmile fica no pacote `integration.pagsmile`. Se um dia trocar de gateway, o resto do código não precisa mudar.
- O pagamento é salvo como PENDING antes de chamar o gateway. Assim, se a chamada falhar, o registro continua no banco como FAILED, com o motivo da falha.
- A chamada HTTP ao gateway fica fora de transação de banco, para não segurar uma conexão do pool enquanto espera a resposta.
- Valores em `BigDecimal` / `NUMERIC(12,2)` e datas em `Instant` / `TIMESTAMPTZ` (UTC).
- Os erros seguem o formato Problem Details (RFC 9457).

## Integração: Pagsmile

Escolhi o Pagsmile com pagamento via Pix, usando o ambiente sandbox (`https://gateway-test.pagsmile.com`).

### Fluxo

1. O cliente chama `POST /api/v1/payments` com o produto, o valor e os dados do comprador.
2. A API valida os dados e salva o pagamento como PENDING.
3. A API chama `POST /trade/pay` no Pagsmile, enviando o id do pagamento como `out_trade_no`.
4. O Pagsmile devolve o `trade_no`, o código Pix (copia e cola) e o tempo de expiração. A API salva esses dados e responde 201.
5. Para atualizar o status, o cliente chama `POST /api/v1/payments/{id}/sync`. A API consulta o Pagsmile (`/trade/query`) e aplica a mudança de status.

A autenticação no Pagsmile é feita com `Authorization: Basic base64(app_id:security_key)`, montado a partir das variáveis de ambiente. Como o id do pagamento vai como `out_trade_no` e o Pagsmile não aceita valores repetidos, a mesma cobrança não é criada duas vezes no gateway.

Mapeamento de status:

| Pagsmile | API |
|---|---|
| PROCESSING, RISK_CONTROLLING | PENDING |
| SUCCESS | PAID |
| REFUSED, FAILED | FAILED |
| EXPIRED | EXPIRED |
| CANCEL | CANCELED |

Se o gateway devolver um status que não está na tabela, o pagamento continua como está e é registrado um aviso no log.

### Erros na integração

- Gateway fora do ar, timeout ou erro 5xx: o pagamento fica FAILED e a API responde **502**.
- Gateway recusou (código diferente de `10000`, como CPF inválido ou pedido duplicado) ou respondeu 4xx: o pagamento fica FAILED e a API responde **422**.

### Sobre o sandbox

Para conseguir credenciais próprias no Pagsmile é preciso passar por contato comercial, então usei as credenciais públicas de teste que eles mesmos publicam na documentação. Elas ficam só no `.env`, fora do repositório. Para usar outras, basta trocar `PAGSMILE_APP_ID` e `PAGSMILE_SECURITY_KEY`.

No sandbox ninguém paga o Pix de verdade, então as cobranças ficam em PENDING. O endpoint de sync consulta o status real no gateway.

## Endpoints

| Método | Rota | O que faz |
|---|---|---|
| POST | `/api/v1/payments` | Cria um pagamento Pix |
| GET | `/api/v1/payments/{id}` | Consulta um pagamento |
| POST | `/api/v1/payments/{id}/sync` | Atualiza o status consultando o gateway |
| GET | `/api/v1/payments` | Histórico paginado, com filtros por `status`, `from` e `to` |

Os parâmetros, exemplos e códigos de resposta de cada endpoint estão no Swagger.

## Como rodar

Precisa de Docker. Para rodar sem Docker ou rodar os testes, também precisa de Java 17+.

### 1. Configurar o .env

```bash
cp .env.example .env
```

Depois preencha `PAGSMILE_APP_ID` e `PAGSMILE_SECURITY_KEY`. Para usar o sandbox público: na [página de Pix da documentação do Pagsmile](https://docs.pagsmile.com/reference/payin/submit-a-payin/brazil/pix), o exemplo de requisição tem um token `Basic`. Decodificando esse token em Base64, você obtém `app_id:security_key`.

Variáveis:

- `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`: conexão com o PostgreSQL
- `PAGSMILE_BASE_URL`: URL do gateway (padrão: sandbox)
- `PAGSMILE_APP_ID`, `PAGSMILE_SECURITY_KEY`: credenciais do Pagsmile (obrigatórias)
- `PAGSMILE_NOTIFY_URL`: URL de notificação enviada ao gateway

Se alguma credencial obrigatória estiver faltando, a aplicação não sobe.

### 2. Subir

Com Docker (banco e API):

```bash
docker compose up -d --build
```

Ou, para desenvolver, só o banco no Docker e a API pelo Maven:

```bash
docker compose up -d postgres
./mvnw spring-boot:run
```

O Flyway cria as tabelas automaticamente na inicialização.

### 3. Testar

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI (JSON): http://localhost:8080/v3/api-docs
- Health check: http://localhost:8080/actuator/health

No Swagger, o `POST /api/v1/payments` já vem com um exemplo preenchido (com um CPF de teste válido). É só clicar em "Try it out" e depois em "Execute".

Pelo terminal:

```bash
curl -X POST http://localhost:8080/api/v1/payments \
  -H "Content-Type: application/json" \
  -d '{
    "description": "E-book: Java para iniciantes",
    "amount": 39.90,
    "customerName": "Maria Silva",
    "customerEmail": "maria@example.com",
    "customerDocument": "11032341882"
  }'
```

### Problemas comuns

- **Porta 5432 ocupada** (por exemplo, por um PostgreSQL instalado na máquina): mude `DB_PORT` no `.env` e suba de novo.
- **Porta 8080 ocupada ao rodar com Docker:** pare a aplicação que estiver rodando pelo Maven.

## Testes automatizados

```bash
./mvnw test
```

Os testes não dependem de banco nem de internet. Eles cobrem:

- as regras de transição de status do pagamento;
- o mapeamento dos status do Pagsmile;
- o service, com o gateway mockado: sucesso, recusa, gateway fora do ar, pagamento inexistente e sync;
- os endpoints com MockMvc: 201, os erros de validação (400), 404, 405, 409, 422, 502 e o limite de paginação.

## Segurança

- As credenciais ficam só em variáveis de ambiente. O `.env` está no `.gitignore` e no `.dockerignore`.
- A security key nunca aparece nos logs.
- O CPF é validado pelos dígitos verificadores e volta mascarado nas respostas (`***.323.418-**`).
- Há validação na API e também no banco (`CHECK`, `NOT NULL`, `UNIQUE`).
- Erros inesperados retornam uma mensagem genérica, sem stack trace.
- O container da API roda sem usuário root.

## O que eu faria com mais tempo

- Receber o webhook do Pagsmile, validando a assinatura HMAC (`Pagsmile-Signature`).
- Autenticação na API.
- Um job para sincronizar os pagamentos pendentes e expirar os vencidos.
- Testes de integração com Testcontainers.
- Logs estruturados em JSON.

## Uso de IA

Foi utilizado o Claude Code como assistente durante o desenvolvimento, principalmente para:

- **Pesquisa e decisões:** comparar a documentação dos dois gateways. Escolhi o Pagsmile porque o Juntos Se Faz cobra uma taxa para liberar o acesso à API. Antes de começar o código, testei o sandbox com chamadas manuais.
- **Ambiente:** resolver problemas de configuração.
- **Código:** gerar partes do código a partir das decisões que tomei: como por exemplo a entidade e as regras de status.
- **Revisão:** revisar o código e a documentação do Swagger, por exemplo para corrigir os exemplos de erro, que não batiam com a resposta real da API.

Como revisei e validei:

- **Antes do código:** chamei manualmente os endpoints `/trade/pay` e `/trade/query` do sandbox. Assim confirmei o formato real das respostas (status, campos, horários em UTC, valores) antes de modelar a entidade e o cliente HTTP.
- **Revisão de código:** todo código gerado passou por leitura antes do commit, e só entrou o que eu conseguia justificar tecnicamente. Ajustei as convenções do projeto, como o nome do pacote base, o versionamento das migrations por timestamp e a remoção de comentários redundantes. O histórico foi organizado em commits pequenos e atômicos no padrão Conventional Commits, o que facilita revisar cada etapa separadamente.
- **Teste manual:** usei o Swagger para criar, consultar, sincronizar e listar pagamentos contra o sandbox, e forcei os cenários de erro (dados inválidos, CPF inválido, id inexistente, JSON malformado). Nessa revisão, percebi que os exemplos de erro do Swagger não batiam com a resposta real da API e corrigi a documentação.
- **Testes automatizados:** os testes cobrem as regras que eu considero críticas, que são as transições de status e o comportamento quando o gateway recusa ou está fora do ar. Rodei a suíte a cada mudança.
- **Validação final:** subi a aplicação completa pelo Docker Compose, do mesmo jeito que está descrito neste README, para garantir que funciona do zero.

## Deploy

A API está publicada no Render, usando o plano gratuito e o mesmo Dockerfile do projeto:

- Swagger UI: https://payments-api-vclo.onrender.com/swagger-ui.html
- API: https://payments-api-vclo.onrender.com/api/v1/payments
- Health check: https://payments-api-vclo.onrender.com/actuator/health

No plano gratuito, a instância hiberna depois de alguns minutos sem uso, e a primeira requisição pode levar cerca de 50 segundos para responder.

A infraestrutura (API e PostgreSQL) está descrita no [render.yaml](render.yaml), e cada push na `main` gera um novo deploy. As credenciais do Pagsmile são configuradas direto no painel do Render, fora do repositório.
