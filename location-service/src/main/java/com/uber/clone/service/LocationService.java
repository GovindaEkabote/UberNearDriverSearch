package com.uber.clone.service;

import com.uber.clone.dto.request.DriverLocationRequest;
import com.uber.clone.dto.response.DriverNearLocationResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.geo.*;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;


@Service
@Slf4j
@RequiredArgsConstructor
public class LocationService {

//    private final LocationRepository locationRepository;

    private final RedisTemplate<String, String> redisTemplate;
    private static final String DRIVER_GEO_KEY= "drivers:locations";

    /*
    *  Update driver location in Redis
    *  Called every 3 second by driver's phone
    *  Maps to Redis GEOADD command
    */
    public void updateDriverLocation(
            DriverLocationRequest driverLocationRequest
    ){
        log.info("updating location for driver: {}", driverLocationRequest.getDriverId());

        Point driverPoint = new Point(
                driverLocationRequest.getLongitude(),
                driverLocationRequest.getLatitude()
        );

        redisTemplate.opsForGeo().add(
                DRIVER_GEO_KEY,
                driverPoint,
                driverLocationRequest.getDriverId()
        );

        log.info("Location updated for driver: {}" , driverLocationRequest.getDriverId());
    }

    /*
    *  Find nearby drivers within given radius
    *  called by Matching service on ride request
    *  Maps to Redis FEORADIUS command
    */
    public List<DriverNearLocationResponse> findNearByDrivers(
            double latitude,
            double longitude,
            double rediusInKm
    ){
        log.info("Finding drivers near lat: {} long: {} within {} KM",
                 latitude,longitude, rediusInKm);

        Circle searchArea = new Circle(
                new Point(longitude, latitude),
                new Distance(rediusInKm, Metrics.KILOMETERS)
        );

        GeoResults<RedisGeoCommands.GeoLocation<String>> results =
                redisTemplate.opsForGeo().radius(
                        DRIVER_GEO_KEY,
                        searchArea,
                        RedisGeoCommands.GeoRadiusCommandArgs.newGeoRadiusArgs()
                                .includeCoordinates()
                                .includeDistance()
                                .sortAscending()
                                .limit(10)
                );

        List<DriverNearLocationResponse> nearByDriverResponses =
                new ArrayList<>();
        if (results != null){
            results.getContent().forEach(
                    result -> {
                        RedisGeoCommands.GeoLocation<String> location
                            = result.getContent();

                        nearByDriverResponses.add(
                                new DriverNearLocationResponse(
                                        location.getName(),
                                        location.getPoint().getX(),
                                        location.getPoint().getY(),
                                        result.getDistance().getValue()
                                ));
                    });
        }
        log.info("Found {} drivers nearby", nearByDriverResponses.size());
        return nearByDriverResponses;
    }

    public void removeDriver(String driverId){
        Long removed = redisTemplate.opsForGeo()
                .remove(DRIVER_GEO_KEY, driverId);

        if (removed == null || removed == 0){
            throw new RuntimeException("Driver Not Found: "+ driverId);
        }
    }
}
