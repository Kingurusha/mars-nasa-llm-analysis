package cz.cvut.fel.mars.servicedata.repository;

import cz.cvut.fel.mars.servicedata.domain.AtlasProduct;
import cz.cvut.fel.mars.servicedata.domain.StoredObject;
import cz.cvut.fel.mars.servicedata.domain.StoredObjectKind;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface StoredObjectRepository extends JpaRepository<StoredObject,Long> {
    Optional<StoredObject> findByAtlasProductAndKind(AtlasProduct atlasProduct, StoredObjectKind kind);
}
