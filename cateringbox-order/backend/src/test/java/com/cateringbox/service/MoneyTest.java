package com.cateringbox.service;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MoneyTest {
  @Test void increaseFeeUsesEachTiers() {
    assertEquals(45000, MealOrderService.calculateAddedFee(45000, 1));
    assertEquals(450000, MealOrderService.calculateAddedFee(45000, 10));
    assertEquals(490500, MealOrderService.calculateAddedFee(45000, 11));
    assertEquals(652500, MealOrderService.calculateAddedFee(45000, 15));
  }
  @Test void serviceFeeRoundsUpAndCaps() {
    assertEquals(68000, MealOrderService.serviceFee(1350000, 0));
    assertEquals(62000, MealOrderService.serviceFee(1224000, 0));
    assertEquals(150000, MealOrderService.serviceFee(3200000, 0));
    assertEquals(68000, MealOrderService.serviceFee(1350000, 29));
    assertEquals(0, MealOrderService.serviceFee(1350000, 30));
  }
  @Test void vatAndInvoice() {
    assertEquals(113000, MealOrderService.vat(1350000, 68000));
    assertEquals(1531000, 1350000 + 68000 + MealOrderService.vat(1350000, 68000));
    assertEquals(1000, MealOrderService.vat(6250, 0));
    assertEquals(0, MealOrderService.vat(6249, 0));
  }
}
