package com.smartfurniture.service;

import com.smartfurniture.config.AppProperties;
import com.smartfurniture.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/** Lưu file tải lên vào folder trên máy. Muốn chuyển sang dịch vụ lưu file khác thì chỉ sửa class này. */
@Service
public class FileStorageService {

    private static final String URL_PREFIX = "/uploads/";
    private static final long MB = 1024 * 1024;
    private static final long MAX_IMAGE_SIZE = 5 * MB;
    private static final long MAX_MODEL_SIZE = 20 * MB;
    private static final long MAX_VIDEO_SIZE = 100 * MB;

    private final Path root;

    public FileStorageService(AppProperties properties) {
        this.root = Path.of(properties.uploadDir()).toAbsolutePath().normalize();
    }

    /** Lưu ảnh JPG, PNG hoặc WebP, trả về đường dẫn để ghi vào CSDL. */
    public String saveImage(MultipartFile file, String folder) {
        checkSize(file, MAX_IMAGE_SIZE, "Ảnh không được quá 5 MB");
        String extension = imageExtension(readHeader(file));
        if (extension == null) {
            throw badFile("Chỉ nhận ảnh JPG, PNG hoặc WebP");
        }
        return save(file, folder, extension);
    }

    /** Lưu mô hình 3D dạng GLB. */
    public String saveModel(MultipartFile file) {
        checkSize(file, MAX_MODEL_SIZE, "Mô hình 3D không được quá 20 MB");
        if (!hasText(readHeader(file), 0, "glTF")) {
            throw badFile("Chỉ nhận mô hình 3D dạng GLB");
        }
        return save(file, "models", "glb");
    }

    /** Lưu video MP4, MOV hoặc WebM. */
    public String saveVideo(MultipartFile file, String folder) {
        checkSize(file, MAX_VIDEO_SIZE, "Video không được quá 100 MB");
        String extension = videoExtension(readHeader(file));
        if (extension == null) {
            throw badFile("Chỉ nhận video MP4, MOV hoặc WebM");
        }
        return save(file, folder, extension);
    }

    public boolean isImage(MultipartFile file) {
        return imageExtension(readHeader(file)) != null;
    }

    /** Kiểm tra đường dẫn có trỏ tới một file đã tải lên hay không. */
    public boolean exists(String url) {
        if (url == null || !url.startsWith(URL_PREFIX)) {
            return false;
        }
        Path path = root.resolve(url.substring(URL_PREFIX.length())).normalize();
        return path.startsWith(root) && Files.isRegularFile(path);
    }

    /** Xóa file, dùng khi lưu dữ liệu đi kèm bị lỗi. */
    public void delete(String url) {
        if (exists(url)) {
            try {
                Files.delete(root.resolve(url.substring(URL_PREFIX.length())));
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
        }
    }

    // Đặt tên ngẫu nhiên để hai file cùng tên không ghi đè nhau và người ngoài không đoán được đường dẫn
    private String save(MultipartFile file, String folder, String extension) {
        String name = UUID.randomUUID() + "." + extension;
        try {
            Path directory = Files.createDirectories(root.resolve(folder));
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, directory.resolve(name));
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return URL_PREFIX + folder + "/" + name;
    }

    private void checkSize(MultipartFile file, long maxSize, String message) {
        if (file.isEmpty()) {
            throw badFile("File trống");
        }
        if (file.getSize() > maxSize) {
            throw badFile(message);
        }
    }

    // Nhận biết loại file bằng các byte đầu, vì tên file và loại do trình duyệt gửi có thể bị sửa
    private byte[] readHeader(MultipartFile file) {
        try (InputStream input = file.getInputStream()) {
            byte[] header = new byte[16];
            input.readNBytes(header, 0, header.length);
            return header;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private String imageExtension(byte[] header) {
        if ((header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if ((header[0] & 0xFF) == 0x89 && hasText(header, 1, "PNG")) {
            return "png";
        }
        if (hasText(header, 0, "RIFF") && hasText(header, 8, "WEBP")) {
            return "webp";
        }
        return null;
    }

    private String videoExtension(byte[] header) {
        if (hasText(header, 4, "ftyp")) {
            return hasText(header, 8, "qt") ? "mov" : "mp4";
        }
        boolean webm = (header[0] & 0xFF) == 0x1A && (header[1] & 0xFF) == 0x45
                && (header[2] & 0xFF) == 0xDF && (header[3] & 0xFF) == 0xA3;
        return webm ? "webm" : null;
    }

    private boolean hasText(byte[] header, int start, String text) {
        return new String(header, start, text.length(), StandardCharsets.ISO_8859_1).equals(text);
    }

    private ApiException badFile(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message);
    }
}
