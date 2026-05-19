package cz.cvut.fel.mars.servicedata.infrastructure.http;

import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Optional;

@Service
public class JavaHttpDownloader implements HttpDownloader {
    private final HttpClient httpClient;

    public JavaHttpDownloader(HttpClient httpClient) {
        this.httpClient = httpClient;
    }

    @Override
    public DownloadedStream download(String url) {
        try{
            HttpRequest request = HttpRequest.newBuilder(URI.create(url)).GET().build();
            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if(response.statusCode() != 200){
                throw new IllegalStateException("Download non-200: " + response.statusCode());
            }
            Long length = parseLong(response.headers().firstValue("Content-Length"));
            String contentType = response.headers().firstValue("Content-Type").orElse(null);

            return new DownloadedStream(response.body(), length, contentType);
        } catch (Exception e){
            throw new IllegalStateException("Download failed: " + url, e);
        }
    }

    private Long parseLong(Optional<String> number){
        if (number.isEmpty()){
            return null;
        } try{
            return Long.parseLong(number.get());
        } catch (NumberFormatException e){
            return null;
        }
    }
}
