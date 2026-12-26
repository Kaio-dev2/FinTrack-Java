package com.fintrack.fintrack;

import static org.junit.jupiter.api.Assertions.*;

import java.net.*;
import java.net.http.*;
import java.time.*;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WebTests {
  @LocalServerPort int port;
  @Autowired Ledger ledger;
  private final HttpClient client =
      HttpClient.newBuilder()
          .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
          .build();

  private URI url(String path) {
    return URI.create("http://127.0.0.1:" + port + path);
  }

  private String get(String path) throws Exception {
    var result =
        client.send(
            HttpRequest.newBuilder(url(path)).GET().build(), HttpResponse.BodyHandlers.ofString());
    assertEquals(200, result.statusCode(), path);
    return result.body();
  }

  private void submit(String page, String path, String body) throws Exception {
    var token = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"").matcher(get(page));
    assertTrue(token.find(), "Token ausente em " + page);
    var response =
        client.send(
            HttpRequest.newBuilder(url(path))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body + "&_csrf=" + token.group(1)))
                .build(),
            HttpResponse.BodyHandlers.discarding());
    assertEquals(302, response.statusCode(), path);
  }

  @Test
  void cadastroLoginEExtratoDoPerfil() throws Exception {
    String email = UUID.randomUUID() + "@example.test";
    String password = UUID.randomUUID().toString();
    submit("/cadastro", "/cadastro", "name=Teste&email=" + email + "&password=" + password);
    submit("/entrar", "/login", "username=" + email + "&password=" + password);
    assertTrue(get("/").contains("Conta pessoal"));
    var account = ledger.items(email, "contas").getFirst().id();
    var category = ledger.items(email, "categorias").getFirst().id();
    submit(
        "/?form=entrada",
        "/salvar",
        "op=entrada&aba=extrato&nome=DespesaLocal&tipo=despesa&valor=18,75&pago=sim&data="
            + LocalDate.now()
            + "&conta="
            + account
            + "&categoria="
            + category);
    var report = "/extrato.csv?mes=" + YearMonth.now();
    var csv = get(report);
    assertTrue(csv.contains("DespesaLocal"));
    assertTrue(csv.contains(";-18,75;Efetivado"));
    assertEquals(2, csv.lines().count());
    submit("/", "/logout", "");
    assertFalse(get(report).contains("DespesaLocal"));
  }

  @Test
  void paginasDaDemonstracao() throws Exception {
    for (var tab : Web.tabs) assertTrue(get("/?aba=" + tab).contains("Modo demonstração"));
    assertTrue(get("/?aba=extrato&tipo=despesa&form=entrada").contains("Nova transação"));
  }

  @Test
  void protegeColunasDeTextoNoCsv() {
    assertEquals("\"'=1+1\"", StatementController.quote("=1+1"));
    assertEquals("\"a\"\"b;c\"", StatementController.quote("a\"b;c"));
  }
}
