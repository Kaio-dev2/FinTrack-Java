package com.fintrack.fintrack;

import static com.fintrack.fintrack.Ledger.*;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import javafx.application.*;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.springframework.context.ConfigurableApplicationContext;

public class Desktop extends Application {
  static ConfigurableApplicationContext context;
  Ledger ledger;
  Access access;
  Stage window;
  BorderPane root = new BorderPane();
  String owner = DEMO, tab = "Visão geral";
  YearMonth month = YearMonth.now();
  Summary data;
  String[] tabs = {"Visão geral", "Transações", "Pendências", "Contas", "Metas", "Categorias"};

  static void launchApp(ConfigurableApplicationContext app, String[] args) {
    context = app;
    launch(Desktop.class, args);
  }

  @Override
  public void start(Stage stage) throws Exception {
    ledger = context.getBean(Ledger.class);
    access = context.getBean(Access.class);
    window = stage;
    stage.setTitle("FinTrack • Finanças pessoais");
    var scene = new Scene(root, 1220, 790);
    scene.getStylesheets().add(getClass().getResource("/desktop.css").toExternalForm());
    stage.setScene(scene);
    stage.setMinWidth(1000);
    stage.setMinHeight(660);
    refresh();
    if (getParameters().getNamed().containsKey("snapshot")) {
      var image = scene.snapshot(null);
      var buffer =
          new java.awt.image.BufferedImage(
              (int) image.getWidth(),
              (int) image.getHeight(),
              java.awt.image.BufferedImage.TYPE_INT_ARGB);
      for (int y = 0; y < buffer.getHeight(); y++)
        for (int x = 0; x < buffer.getWidth(); x++)
          buffer.setRGB(x, y, image.getPixelReader().getArgb(x, y));
      javax.imageio.ImageIO.write(
          buffer, "png", new java.io.File(getParameters().getNamed().get("snapshot")));
      Platform.exit();
    } else stage.show();
  }

  @Override
  public void stop() {
    context.close();
  }

  Label label(String s, String style) {
    var l = new Label(s);
    l.getStyleClass().add(style);
    return l;
  }

  Button button(String s, Runnable action) {
    var b = new Button(s);
    b.setOnAction(e -> run(action));
    return b;
  }

  void run(Runnable action) {
    try {
      action.run();
    } catch (RuntimeException e) {
      var alert =
          new Alert(
              Alert.AlertType.WARNING,
              e instanceof IllegalArgumentException
                  ? e.getMessage()
                  : "Confira os campos, o acesso e os registros vinculados.");
      alert.initOwner(window);
      alert.showAndWait();
    }
  }

  Region spacer() {
    var r = new Region();
    HBox.setHgrow(r, Priority.ALWAYS);
    VBox.setVgrow(r, Priority.ALWAYS);
    return r;
  }

  HBox row(Node... nodes) {
    var box = new HBox(12, nodes);
    box.setAlignment(Pos.CENTER_LEFT);
    return box;
  }

  VBox panel(Node... nodes) {
    var box = new VBox(12, nodes);
    box.getStyleClass().add("panel");
    HBox.setHgrow(box, Priority.ALWAYS);
    return box;
  }

  void show(String section) {
    tab = section;
    refresh();
  }

