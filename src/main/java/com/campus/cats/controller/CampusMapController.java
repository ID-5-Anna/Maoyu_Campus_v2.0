package com.campus.cats.controller;

import com.campus.cats.service.CampusMapService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
public class CampusMapController {
    private final CampusMapService service;
    public CampusMapController(CampusMapService service) { this.service = service; }

    @GetMapping("/api/map/config")
    public ResponseEntity<Map<String, Object>> config() {
        // Only the browser JS key is public; Web key and security code stay on the server.
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.publicConfig());
    }

    @GetMapping("/api/map/campus")
    public Map<String, Object> campus() { return service.campus(); }

    @GetMapping("/api/map/spots")
    public java.util.List<CampusMapService.Spot> spots() { return service.spots(); }

    @GetMapping("/_AMapService/**")
    public ResponseEntity<byte[]> proxy(HttpServletRequest request) {
        String path = request.getRequestURI().substring((request.getContextPath() + "/_AMapService").length());
        return service.proxy(path, request.getQueryString());
    }
}
