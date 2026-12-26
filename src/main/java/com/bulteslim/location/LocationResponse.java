package com.bulteslim.location;

public record LocationResponse(

        Long id,
        String name,
        String description

) {

    public static LocationResponse from(Location location) {

        return new LocationResponse(
                location.getId(),
                location.getName(),
                location.getDescription()
        );
    }
}