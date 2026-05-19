package cz.cvut.fel.mars.servicedata.ingestion.etl.load;

public class SkippedObjectException extends RuntimeException {

    private final String reason;
    private final String normalizedUrl;

    public SkippedObjectException(String reason, String normalizedUrl) {
        super(reason);
        this.reason = reason;
        this.normalizedUrl = normalizedUrl;
    }

    public String getReason() {
        return reason;
    }

    public String getNormalizedUrl() {
        return normalizedUrl;
    }
}
