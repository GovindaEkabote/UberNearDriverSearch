package com.uber.clone.service;

import com.uber.clone.event.RideMatchedEvent;
import com.uber.clone.model.enums.RideStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class RideEventConsumer {

    private final RideService rideService;

    @KafkaListener(
            topics = "ride.matched",
            groupId = "ride-service-group"
    )
    public void consumeRideRequestEvent(RideMatchedEvent event){
        try {
            rideService.updateRideWithDriver(event.getRideId(),event.getDriverId());
        } catch (Exception e) {
            log.error("Error processing ride request: {}", event.getRideId());
            throw new RuntimeException(e);
        }
    }
}
