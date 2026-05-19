package cz.cvut.fel.mars.servicedata.ingestion.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class IngestionState {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "profile_key", unique = true, nullable = false, updatable = false)
    private String profileKey;

    @Column(name="last_product_id")
    private String lastProductId;

    @Column(name = "next_start", nullable = false)
    private Integer nextStart = 0;

    private Instant lastUpdate = Instant.now();
}
