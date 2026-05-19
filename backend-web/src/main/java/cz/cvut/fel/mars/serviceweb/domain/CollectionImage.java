package cz.cvut.fel.mars.serviceweb.domain;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Table(
        name = "collection_images",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_collection_images_collection_image",
                        columnNames = {"collection_id", "image_id"}
                )
        }
)
public class CollectionImage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "collection_id", nullable = false)
    private UserCollection collection;

    @Column(name = "image_id", nullable = false)
    private String imageId;

    @Column(name = "mission")
    private String mission;

    @Column(name = "instrument")
    private String instrument;

    @Column(name = "target")
    private String target;

    @Column(name = "thumbnail_url")
    private String thumbnailUrl;

    @Column(name = "browse_url")
    private String browseUrl;

    @Column(name = "image_file_url", nullable = false)
    private String imageFileUrl;

    @Column(name = "added_at", nullable = false)
    private Instant addedAt;

    protected CollectionImage() {
    }

    public CollectionImage(
            String imageId,
            String mission,
            String instrument,
            String target,
            String thumbnailUrl,
            String browseUrl,
            String imageFileUrl
    ) {
        this.imageId = imageId;
        this.mission = mission;
        this.instrument = instrument;
        this.target = target;
        this.thumbnailUrl = thumbnailUrl;
        this.browseUrl = browseUrl;
        this.imageFileUrl = imageFileUrl;
    }

    @PrePersist
    void prePersist() {
        if (addedAt == null) {
            addedAt = Instant.now();
        }
    }

    void setCollection(UserCollection collection) {
        this.collection = collection;
    }
}
