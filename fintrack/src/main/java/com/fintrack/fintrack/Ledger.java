package com.fintrack.fintrack;

import java.math.*;
import java.text.NumberFormat;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Ledger {
  static final String DEMO = "demo";
  static final BigDecimal ZERO = BigDecimal.ZERO;
  private final JdbcTemplate db;

  public Ledger(JdbcTemplate db) {
    this.db = db;
  }

  public record Item(long id, String kind, String label, BigDecimal amount, BigDecimal target) {
    public int progress() {
      return target.signum() == 0
          ? 0
          : amount
              .multiply(BigDecimal.valueOf(100))
              .divide(target, 0, RoundingMode.DOWN)
              .min(BigDecimal.valueOf(100))
              .intValue();
    }
  }

  public record Entry(
      long id,
      String label,
      BigDecimal amount,
      LocalDate date,
      boolean paid,
      long accountId,
      long categoryId,
      String account,
      String category) {
    public boolean overdue() {
      return !paid && date.isBefore(LocalDate.now());
    }

    public String day() {
      return date.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }
  }

  public static String brl(BigDecimal amount) {
    return NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR")).format(amount);
  }

  public static BigDecimal decimal(String value) {
    try {
      String s = value.trim();
      if (s.contains(",")) {
        if (!s.matches("-?(?:[0-9]{1,3}(?:[.][0-9]{3})+|[0-9]+),[0-9]{1,2}"))
          throw new NumberFormatException();
        s = s.replace(".", "").replace(',', '.');
      }
      if (!s.matches("-?[0-9]{1,12}([.][0-9]{1,2})?")) throw new NumberFormatException();
      return new BigDecimal(s).setScale(2);
    } catch (Exception e) {
      throw new IllegalArgumentException(
          "Informe um valor válido em reais, com até duas casas decimais.");
    }
  }

  public static String text(String s, int max) {
    if (s == null
        || s.isBlank()
        || s.strip().length() > max
        || s.chars().anyMatch(Character::isISOControl))
      throw new IllegalArgumentException("Confira o nome ou a descrição.");
    return s.strip();
  }

  static void check(int n) {
    if (n != 1) throw new IllegalArgumentException("Registro não encontrado. Atualize a página.");
  }

  public List<Item> items(String owner, String kind) {
    return db.query(
        "select * from resources where owner_id=? and kind=? order by id",
        (r, i) ->
            new Item(
                r.getLong("id"),
                kind,
                r.getString("label"),
                r.getBigDecimal("amount"),
                r.getBigDecimal("target")),
        owner,
        kind);
  }

  public List<Entry> entries(String owner) {
    return db.query(
        """
        select e.*,a.label as account,c.label as category from entries e
        join resources a on a.id=e.account_id join resources c on c.id=e.category_id
        where e.owner_id=? order by event_date desc,e.id desc
        """,
        (r, i) ->
            new Entry(
                r.getLong("id"),
                r.getString("label"),
                r.getBigDecimal("amount"),
                r.getDate("event_date").toLocalDate(),
                r.getBoolean("paid"),
                r.getLong("account_id"),
                r.getLong("category_id"),
                r.getString("account"),
                r.getString("category")),
        owner);
  }

  public void item(
      String owner, long id, String kind, String name, BigDecimal amount, BigDecimal target) {
    if (!Set.of("contas", "categorias", "metas").contains(kind))
      throw new IllegalArgumentException("Tipo inválido.");
    name = text(name, 60);
    if (kind.equals("metas") && (target.signum() <= 0 || amount.signum() < 0))
      throw new IllegalArgumentException(
          "Defina um alvo positivo e um valor reservado não negativo.");
    if (id == 0)
      db.update(
          "insert into resources(owner_id,kind,label,amount,target) values(?,?,?,?,?)",
          owner,
          kind,
          name,
          amount,
          target);
    else
      check(
          db.update(
              "update resources set label=?,amount=?,target=? where owner_id=? and kind=? and id=?",
              name,
              amount,
              target,
              owner,
              kind,
              id));
  }

  @Transactional
  public void save(
      String owner,
      long id,
      String name,
      BigDecimal amount,
      LocalDate date,
      boolean paid,
      long account,
      long category) {
    name = text(name, 80);
    if (amount.signum() == 0) throw new IllegalArgumentException("Use um valor maior que zero.");
    if (date == null || date.getYear() < 1900 || date.getYear() > 9998)
      throw new IllegalArgumentException("Confira a data.");
    if (paid && date.isAfter(LocalDate.now()))
      throw new IllegalArgumentException("Use Pendente para datas futuras.");
    if (items(owner, "contas").stream().noneMatch(a -> a.id == account)
        || items(owner, "categorias").stream().noneMatch(c -> c.id == category))
      throw new IllegalArgumentException("Selecione uma conta e uma categoria válidas.");
    if (id == 0)
      db.update(
          "insert into entries(owner_id,label,amount,event_date,paid,account_id,category_id)"
              + " values(?,?,?,?,?,?,?)",
          owner,
          name,
          amount,
          date,
          paid,
          account,
          category);
    else
      check(
          db.update(
              "update entries set label=?,amount=?,event_date=?,paid=?,account_id=?,category_id=?"
                  + " where id=? and owner_id=?",
              name,
              amount,
              date,
              paid,
              account,
              category,
              id,
              owner));
  }

  public void remove(String owner, long id, boolean entry) {
    check(
        db.update(
            entry
                ? "delete from entries where owner_id=? and id=?"
                : "delete from resources where owner_id=? and id=?",
            owner,
            id));
  }

  public void settle(String owner, long id) {
    check(
        db.update(
            "update entries set paid=true,event_date=? where owner_id=? and id=? and paid=false",
            LocalDate.now(),
            owner,
            id));
  }

  @Transactional
  public void defaults(String owner) {
    item(owner, 0, "contas", "Conta principal", ZERO, ZERO);
    for (String s :
        List.of(
            "Moradia",
            "Alimentação",
            "Transporte",
            "Lazer",
            "Saúde",
            "Salário",
            "Serviços",
            "Outros")) item(owner, 0, "categorias", s, ZERO, ZERO);
  }

  @Transactional
  public void demo() {
    if (!items(DEMO, "contas").isEmpty()) return;
    defaults(DEMO);
    item(DEMO, 0, "contas", "Carteira digital", decimal("540"), ZERO);
    item(DEMO, 0, "contas", "Poupança", decimal("1300"), ZERO);
    item(DEMO, 0, "metas", "Reserva de emergência", decimal("6800"), decimal("10000"));
    item(DEMO, 0, "metas", "Viagem de férias", decimal("2100"), decimal("6000"));
    var a = items(DEMO, "contas");
    var c = items(DEMO, "categorias");
    var now = LocalDate.now();
    for (int i = 5; i >= 0; i--) {
      var m = YearMonth.from(now).minusMonths(i);
      int end = i == 0 ? now.getDayOfMonth() : m.lengthOfMonth();
      int[] vals = {
        new int[] {7200, 5800, 7400, 6350, 5600, 5150}[i],
        1650,
        -1750,
        -715,
        -410,
        -320,
        -245,
        -185,
        -240,
        -135,
        -98
      };
      String[] names = {
        "Salário mensal",
        "Projeto freelance",
        "Aluguel",
        "Supermercado",
        "Combustível",
        "Cinema e jantar",
        "Farmácia",
        "Internet",
        "Restaurante",
        "Aplicativo de transporte",
        "Assinaturas"
      };
      int[] cats = {5, 6, 0, 1, 2, 3, 4, 7, 1, 2, 3};
      for (int k = 0; k < vals.length; k++) {
        int value = k < 2 ? vals[k] : vals[k] * (100 + new int[] {0, 16, -12, 24, -20, 2}[i]) / 100;
        save(
            DEMO,
            0,
            names[k],
            BigDecimal.valueOf(value),
            m.atDay(Math.min(end, 1 + 2 * k)),
            true,
            a.get(k > 7 ? 1 : 0).id,
            c.get(cats[k]).id);
      }
    }
    for (int i = 0; i < 3; i++)
      save(
          DEMO,
          0,
          List.of("Conta de energia", "Plano de celular", "Condomínio").get(i),
          decimal(List.of("-238.40", "-69.90", "-460").get(i)),
          now.plusDays(2 + i * 3),
          false,
          a.get(0).id,
          c.get(i == 1 ? 7 : 0).id);
  }
}
