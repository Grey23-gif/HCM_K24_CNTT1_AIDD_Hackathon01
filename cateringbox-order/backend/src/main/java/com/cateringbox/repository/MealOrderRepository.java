package com.cateringbox.repository;

import com.cateringbox.model.MealOrder;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MealOrderRepository extends JpaRepository<MealOrder, Long> {
  @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  @org.springframework.data.jpa.repository.Query("select e from MealOrder e where e.id = :id")
  java.util.Optional<MealOrder> findLockedById(@org.springframework.data.repository.query.Param("id") Long id);
  List<MealOrder> findAllByOrderByIdAsc();
}
