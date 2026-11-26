package com.uber.clone.service;

import com.uber.clone.dto.request.RideRequest;
import com.uber.clone.dto.response.RideResponse;
import com.uber.clone.event.KafkaRideRequestEvent;
import com.uber.clone.model.Ride;
import com.uber.clone.model.enums.RideStatus;
import com.uber.clone.repository.RideRepository;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class RideService {

    private final RideRepository rideRepository;
    private final KafkaTemplate<String, KafkaRideRequestEvent> kafkaTemplate;

    private static final String RIDE_REQUEST_TOPIC = "ride.requested";

    public RideResponse requestRide(RideRequest request){
        log.info("New ride request from rider: {}",request.getRiderId());

        // Step 1: save ride to db
        Ride ride = new Ride();
        ride.setRiderId(request.getRiderId());
        ride.setPickupLatitude(request.getPickupLatitude());
        ride.setPickupLongitude(request.getPickupLongitude());
        ride.setPickupAddress(request.getPickupAddress());
        ride.setDropAddress(request.getDropAddress());
        ride.setDropLongitude(request.getDropLongitude());
        ride.setDropLatitude(request.getDropLatitude());
        ride.setRideStatus(RideStatus.REQUESTED);
        ride.setEstimatedFare(calculateEstimateFare(request));

        Ride savedRide = rideRepository.save(ride);

        // Step 2: Publish event to kafka
        KafkaRideRequestEvent event = new
                KafkaRideRequestEvent(
                        savedRide.getId(),
                savedRide.getRiderId(),
                savedRide.getPickupLatitude(),
                savedRide.getPickupLongitude(),
                savedRide.getPickupAddress(),
                savedRide.getDropLatitude(),
                savedRide.getDropLongitude(),
                savedRide.getDropAddress()
        );

        kafkaTemplate.send(
                RIDE_REQUEST_TOPIC,
                savedRide.getId(),
                event
        ).whenComplete((result, ex) -> {

            if (ex == null) {
                log.info(
                        "Ride event successfully published. RideId: {}, Topic: {}, Partition: {}, Offset: {}",
                        savedRide.getId(),
                        result.getRecordMetadata().topic(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset()
                );
            } else {
                log.error(
                        "Failed to publish ride event. RideId: {}",
                        savedRide.getId(),
                        ex
                );
            }
        });
        savedRide.setRideStatus(RideStatus.MATCHING);
        rideRepository.save(savedRide);
        return mapToResponse(savedRide);
    }

    public void updateRideWithDriver(String rideId, String driverId) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new RuntimeException("Ride Not Found"));
        ride.setDriverId(driverId);
        ride.setRideStatus(RideStatus.ACCEPTED);
        rideRepository.save(ride);
    }

    public RideResponse startRide(String riderId){
        Ride ride = rideRepository.findById(riderId)
                .orElseThrow(() -> new RuntimeException("Ride Not Found"));
        if(ride.getRideStatus() != RideStatus.ACCEPTED){
            throw new RuntimeException("Ride cannot be start. Current Status: "+ ride.getRideStatus());
        }
        ride.setRideStatus(RideStatus.RIDE_STARTED);
        ride.setStartedAt(LocalDateTime.now());
        rideRepository.save(ride);
        return mapToResponse(ride);
    }

    public RideResponse completeRide(String riderId){
        Ride ride = rideRepository.findById(riderId)
                .orElseThrow(() -> new RuntimeException("Ride Not Found"));
        if(ride.getRideStatus() != RideStatus.RIDE_STARTED){
            throw new RuntimeException("Ride cannot be completed. Current Status: "+ ride.getRideStatus());
        }
        ride.setRideStatus(RideStatus.COMPLETED);
        ride.setCompletedAt(LocalDateTime.now());
        ride.setActualFare(ride.getActualFare());
        rideRepository.save(ride);
        return mapToResponse(ride);
    }

    public RideResponse cancleRide(String riderId){
        Ride ride = rideRepository.findById(riderId)
                .orElseThrow(() -> new RuntimeException("Ride Not Found"));
        ride.setRideStatus(RideStatus.CANCELLED);
        rideRepository.save(ride);
        return mapToResponse(ride);
    }

    public RideResponse getRideById(String riderId){
        Ride ride = rideRepository.findById(riderId)
                .orElseThrow(() -> new RuntimeException("Ride Not Found"));

        return mapToResponse(ride);
    }

    public List<RideResponse>  getRideByRider(String riderId){
        return rideRepository.findByRiderIdOrderByCreatedAtDesc(riderId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private double calculateEstimateFare(RideRequest request) {

        double lat1 = Math.toRadians(request.getPickupLatitude());
        double lat2 = Math.toRadians(request.getDropLatitude());

        double lon1 = Math.toRadians(request.getPickupLongitude());
        double lon2 = Math.toRadians(request.getDropLongitude());

        double diffLat = lat2 - lat1;
        double diffLon = lon2 - lon1;

        double a = Math.pow(Math.sin(diffLat/2),2)
                + Math.cos(lat1) * Math.cos(lat2)
                * Math.pow(Math.sin(diffLon/2), 2);

        double c = 2 * Math.asin(Math.sqrt(a));
        double distanceKm = 6371 * c;
        double fare = 50 + (distanceKm * 12 );
        return Math.round(fare * 100.0)/ 100.0;

    }

    private RideResponse mapToResponse(Ride ride){
        RideResponse response = new RideResponse();
        response.setId(ride.getId());
        response.setRiderId(ride.getRiderId());
        response.setDriverId(ride.getDriverId());
        response.setPickupLatitude(ride.getPickupLatitude());
        response.setPickupLongitude(ride.getPickupLongitude());
        response.setPickupAddress(ride.getPickupAddress());
        response.setDropLatitude(ride.getDropLatitude());
        response.setDropLongitude(ride.getDropLongitude());
        response.setDropAddress(ride.getDropAddress());
        response.setRideStatus(ride.getRideStatus());
        response.setEstimatedFare(ride.getEstimatedFare());
        response.setActualFare(ride.getActualFare());
        response.setCreatedAt(ride.getCreatedAt());
        response.setStartedAt(ride.getStartedAt());
        response.setCompletedAt(ride.getCompletedAt());
        return  response;
    }
}
