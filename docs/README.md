# Documentação do projeto

Projeto de Programação, tema 1: Saúde — Prontuário Eletrônico e Apoio Clínico.
Equipe: Artur Rollemberg, Bruna Aragão e Felipe Bezerra.

| Documento | Conteúdo | Pedido em |
|---|---|---|
| [contrato-rest.md](contrato-rest.md) | Rotas, permissões por perfil, corpos de requisição e resposta, erros e regras de alerta | slides 15 e 38 (contrato REST) |
| [openapi.yaml](openapi.yaml) | A mesma API em OpenAPI 3 (abra em https://editor.swagger.io) | slide 15 (OpenAPI) |
| [matriz-pea.md](matriz-pea.md) | Matriz dos slides 21–24 preenchida: cada conteúdo do PEA com a classe/método e o teste | slides 17 e 38 |
| [diagrama-classes.md](diagrama-classes.md) | Diagramas de classes: domínio, regras de alerta, fonte de leituras, camadas da API e cliente Swing (Mermaid) | slide 38 |
| [rastreabilidade.md](rastreabilidade.md) | Requisito → código → teste, com os cenários normal, limite e falha | slide 15 |

Dados, dicionário de dados e regras de geração: [`../dados/README.md`](../dados/README.md).
Como executar e testar: [`../README.md`](../README.md).

## Testes

```
./mvnw test               # tudo (no PowerShell: .\mvnw.cmd test)
cd api && mvn test        # só a API: regras, criptografia, segurança, agenda, anexos, simulador e persistência
cd desktop && mvn test    # só o cliente: CSV, config.bin, validações e chamadas HTTP
```

`PersistenciaTest` sobe a API, grava dados, **desliga e liga de novo** a aplicação sobre um banco em arquivo e confere que tudo voltou (normal), que reiniciar não duplica nada (limite) e o que acontece se a `CRYPTO_KEY` for trocada (falha, com recuperação ao voltar a chave certa).

## Ainda a preencher pela equipe

- Registros semanais (o que foi feito, dificuldades, próximos passos, responsáveis e prazos).
- Contribuição de cada integrante.
- Resultado do teste de usabilidade com outra equipe e as melhorias feitas depois.
