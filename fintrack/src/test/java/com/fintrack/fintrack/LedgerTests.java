package com.fintrack.fintrack;

import static com.fintrack.fintrack.Ledger.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class LedgerTests {
  @Autowired Ledger ledger;
  private final String user = "local@example.test";
  private final YearMonth current = YearMonth.now();

  private void add(String value, LocalDate date, boolean paid) {
    ledger.save(
        user,
        0,
        "Teste",
        decimal(value),
        date,
        paid,
        ledger.items(user, "contas").getFirst().id(),
        ledger.items(user, "categorias").getFirst().id());
  }

  @Test
  void decimalEmReais() {
    assertEquals(decimal("1528.39"), decimal("1.528,39"));
    assertEquals(decimal("0.30"), decimal("0,10").add(decimal("0,20")));
    assertThrows(IllegalArgumentException.class, () -> decimal("1.999"));
    assertThrows(IllegalArgumentException.class, () -> decimal("1e3"));
  }

  @Test
  void pendenciasNaoAfetamSaldoAtePagamento() {
    ledger.defaults(user);
    add("10", current.atDay(1).minusDays(1), true);
    add("120", LocalDate.now(), true);
    add("-37.48", LocalDate.now(), true);
    add("-19.50", LocalDate.now().plusDays(1), false);
    var before = new Summary(ledger, user, current);
    assertEquals(decimal("92.52"), before.balance);
    assertEquals(decimal("82.52"), before.net);
    assertEquals(decimal("37.48"), before.expense);
    var id = before.pending.getFirst().id();
    ledger.settle(user, id);
    assertThrows(IllegalArgumentException.class, () -> ledger.settle(user, id));
    assertEquals(decimal("73.02"), new Summary(ledger, user, current).balance);
  }

  @Test
  void naoPermiteOutraConta() {
    ledger.defaults(user);
    add("30", LocalDate.now(), true);
    var e = ledger.entries(user).getFirst();
    assertThrows(IllegalArgumentException.class, () -> ledger.remove(DEMO, e.id(), true));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            ledger.save(
                DEMO,
                0,
                "Teste",
                decimal("5"),
                LocalDate.now(),
                true,
                e.accountId(),
                e.categoryId()));
    assertThrows(
        IllegalArgumentException.class,
        () -> ledger.item(DEMO, e.accountId(), "contas", "Teste", ZERO, ZERO));
    assertEquals(1, ledger.entries(user).size());
  }

  @Test
  void rejeitaFuturoEfetivado() {
    ledger.defaults(user);
    assertThrows(
        IllegalArgumentException.class, () -> add("-12", LocalDate.now().plusDays(1), true));
  }

  @Test
  void metaNaoAlteraSaldo() {
    ledger.defaults(user);
    ledger.item(user, 0, "metas", "Reserva", decimal("50"), decimal("200"));
    var s = new Summary(ledger, user, current);
    assertEquals(25, s.goals.getFirst().progress());
    assertEquals(0, s.balance.signum());
  }
}
