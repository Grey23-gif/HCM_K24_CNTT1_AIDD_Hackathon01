package com.cateringbox.repository;

import com.cateringbox.model.MenuItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {
  @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  @org.springframework.data.jpa.repository.Query("select e from MenuItem e where e.id = :id")
  java.util.Optional<MenuItem> findLockedById(@org.springframework.data.repository.query.Param("id") Long id);
  List<MenuItem> findAllByOrderByIdAsc();
}
