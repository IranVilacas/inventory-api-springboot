# Guia de entrevista — Inventory API (Java/Spring Boot)

Como explicar este projeto em linguagem simples, sem decorar texto.

## Pitch de 30 segundos

"É uma API REST de inventário para varejo, em Java 21 com Spring Boot. Ela cadastra produtos com SKU único, controla entrada e saída de estoque sem deixar o saldo ficar negativo e permite buscar produtos e filtrar os que estão com estoque baixo. Tem validação de dados, erros padronizados em JSON, testes automatizados e roda com H2 para desenvolvimento ou PostgreSQL via Docker. Fiz esse projeto porque já trabalhei com sistemas de inventário e sustentação no varejo, então quis mostrar esse domínio com código limpo e testado."

## Se perguntarem "como você organizou o código?"

- **Controller:** recebe a requisição HTTP e devolve a resposta. Não tem regra de negócio.
- **Service:** onde ficam as regras — SKU único e normalizado, saldo não pode ficar negativo, delta zero é inválido.
- **Repository:** Spring Data JPA, conversa com o banco. A busca por nome/SKU e o filtro de estoque baixo são uma consulta só.
- **Entity x DTO:** a entidade é o modelo do banco; o DTO (record) é o contrato da API, com as validações de entrada. Assim, mudar o banco não quebra quem consome a API.
- **Exception handler global:** toda exceção de negócio vira um JSON de erro padronizado, com status certo (404, 409, 422...).

## Perguntas prováveis

1. **Por que movimentação com delta e não atualizar o estoque direto?**
   Porque a intenção fica clara (entrou 10, saiu 3) e a regra "não pode ficar negativo" é validada no momento da movimentação. Sobrescrever o saldo esconde erro e perde o sentido da operação.

2. **Como você garante SKU único?**
   Duas camadas: o service normaliza (maiúsculas, sem espaços) e verifica antes de salvar, devolvendo 409 com mensagem clara; e a coluna tem `unique` no banco como última defesa.

3. **Por que BigDecimal para preço?**
   `double` tem erro de ponto flutuante (0.1 + 0.2 ≠ 0.3). Dinheiro precisa de precisão exata, então uso `BigDecimal` com 2 casas.

4. **H2 e PostgreSQL ao mesmo tempo?**
   H2 em memória deixa rodar e testar sem instalar nada. O perfil `postgres` troca só a configuração (URL/usuário/senha por variável de ambiente); o código é o mesmo porque o JPA abstrai o banco.

5. **O que você testou?**
   Regras do service com Mockito (SKU duplicado, saldo negativo, delta zero) e o fluxo HTTP completo com MockMvc + H2 (criar, duplicar, movimentar, buscar, validar campo errado). O CI no GitHub Actions roda tudo a cada push.

6. **O que faria diferente numa versão 2?**
   Histórico de movimentações para auditoria, paginação, autenticação JWT, migrations com Flyway em vez de `ddl-auto: update` e documentação Swagger. Sei que `ddl-auto: update` é prático para portfólio, mas em produção o certo é migration versionada.

## Frases honestas que funcionam

- "É um projeto de portfólio, mas as regras vieram de problema real de varejo: SKU duplicado e saldo negativo são os erros clássicos."
- "Preferi arquitetura simples e bem testada a encher de padrão que eu não saberia defender."
- "Se o time usar outra stack, a lógica de negócio que aprendi aqui transfere: validação na borda, regra no service, erro padronizado."
