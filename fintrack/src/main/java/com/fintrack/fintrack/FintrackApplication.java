package com.fintrack.fintrack;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class FintrackApplication {

  public static void main(String[] args) {
    var context = SpringApplication.run(FintrackApplication.class, args);
    if (java.util.Arrays.asList(args).contains("--desktop")) Desktop.launchApp(context, args);
  }
}
