package com.cateringbox.service;

import com.cateringbox.dto.CreateOrderRequest;
import com.cateringbox.exception.ApiException;
import com.cateringbox.model.MealOrder;
import com.cateringbox.model.MenuItem;
import com.cateringbox.model.OrderStatus;
import com.cateringbox.repository.MealOrderRepository;
import com.cateringbox.repository.MenuItemRepository;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.transaction.annotation.Transactional;
import com.cateringbox.model.QuantityChangeLog;
import com.cateringbox.repository.QuantityChangeLogRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class MealOrderService {
  public static final int MIN_ORDER_QUANTITY = 5;

  private final MealOrderRepository mealOrderRepository;
  private final MenuItemRepository menuItemRepository;
  private final String configuredToday;
  private final QuantityChangeLogRepository logs;
  @jakarta.persistence.PersistenceContext
  private jakarta.persistence.EntityManager entityManager;

  public MealOrderService(
      MealOrderRepository mealOrderRepository,
      MenuItemRepository menuItemRepository,
      QuantityChangeLogRepository logs,
      @Value("${cateringbox.today:2026-12-16}") String configuredToday) {
    this.mealOrderRepository = mealOrderRepository;
    this.menuItemRepository = menuItemRepository;
    this.configuredToday = configuredToday;
    this.logs = logs;
  }

  public LocalDate getToday() {
    return LocalDate.parse(configuredToday);
  }

  public LocalDate parseStrictDate(String rawDate, String fieldName) {
    if (rawDate == null || !rawDate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid YYYY-MM-DD date");
    }
    try {
      return LocalDate.parse(rawDate);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid calendar date");
    }
  }

  public List<MenuItem> listMenuItems() {
    return menuItemRepository.findAllByOrderByIdAsc();
  }

  public List<MealOrder> listOrders(String statusFilter, String dateFilter) {
    OrderStatus status = null;
    if (statusFilter != null && !statusFilter.isEmpty()) {
      try {
        status = OrderStatus.valueOf(statusFilter);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status filter");
      }
    }

    List<MealOrder> orders = mealOrderRepository.findAllByOrderByIdAsc();
    if (status != null) {
      final OrderStatus targetStatus = status;
      orders = orders.stream().filter(o -> o.getStatus() == targetStatus).toList();
    }
    if (dateFilter != null && !dateFilter.isEmpty()) {
      LocalDate date = parseStrictDate(dateFilter, "date");
      orders = orders.stream().filter(o -> o.getDeliveryDate().equals(date)).toList();
    }
    return orders;
  }

  @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
  public MealOrder createOrder(CreateOrderRequest request) {
    if (request == null || request.getCompanyName() == null || request.getCompanyName().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "companyName is required");
    }
    if (request.getMenuItemId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "menuItemId is required");
    }
    MenuItem menuItem = menuItemRepository.findLockedById(request.getMenuItemId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Menu item not found"));
    LocalDate deliveryDate = parseStrictDate(request.getDeliveryDate(), "deliveryDate");
    if (!deliveryDate.isAfter(getToday())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "deliveryDate must be after today");
    }
    Integer quantity = request.getQuantity();
    if (quantity == null || quantity < MIN_ORDER_QUANTITY) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "quantity must be a whole number >= 5");
    }

    if (request.getCompanyName().trim().length() > 100) throw new ApiException(HttpStatus.BAD_REQUEST, "companyName is too long");
    if (quantity > remaining(menuItem, deliveryDate)) throw conflict("Not enough portions remaining");
    MealOrder order = new MealOrder();
    order.setMenuItem(menuItem);
    order.setCompanyName(request.getCompanyName().trim());
    order.setDeliveryDate(deliveryDate);
    order.setQuantity(quantity);
    order.setUnitPrice(menuItem.getUnitPrice());
    order.setBaseAmount(amount((long) quantity * menuItem.getUnitPrice()));
    order.setStatus(OrderStatus.PENDING);
    return mealOrderRepository.save(order);
  }

  private ApiException conflict(String message) { return new ApiException(HttpStatus.CONFLICT, message); }
  private int amount(long value) {
    if (value < 0 || value > Integer.MAX_VALUE) throw new ApiException(HttpStatus.BAD_REQUEST, "Amount exceeds supported range");
    return (int) value;
  }
  private MealOrder find(Long id) {
    return mealOrderRepository.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));
  }
  private MealOrder lockOrder(Long id) {
    MealOrder order = find(id);
    menuItemRepository.findLockedById(order.getMenuItem().getId());
    MealOrder locked = mealOrderRepository.findLockedById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));
    entityManager.refresh(locked);
    return locked;
  }
  private long remaining(MenuItem item, LocalDate date) {
    long used = mealOrderRepository.findAllByOrderByIdAsc().stream()
      .filter(o -> o.getMenuItem().getId().equals(item.getId()) && o.getDeliveryDate().equals(date) && o.getStatus() != OrderStatus.CANCELLED)
      .mapToLong(MealOrder::getQuantity).sum();
    return Math.max(0L, (long) item.getDailyLimit() - used);
  }
  @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
  public MealOrder confirmOrder(Long id) {
    MealOrder order = lockOrder(id);
    if (order.getStatus() != OrderStatus.PENDING || order.getDeliveryDate().isBefore(getToday())) throw conflict("Only PENDING orders with an unexpired delivery date can be confirmed");
    order.setStatus(OrderStatus.CONFIRMED);
    return mealOrderRepository.save(order);
  }
  @Transactional(readOnly = true)
  public Map<String, Object> detail(Long id) {
    return Map.of("order", find(id), "history", logs.findByOrderIdOrderByIdAsc(id));
  }
  public static int calculateAddedFee(int price, int added) {
    return BigDecimal.valueOf(price).multiply(BigDecimal.valueOf(Math.min(10, added)))
      .add(BigDecimal.valueOf(price).multiply(new BigDecimal("0.9")).multiply(BigDecimal.valueOf(Math.max(0, added - 10))))
      .setScale(0, RoundingMode.HALF_UP).intValueExact();
  }
  @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
  public Map<String, Object> changeQuantity(Long id, Integer quantity) {
    MealOrder order = lockOrder(id);
    if (quantity == null || quantity <= order.getQuantity() || (long) quantity - order.getQuantity() > 30)
      throw new ApiException(HttpStatus.BAD_REQUEST, "newQuantity must add 1 to 30 whole portions");
    if ((order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.CONFIRMED)
      || !order.getDeliveryDate().isAfter(getToday().plusDays(1)) || order.getModifyCount() >= 2)
      throw conflict("Order state, kitchen cutoff or change limit prevents increasing portions");
    int added = quantity - order.getQuantity();
    if (added > remaining(order.getMenuItem(), order.getDeliveryDate())) throw conflict("Not enough portions remaining");
    int fee = calculateAddedFee(order.getUnitPrice(), added);
    QuantityChangeLog log = new QuantityChangeLog();
    log.setOrderId(id); log.setOldQuantity(order.getQuantity()); log.setNewQuantity(quantity);
    log.setAddedBoxes(added); log.setFee(fee); log.setCreatedAt(getToday());
    order.setQuantity(quantity); order.setModifyCount(order.getModifyCount() + 1);
    order.setAddedAmount(amount((long) order.getAddedAmount() + fee));
    mealOrderRepository.save(order); logs.save(log);
    return Map.of("order", order, "fee", fee, "history", logs.findByOrderIdOrderByIdAsc(id));
  }
  public static int serviceFee(long subtotal, int late) {
    if (late >= 30) return 0;
    return BigDecimal.valueOf(subtotal).multiply(new BigDecimal("0.05")).divide(BigDecimal.valueOf(1000), 0, RoundingMode.CEILING)
      .multiply(BigDecimal.valueOf(1000)).min(BigDecimal.valueOf(150000)).intValueExact();
  }
  public static int vat(long subtotal, int service) {
    return BigDecimal.valueOf(subtotal + service).multiply(new BigDecimal("0.08"))
      .divide(BigDecimal.valueOf(1000), 0, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(1000)).intValueExact();
  }
  @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
  public MealOrder deliver(Long id, Integer lateMinutes) {
    int late = lateMinutes == null ? 0 : lateMinutes;
    if (late < 0) throw new ApiException(HttpStatus.BAD_REQUEST, "lateMinutes must be a nonnegative integer");
    MealOrder order = lockOrder(id);
    if (order.getStatus() != OrderStatus.CONFIRMED || !order.getDeliveryDate().equals(getToday())) throw conflict("Only CONFIRMED orders scheduled today can be delivered");
    long subtotal = (long) order.getBaseAmount() + order.getAddedAmount();
    int service = serviceFee(subtotal, late), tax = vat(subtotal, service);
    order.setLateMinutes(late); order.setServiceFee(service); order.setVatAmount(tax);
    order.setTotalAmount(amount(subtotal + service + tax)); order.setStatus(OrderStatus.DELIVERED); order.setDeliveredDate(getToday());
    return mealOrderRepository.save(order);
  }
  @Transactional(readOnly = true)
  public Map<String, Object> report(String rawDate) {
    LocalDate date = parseStrictDate(rawDate, "date");
    List<MealOrder> delivered = mealOrderRepository.findAllByOrderByIdAsc().stream()
      .filter(o -> o.getStatus() == OrderStatus.DELIVERED && o.getDeliveryDate().equals(date)).toList();
    long portions = delivered.stream().mapToLong(MealOrder::getQuantity).sum();
    long capacity = menuItemRepository.findAll().stream().mapToLong(MenuItem::getDailyLimit).sum();
    long percent = capacity == 0 ? 0 : BigDecimal.valueOf(portions).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(capacity), 0, RoundingMode.HALF_UP).longValueExact();
    return Map.of("date", date, "orderCount", delivered.size(), "totalQuantity", portions, "capacity", capacity,
      "occupancyPercent", percent, "revenue", delivered.stream().mapToLong(MealOrder::getTotalAmount).sum());
  }
}
