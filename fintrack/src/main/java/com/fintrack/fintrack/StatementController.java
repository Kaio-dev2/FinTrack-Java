package com.fintrack.fintrack;

import java.nio.charset.StandardCharsets;
import java.security.Principal;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

@Controller
public class StatementController {
  private final Ledger ledger;

  public StatementController(Ledger ledger) {
    this.ledger = ledger;
  }

  static String quote(String value) {
    if (value.matches("^[=+@-].*")) value = "'" + value;
    return "\"" + value.replace("\"", "\"\"") + "\"";
  }

  @GetMapping("/extrato.csv")
  @ResponseBody
  ResponseEntity<byte[]> export(Principal principal, @RequestParam String mes) {
    var m = Web.period(mes);
    var csv = new StringBuilder("\uFEFFData;Descrição;Conta;Categoria;Valor;Status\r\n");
    for (var e : new Summary(ledger, Web.owner(principal), m).month)
      csv.append(
              String.join(
                  ";",
                  e.day(),
                  quote(e.label()),
                  quote(e.account()),
                  quote(e.category()),
                  e.amount().toPlainString().replace('.', ','),
                  e.paid() ? "Efetivado" : "Pendente"))
          .append("\r\n");
    return ResponseEntity.ok()
        .header("Content-Disposition", "attachment; filename=fintrack-" + m + ".csv")
        .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
        .body(csv.toString().getBytes(StandardCharsets.UTF_8));
  }
}
