package cz.cvut.fel.mars.servicedata.catalog.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Represents a file stored in object storage (MinIO) that belongs to a single AtlasProduct.
 *
 * Typical examples:
 * - THUMBNAIL (small preview)
 * - BROWSE (larger preview)
 * - DATA (raw scientific file, often large)
 * - LABEL (metadata label file)
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(
        name = "stored_object",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "ux_stored_object_product_kind",
                        columnNames = {"atlas_product_id", "kind"}
                ),
                @UniqueConstraint(
                        name = "ux_stored_object_bucket_key",
                        columnNames = {"bucket", "object_key"}
                )
        },
        indexes = {
                @Index(name = "ix_stored_object_status", columnList = "status")
        }
)
public class StoredObject {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Owning product (many stored objects can belong to one AtlasProduct).
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "atlas_product_id", nullable = false)
    private AtlasProduct atlasProduct;

    /**
     * The logical role/type of the stored object (thumbnail, browse, raw data, label).
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false)
    private StoredObjectKind kind;

    /**
     * Storage lifecycle status of the object (stored successfully, failed to download, skipped intentionally).
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StoredObjectStatus status;

    /**
     * MinIO bucket name.
     */
    @Column(name = "bucket", nullable = false)
    private String bucket;

    /**
     * MinIO object key (path-like identifier inside the bucket).
     */
    @Column(name = "object_key", nullable = false)
    private String objectKey;

    /**
     * Original source URL used to download the content (NASA/Atlas URL).
     */
    @Column(name = "source_url")
    private String sourceUrl;

    /**
     * Timestamp when this record was created.
     */
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}
