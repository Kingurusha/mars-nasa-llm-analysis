package cz.cvut.fel.mars.servicedata.repository;

import cz.cvut.fel.mars.servicedata.domain.AtlasProduct;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AtlasProductRepository extends JpaRepository<AtlasProduct, Long> {
    Optional<AtlasProduct> findByProductId(String productId);
}
