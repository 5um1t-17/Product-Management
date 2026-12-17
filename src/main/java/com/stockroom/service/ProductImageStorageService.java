package com.stockroom.service;

import com.stockroom.exception.BusinessException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProductImageStorageService {

    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;
    private static final long MAX_IMAGE_PIXELS = 20_000_000L;

    private final Path uploadDirectory;

    public ProductImageStorageService(@Value("${app.uploads.directory:uploads}") String directory) {
        if (directory == null || directory.isBlank()) {
            throw new IllegalStateException("Product image upload directory must not be blank");
        }
        uploadDirectory = Path.of(directory).toAbsolutePath().normalize();
        try {
            Files.createDirectories(uploadDirectory);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not create product image upload directory", ex);
        }
    }

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw BusinessException.invalid("Choose an image to upload");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw BusinessException.invalid("Image must be 5 MB or smaller");
        }

        String extension = validateImage(file);
        String filename = UUID.randomUUID() + "." + extension;
        Path destination = uploadDirectory.resolve(filename);
        try (InputStream input = file.getInputStream()) {
            Files.copy(input, destination);
        } catch (IOException ex) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Could not save product image", ex);
        }
        return "/uploads/" + filename;
    }

    public String resourceLocation() {
        String location = uploadDirectory.toUri().toString();
        return location.endsWith("/") ? location : location + "/";
    }

    private String validateImage(MultipartFile file) {
        try (InputStream input = file.getInputStream();
                ImageInputStream imageInput = ImageIO.createImageInputStream(input)) {
            if (imageInput == null) {
                throw BusinessException.invalid("Upload a valid JPEG or PNG image");
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInput);
            if (!readers.hasNext()) {
                throw BusinessException.invalid("Upload a valid JPEG or PNG image");
            }

            ImageReader reader = readers.next();
            try {
                reader.setInput(imageInput, true, true);
                String format = reader.getFormatName().toUpperCase(Locale.ROOT);
                String extension = switch (format) {
                    case "JPEG", "JPG" -> "jpg";
                    case "PNG" -> "png";
                    default -> throw BusinessException.invalid("Only JPEG and PNG images are supported");
                };
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || (long) width * height > MAX_IMAGE_PIXELS) {
                    throw BusinessException.invalid("Image dimensions are too large");
                }
                if (reader.read(0) == null) {
                    throw BusinessException.invalid("Upload a valid JPEG or PNG image");
                }
                return extension;
            } catch (IOException ex) {
                throw BusinessException.invalid("Upload a valid JPEG or PNG image");
            } finally {
                reader.dispose();
            }
        } catch (IOException ex) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Could not read uploaded image", ex);
        }
    }
}
