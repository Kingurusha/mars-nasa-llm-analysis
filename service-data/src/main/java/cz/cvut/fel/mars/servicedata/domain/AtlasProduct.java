package cz.cvut.fel.mars.servicedata.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;

@Entity
@Getter
@Setter
@NoArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@Table(
        name = "atlas_product",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "ux_atlas_product_product_id",
                        columnNames = "product_id"
                )
        },
        indexes = {
                @Index(
                        name = "ix_atlas_product_type",
                        columnList = "atlas_product_type"
                ),
                @Index(
                        name = "ix_atlas_product_start_time",
                        columnList = "start_time"
                ),
                @Index(
                        name = "ix_atlas_product_filtering",
                        columnList = "atlas_mission_name, instrument_id, instrument_host_id, target_name"
                )
        }
)
public class AtlasProduct {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * NASA PRODUCT_ID (PDS3 / mapped from PDS4 identifier).
     *
     * <p>
     * This field uniquely identifies a product in the NASA archive and
     * is used as the primary deduplication key during ingestion.
     */
    @Column(name = "product_id", nullable = false, updatable = false)
    private String productId;

    /**
     * Atlas product type (e.g. EDR, DTM).
     *
     * <p>
     * Used to distinguish between different data categories and to apply
     * different ingestion or storage strategies.
     */
    @Column(name = "atlas_product_type", nullable = false)
    private String atlasProductType;

    /**
     * Instrument identifier (e.g. HIRISE).
     *
     * <p>
     * Enables filtering by instrument and provides technical context
     * for the captured data.
     */
    @Column(name = "instrument_id", nullable = false)
    private String instrumentId;

    /**
     * Instrument host or spacecraft identifier (e.g. MRO).
     *
     * <p>
     * Allows separation of identical instruments operating on
     * different spacecraft.
     */
    @Column(name = "instrument_host_id", nullable = false)
    private String instrumentHostId;

    /**
     * Human-readable spacecraft name.
     *
     * <p>
     * Primarily used for display purposes in the user interface.
     */
    @Column(name = "atlas_spacecraft_name")
    private String atlasSpacecraftName;

    /**
     * Human-readable mission name.
     *
     * <p>
     * Used as a high-level grouping and filtering attribute in the UI.
     */
    @Column(name = "atlas_mission_name")
    private String atlasMissionName;

    /**
     * Target body name (e.g. MARS).
     *
     * <p>
     * Allows filtering by celestial object and supports
     * semantic search use cases.
     */
    @Column(name = "target_name")
    private String targetName;

    /**
     * Observation start time in UTC.
     *
     * <p>
     * This field may be absent for certain product types.
     * When present, it enables chronological sorting and
     * incremental data ingestion.
     */
    @Column(name = "start_time")
    private Instant startTime;

    /**
     * Observation stop time in UTC.
     *
     * <p>
     * This field may be absent for certain product types.
     * When present, it enables chronological sorting and
     * incremental data ingestion.
     */
    @Column(name = "stop_time")
    private Instant stopTime;

    /**
     * URL to the product label (LBL/XML).
     *
     * <p>
     * Provides access to the official NASA metadata description
     * for auditing or future extensions.
     */
    @Column(name = "atlas_label_url")
    private String atlasLabelUrl;

    /**
     * URL to the original data file (e.g. IMG, JP2).
     *
     * <p>
     * Typically points to large scientific data files.
     * Stored for completeness but not intended for direct UI usage.
     */
    @Column(name = "atlas_data_url")
    private String atlasDataUrl;

    /**
     * URL to a browse-quality preview image.
     *
     * <p>
     * Preferred source for image downloads intended for visualization.
     */
    @Column(name = "atlas_browse_url")
    private String atlasBrowseUrl;

    /**
     * URL to a thumbnail image.
     *
     * <p>
     * Used for galleries and preview lists where minimal file size is required.
     */
    @Column(name = "atlas_thumbnail_url")
        private String atlasThumbnailUrl;

    /**
     * Timestamp indicating when the product was ingested into the local system.
     *
     * <p>
     * Used for monitoring, debugging, and data pipeline diagnostics.
     */
    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt = Instant.now();
}
