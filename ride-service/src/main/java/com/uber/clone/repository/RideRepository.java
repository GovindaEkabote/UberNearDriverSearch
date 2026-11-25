package com.uber.clone.repository;

import com.uber.clone.dto.response.RideResponse;
import com.uber.clone.model.Ride;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RideRepository extends JpaRepository<Ride, String> {

    List<Ride> findByRiderIdOrderByCreatedAtDesc(String  response);
}
