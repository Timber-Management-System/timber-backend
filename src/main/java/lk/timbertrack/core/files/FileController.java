package lk.timbertrack.core.files;

import lk.timbertrack.core.web.ApiPaths;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.IOException;
import java.nio.file.Path;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Upload a file, then store its id in your record's file_id column (FR-04, FR-09, FR-21, FR-28, FR-43 ...). */
@RestController
@RequestMapping(ApiPaths.V1 + "/files")
@Tag(name = "Files")
public class FileController {

    private final FileStorageService files;

    public FileController(FileStorageService files) {
        this.files = files;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Upload a PDF or image (max 5 MB by default)")
    public StoredFileResponse upload(@RequestParam("file") MultipartFile file) throws IOException {
        return files.store(file);
    }

    @GetMapping("/{id}")
    @Operation(summary = "File metadata")
    public StoredFileResponse get(@PathVariable Long id) {
        return files.get(id);
    }

    @GetMapping("/{id}/content")
    @Operation(summary = "Download the file")
    public ResponseEntity<Resource> content(@PathVariable Long id) {
        StoredFileResponse meta = files.get(id);
        Path path = files.path(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(meta.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(meta.originalName()).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(new FileSystemResource(path));
    }
}
