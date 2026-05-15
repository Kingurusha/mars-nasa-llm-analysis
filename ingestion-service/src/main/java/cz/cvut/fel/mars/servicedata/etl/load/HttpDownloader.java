package cz.cvut.fel.mars.servicedata.etl.load;

import java.io.InputStream;

public interface HttpDownloader {
    downloadedStream download(String url);

    record downloadedStream(InputStream stream, Long contentLength, String contentType){}
}
