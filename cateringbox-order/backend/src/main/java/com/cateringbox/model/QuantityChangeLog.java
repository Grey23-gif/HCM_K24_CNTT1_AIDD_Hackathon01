package com.cateringbox.model;
import jakarta.persistence.*;
@Entity
@Table(name = "quantity_change_logs")
public class QuantityChangeLog {
@Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
public Long getId() { return id; }
@Column(name = "order_id", nullable = false) private Long orderId;
public Long getOrderId() { return orderId; }
public void setOrderId(Long value) { orderId = value; }
@Column(name = "old_quantity", nullable = false) private int oldQuantity;
public int getOldQuantity() { return oldQuantity; }
public void setOldQuantity(int value) { oldQuantity = value; }
@Column(name = "new_quantity", nullable = false) private int newQuantity;
public int getNewQuantity() { return newQuantity; }
public void setNewQuantity(int value) { newQuantity = value; }
@Column(name = "added_boxes", nullable = false) private int addedBoxes;
public int getAddedBoxes() { return addedBoxes; }
public void setAddedBoxes(int value) { addedBoxes = value; }
@Column(name = "fee", nullable = false) private int fee;
public int getFee() { return fee; }
public void setFee(int value) { fee = value; }
@Column(name = "created_at", nullable = false) private java.time.LocalDate createdAt;
public java.time.LocalDate getCreatedAt() { return createdAt; }
public void setCreatedAt(java.time.LocalDate value) { createdAt = value; }
}
