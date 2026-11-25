package com.uber.clone.event;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class KafkaRideRequestEvent {

    private String riderId;
    private String driverId;

    private double pickupLatitude;
    private double pickupLongitude;
    private String pickupAddress;

    private double dropLongitude;
    private double dropLatitude;
    private String dropAddress;


}
