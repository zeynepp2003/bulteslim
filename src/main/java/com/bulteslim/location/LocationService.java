package com.bulteslim.location;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LocationService {

    private final LocationRepository locationRepository;

    public LocationService(LocationRepository locationRepository) {
        this.locationRepository = locationRepository;
    }

    @Transactional(readOnly = true)
    public List<LocationResponse> listLocations() {

        return locationRepository
                .findByActiveTrueOrderByNameAsc()
                .stream()
                .map(LocationResponse::from)
                .toList();
    }
}