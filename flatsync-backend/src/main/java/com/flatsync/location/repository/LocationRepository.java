package com.flatsync.location.repository;

import com.flatsync.location.entity.City;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface LocationRepository extends JpaRepository<City, UUID> {

    @Query("SELECT c FROM City c WHERE c.popular = TRUE ORDER BY c.displayOrder ASC")
    List<City> findPopularCities();

    @Query("""
            SELECT c FROM City c
            WHERE LOWER(c.canonicalName) LIKE :pattern
               OR LOWER(c.stateName) LIKE :pattern
               OR LOWER(COALESCE(c.aliases, '')) LIKE :pattern
            ORDER BY
              CASE WHEN LOWER(c.canonicalName) = :exact THEN 0
                   WHEN LOWER(c.canonicalName) LIKE :prefix THEN 1
                   WHEN c.popular = TRUE THEN 2
                   ELSE 3 END,
              c.displayOrder ASC,
              c.canonicalName ASC
            """)
    List<City> searchCities(
            @Param("exact") String exact,
            @Param("prefix") String prefix,
            @Param("pattern") String pattern
    );

    @Query("""
            SELECT c FROM City c
            WHERE LOWER(c.canonicalName) = :exact
               OR LOWER(COALESCE(c.aliases, '')) LIKE :aliasPattern
            ORDER BY c.displayOrder ASC
            """)
    List<City> findExactCandidates(@Param("exact") String exact, @Param("aliasPattern") String aliasPattern);
}
