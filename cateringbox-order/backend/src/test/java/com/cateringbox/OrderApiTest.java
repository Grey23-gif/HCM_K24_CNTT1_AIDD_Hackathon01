package com.cateringbox;

import com.cateringbox.model.*;
import com.cateringbox.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import java.time.LocalDate;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
  "spring.config.import=", "spring.datasource.url=jdbc:h2:mem:cateringtest;MODE=MySQL;DB_CLOSE_DELAY=-1",
  "spring.datasource.username=sa", "spring.datasource.password=", "spring.datasource.driver-class-name=org.h2.Driver",
  "spring.jpa.hibernate.ddl-auto=create-drop", "cateringbox.today=2026-12-16"
})
@AutoConfigureMockMvc
class OrderApiTest {
  @Autowired MockMvc mvc;
  @Autowired MealOrderRepository orders;
  @Autowired MenuItemRepository menus;
  @Autowired QuantityChangeLogRepository logs;
  @Autowired ObjectMapper mapper;
  MenuItem menu;
  final LocalDate today = LocalDate.of(2026,12,16);

  @BeforeEach void setup() {
    logs.deleteAll(); orders.deleteAll(); menus.deleteAll();
    menu=new MenuItem(); menu.setName("Test meal"); menu.setUnitPrice(45000); menu.setDailyLimit(60); menu=menus.save(menu);
  }
  MealOrder order(int quantity, OrderStatus status, int dayOffset) {
    MealOrder o=new MealOrder(); o.setMenuItem(menu); o.setCompanyName("Example"); o.setQuantity(quantity);
    o.setUnitPrice(menu.getUnitPrice()); o.setBaseAmount(quantity*menu.getUnitPrice()); o.setStatus(status);
    o.setDeliveryDate(today.plusDays(dayOffset)); return orders.save(o);
  }
  String createBody(int quantity) { return "{\"menuItemId\":"+menu.getId()+",\"companyName\":\"Company\",\"deliveryDate\":\"2026-12-18\",\"quantity\":"+quantity+"}"; }