  void refresh() {
    data = new Summary(ledger, owner, month);
    var nav = new VBox(8, label("◩  FinTrack", "brand"));
    nav.getStyleClass().add("nav");
    nav.setPrefWidth(205);
    for (var s : tabs) {
      var b = button(s, () -> show(s));
      b.setMaxWidth(Double.MAX_VALUE);
      if (s.equals(tab)) b.getStyleClass().add("active");
      nav.getChildren().add(b);
    }
    nav.getChildren()
        .addAll(
            spacer(),
            label(owner.equals(DEMO) ? "Demonstração" : access.name(owner), "user"),
            button(
                owner.equals(DEMO) ? "Entrar na conta" : "Sair",
                () -> {
                  if (owner.equals(DEMO)) login();
                  else {
                    owner = DEMO;
                    show(tabs[0]);
                  }
                }));
    root.setLeft(nav);
    int pos = Arrays.asList(tabs).indexOf(tab);
    var add =
        button(
            pos < 3 ? "+  Nova transação" : "+  Adicionar",
            () -> {
              if (pos < 3) edit(null);
              else resource(null);
            });
    add.getStyleClass().add("primary");
    var title = row(label(tab, "title"), spacer(), button("Atualizar", this::refresh));
    if (pos < 2 || pos == 3)
      title
          .getChildren()
          .addAll(
              button(
                  "‹",
                  () -> {
                    month = month.minusMonths(1);
                    refresh();
                  }),
              label(
                  month.format(
                      java.time.format.DateTimeFormatter.ofPattern(
                          "MMMM yyyy", Locale.forLanguageTag("pt-BR"))),
                  "bold"),
              button(
                  "›",
                  () -> {
                    month = month.plusMonths(1);
                    refresh();
                  }));
    title.getChildren().add(add);
    var main = new VBox(20, title);
    main.setPadding(new Insets(28));
    root.setCenter(main);
    if (pos == 0) {
      var metrics = row();
      BigDecimal[] amounts = {data.balance, data.income, data.expense, data.net};
      int n = 0;
      for (String t : List.of("Saldo total", "Receitas", "Despesas", "Resultado")) {
        var card = panel(label(t, "muted"), label(brl(amounts[n]), "amount"));
        card.setPrefWidth(225);
        if (n++ == 0) card.getStyleClass().add("featured");
        metrics.getChildren().add(card);
      }
      var bar = new BarChart<String, Number>(new CategoryAxis(), new NumberAxis());
      bar.setAnimated(false);
      bar.setCategoryGap(18);
      var income = new XYChart.Series<String, Number>();
      income.setName("Receitas");
      var expenses = new XYChart.Series<String, Number>();
      expenses.setName("Despesas");
      for (var v : data.bars) {
        income.getData().add(new XYChart.Data<>(v.label(), v.income()));
        expenses.getData().add(new XYChart.Data<>(v.label(), v.expense()));
      }
      bar.getData().add(income);
      bar.getData().add(expenses);
      var pie = new PieChart();
      pie.setAnimated(false);
      pie.setLabelsVisible(false);
      pie.setLegendVisible(false);
      pie.setPrefWidth(160);
      pie.setMinWidth(110);
      var key = new VBox(9);
      key.setAlignment(Pos.CENTER_LEFT);
      for (var s : data.slices) {
        var part = new PieChart.Data(s.name(), s.amount().doubleValue());
        pie.getData().add(part);
        part.getNode().setStyle("-fx-pie-color:" + s.color() + ";");
        var tag = label("●  " + s.name() + "   " + s.percent() + "%", "bold");
        tag.setStyle("-fx-text-fill:" + s.color() + ";");
        key.getChildren().add(tag);
      }
      if (data.slices.isEmpty()) key.getChildren().add(new Label("Sem despesas"));
      bar.setLegendVisible(false);
      var ins = label("● Receitas", "positive");
      var outs = label("● Despesas", "bold");
      outs.setStyle("-fx-text-fill:#6379c6;");

      var charts =
          row(
              panel(row(label("Fluxo de caixa", "heading"), spacer(), ins, outs), bar),
              panel(label("Despesas por categoria", "heading"), row(pie, key)));
      charts.setPrefHeight(273);
      charts.setMaxHeight(290);
      main.getChildren().addAll(metrics, charts);
    }
    if (pos < 3) {
      var list = new VBox(6);
      var scroll = new ScrollPane(list);
      scroll.setFitToWidth(true);
      VBox.setVgrow(scroll, Priority.ALWAYS);
      var search = new TextField();
      search.setPromptText("Buscar por nome, conta ou categoria");
      search.setPrefWidth(300);
      main.getChildren()
          .addAll(
              row(
                  label(
                      pos == 0
                          ? "Transações recentes"
                          : pos == 1 ? "Extrato do mês" : "Todos os vencimentos",
                      "heading"),
                  spacer(),
                  search),
              scroll);
      var entries = pos == 2 ? data.pending : data.month;
      Runnable filter =
          () -> {
            list.getChildren().clear();
            for (var e : entries) {
              if (!(e.label() + e.account() + e.category())
                  .toLowerCase()
                  .contains(search.getText().toLowerCase().strip())) continue;
              var line =
                  row(
                      label(e.day(), "muted"),
                      label(e.label(), "bold"),
                      label(e.category() + " · " + e.account(), "muted"),
                      spacer(),
                      label(brl(e.amount()), e.amount().signum() > 0 ? "positive" : "bold"));
              if (!e.paid())
                line.getChildren()
                    .add(
                        button(
                            "Efetivar hoje",
                            () -> {
                              ledger.settle(owner, e.id());
                              month = YearMonth.now();
                              refresh();
                            }));
              line.getChildren().add(button("Editar", () -> edit(e)));
              line.getStyleClass().add("entry");
              list.getChildren().add(line);
            }
            if (list.getChildren().isEmpty())
              list.getChildren().add(new Label("Nenhum lançamento encontrado."));
          };
      search.textProperty().addListener((o, x, y) -> filter.run());
      filter.run();
    } else {
      var list = new VBox(10);
      var scroll = new ScrollPane(list);
      scroll.setFitToWidth(true);
      var items = pos == 3 ? data.accounts : pos == 4 ? data.goals : data.categories;
      for (var x : items) {
        var r = row(label(x.label(), "heading"), spacer());
        if (pos == 3) r.getChildren().add(label(brl(data.balances.get(x.id())), "bold"));
        if (pos == 4)
          r.getChildren()
              .addAll(
                  new ProgressBar(x.progress() / 100.0),
                  new Label(brl(x.amount()) + " de " + brl(x.target())));
        r.getChildren().add(button("Editar", () -> resource(x)));
        list.getChildren().add(panel(r));
      }
      main.getChildren().add(scroll);
    }
  }

