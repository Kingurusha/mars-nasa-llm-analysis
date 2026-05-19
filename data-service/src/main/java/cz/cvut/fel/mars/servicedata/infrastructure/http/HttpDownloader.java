package cz.cvut.fel.mars.servicedata.infrastructure.http;

import java.io.InputStream;

public interface HttpDownloader {
    DownloadedStream download(String url);

    record DownloadedStream(InputStream stream, Long contentLength, String contentType){}
}
