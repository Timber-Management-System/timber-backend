package lk.timbertrack;

import static org.assertj.core.api.Assertions.assertThat;

import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import java.net.CookieManager;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * File uploads carrying an Idempotency-Key, over real HTTP: the web app sends the key on every POST, and only a real
 * servlet container shows whether the duplicate-submit filter leaves the file readable.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureEmbeddedDatabase(type = AutoConfigureEmbeddedDatabase.DatabaseType.POSTGRES,
        provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
@ActiveProfiles("test")
class UploadIdempotencyHttpTest {

    @LocalServerPort
    int port;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    PasswordEncoder passwords;
    @MockitoBean
    JavaMailSender mailSender;

    private final CookieManager cookies = new CookieManager();
    private final HttpClient http = HttpClient.newBuilder().cookieHandler(cookies).build();

    @Test
    void anUploadWithAKeyIsReadAndReplayed() throws Exception {
        String email = "upload-" + UUID.randomUUID().toString().substring(0, 8) + "@test.local";
        Long id = jdbc.queryForObject("""
                INSERT INTO auth.users (email, full_name, password_hash, status, password_changed)
                VALUES (?, 'Upload tester', ?, 'ACTIVE', now()) RETURNING id
                """, Long.class, email, passwords.encode("Upload-test-1!"));
        jdbc.update("INSERT INTO auth.user_roles (user_id, role_id) SELECT ?, id FROM auth.roles WHERE code = 'FIELD_TEAM'", id);
        send(request("/api/v1/auth/csrf").GET());
        assertThat(send(request("/api/v1/auth/login").header("Content-Type", "application/json").header("X-XSRF-TOKEN", token())
                .POST(HttpRequest.BodyPublishers.ofString("{\"identifier\":\"" + email + "\",\"password\":\"Upload-test-1!\"}")))
                .statusCode()).isEqualTo(200);
        send(request("/api/v1/auth/csrf").GET());

        String key = UUID.randomUUID().toString();
        String csv = "site,lot,species,girth_cm,height_m,latitude,longitude,notes\nNowhere,Lot 1,Teak,150,20,7.0,80.2,x\n";

        // 422 IMPORT_FAILED means the server read the rows of the file.
        HttpResponse<String> first = upload(key, csv, "first-boundary");
        assertThat(first.body()).contains("IMPORT_FAILED");
        HttpResponse<String> retry = upload(key, csv, "another-boundary");
        assertThat(retry.statusCode()).isEqualTo(first.statusCode());
        assertThat(retry.headers().firstValue("Idempotent-Replayed")).contains("true");
        assertThat(upload(key, csv.replace("Nowhere", "Elsewhere"), "third-boundary").body()).contains("IDEMPOTENCY_KEY_REUSED");
    }

    private HttpResponse<String> upload(String key, String csv, String boundary) throws Exception {
        String body = "--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"trees.csv\"\r\n"
                + "Content-Type: text/csv\r\n\r\n" + csv + "\r\n--" + boundary + "--\r\n";
        return send(request("/api/v1/site-tree/trees/import").header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .header("X-XSRF-TOKEN", token()).header("Idempotency-Key", key).POST(HttpRequest.BodyPublishers.ofString(body)));
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String token() {
        return cookies.getCookieStore().getCookies().stream().filter(c -> c.getName().equals("XSRF-TOKEN"))
                .map(HttpCookie::getValue).findFirst().orElseThrow();
    }
}
