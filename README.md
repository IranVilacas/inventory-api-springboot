# Inventory API — Java / Spring Boot

API REST de gestão de inventário para varejo, construída com **Java 21** e **Spring Boot 3**, com validação de dados, controle de movimentação de estoque e testes automatizados.

Projeto de portfólio de **Iran Vilacas** — Analista de Desenvolvimento Jr. | Sistemas de Informação. A ideia nasceu da experiência com sistemas de inventário e sustentação no varejo: cadastrar produtos, controlar saldo e enxergar rápido o que está acabando.

## Funcionalidades

- Cadastro, consulta, atualização e remoção de produtos (CRUD)
- SKU único, normalizado em maiúsculas, com validação de preço e estoque
- Movimentação de estoque com entrada/saída (`delta` positivo ou negativo), sem permitir saldo negativo
- Busca por nome ou SKU e filtro de produtos com estoque baixo
- Erros em JSON padronizado, com mensagens de validação em português e erro por campo
- Endpoint de saúde (`GET /health`)

## Tecnologias

- Java 21 e Spring Boot 3 (Spring Web, Spring Data JPA, Bean Validation)
- H2 em memória para desenvolvimento e testes
- PostgreSQL via perfil `postgres`, configurável por variáveis de ambiente
- Maven, Docker e GitHub Actions (build + testes a cada push)

## Como rodar

Pré-requisitos: **JDK 21** e **Maven 3.9+** (ou Docker).

```bash
# testes
mvn test

# subir a API (H2 em memória) em http://localhost:8080
mvn spring-boot:run
```

Com Docker:

```bash
docker build -t inventory-api .
docker run -p 8080:8080 inventory-api
```

Com PostgreSQL (API + banco via Docker Compose):

```bash
docker compose up --build
```

Para rodar localmente contra um PostgreSQL seu, ative o perfil e ajuste as variáveis:

```bash
SPRING_PROFILES_ACTIVE=postgres \
DB_URL=jdbc:postgresql://localhost:5432/inventory \
DB_USERNAME=inventory DB_PASSWORD=inventory \
mvn spring-boot:run
```

## Endpoints

| Método | Rota | Descrição |
| --- | --- | --- |
| GET | `/health` | Verifica se a API está no ar |
| GET | `/api/products` | Lista produtos. Filtros: `?search=texto` e `?lowStock=5` |
| POST | `/api/products` | Cria um produto (201 + `Location`) |
| GET | `/api/products/{id}` | Consulta um produto |
| PUT | `/api/products/{id}` | Atualiza um produto |
| DELETE | `/api/products/{id}` | Remove um produto (204) |
| POST | `/api/products/{id}/stock` | Movimenta estoque com `{ "delta": -3 }` ou `{ "delta": 10 }` |

### Exemplos

```bash
# criar produto (o SKU é normalizado para TEC-001)
curl -X POST http://localhost:8080/api/products \
  -H "Content-Type: application/json" \
  -d '{"name": "Teclado mecânico", "sku": "tec-001", "price": 249.90, "stock": 12}'

# dar baixa de 3 unidades
curl -X POST http://localhost:8080/api/products/1/stock \
  -H "Content-Type: application/json" \
  -d '{"delta": -3}'

# produtos com estoque baixo (até 5 unidades)
curl "http://localhost:8080/api/products?lowStock=5"

# buscar por nome ou SKU
curl "http://localhost:8080/api/products?search=teclado"
```

### Erros

Respostas de erro seguem sempre o mesmo formato. Exemplo de SKU duplicado (`409 Conflict`):

```json
{
  "timestamp": "2026-12-14T16:00:00",
  "status": 409,
  "error": "Conflict",
  "message": "Já existe um produto com o SKU TEC-001.",
  "path": "/api/products",
  "fields": {}
}
```

Status usados: `400` validação/movimentação inválida, `404` produto não encontrado, `409` SKU duplicado, `422` estoque insuficiente para a baixa.

## Estrutura

```
src/main/java/com/iranvilacas/inventory/
  controller/   # endpoints REST (produtos e health)
  service/      # regras de negócio (SKU único, saldo, movimentação)
  repository/   # Spring Data JPA
  entity/       # entidade Product
  dto/          # entrada/saída da API (records com Bean Validation)
  exception/    # exceções de negócio e tratamento global de erros
src/test/java/com/iranvilacas/inventory/
  service/      # testes unitários do service (Mockito)
  controller/   # testes de integração com MockMvc + H2
```

## Decisões técnicas

- **Camadas simples, sem overengineering:** controller fino, regra de negócio no service, persistência via Spring Data JPA. DTOs em `record` separam o contrato da API da entidade.
- **SKU como identificador de negócio:** único no banco e normalizado (trim + maiúsculas) no service, para `tec-001` e `TEC-001` não virarem dois produtos.
- **Movimentação por delta:** em vez de sobrescrever o saldo, a API recebe a variação e valida o resultado, o que evita saldo negativo e deixa a intenção (entrada/baixa) explícita.
- **Preço em `BigDecimal`:** dinheiro não combina com `double`; precisão de 2 casas validada na entrada.
- **H2 para dev/testes, PostgreSQL em perfil próprio:** roda sem instalar banco, mas o mesmo código sobe contra PostgreSQL só trocando variáveis de ambiente.
- **Erros padronizados:** um `@RestControllerAdvice` traduz exceções de negócio e de validação para um JSON único, fácil de consumir no front-end.

## Testes

```bash
mvn test
```

Cobrem: normalização e duplicidade de SKU, movimentação válida, tentativa de saldo negativo, busca/filtro de estoque baixo, validação de campos e o endpoint de saúde — testes unitários do service e testes de integração HTTP com MockMvc e H2.

## Próximos passos

- Paginação e ordenação na listagem
- Histórico de movimentações de estoque (auditoria de entradas/baixas)
- Autenticação com JWT e perfis de acesso
- Migrations com Flyway no lugar do `ddl-auto: update`
- Documentação OpenAPI/Swagger

## Licença

MIT
