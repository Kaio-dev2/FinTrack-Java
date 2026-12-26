package com.fintrack.fintrack;

import static com.fintrack.fintrack.Ledger.*;

import java.math.*;
import java.time.*;
import java.util.*;

public class Summary {
  public final List<Entry> month, pending;
  public final List<Item> accounts, goals, categories;
  public final BigDecimal balance, income, expense, net;
  public final Map<Long, BigDecimal> balances = new LinkedHashMap<>();
  public final Map<String, BigDecimal> spending = new LinkedHashMap<>();

  public record Bar(
      String label, BigDecimal income, BigDecimal expense, int inHeight, int outHeight) {}

  public final List<Bar> bars = new ArrayList<>();

  public record Slice(String name, BigDecimal amount, String color, int percent) {}

  public final List<Slice> slices = new ArrayList<>();
  public final String gradient;

  public Summary(Ledger ledger, String owner, YearMonth period) {
    accounts = ledger.items(owner, "contas");
    categories = ledger.items(owner, "categorias");
    goals = ledger.items(owner, "metas");
    List<Entry> all = ledger.entries(owner);
    month = all.stream().filter(e -> YearMonth.from(e.date()).equals(period)).toList();
    pending =
        all.stream().filter(e -> !e.paid()).sorted(Comparator.comparing(Entry::date)).toList();
    for (var a : accounts) balances.put(a.id(), a.amount());
    for (var e : all)
      if (e.paid() && !e.date().isAfter(period.atEndOfMonth()))
        balances.merge(e.accountId(), e.amount(), BigDecimal::add);
    balance = balances.values().stream().reduce(ZERO, BigDecimal::add);
    income = total(month, true);
    expense = total(month, false);
    net = income.subtract(expense);
    for (var e : month)
      if (e.paid() && e.amount().signum() < 0)
        spending.merge(e.category(), e.amount().abs(), BigDecimal::add);
    var sorted =
        spending.entrySet().stream()
            .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
            .toList();
    String[] colors = {"#0e9587", "#536fd4", "#ebac51", "#9575d3", "#94a9be"};
    double start = 0;
    var parts = new ArrayList<String>();
    for (int i = 0; i < Math.min(5, sorted.size()); i++) {
      var row = sorted.get(i);
      boolean other = i == 4 && sorted.size() > 5;
      var v =
          other
              ? sorted.subList(4, sorted.size()).stream()
                  .map(Map.Entry::getValue)
                  .reduce(ZERO, BigDecimal::add)
              : row.getValue();
      double percent = v.doubleValue() * 100 / expense.doubleValue();
      slices.add(
          new Slice(
              other ? "Demais gastos" : row.getKey(), v, colors[i], (int) Math.round(percent)));
      parts.add(colors[i] + " " + start + "% " + (start + percent) + "%");
      start += percent;
    }
    gradient = parts.isEmpty() ? "#e7edf0" : "conic-gradient(" + String.join(",", parts) + ")";
    List<Bar> values = new ArrayList<>();
    double max = 1;
    for (int i = 5; i >= 0; i--) {
      var m = period.minusMonths(i);
      var entries = all.stream().filter(e -> YearMonth.from(e.date()).equals(m)).toList();
      var in = total(entries, true);
      var out = total(entries, false);
      max = Math.max(max, Math.max(in.doubleValue(), out.doubleValue()));
      values.add(
          new Bar(
              m.getMonth()
                  .getDisplayName(java.time.format.TextStyle.SHORT, Locale.forLanguageTag("pt-BR"))
                  .replace(".", ""),
              in,
              out,
              0,
              0));
    }
    for (var b : values)
      bars.add(
          new Bar(
              b.label,
              b.income,
              b.expense,
              (int) (95 * b.income.doubleValue() / max),
              (int) (95 * b.expense.doubleValue() / max)));
  }

  static BigDecimal total(List<Entry> rows, boolean positive) {
    return rows.stream()
        .filter(e -> e.paid() && e.amount().signum() == (positive ? 1 : -1))
        .map(Entry::amount)
        .reduce(ZERO, BigDecimal::add)
        .abs();
  }

  public String money(BigDecimal value) {
    return brl(value);
  }
}
