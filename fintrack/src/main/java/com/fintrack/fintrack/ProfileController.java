package com.fintrack.fintrack;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ProfileController {
  private final Access access;

  public ProfileController(Access access) {
    this.access = access;
  }

  @GetMapping({"/entrar", "/cadastro"})
  String login(jakarta.servlet.http.HttpServletRequest request, Model model) {
    model.addAttribute("newUser", request.getRequestURI().equals("/cadastro"));
    return "login";
  }

  @PostMapping("/cadastro")
  String create(
      @RequestParam String name,
      @RequestParam String email,
      @RequestParam String password,
      RedirectAttributes flash) {
    try {
      access.register(name, email, password);
      flash.addFlashAttribute("msg", "Conta criada. Entre com seu e-mail e senha.");
      return "redirect:/entrar";
    } catch (IllegalArgumentException | DataIntegrityViolationException e) {
      flash.addFlashAttribute(
          "msg", e instanceof IllegalArgumentException ? e.getMessage() : "E-mail já cadastrado.");
      return "redirect:/cadastro";
    }
  }
}
