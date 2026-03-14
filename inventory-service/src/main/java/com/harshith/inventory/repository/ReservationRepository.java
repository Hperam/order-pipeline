package com.harshith.inventory.repository;

import com.harshith.inventory.model.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReservationRepository extends JpaRepository<Reservation, UUID> {
    boolean existsByOrderId(String orderId);
    List<Reservation> findByOrderId(String orderId);
}
