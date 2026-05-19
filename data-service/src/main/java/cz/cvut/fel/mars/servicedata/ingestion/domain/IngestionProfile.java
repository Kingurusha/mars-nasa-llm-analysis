package cz.cvut.fel.mars.servicedata.ingestion.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "ingestion_profile")
public class IngestionProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "profile_key", unique = true, nullable = false)
    private String profileKey;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "q", nullable = false)
    private String q = "*:*";

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "ingestion_profile_fq",
            joinColumns = @JoinColumn(name = "profile_id")
    )
    @Column(name = "fq", nullable = false, length = 1000)
    private List<String> fq = new ArrayList<>();

    @Column(name = "rows_per_request", nullable = false)
    private Integer rows = 20;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "ingestion_profile_fl",
            joinColumns = @JoinColumn(name = "profile_id")
    )
    @Column(name = "fl", nullable = false, length = 500)
    private List<String> fl = new ArrayList<>();

    @Column(name = "max_pages_per_run", nullable = false)
    private Integer maxPagesPerRun = 2;

    @Column(name = "max_products_per_run", nullable = false)
    private Integer maxProductsPerRun = 100;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PrePersist
    public void onCreate() {
        Instant now = Instant.now();

        if (createdAt == null) {
            createdAt = now;
        }

        updatedAt = now;
        normalizeDefaults();
    }

    @PreUpdate
    public void onUpdate() {
        updatedAt = Instant.now();
        normalizeDefaults();
    }

    private void normalizeDefaults() {
        if (q == null || q.isBlank()) {
            q = "*:*";
        }

        if (rows == null || rows <= 0) {
            rows = 20;
        }

        if (maxPagesPerRun == null || maxPagesPerRun <= 0) {
            maxPagesPerRun = 2;
        }

        if (maxProductsPerRun == null || maxProductsPerRun <= 0) {
            maxProductsPerRun = 100;
        }
    }
}
