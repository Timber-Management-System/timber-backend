package lk.timbertrack.reporting.fr55_export_scheduled.api.dto;

import java.time.Instant;

/** The link, shown once: only the SHA-256 of the token is stored. path is the API path that downloads the file. */
public record ShareLinkView(String id, String token, String path, Instant expiresAt) {
}
