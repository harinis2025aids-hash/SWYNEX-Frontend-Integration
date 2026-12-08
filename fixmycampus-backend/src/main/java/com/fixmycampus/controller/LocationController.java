package com.fixmycampus.controller;

import com.fixmycampus.dto.ApiResponse;
import com.fixmycampus.entity.Location;
import com.fixmycampus.exception.ResourceNotFoundException;
import com.fixmycampus.repository.LocationRepository;
import com.fixmycampus.util.QRCodeUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/locations")
@RequiredArgsConstructor
public class LocationController {

    private final LocationRepository locationRepository;
    private final QRCodeUtil qrCodeUtil;

    @GetMapping
    public ResponseEntity<ApiResponse<List<Location>>> getAllLocations() {
        return ResponseEntity.ok(ApiResponse.ok("Campus locations", locationRepository.findAll()));
    }

    @GetMapping("/qr/{token}")
    public ResponseEntity<ApiResponse<Location>> getByQrToken(@PathVariable String token) {
        Location loc = locationRepository.findByQrCodeToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Location not found for QR token: " + token));
        return ResponseEntity.ok(ApiResponse.ok("Location found", loc));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Location>> createLocation(@Valid @RequestBody Location location) {
        String token = (location.getQrCodeToken() == null || location.getQrCodeToken().isBlank())
                ? "LOC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
                : location.getQrCodeToken();
        location.setQrCodeToken(token);
        location.setQrCodeBase64(qrCodeUtil.generateQRCodeBase64("FIXMYCAMPUS_LOC:" + token, 250, 250));
        Location saved = locationRepository.save(location);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Location created with QR code", saved));
    }
}
