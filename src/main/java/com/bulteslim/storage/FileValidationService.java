package com.bulteslim.storage;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.Locale;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileValidationService {

    public static final long MAX_FILE_SIZE = 5242880L;

    public static final long MAX_PIXELS = 25000000L;

    public ValidatedPhoto validate(MultipartFile file) {

        if (file == null) {
            throw new InvalidPhotoException(
                    "Fotoğraf dosyası zorunludur."
            );
        }

        validateSize(file.getSize());

        String extension = extractExtension(
                file.getOriginalFilename()
        );

        String expectedType = expectedContentType(extension);

        validateContentType(
                file.getContentType(),
                expectedType
        );

        byte[] content = readContent(file);

        validateSize(content.length);

        if (content.length != file.getSize()) {
            throw new InvalidPhotoException(
                    "Dosya boyutu içerikle uyuşmuyor."
            );
        }

        validateImageContent(content, expectedType);

        return new ValidatedPhoto(
                extension,
                expectedType,
                content
        );
    }

    public void validateSize(long size) {

        if (size <= 0) {
            throw new InvalidPhotoException(
                    "Fotoğraf dosyası boş olamaz."
            );
        }

        if (size > MAX_FILE_SIZE) {
            throw new InvalidPhotoException(
                    "Fotoğraf boyutu 5 MB değerini aşamaz."
            );
        }
    }

    private String extractExtension(String fileName) {

        if (fileName == null || fileName.isBlank()) {
            throw new InvalidPhotoException(
                    "Dosya adı zorunludur."
            );
        }

        if (fileName.contains("/")
                || fileName.contains("\\")
                || fileName.contains("..")
                || fileName.chars().anyMatch(
                        Character::isISOControl
                )) {

            throw new InvalidPhotoException(
                    "Geçersiz dosya adı."
            );
        }

        int index = fileName.lastIndexOf('.');

        if (index <= 0 || index == fileName.length() - 1) {
            throw new InvalidPhotoException(
                    "Geçerli dosya uzantısı gereklidir."
            );
        }

        String extension = fileName.substring(index + 1)
                .toLowerCase(Locale.ROOT);

        return switch (extension) {

            case "jpg", "jpeg" -> "jpg";

            case "png" -> "png";

            case "webp" -> "webp";

            default -> throw new InvalidPhotoException(
                    "Yalnızca JPEG, PNG ve WEBP desteklenmektedir."
            );
        };
    }

    private String expectedContentType(String extension) {

        return switch (extension) {

            case "jpg" -> "image/jpeg";

            case "png" -> "image/png";

            case "webp" -> "image/webp";

            default -> throw new InvalidPhotoException(
                    "Desteklenmeyen dosya formatı."
            );
        };
    }

    private void validateContentType(
            String contentType,
            String expectedType
    ) {

        if (!expectedType.equalsIgnoreCase(contentType)) {

            throw new InvalidPhotoException(
                    "Dosya uzantısı ile MIME türü uyuşmuyor."
            );
        }
    }

    private byte[] readContent(MultipartFile file) {

        try (InputStream input = file.getInputStream()) {

            return input.readNBytes(
                    (int) MAX_FILE_SIZE + 1
            );

        } catch (IOException exception) {

            throw new InvalidPhotoException(
                    "Fotoğraf dosyası okunamadı.",
                    exception
            );
        }
    }

    private void validateImageContent(
            byte[] content,
            String expectedType
    ) {

        try (
                ByteArrayInputStream input =
                        new ByteArrayInputStream(content);

                ImageInputStream imageInput =
                        new MemoryCacheImageInputStream(input)
        ) {

            Iterator<ImageReader> readers =
                    ImageIO.getImageReaders(imageInput);

            if (!readers.hasNext()) {

                throw new InvalidPhotoException(
                        "Geçerli bir fotoğraf yükleyiniz."
                );
            }

            ImageReader reader = readers.next();

            try {

                reader.setInput(imageInput, true, true);

                String format = reader.getFormatName()
                        .toLowerCase(Locale.ROOT);

                String actualType = switch (format) {

                    case "jpeg", "jpg" -> "image/jpeg";

                    case "png" -> "image/png";

                    case "webp" -> "image/webp";

                    default -> throw new InvalidPhotoException(
                            "Desteklenmeyen görüntü içeriği."
                    );
                };

                if (!expectedType.equals(actualType)) {

                    throw new InvalidPhotoException(
                            "Gerçek dosya içeriği uyumsuz."
                    );
                }

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                validateDimensions(width, height);

                BufferedImage image = reader.read(0);

                if (image == null) {

                    throw new InvalidPhotoException(
                            "Görüntü okunamadı."
                    );
                }

                image.flush();

            } finally {

                reader.dispose();
            }

        } catch (InvalidPhotoException exception) {

            throw exception;

        } catch (IOException | RuntimeException exception) {

            throw new InvalidPhotoException(
                    "Bozuk veya geçersiz görüntü dosyası.",
                    exception
            );
        }
    }

    void validateDimensions(int width, int height) {

        if (width <= 0 || height <= 0
                || (long) width * height > MAX_PIXELS) {

            throw new InvalidPhotoException(
                    "Geçersiz veya çok büyük görüntü çözünürlüğü."
            );
        }
    }
}