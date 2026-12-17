package lk.timbertrack.felling.fr19_offline_capture.service;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Base64;
import java.util.Map;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import org.springframework.web.multipart.MultipartFile;

/** A photo sent inside the JSON body as a data URL (data:image/jpeg;base64,...), handed to the file store as an upload. */
final class DataUrlFile implements MultipartFile {

    private final String name;
    private final String contentType;
    private final byte[] bytes;

    private DataUrlFile(String name, String contentType, byte[] bytes) {
        this.name = name;
        this.contentType = contentType;
        this.bytes = bytes;
    }

    /** 400 when the text is not a base64 data URL. */
    static DataUrlFile parse(String dataUrl, String baseName) {
        int comma = dataUrl.indexOf(',');
        String header = comma < 0 ? "" : dataUrl.substring(0, comma);
        if (!header.startsWith("data:") || !header.endsWith(";base64")) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "photo must be a base64 data URL", Map.of("field", "photo"));
        }
        String type = header.substring(5, header.length() - ";base64".length());
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(dataUrl.substring(comma + 1));
        } catch (IllegalArgumentException e) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "photo is not valid base64", Map.of("field", "photo"));
        }
        String extension = switch (type) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> ".jpg";
        };
        return new DataUrlFile(baseName + extension, type, bytes);
    }

    @Override
    public String getName() {
        return "file";
    }

    @Override
    public String getOriginalFilename() {
        return name;
    }

    @Override
    public String getContentType() {
        return contentType;
    }

    @Override
    public boolean isEmpty() {
        return bytes.length == 0;
    }

    @Override
    public long getSize() {
        return bytes.length;
    }

    @Override
    public byte[] getBytes() {
        return bytes.clone();
    }

    @Override
    public InputStream getInputStream() {
        return new ByteArrayInputStream(bytes);
    }

    @Override
    public void transferTo(File dest) throws IOException {
        Files.write(dest.toPath(), bytes);
    }
}
