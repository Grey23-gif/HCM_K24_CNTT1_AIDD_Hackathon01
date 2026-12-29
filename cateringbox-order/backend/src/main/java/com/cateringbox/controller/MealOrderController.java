package com.cateringbox.controller;

import com.cateringbox.dto.CreateOrderRequest;
import com.cateringbox.model.MealOrder;
import com.cateringbox.service.MealOrderService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class MealOrderController {
  private final MealOrderService mealOrderService;

  public MealOrderController(MealOrderService mealOrderService) {
    this.mealOrderService = mealOrderService;
  }

  @GetMapping
  public Map<String, List<MealOrder>> listOrders(@RequestParam(required = false) String status, @RequestParam(required = false) String date) {
    return Map.of("orders", mealOrderService.listOrders(status, date));
  }

  @PostMapping
  public ResponseEntity<Map<String, MealOrder>> createOrder(@RequestBody CreateOrderRequest request) {
    MealOrder created = mealOrderService.createOrder(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("order", created));
  }

  @GetMapping("/{id}")
  public Map<String, Object> detail(@PathVariable Long id) { return mealOrderService.detail(id); }
  @PostMapping("/{id}/confirm")
  public Map<String, MealOrder> confirm(@PathVariable Long id) { return Map.of("order", mealOrderService.confirmOrder(id)); }
  @PostMapping("/{id}/quantity")
  public Map<String, Object> quantity(@PathVariable Long id, @RequestBody(required = false) com.cateringbox.dto.ChangeQuantityRequest request) {
    return mealOrderService.changeQuantity(id, request == null ? null : request.getNewQuantity());
  }
  @PostMapping("/{id}/deliver")
  public Map<String, MealOrder> deliver(@PathVariable Long id, @RequestBody(required = false) com.cateringbox.dto.DeliverOrderRequest request) {
    return Map.of("order", mealOrderService.deliver(id, request == null ? null : request.getLateMinutes()));
  }
}
