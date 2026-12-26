package com.fintrack.fintrack;

import static com.fintrack.fintrack.Ledger.*;

import java.security.Principal;
import java.time.*;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class Web {
  final Ledger ledger;
  final Access access;

  public Web(Ledger ledger, Access access) {
    this.ledger = ledger;
    this.access = access;
  }

  static String owner(Principal p) {
    return p == null ? DEMO : p.getName();
  }

  static final List<String> tabs =
      List.of("inicio", "extrato", "pendentes", "contas", "metas", "categorias");
  static final List<String> titles =
      List.of(
          "Visão geral",
          "Transações",
          "Contas a pagar e receber",
          "Minhas contas",
          "Metas financeiras",
          "Categorias");

  static YearMonth period(String value) {
    try {
      var m = YearMonth.parse(value);
      if (m.getYear() >= 1900 && m.getYear() <= 9998) return m;
    } catch (Exception ignored) {
    }
    return YearMonth.now();
  }

  @GetMapping("/")
  String home(Principal user, Model m, @RequestParam Map<String, String> p) {
    var id = owner(user);
    var date = period(p.get("mes"));
    var d = new Summary(ledger, id, date);
    var tab = p.getOrDefault("aba", "inicio");
    if (!tabs.contains(tab)) tab = "inicio";
    String name = access.name(id);
    m.addAttribute("name", name);
    m.addAttribute("demo", user == null);
    m.addAttribute("initial", name.substring(0, 1).toUpperCase());
    m.addAttribute("d", d);
    m.addAttribute("tab", tab);
    m.addAttribute("title", titles.get(tabs.indexOf(tab)));
    m.addAttribute("month", date.toString());
    m.addAttribute("prev", date.minusMonths(1).toString());
    m.addAttribute("next", date.plusMonths(1).toString());
    m.addAttribute(
        "caption",
        date.format(
            java.time.format.DateTimeFormatter.ofPattern(
                "MMMM yyyy", Locale.forLanguageTag("pt-BR"))));
    String q = p.getOrDefault("q", "").toLowerCase(Locale.ROOT).strip(),
        type = p.getOrDefault("tipo", ""),
        acc = p.getOrDefault("conta", "");
    var rows =
        (tab.equals("pendentes") ? d.pending : d.month)
            .stream()
                .filter(
                    e ->
                        (e.label() + " " + e.category() + " " + e.account())
                                .toLowerCase(Locale.ROOT)
                                .contains(q)
                            && (type.isEmpty()
                                || type.equals(e.amount().signum() > 0 ? "receita" : "despesa"))
                            && (acc.isEmpty() || acc.equals("" + e.accountId())))
                .toList();
    m.addAttribute("rows", tab.equals("inicio") ? rows.stream().limit(5).toList() : rows);
    m.addAttribute(
        "items", tab.equals("contas") ? d.accounts : tab.equals("metas") ? d.goals : d.categories);
    m.addAttribute(
        "kind", tab.equals("contas") ? "conta" : tab.equals("metas") ? "meta" : "categoria");
    m.addAttribute("today", date.equals(YearMonth.now()) ? LocalDate.now() : date.atDay(1));
    m.addAttribute("future", date.isAfter(YearMonth.now()));
    var form = p.getOrDefault("form", "");
    m.addAttribute("form", form);
    var key = p.getOrDefault("id", "");
    if (!key.isEmpty()) {
      var entry =
          ledger.entries(id).stream().filter(e -> key.equals("" + e.id())).findFirst().orElse(null);
      var item =
          ledger.items(id, tab).stream()
              .filter(e -> key.equals("" + e.id()))
              .findFirst()
              .orElse(null);
      m.addAttribute("e", entry);
      m.addAttribute("item", item);
    }
    return "home";
  }

  @PostMapping("/salvar")
  String save(Principal principal, @RequestParam Map<String, String> p, RedirectAttributes flash) {
    String owner = owner(principal), tab = p.getOrDefault("aba", "inicio");
    if (!tabs.contains(tab)) tab = "inicio";
    String month = period(p.get("mes")).toString();
    try {
      long id = Long.parseLong(p.getOrDefault("id", "0"));
      String op = p.getOrDefault("op", "");
      switch (op) {
        case "entrada" -> {
          var amount = decimal(p.get("valor"));
          if (amount.signum() <= 0)
            throw new IllegalArgumentException("Informe um valor positivo.");
          var date = LocalDate.parse(p.getOrDefault("data", ""));
          ledger.save(
              owner,
              id,
              p.get("nome"),
              "receita".equals(p.get("tipo")) ? amount : amount.negate(),
              date,
              "sim".equals(p.get("pago")),
              Long.parseLong(p.get("conta")),
              Long.parseLong(p.get("categoria")));
          month = YearMonth.from(date).toString();
        }
        case "item" ->
            ledger.item(
                owner,
                id,
                tab,
                p.get("nome"),
                decimal(p.getOrDefault("valor", "0")),
                decimal(p.getOrDefault("alvo", "0")));
        case "excluir" -> ledger.remove(owner, id, true);
        case "remover" -> ledger.remove(owner, id, false);
        case "quitar" -> {
          ledger.settle(owner, id);
          month = YearMonth.now().toString();
        }
        default -> throw new IllegalArgumentException("Operação desconhecida.");
      }
      flash.addFlashAttribute("msg", "Alterações salvas.");
    } catch (DataIntegrityViolationException e) {
      flash.addFlashAttribute(
          "msg", "Nome repetido ou registro em uso. Confira as transações vinculadas.");
    } catch (DateTimeException | NumberFormatException e) {
      flash.addFlashAttribute("msg", "Confira os dados da transação.");
    } catch (IllegalArgumentException e) {
      flash.addFlashAttribute("msg", e.getMessage());
    }
    return "redirect:/?aba=" + tab + "&mes=" + month;
  }
}
