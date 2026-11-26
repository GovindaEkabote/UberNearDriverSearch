package com.uber.clone.service;

import com.uber.clone.config.client.LocationClient;
import com.uber.clone.dto.response.DriverNearLocationResponse;
import com.uber.clone.event.RideMatchedEvent;
import com.uber.clone.event.RideRequestEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
@RequiredArgsConstructor
public class MatchingService {

    private final LocationClient locationClient;
    private final KafkaTemplate<String, RideMatchedEvent> kafkaTemplate;

    private static final String RIDE_MATCHED_TOPIC="ride.matched";
    private static final double DEFAULT_SEARCH_RADIUS= 5.0;

    public void matchDriverForRide(RideRequestEvent rideRequestEvent){
        List<DriverNearLocationResponse> driverNearLocationResponseList =
                locationClient.getNearByDrivers(
                        rideRequestEvent.getPickupLongitude(),
                        rideRequestEvent.getPickupLatitude(),
                        DEFAULT_SEARCH_RADIUS
                );
        if (driverNearLocationResponseList.isEmpty()){
            log.warn("No Driver found");
            return;
        }
        Optional<DriverNearLocationResponse> bestDriver = findBestDriver(driverNearLocationResponseList);
        if (bestDriver.isEmpty()){
            log.warn("could not find suitable driver for ride");
            return;
        }
        DriverNearLocationResponse response = bestDriver.get();
        RideMatchedEvent rideMatchedEvent= new RideMatchedEvent(
                rideRequestEvent.getRideId(),
                rideRequestEvent.getRiderId(),
                response.getDriverId(),
                response.getLatitude(),
                response.getLongitude(),
                response.getDistanceInKm()
        );
        kafkaTemplate.send(RIDE_MATCHED_TOPIC,rideRequestEvent.getRideId(), rideMatchedEvent);
        log.info("RideMatchEvent publisher");
    }
    private Optional<DriverNearLocationResponse> findBestDriver(
            List<DriverNearLocationResponse> drivers
    ){
        double distanceWeight = 0.7;
        double ratingWeight = 0.3;
        return drivers.stream().max(Comparator.comparingDouble(
                driver -> {
                    // Distance Score: closer = higher score
                    double distanceScore = 1.0/(driver.getDistanceInKm() + 0.1);

                    double simulatedRating = 4.0 + Math.random();

                    return (distanceScore * distanceWeight) + (simulatedRating * ratingWeight );
                }
        ));
    }
}
