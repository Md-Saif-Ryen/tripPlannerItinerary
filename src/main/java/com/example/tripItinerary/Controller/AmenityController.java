package com.example.tripItinerary.Controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.tripItinerary.DTO.request.AmenityRequest;
import com.example.tripItinerary.DTO.response.AmenityResponse;
import com.example.tripItinerary.Service.AmenityService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * REST controller for managing hotel amenities.
 *
 * <p>
 * Base path: {@code /api/v1/amenities}
 * </p>
 *
 * <ul>
 * <li>{@code POST   /create} — create a single amenity</li>
 * <li>{@code POST   /create/bulk} — create many amenities from a JSON list</li>
 * <li>{@code GET    /getAll} — list all amenities</li>
 * <li>{@code GET    /getById/{id}} — fetch a single amenity</li>
 * <li>{@code PUT    /update/{id}} — update an existing amenity</li>
 * <li>{@code DELETE /delete/{id}} — delete an amenity</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/amenities")
@RequiredArgsConstructor
public class AmenityController {

    private final AmenityService amenityService;

    // -------------------------------------------------------------------------
    // CREATE — single
    // -------------------------------------------------------------------------

    @PostMapping("/create")
    public ResponseEntity<AmenityResponse> create(
            @Valid @RequestBody AmenityRequest request) {

        AmenityResponse created = amenityService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // -------------------------------------------------------------------------
    // CREATE — bulk (list form)
    // -------------------------------------------------------------------------

    /**
     * Create many amenities from a JSON list in one request.
     *
     * <p>
     * Body example:
     * </p>
     * 
     * <pre>{@code
     * [
     *   { "name": "Free WiFi" },
     *   { "name": "Swimming Pool" },
     *   { "name": "Air Conditioning" }
     * ]
     * }</pre>
     *
     * @param requests list of validated amenity payloads
     * @return {@code 201 Created} with the persisted amenities in the same order
     */
    @PostMapping("/create/bulk")
    public ResponseEntity<List<AmenityResponse>> createBulk(
            @Valid @RequestBody List<AmenityRequest> requests) {

        List<AmenityResponse> created = amenityService.createBulk(requests);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // -------------------------------------------------------------------------
    // READ
    // -------------------------------------------------------------------------

    @GetMapping("/getAll")
    public ResponseEntity<List<AmenityResponse>> getAll() {

        return ResponseEntity.ok(amenityService.getAll());
    }

    @GetMapping("/getById/{id}")
    public ResponseEntity<AmenityResponse> getById(
            @PathVariable Long id) {

        return ResponseEntity.ok(amenityService.getById(id));
    }

    // -------------------------------------------------------------------------
    // UPDATE
    // -------------------------------------------------------------------------

    @PutMapping("/update/{id}")
    public ResponseEntity<AmenityResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody AmenityRequest request) {

        return ResponseEntity.ok(amenityService.update(id, request));
    }

    // -------------------------------------------------------------------------
    // DELETE
    // -------------------------------------------------------------------------

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id) {

        amenityService.delete(id);
        return ResponseEntity.noContent().build();
    }
}