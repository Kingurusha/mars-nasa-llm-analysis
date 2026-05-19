package cz.cvut.fel.mars.servicedata.catalog.repository;

import cz.cvut.fel.mars.servicedata.catalog.domain.AtlasProduct;
import cz.cvut.fel.mars.servicedata.catalog.domain.StoredObject;
import cz.cvut.fel.mars.servicedata.catalog.domain.StoredObjectKind;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StoredObjectRepository extends JpaRepository<StoredObject,Long> {
    Optional<StoredObject> findByAtlasProductAndKind(AtlasProduct atlasProduct, StoredObjectKind kind);

    @Query(
            value = """
                SELECT so.*
                FROM stored_object so
                JOIN atlas_product ap ON ap.id = so.atlas_product_id
                WHERE so.kind = 'BROWSE'
                  AND so.status = 'STORED'
                  AND (:mission IS NULL OR ap.atlas_mission_name = :mission)
                  AND (:instrument IS NULL OR ap.instrument_id = :instrument)
                ORDER BY random()
                LIMIT :limit
                """,
            nativeQuery = true
    )
    List<StoredObject> findRandomStoredBrowseObjects(
            @Param("mission") String mission,
            @Param("instrument") String instrument,
            @Param("limit") int limit
    );

    @Query(
            value = """
                SELECT DISTINCT ap.atlas_mission_name
                FROM stored_object so
                JOIN atlas_product ap ON ap.id = so.atlas_product_id
                WHERE so.kind = 'BROWSE'
                  AND so.status = 'STORED'
                  AND ap.atlas_mission_name IS NOT NULL
                  AND ap.atlas_mission_name <> ''
                ORDER BY ap.atlas_mission_name
                """,
            nativeQuery = true
    )
    List<String> findAvailableMissions();

    @Query(
            value = """
                SELECT DISTINCT ap.instrument_id
                FROM stored_object so
                JOIN atlas_product ap ON ap.id = so.atlas_product_id
                WHERE so.kind = 'BROWSE'
                  AND so.status = 'STORED'
                  AND ap.instrument_id IS NOT NULL
                  AND ap.instrument_id <> ''
                ORDER BY ap.instrument_id
                """,
            nativeQuery = true
    )
    List<String> findAvailableInstruments();
}
