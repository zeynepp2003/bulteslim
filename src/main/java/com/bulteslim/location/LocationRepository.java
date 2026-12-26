package com.bulteslim.location;

import java.util.List;

import org.springframework.data.repository.Repository;

public interface LocationRepository
        extends Repository<Location, Long> {

    List<Location> findByActiveTrueOrderByNameAsc();
}