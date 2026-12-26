package com.bulteslim.storage;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

@Service
public class FileStorageService {

    private static final Pattern FILE_NAME_PATTERN =
            Pattern.compile(
                    "^[0-9a-f]{8}-[0-9a-f]{4}-"
                            + "[0-9a-f]{4}-[0-9a-f]{4}-"
                            + "[0-9a-f]{12}\\.(jpg|png|webp)$"
            );

    private final Path root;

    public FileStorageService(
            FileStorageProperties properties
    ) {

        this.root = properties.getRoot()
                .toAbsolutePath()
                .normalize();
    }

    public StoredPhoto store(
            Long itemId,
            ValidatedPhoto photo
    ) {

        validateItemId(itemId);
        validatePhoto(photo);

        String fileName = UUID.randomUUID()
                + "." + photo.extension();

        String relativePath = "items/"
                + itemId + "/" + fileName;

        Path directory = prepareDirectory(itemId);

        Path target = directory.resolve(fileName)
                .normalize();

        validateTarget(directory, target);

        writeFile(target, photo.content());

        return new StoredPhoto(
                fileName,
                relativePath,
                photo.contentType(),
                photo.size()
        );
    }

    public byte[] read(
            Long itemId,
            String fileName
    ) {

        Path target = resolveExistingPath(
                itemId,
                fileName
        );

        if (!Files.isRegularFile(
                target,
                LinkOption.NOFOLLOW_LINKS
        )) {
            throw new FileStorageException(
                    "Fotoğraf dosyası bulunamadı."
            );
        }

        try (var input = Files.newInputStream(
                target,
                LinkOption.NOFOLLOW_LINKS
        )) {

            byte[] content = input.readNBytes(
                    (int) FileValidationService.MAX_FILE_SIZE + 1
            );

            if (content.length == 0
                    || content.length
                    > FileValidationService.MAX_FILE_SIZE) {

                throw new FileStorageException(
                        "Depolanan dosya boyutu geçersiz."
                );
            }

            return content;

        } catch (IOException exception) {

            throw new FileStorageException(
                    "Fotoğraf okunamadı.",
                    exception
            );
        }
    }

    public boolean delete(
            Long itemId,
            String fileName
    ) {

        Path target = resolveExistingPath(
                itemId,
                fileName
        );

        if (Files.isSymbolicLink(target)) {

            throw new FileStorageException(
                    "Sembolik bağlantı kullanılamaz."
            );
        }

        if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)
                && !Files.isRegularFile(
                        target,
                        LinkOption.NOFOLLOW_LINKS
                )) {

            throw new FileStorageException(
                    "Geçersiz dosya türü."
            );
        }

        try {

            return Files.deleteIfExists(target);

        } catch (IOException exception) {

            throw new FileStorageException(
                    "Fotoğraf silinemedi.",
                    exception
            );
        }
    }

    private void validateItemId(Long itemId) {

        if (itemId == null || itemId <= 0) {

            throw new FileStorageException(
                    "Geçersiz ilan kimliği."
            );
        }
    }

    private void validatePhoto(ValidatedPhoto photo) {

        if (photo == null) {

            throw new FileStorageException(
                    "Fotoğraf bilgisi zorunludur."
            );
        }

        if (photo.size() <= 0
                || photo.size()
                > FileValidationService.MAX_FILE_SIZE) {

            throw new FileStorageException(
                    "Geçersiz dosya boyutu."
            );
        }

        if (photo.extension() == null) {

            throw new FileStorageException(
                    "Dosya uzantısı zorunludur."
            );
        }

        boolean valid = switch (photo.extension()) {

            case "jpg" ->
                    "image/jpeg".equals(photo.contentType());

            case "png" ->
                    "image/png".equals(photo.contentType());

            case "webp" ->
                    "image/webp".equals(photo.contentType());

            default -> false;
        };

        if (!valid) {

            throw new FileStorageException(
                    "Geçersiz dosya formatı."
            );
        }
    }

    private void validateFileName(String fileName) {

        if (fileName == null
                || !FILE_NAME_PATTERN.matcher(fileName)
                        .matches()) {

            throw new FileStorageException(
                    "Geçersiz dosya adı."
            );
        }
    }

    private Path prepareDirectory(Long itemId) {

        try {

            Files.createDirectories(root);

            verifyDirectory(root);

            Path itemsDirectory = root.resolve("items");

            createSafeDirectory(itemsDirectory);

            Path itemDirectory = itemsDirectory.resolve(
                    itemId.toString()
            );

            createSafeDirectory(itemDirectory);

            return itemDirectory;

        } catch (IOException exception) {

            throw new FileStorageException(
                    "Fotoğraf dizini oluşturulamadı.",
                    exception
            );
        }
    }

    private void createSafeDirectory(Path directory)
            throws IOException {

        try {

            Files.createDirectory(directory);

        } catch (FileAlreadyExistsException exception) {

            verifyDirectory(directory);
        }
    }

    private void verifyDirectory(Path directory) {

        if (Files.isSymbolicLink(directory)
                || !Files.isDirectory(
                        directory,
                        LinkOption.NOFOLLOW_LINKS
                )) {

            throw new FileStorageException(
                    "Geçersiz depolama dizini."
            );
        }
    }

    private Path resolveExistingPath(
            Long itemId,
            String fileName
    ) {

        validateItemId(itemId);
        validateFileName(fileName);

        Path itemsDirectory = root.resolve("items");

        Path itemDirectory = itemsDirectory.resolve(
                itemId.toString()
        );

        rejectSymbolicLink(root);
        rejectSymbolicLink(itemsDirectory);
        rejectSymbolicLink(itemDirectory);

        Path target = itemDirectory.resolve(fileName)
                .normalize();

        validateTarget(itemDirectory, target);

        return target;
    }

    private void rejectSymbolicLink(Path path) {

        if (Files.isSymbolicLink(path)) {

            throw new FileStorageException(
                    "Sembolik bağlantı kullanılamaz."
            );
        }
    }

    private void validateTarget(
            Path directory,
            Path target
    ) {

        if (!target.startsWith(root)
                || !directory.equals(target.getParent())) {

            throw new FileStorageException(
                    "Geçersiz depolama yolu."
            );
        }
    }

    private void writeFile(
            Path target,
            byte[] content
    ) {

        boolean created = false;

        try (OutputStream output = Files.newOutputStream(
                target,
                StandardOpenOption.CREATE_NEW,
                StandardOpenOption.WRITE,
                LinkOption.NOFOLLOW_LINKS
        )) {

            created = true;

            output.write(content);

        } catch (IOException exception) {

            if (created) {

                try {

                    Files.deleteIfExists(target);

                } catch (IOException cleanupException) {

                    exception.addSuppressed(cleanupException);
                }
            }

            throw new FileStorageException(
                    "Fotoğraf kaydedilemedi.",
                    exception
            );
        }
    }
}