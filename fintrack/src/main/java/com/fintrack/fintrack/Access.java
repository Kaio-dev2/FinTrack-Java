package com.fintrack.fintrack;

import java.util.Locale;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.transaction.annotation.Transactional;

@Configuration
public class Access {
  final JdbcTemplate db;
  final Ledger ledger;

  Access(JdbcTemplate db, Ledger ledger) {
    this.db = db;
    this.ledger = ledger;
  }

  @Bean
  ApplicationRunner initialize() {
    return args -> ledger.demo();
  }

  @Bean
  BCryptPasswordEncoder encoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  UserDetailsService users() {
    return input -> {
      String email = input.strip().toLowerCase(Locale.ROOT);
      var hashes =
          db.queryForList("select secret from profiles where email=?", String.class, email);
      if (hashes.isEmpty()) throw new UsernameNotFoundException("Usuário não encontrado.");
      return User.withUsername(email).password(hashes.getFirst()).roles("USER").build();
    };
  }

  @Bean
  SecurityFilterChain filter(HttpSecurity http) throws Exception {
    return http.authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
        .formLogin(
            login ->
                login
                    .loginPage("/entrar")
                    .loginProcessingUrl("/login")
                    .defaultSuccessUrl("/", true)
                    .failureUrl("/entrar?erro"))
        .logout(out -> out.logoutSuccessUrl("/entrar"))
        .build();
  }

  @Transactional
  public void register(String name, String email, String password) {
    email = Ledger.text(email, 128).toLowerCase(Locale.ROOT);
    if (!email.matches("[^@\\s]+@[^@\\s]+[.][^@\\s]+")
        || password.length() < 8
        || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
      throw new IllegalArgumentException("Confira o e-mail e use uma senha de 8 a 72 bytes.");
    db.update(
        "insert into profiles(email,display_name,secret) values(?,?,?)",
        email,
        Ledger.text(name, 60),
        encoder().encode(password));
    ledger.defaults(email);
  }

  String name(String owner) {
    return Ledger.DEMO.equals(owner)
        ? "Kaio Richard"
        : db.queryForObject("select display_name from profiles where email=?", String.class, owner);
  }
}