  @Test void capacityCreationAndCombinedFilters() throws Exception {
    order(55,OrderStatus.PENDING,2); order(40,OrderStatus.CANCELLED,2);
    mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(createBody(6))).andExpect(status().isConflict());
    mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(createBody(5))).andExpect(status().isCreated());
    mvc.perform(get("/api/orders").param("date","2026-12-18").param("status","PENDING")).andExpect(status().isOk()).andExpect(jsonPath("$.orders.length()").value(2));
    mvc.perform(get("/api/orders").param("date", "").param("status", "PENDING"))
      .andExpect(status().isOk()).andExpect(jsonPath("$.orders.length()").value(2));
    mvc.perform(get("/api/orders").param("date","2026-13-01")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").exists());
    assertEquals(60,menus.findById(menu.getId()).orElseThrow().getDailyLimit());
  }
  @Test void confirmationAndDeliveryTransitions() throws Exception {
    MealOrder o=order(30,OrderStatus.PENDING,0);
    mvc.perform(post("/api/orders/"+o.getId()+"/confirm")).andExpect(status().isOk()).andExpect(jsonPath("$.order.status").value("CONFIRMED"));
    mvc.perform(post("/api/orders/"+o.getId()+"/deliver")).andExpect(status().isOk()).andExpect(jsonPath("$.order.totalAmount").value(1531000)).andExpect(jsonPath("$.order.deliveredDate").value(today.toString()));
    mvc.perform(post("/api/orders/"+o.getId()+"/confirm")).andExpect(status().isConflict());
    mvc.perform(post("/api/orders/"+o.getId()+"/quantity").contentType(MediaType.APPLICATION_JSON).content("{\"newQuantity\":31}")).andExpect(status().isConflict());
    mvc.perform(post("/api/orders/999999/confirm")).andExpect(status().isNotFound());
    MealOrder past=order(5,OrderStatus.PENDING,-1);
    mvc.perform(post("/api/orders/"+past.getId()+"/confirm")).andExpect(status().isConflict());
  }
  @Test void increasePersistsHistoryAndRollsBackCapacityFailure() throws Exception {
    MealOrder o=order(40,OrderStatus.PENDING,2); order(15,OrderStatus.CONFIRMED,2);
    mvc.perform(post("/api/orders/"+o.getId()+"/quantity").contentType(MediaType.APPLICATION_JSON).content("{\"newQuantity\":46}")).andExpect(status().isConflict());
    assertEquals(40,orders.findById(o.getId()).orElseThrow().getQuantity()); assertEquals(0,logs.count());
    mvc.perform(post("/api/orders/"+o.getId()+"/quantity").contentType(MediaType.APPLICATION_JSON).content("{\"newQuantity\":45}")).andExpect(status().isOk()).andExpect(jsonPath("$.fee").value(225000)).andExpect(jsonPath("$.history.length()").value(1));
    mvc.perform(get("/api/orders/"+o.getId())).andExpect(status().isOk()).andExpect(jsonPath("$.history[0].oldQuantity").value(40));
    assertEquals(1800000,orders.findById(o.getId()).orElseThrow().getBaseAmount());
    assertEquals(60,menus.findById(menu.getId()).orElseThrow().getDailyLimit());
  }
  @Test void increasesTierLimitAndKitchenCutoff() throws Exception {
    MealOrder o=order(5,OrderStatus.CONFIRMED,4);
    mvc.perform(post("/api/orders/"+o.getId()+"/quantity").contentType(MediaType.APPLICATION_JSON).content("{\"newQuantity\":20}")).andExpect(status().isOk()).andExpect(jsonPath("$.fee").value(652500));
    mvc.perform(post("/api/orders/"+o.getId()+"/quantity").contentType(MediaType.APPLICATION_JSON).content("{\"newQuantity\":21}")).andExpect(status().isOk());
    mvc.perform(post("/api/orders/"+o.getId()+"/quantity").contentType(MediaType.APPLICATION_JSON).content("{\"newQuantity\":22}")).andExpect(status().isConflict());
    assertEquals(2,logs.count());
    for (int offset : new int[]{-1,0,1}) {
      MealOrder closed=order(5,OrderStatus.PENDING,offset);
      mvc.perform(post("/api/orders/"+closed.getId()+"/quantity").contentType(MediaType.APPLICATION_JSON).content("{\"newQuantity\":6}")).andExpect(status().isConflict());
    }
  }
  @Test void rejectsMalformedNumbersAndDates() throws Exception {
    MealOrder o=order(5,OrderStatus.CONFIRMED,3);
    for(String body : new String[]{"{}","{\"newQuantity\":5}","{\"newQuantity\":36}","{\"newQuantity\":6.5}","{\"newQuantity\":\"6\"}"}) {
      mvc.perform(post("/api/orders/"+o.getId()+"/quantity").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());
    }
    for(String body : new String[]{"{\"lateMinutes\":-1}","{\"lateMinutes\":0.5}","{\"lateMinutes\":\"abc\"}"}) {
      mvc.perform(post("/api/orders/"+o.getId()+"/deliver").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());
    }
    mvc.perform(post("/api/orders/"+o.getId()+"/deliver")).andExpect(status().isConflict());
    mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(createBody(4))).andExpect(status().isBadRequest());
    mvc.perform(get("/api/reports")).andExpect(status().isBadRequest());
    mvc.perform(get("/api/reports").param("date","2026-02-30")).andExpect(status().isBadRequest());
  }
  @Test void lateDeliveryAndReport() throws Exception {
    MealOrder o=order(30,OrderStatus.CONFIRMED,0);
    mvc.perform(post("/api/orders/"+o.getId()+"/deliver").contentType(MediaType.APPLICATION_JSON).content("{\"lateMinutes\":30}")).andExpect(status().isOk()).andExpect(jsonPath("$.order.serviceFee").value(0));
    order(5,OrderStatus.CANCELLED,0); order(5,OrderStatus.CONFIRMED,0);
    mvc.perform(get("/api/reports").param("date",today.toString())).andExpect(status().isOk()).andExpect(jsonPath("$.orderCount").value(1)).andExpect(jsonPath("$.totalQuantity").value(30)).andExpect(jsonPath("$.occupancyPercent").value(50)).andExpect(jsonPath("$.revenue").value(1458000));
    mvc.perform(get("/api/reports").param("date",today.minusDays(1).toString())).andExpect(status().isOk()).andExpect(jsonPath("$.orderCount").value(0));
  }
  @Test void deliveryFeeCapAndUpwardRoundingThroughApi() throws Exception {
    MealOrder capped=order(5,OrderStatus.CONFIRMED,0);
    capped.setBaseAmount(3200000); orders.save(capped);
    mvc.perform(post("/api/orders/"+capped.getId()+"/deliver")).andExpect(status().isOk())
      .andExpect(jsonPath("$.order.serviceFee").value(150000));
    MealOrder rounded=order(5,OrderStatus.CONFIRMED,0);
    rounded.setBaseAmount(1224000); orders.save(rounded);
    mvc.perform(post("/api/orders/"+rounded.getId()+"/deliver")).andExpect(status().isOk())
      .andExpect(jsonPath("$.order.serviceFee").value(62000));
  }
  @Test void reportUsesEveryMenuAndRoundsHalfUp() throws Exception {
    menu.setDailyLimit(120); menus.save(menu);
    MenuItem other=new MenuItem(); other.setName("Other meal"); other.setUnitPrice(10000); other.setDailyLimit(120); menus.save(other);
    order(90,OrderStatus.DELIVERED,-1);
    mvc.perform(get("/api/reports").param("date",today.minusDays(1).toString())).andExpect(status().isOk())
      .andExpect(jsonPath("$.capacity").value(240)).andExpect(jsonPath("$.occupancyPercent").value(38));
    orders.deleteAll(); menus.deleteAll();
    mvc.perform(get("/api/reports").param("date",today.toString())).andExpect(status().isOk())
      .andExpect(jsonPath("$.occupancyPercent").value(0));
  }
}
