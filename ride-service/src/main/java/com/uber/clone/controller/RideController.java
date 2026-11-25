package com.uber.clone.controller;

import com.uber.clone.dto.request.RideRequest;
import com.uber.clone.dto.response.RideResponse;
import com.uber.clone.service.RideService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/ride")
@Slf4j
@RequiredArgsConstructor
public class RideController {

    private final RideService rideService;

    @PostMapping("/request")
    public ResponseEntity<RideResponse> requestRide(
            @RequestBody RideRequest rideRequest
            ){

        log.info("Ride request received from rider: {}", rideRequest.getRiderId());
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(rideService.requestRide(rideRequest));
    }

    @GetMapping("/{roleId}")
    public ResponseEntity<RideResponse> getRideById(
            @PathVariable String roleId
    ){
        return ResponseEntity.ok(rideService.getRideById(roleId));
    }

    @GetMapping("/rider/{roleId}")
    public ResponseEntity<List<RideResponse>> getRideByRiders(
            @PathVariable String roleId
    ){
        return ResponseEntity.ok(rideService.getRideByRider(roleId));
    }

    @PutMapping("/{riderId}/start")
    public ResponseEntity<RideResponse> startRide(
            @PathVariable String riderId
    ){
        return ResponseEntity.ok(rideService.startRide(riderId));
    }

    @PutMapping("/{riderId}/complete")
    public ResponseEntity<RideResponse> completeRide(@PathVariable String riderId
    ){
        return ResponseEntity.ok(rideService.completeRide(riderId));
    }

    @PutMapping("/{riderId}/cancle")
    public ResponseEntity<RideResponse> cancleRide(@PathVariable String riderId
    ){
        return ResponseEntity.ok(rideService.cancleRide(riderId));
    }

}

