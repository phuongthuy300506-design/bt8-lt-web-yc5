package vn.iotstar.service;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import org.apache.commons.io.FilenameUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import vn.iotstar.config.StorageProperties;

@Service
public class StorageService {
    private final Path rootLocation;

    public StorageService(StorageProperties properties) {
        this.rootLocation = Paths.get(properties.getLocation()).toAbsolutePath().normalize();
    }

    public void init() {
        try {
            Files.createDirectories(rootLocation);
        } catch (Exception e) {
            throw new IllegalStateException("Không thể khởi tạo thư mục lưu trữ file", e);
        }
    }

    public String storeWithUuid(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File tải lên bị rỗng");
        }
        String ext = FilenameUtils.getExtension(file.getOriginalFilename());
        String filename = "p" + UUID.randomUUID() + (ext == null || ext.isBlank() ? "" : "." + ext);
        Path destination = rootLocation.resolve(Paths.get(filename)).normalize().toAbsolutePath();
        if (!destination.getParent().equals(rootLocation)) {
            throw new IllegalArgumentException("Đường dẫn file không hợp lệ");
        }
        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, destination, StandardCopyOption.REPLACE_EXISTING);
            return filename;
        } catch (Exception e) {
            throw new IllegalStateException("Lưu file thất bại", e);
        }
    }

    public void deleteQuietly(String filename) {
        if (filename == null || filename.isBlank()) {
            return;
        }
        try {
            Path target = rootLocation.resolve(Paths.get(filename)).normalize().toAbsolutePath();
            if (target.getParent().equals(rootLocation)) {
                Files.deleteIfExists(target);
            }
        } catch (Exception ignored) {
            // Bỏ qua nếu file cũ không còn tồn tại
        }
    }
}
