package com.example.demo.api;

import com.example.demo.service.DeviceCatalogService;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/devices")
public class DeviceCatalogController {
    private final DeviceCatalogService catalogService;

    public DeviceCatalogController(DeviceCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public List<DeviceRecord> listDevices(
            @RequestParam(required = false) @Size(max = 100) String q
    ) {
        return catalogService.findDevices(q);
    }
}
