# FinTrack Java

Gestor local de finanças pessoais. Registre receitas e despesas, acompanhe vencimentos e compare o fluxo de caixa dos últimos seis meses.

![Painel web do FinTrack com dados fictícios](docs/web.png)

<details>
<summary>Ver a versão desktop em JavaFX</summary>

![Painel do FinTrack em JavaFX com dados fictícios](docs/desktop.png)

</details>

## Como executar

Use um JDK 21 ou superior e compile na máquina que vai executar o JavaFX. Na primeira execução, o Maven baixa as dependências.

```sh
cd fintrack
sh mvnw clean package
java -jar target/fintrack-0.0.1-SNAPSHOT.jar
```

No Windows, substitua `sh mvnw` por `.\mvnw.cmd`. Com Maven instalado, também é possível executar `mvn clean package`.

Abra [http://127.0.0.1:8095](http://127.0.0.1:8095) no navegador. Para iniciar também a janela nativa, encerre o processo com Ctrl+C e execute o comando abaixo.

```sh
java -jar target/fintrack-0.0.1-SNAPSHOT.jar --desktop
```

As duas interfaces usam o mesmo banco. Mantenha apenas um processo em execução. Após lançar uma transação no navegador, clique em **Atualizar** na janela JavaFX.

### Primeiro acesso

O painel abre com dados fictícios. A demonstração é compartilhada por quem acessa a mesma instalação. Use apenas exemplos nesse espaço.

- **Navegador** — use [Criar minha conta](http://127.0.0.1:8095/cadastro) para iniciar um perfil vazio.
- **Desktop** — em **Entrar na conta**, informe nome, e-mail e senha para criar um perfil. Em acessos seguintes, deixe o nome em branco.
- **Relatórios** — em **Transações**, use **CSV do mês** para gerar o extrato completo do período, inclusive as pendências. Os filtros de tela não limitam a exportação.

## Regras financeiras

- Uma pendência só entra no saldo quando é efetivada. A ação **Efetivar hoje** registra a data atual.
- O saldo considera os valores iniciais das contas e as movimentações efetivadas até o fim do mês selecionado.
- O resultado mensal é a diferença entre receitas e despesas efetivadas naquele mês.
- As metas registram o valor reservado manualmente. Alterar uma meta não debita uma conta.

## Estrutura do projeto

A aplicação usa Java 21, Spring Boot 4, Spring Security, JDBC, JavaFX, Spring MVC e Thymeleaf. O código fica em [fintrack/src/main/java/com/fintrack/fintrack](fintrack/src/main/java/com/fintrack/fintrack).

| Classe | Responsabilidade |
| --- | --- |
| Access | Cadastro de perfis e autenticação com BCrypt |
| Ledger | Persistência, validação e operações por proprietário |
| Summary | Saldos, fluxo mensal e distribuição das despesas |
| Desktop | Janela, gráficos e formulários do JavaFX |
| ProfileController | Cadastro e tela de login |
| Web | Painel, filtros e operações financeiras no navegador |
| StatementController | Exportação mensal em CSV |

Por padrão, o H2 grava em `dados/fintrack` na pasta de execução. Mantenha a mesma pasta ao reiniciar. Para testar outro banco, configure `FINTRACK_DB` com a URL JDBC, `FINTRACK_USER` e `FINTRACK_PASSWORD`. O driver MySQL está incluído. Os testes automatizados usam H2 em memória.

## Como continuar o desenvolvimento

Execute `sh mvnw test` na pasta `fintrack`. Os [testes](fintrack/src/test/java/com/fintrack/fintrack) cobrem cálculos, separação de perfis, login, formulários web e exportação.

Para entender o fluxo, acompanhe uma despesa de `Web.save` até `Ledger.save` e observe o recálculo em `Summary`. Um exercício para a próxima etapa é implementar transferências e testar que o saldo total permanece igual quando o dinheiro muda de conta.

## Roadmap

- [x] Estrutura Maven e configuração local
- [x] Cadastro e autenticação de usuários
- [x] Cadastro, edição e exclusão de transações e categorias
- [x] Contas, pendências e metas financeiras
- [x] Dashboard e gráficos no JavaFX
- [x] Interface web com Spring MVC e Thymeleaf
- [x] Exportação de extratos mensais em CSV
- [ ] Configurações de perfil e preferências
- [ ] Validar a persistência em MySQL
- [ ] API REST e documentação com Swagger
- [ ] Deploy na nuvem

## Autor

Kaio Richard Amaral Lisboa
