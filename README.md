# FinTrack Java

Gestor local de finanças pessoais. Registre receitas e despesas, acompanhe vencimentos e compare o fluxo de caixa dos últimos seis meses.

## Baixar e usar

**[Windows 64 bits com Java incluído](https://github.com/Kaio-dev2/FinTrack-Java/releases/latest/download/FinTrack-Windows-x64.zip)** · [JAR para Java 21 ou superior](https://github.com/Kaio-dev2/FinTrack-Java/releases/latest/download/FinTrack.jar) · [Todas as versões e instruções](https://github.com/Kaio-dev2/FinTrack-Java/releases)

No Windows, extraia o ZIP inteiro e abra **FinTrack.cmd**. Mantenha o terminal aberto. Se o navegador não abrir, acesse [Entrar](http://127.0.0.1:8095/entrar). Para fechar, use Ctrl+C no terminal. O pacote também inclui **FinTrack-Desktop.cmd** para a interface JavaFX. Use apenas um dos dois iniciadores.

Para usar o JAR no navegador em outro sistema com Java 21 ou superior, execute `java -jar FinTrack.jar --browser` na mesma pasta a cada vez. As bibliotecas JavaFX desse JAR são para Linux x64.

**Seus dados ficam no computador.** Os iniciadores do ZIP usam a pasta `%LOCALAPPDATA%\FinTrack\dados`. O JAR usa a pasta `dados` do diretório de execução. Os arquivos do banco não são criptografados. Feche a aplicação antes de copiar a pasta para um local protegido.

A imagem abaixo mostra um exemplo com dados fictícios.

![Painel web do FinTrack com dados fictícios](docs/web.png)

<details>
<summary>Ver a versão desktop em JavaFX</summary>

![Painel do FinTrack em JavaFX com dados fictícios](docs/desktop.png)

</details>

## Como compilar e executar pelo código-fonte

Use um JDK 21 ou superior e compile na máquina que vai executar o JavaFX. Na primeira execução, o Maven baixa as dependências.

```sh
cd fintrack
sh mvnw clean package
java -jar target/fintrack-1.0.0.jar
```

No Windows, substitua `sh mvnw` por `.\mvnw.cmd`. Com Maven instalado, também é possível executar `mvn clean package`.

Abra [http://127.0.0.1:8095](http://127.0.0.1:8095) no navegador. Para iniciar também a janela nativa, encerre o processo com Ctrl+C e execute o comando abaixo.

```sh
java -jar target/fintrack-1.0.0.jar --desktop
```

As duas interfaces usam o mesmo banco. Mantenha apenas um processo em execução. Após lançar uma transação no navegador, clique em **Atualizar** na janela JavaFX.

### Primeiro acesso

Na tela de entrada, escolha criar uma conta ou explorar a demonstração. A demonstração é compartilhada por quem acessa a mesma instalação. Use apenas exemplos nesse espaço.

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

## Como montar o ZIP do Windows

Baixe o [Temurin JRE 21.0.13.1+2 para Windows x64](https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/OpenJDK21U-jre_x64_windows_hotspot_21.0.13.1_2.zip) como `jre.zip` na raiz do repositório. O empacotador verifica o SHA-256 do runtime e inclui as licenças originais. Na raiz, execute com JDK 21 e Maven.

```sh
mvn -f fintrack/pom.xml clean package -Djavafx.platform=win
java distribuicao/Empacotar.java jre.zip FinTrack-Windows-x64.zip
```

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
