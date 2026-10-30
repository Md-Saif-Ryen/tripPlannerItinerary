package com.example.tripItinerary.Repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.tripItinerary.DTO.projection.MissingDataLocationProjection;
import com.example.tripItinerary.DTO.projection.PopularDestinationLocationProjection;
import com.example.tripItinerary.Entity.Location;
import com.example.tripItinerary.Entity.MissingLocation;
import com.example.tripItinerary.enums.LocationType;

public interface LocationRepository
        extends JpaRepository<Location, Long> {

    // ============================================================
    // EXISTING SEARCH
    // ============================================================

    List<Location> findByStateNameIgnoreCase(String stateName);

    List<Location> findByCityNameIgnoreCase(String cityName);

    List<Location> findByStateNameIgnoreCaseAndCityNameIgnoreCase(
            String stateName,
            String cityName);

    Optional<Location> findByCityNameIgnoreCaseAndStateNameIgnoreCase(
            String cityName,
            String stateName);

    List<Location> findByCityNameContainingIgnoreCase(
            String query);

    // ============================================================
    // HIERARCHY
    // ============================================================

    List<Location> findByParentId(Long parentId);

    List<Location> findByParentIdOrderByCityNameAsc(Long parentId);

    List<Location> findByParentIdAndLocationType(
            Long parentId,
            LocationType locationType);

    List<Location> findByLocationType(
            LocationType locationType);

    // ============================================================
    // SEARCH
    // ============================================================

    @Query("""
                SELECT l
                FROM Location l
                WHERE LOWER(l.cityName)
                    LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(l.stateName)
                    LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(l.address)
                    LIKE LOWER(CONCAT('%', :query, '%'))
                ORDER BY l.cityName ASC
            """)
    List<Location> searchLocations(
            @Param("query") String query);

    // ============================================================
    // MISSING LOCATION
    // ============================================================

    @Query("""
                SELECT m
                FROM MissingLocation m
                WHERE LOWER(m.locationName)
                    = LOWER(:locationName)
            """)
    Optional<MissingLocation> findMissingLocationByName(
            @Param("locationName") String locationName);

    @Query("""
                SELECT m
                FROM MissingLocation m
                WHERE m.resolved = false
                ORDER BY m.searchCount DESC
            """)
    List<MissingLocation> findPendingMissingLocations();

    @Query(value = """
            SELECT
                l.id AS locationId,
                l.city_name AS cityName,
                COUNT(h.id) AS dataCount
            FROM locations l
            LEFT JOIN hotels h
                ON h.location_id = l.id
            GROUP BY l.id, l.city_name
            HAVING COUNT(h.id) = 0
            ORDER BY l.city_name ASC
            """, countQuery = """
            SELECT COUNT(*)
            FROM (
                SELECT l.id
                FROM locations l
                LEFT JOIN hotels h
                    ON h.location_id = l.id
                GROUP BY l.id, l.city_name
                HAVING COUNT(h.id) = 0
            ) x
            """, nativeQuery = true)
    Page<MissingDataLocationProjection> findLocationsWithoutHotels(Pageable pageable);

    @Query(value = """
            SELECT
                l.id AS locationId,
                l.city_name AS cityName,
                COUNT(r.id) AS dataCount
            FROM locations l
            LEFT JOIN restaurants r
                ON r.location_id = l.id
                AND r.is_active = true
            GROUP BY l.id, l.city_name
            HAVING COUNT(r.id) = 0
            ORDER BY l.city_name ASC
            """, countQuery = """
            SELECT COUNT(*)
            FROM (
                SELECT l.id
                FROM locations l
                LEFT JOIN restaurants r
                    ON r.location_id = l.id
                    AND r.is_active = true
                GROUP BY l.id, l.city_name
                HAVING COUNT(r.id) = 0
            ) x
            """, nativeQuery = true)
    Page<MissingDataLocationProjection> findLocationsWithoutRestaurants(Pageable pageable);

    @Query(value = """
            SELECT
                l.id AS locationId,
                l.city_name AS cityName,
                COUNT(tp.id) AS dataCount
            FROM locations l
            LEFT JOIN tourist_places tp
                ON tp.location_id = l.id
                AND tp.is_active = true
                AND tp.is_deleted = false
            GROUP BY l.id, l.city_name
            HAVING COUNT(tp.id) = 0
            ORDER BY l.city_name ASC
            """, countQuery = """
            SELECT COUNT(*)
            FROM (
                SELECT l.id
                FROM locations l
                LEFT JOIN tourist_places tp
                    ON tp.location_id = l.id
                    AND tp.is_active = true
                    AND tp.is_deleted = false
                GROUP BY l.id, l.city_name
                HAVING COUNT(tp.id) = 0
            ) x
            """, nativeQuery = true)
    Page<MissingDataLocationProjection> findLocationsWithoutTouristPlaces(Pageable pageable);

    @Query(value = """
            WITH RECURSIVE location_hierarchy AS (
                SELECT id AS parent_location_id, id AS child_location_id
                FROM locations

                UNION ALL

                SELECT lh.parent_location_id, child.id
                FROM location_hierarchy lh
                INNER JOIN locations child
                    ON child.parent_id = lh.child_location_id
            ),
            itinerary_counts AS (
                SELECT location_id, COUNT(*) AS itinerary_count
                FROM itineraries
                WHERE location_id IS NOT NULL
                GROUP BY location_id
            ),
            location_ratings AS (
                SELECT r.location_id, AVG(r.average_rating) AS rating
                FROM (
                    SELECT location_id, average_rating
                    FROM tourist_places
                    WHERE average_rating > 0

                    UNION ALL

                    SELECT location_id, average_rating
                    FROM restaurants
                    WHERE average_rating > 0

                    UNION ALL

                    SELECT location_id, average_rating
                    FROM hotels
                    WHERE average_rating > 0
                ) r
                INNER JOIN locations l ON l.id = r.location_id
                WHERE UPPER(l.location_type) IN ('CITY', 'AREA')
                GROUP BY r.location_id
            ),
            destination_ratings AS (
                SELECT
                    lh.parent_location_id AS location_id,
                    AVG(lr.rating) AS rating
                FROM location_hierarchy lh
                INNER JOIN location_ratings lr
                    ON lr.location_id = lh.child_location_id
                WHERE lh.parent_location_id <> lh.child_location_id
                GROUP BY lh.parent_location_id
            ),
            ranked_locations AS (
                SELECT
                    l.id AS locationId,
                    l.city_name AS cityName,
                    l.state_name AS stateName,
                    l.location_type AS locationType,
                    ic.itinerary_count AS itineraryCount,
                    CASE
                        WHEN UPPER(l.location_type)
                             IN ('STATE', 'REGION', 'DISTRICT')
                        THEN COALESCE(dr.rating, 0.0)
                        ELSE COALESCE(lr.rating, 0.0)
                    END AS rating,
                    ROW_NUMBER() OVER (
                        PARTITION BY UPPER(l.location_type)
                        ORDER BY ic.itinerary_count DESC, l.city_name ASC, l.id ASC
                    ) AS row_num
                FROM locations l
                INNER JOIN itinerary_counts ic
                    ON ic.location_id = l.id
                LEFT JOIN location_ratings lr
                    ON lr.location_id = l.id
                LEFT JOIN destination_ratings dr
                    ON dr.location_id = l.id
            )
            SELECT
                locationId AS locationId,
                cityName AS cityName,
                stateName AS stateName,
                locationType AS locationType,
                itineraryCount AS itineraryCount,
                rating AS rating
            FROM ranked_locations
            WHERE
                (
                    UPPER(locationType) IN ('STATE', 'DISTRICT', 'REGION')
                    AND row_num <= 5
                )
                OR
                (
                    UPPER(locationType) IN ('CITY', 'AREA')
                    AND row_num <= 10
                )
            ORDER BY
                FIELD(
                    UPPER(locationType),
                    'CITY', 'AREA', 'REGION', 'DISTRICT', 'STATE'
                ),
                itineraryCount DESC,
                cityName ASC,
                locationId ASC
            """, countQuery = """
            SELECT COUNT(*)
            FROM (
                SELECT
                    ROW_NUMBER() OVER (
                        PARTITION BY UPPER(l.location_type)
                        ORDER BY COUNT(i.id) DESC, l.city_name ASC, l.id ASC
                    ) AS row_num,
                    UPPER(l.location_type) AS locationType
                FROM locations l
                INNER JOIN itineraries i ON i.location_id = l.id
                GROUP BY l.id, l.location_type, l.city_name
            ) ranked
            WHERE
                (
                    locationType IN ('STATE', 'DISTRICT', 'REGION')
                    AND row_num <= 5
                )
                OR
                (
                    locationType IN ('CITY', 'AREA')
                    AND row_num <= 10
                )
            """, nativeQuery = true)
    Page<PopularDestinationLocationProjection> findPopularDestinations(
            Pageable pageable);

}