  ComboBox<Item> choose(List<Item> items, long id) {
    var box = new ComboBox<Item>();
    box.getItems().addAll(items);
    box.setMaxWidth(Double.MAX_VALUE);
    box.setConverter(
        new StringConverter<Item>() {
          public String toString(Item i) {
            return i == null ? "" : i.label();
          }

          public Item fromString(String s) {
            return null;
          }
        });
    items.stream().filter(i -> id == 0 || i.id() == id).findFirst().ifPresent(box::setValue);
    return box;
  }

  void form(String title, VBox fields, Runnable save, Runnable remove) {
    var dialog = new Dialog<Void>();
    dialog.initOwner(window);
    dialog.setTitle(title);
    fields.setPrefWidth(390);
    var actions = row(spacer(), button("Cancelar", dialog::close));
    if (remove != null)
      actions
          .getChildren()
          .add(
              0,
              button(
                  "Excluir",
                  () -> {
                    var confirm =
                        new Alert(
                            Alert.AlertType.CONFIRMATION,
                            "Excluir este registro?",
                            ButtonType.YES,
                            ButtonType.NO);
                    if (confirm.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
                      remove.run();
                      dialog.close();
                      refresh();
                    }
                  }));
    actions
        .getChildren()
        .add(
            button(
                "Confirmar",
                () -> {
                  save.run();
                  dialog.close();
                  refresh();
                }));
    fields.getChildren().add(actions);
    dialog.getDialogPane().setContent(fields);
    dialog.getDialogPane().getButtonTypes().add(ButtonType.CANCEL);
    var cancel = dialog.getDialogPane().lookupButton(ButtonType.CANCEL);
    cancel.setVisible(false);
    cancel.setManaged(false);
    dialog.showAndWait();
  }

  void edit(Entry e) {
    if (data.accounts.isEmpty() || data.categories.isEmpty())
      throw new IllegalArgumentException("Cadastre primeiro uma conta e uma categoria.");
    var name = new TextField(e == null ? "" : e.label());
    var amount = new TextField(e == null ? "" : e.amount().abs().toPlainString());
    var day =
        new DatePicker(
            e == null
                ? (month.equals(YearMonth.now()) ? LocalDate.now() : month.atDay(1))
                : e.date());
    day.setEditable(false);
    var income = new CheckBox("Receita");
    income.setSelected(e != null && e.amount().signum() > 0);
    var paid = new CheckBox("Efetivado");
    paid.setSelected(e == null ? !day.getValue().isAfter(LocalDate.now()) : e.paid());
    var account = choose(data.accounts, e == null ? 0 : e.accountId());
    var category = choose(data.categories, e == null ? 0 : e.categoryId());
    form(
        "Transação",
        panel(
            new Label("Descrição"),
            name,
            new Label("Valor em reais (despesa por padrão)"),
            amount,
            row(day, income, paid),
            new Label("Conta"),
            account,
            new Label("Categoria"),
            category),
        () -> {
          var value = decimal(amount.getText());
          if (value.signum() <= 0) throw new IllegalArgumentException("Informe um valor positivo.");
          ledger.save(
              owner,
              e == null ? 0 : e.id(),
              name.getText(),
              income.isSelected() ? value : value.negate(),
              day.getValue(),
              paid.isSelected(),
              account.getValue().id(),
              category.getValue().id());
          month = YearMonth.from(day.getValue());
        },
        e == null ? null : () -> ledger.remove(owner, e.id(), true));
  }

  void resource(Item item) {
    var name = new TextField(item == null ? "" : item.label());
    var amount = new TextField(item == null ? "0" : item.amount().toPlainString());
    var target = new TextField(item == null ? "0" : item.target().toPlainString());
    var fields = panel(new Label("Nome"), name);
    if (!tab.equals("Categorias"))
      fields
          .getChildren()
          .addAll(new Label(tab.equals("Contas") ? "Saldo inicial" : "Valor reservado"), amount);
    if (tab.equals("Metas")) fields.getChildren().addAll(new Label("Objetivo"), target);
    form(
        tab,
        fields,
        () ->
            ledger.item(
                owner,
                item == null ? 0 : item.id(),
                tab.toLowerCase(Locale.ROOT),
                name.getText(),
                decimal(amount.getText()),
                decimal(target.getText())),
        item == null ? null : () -> ledger.remove(owner, item.id(), false));
  }

  void login() {
    var email = new TextField();
    var password = new PasswordField();
    var name = new TextField();
    form(
        "Conta pessoal",
        panel(
            new Label("E-mail"),
            email,
            new Label("Senha"),
            password,
            new Label("Nome (preencha apenas para criar uma conta)"),
            name),
        () -> {
          String user = email.getText().strip().toLowerCase(Locale.ROOT);
          if (!name.getText().isBlank()) access.register(name.getText(), user, password.getText());
          if (!access
              .encoder()
              .matches(password.getText(), access.users().loadUserByUsername(user).getPassword()))
            throw new IllegalArgumentException("Confira seu acesso.");
          owner = user;
          tab = tabs[0];
          month = YearMonth.now();
        },
        null);
  }
}
