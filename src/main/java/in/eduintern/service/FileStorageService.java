package in.eduintern.service;

import in.eduintern.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final long MAX_BYTES = 10L * 1024L * 1024L;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "pdf", "doc", "docx", "ppt", "pptx", "xls", "xlsx", "csv",
            "txt", "zip", "png", "jpg", "jpeg"
    );

    private final Path rootDir;

    public FileStorageService(@Value("${app.upload.dir:./uploads}") String uploadDir) {
        this.rootDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.rootDir);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize upload directory", ex);
        }
    }

    public record StoredFile(String relativePath, String originalName) {}

    public StoredFile store(MultipartFile file, String subDir) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Uploaded file is empty.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw ApiException.badRequest("File exceeds maximum allowed size of 10 MB.");
        }

        String originalName = StringUtils.cleanPath(
                file.getOriginalFilename() != null ? file.getOriginalFilename() : "file");
        if (originalName.contains("..")) {
            throw ApiException.badRequest("Invalid filename.");
        }

        String ext = getExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw ApiException.badRequest("File type '." + ext + "' is not allowed. Allowed: " + String.join(", ", ALLOWED_EXTENSIONS));
        }

        String safeSubDir = subDir.replaceAll("[^a-zA-Z0-9_-]", "");
        String storedName = UUID.randomUUID() + "." + ext;
        Path targetDir = rootDir.resolve(safeSubDir).normalize();
        if (!targetDir.startsWith(rootDir)) {
            throw ApiException.badRequest("Invalid storage path.");
        }

        try {
            Files.createDirectories(targetDir);
            Path destination = targetDir.resolve(storedName).normalize();
            if (!destination.startsWith(rootDir)) {
                throw ApiException.badRequest("Invalid destination path.");
            }
            Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
            return new StoredFile(safeSubDir + "/" + storedName, originalName);
        } catch (IOException ex) {
            throw ApiException.badRequest("Failed to store uploaded file.");
        }
    }

    public Resource loadAsResource(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw ApiException.notFound("Requested file does not exist.");
        }
        Path resolved = rootDir.resolve(relativePath).normalize();
        if (!resolved.startsWith(rootDir) || !Files.exists(resolved)) {
            throw ApiException.notFound("Requested file could not be found.");
        }
        try {
            return new UrlResource(resolved.toUri());
        } catch (MalformedURLException ex) {
            throw ApiException.notFound("Invalid file path.");
        }
    }

    private String getExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) return "";
        return filename.substring(idx + 1).toLowerCase();
    }
}
