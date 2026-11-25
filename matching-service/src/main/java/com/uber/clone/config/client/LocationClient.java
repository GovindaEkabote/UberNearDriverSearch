package com.uber.clone.config.client;


import com.uber.clone.dto.response.DriverNearLocationResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "location-service", url = "${location.service.url}" )
public interface LocationClient {

    @GetMapping("/api/v1/locations/drivers/nearby")
    List<DriverNearLocationResponse> getNearByDrivers(
            @RequestParam double latitude,
            @RequestParam double longitude,
            @RequestParam double rediusInKm
    );

}
