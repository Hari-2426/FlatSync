package com.flatsync.listing.repository;

import com.flatsync.listing.entity.Amenity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AmenityRepository extends JpaRepository<Amenity, UUID> {

    List<Amenity> findAllByActiveTrueOrderByCategoryAscDisplayOrderAsc();

    List<Amenity> findAllByCodeInAndActiveTrue(Collection<String> codes);
}
