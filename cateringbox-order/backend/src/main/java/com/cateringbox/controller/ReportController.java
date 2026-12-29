package com.cateringbox.controller;
import com.cateringbox.service.MealOrderService;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/api/reports")
public class ReportController {
  private final MealOrderService service;
  public ReportController(MealOrderService service) { this.service = service; }
  @GetMapping public Map<String, Object> report(@RequestParam(required = false) String date) { return service.report(date); }
}
