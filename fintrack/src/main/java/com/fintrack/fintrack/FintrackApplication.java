package com.fintrack.fintrack;

import java.util.Arrays;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.server.context.WebServerApplicationContext;

@SpringBootApplication
public class FintrackApplication {
  public static void main(String[] args) {
    var options = Arrays.asList(args);
    var app = new SpringApplication(FintrackApplication.class);
    app.setHeadless(!options.contains("--browser"));
    var context = app.run(args);
    int port = ((WebServerApplicationContext) context).getWebServer().getPort();
    var url = java.net.URI.create("http://127.0.0.1:" + port + "/entrar");
    System.out.println("FinTrack: " + url + "  |  Ctrl+C para encerrar.");
    if (options.contains("--desktop")) {
      Desktop.launchApp(context, args);
    } else if (options.contains("--browser")) {
      try {
        java.awt.Desktop.getDesktop().browse(url);
      } catch (java.io.IOException | UnsupportedOperationException | SecurityException ex) {
        System.out.println("Abra o navegador e acesse " + url);
      }
    }
  }
}
