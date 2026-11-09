package com.fooddash.menu;

import java.util.UUID;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
class MenuPageController {

  private final MenuService menuService;

  MenuPageController(MenuService menuService) {
    this.menuService = menuService;
  }

  /** The menu, with the order form; the form carries a new Idempotency-Key for its order. */
  @GetMapping("/restaurants/{id}")
  String menu(@PathVariable UUID id, Model model) {
    model.addAttribute("menu", menuService.menuFor(id));
    model.addAttribute("checkoutKey", UUID.randomUUID().toString());
    return "menu";
  }
}
