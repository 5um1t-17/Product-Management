package com.stockroom.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BackgroundRemovalService {

    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;
    private final String apiKey;
    private final RestClient restClient;

    public BackgroundRemovalService(@Value("${app.remove-bg.api-key:}") String apiKey) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.restClient = RestClient.builder().baseUrl("https://api.remove.bg/v1.0").build();
    }

    public byte[] removeBackground(MultipartFile image) {
        if (apiKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Background removal is not configured. Set REMOVE_BG_API_KEY in the server environment.");
        }
        if (image == null || image.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose an image first");
        }
        if (image.getSize() > MAX_IMAGE_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image must be 5 MB or smaller");
        }
        String contentType = image.getContentType();
        if (contentType == null || !(contentType.equalsIgnoreCase(MediaType.IMAGE_PNG_VALUE)
                || contentType.equalsIgnoreCase(MediaType.IMAGE_JPEG_VALUE))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a JPEG or PNG image");
        }

        try {
            byte[] bytes = image.getBytes();
            ByteArrayResource resource = new ByteArrayResource(bytes) {
                @Override
                public String getFilename() {
                    String original = image.getOriginalFilename();
                    return original == null || original.isBlank() ? "product-image.png" : original;
                }
            };
            MultipartBodyBuilder body = new MultipartBodyBuilder();
            body.part("image_file", resource).contentType(MediaType.parseMediaType(contentType));
            body.part("size", "auto");
            body.part("type", "product");

            byte[] result = restClient.post()
                    .uri("/removebg")
                    .header("X-Api-Key", apiKey)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body.build())
                    .retrieve()
                    .body(byte[].class);
            if (result == null || result.length == 0) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Background removal returned an empty image");
            }
            return result;
        } catch (RestClientResponseException ex) {
            String message = switch (ex.getStatusCode().value()) {
                case 400 -> "The image could not be processed. Try a different image.";
                case 402, 403 -> "Background removal API quota or account access needs attention.";
                case 429 -> "Background removal is busy. Please try again shortly.";
                default -> "Background removal provider failed. Please try again later.";
            };
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, message);
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Could not reach the background removal service. Please try again.");
        }
    }
}
