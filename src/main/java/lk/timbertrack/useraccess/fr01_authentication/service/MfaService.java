package lk.timbertrack.useraccess.fr01_authentication.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import dev.samstevens.totp.code.CodeVerifier;
import dev.samstevens.totp.code.DefaultCodeGenerator;
import dev.samstevens.totp.code.DefaultCodeVerifier;
import dev.samstevens.totp.code.HashingAlgorithm;
import dev.samstevens.totp.exceptions.QrGenerationException;
import dev.samstevens.totp.qr.QrData;
import dev.samstevens.totp.qr.ZxingPngQrGenerator;
import dev.samstevens.totp.secret.DefaultSecretGenerator;
import dev.samstevens.totp.time.SystemTimeProvider;
import dev.samstevens.totp.util.Utils;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import lk.timbertrack.core.config.AppProperties;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.useraccess.fr01_authentication.domain.TrustedDevice;
import lk.timbertrack.useraccess.fr01_authentication.domain.UserAccount;
import lk.timbertrack.useraccess.fr01_authentication.domain.UserMfa;
import lk.timbertrack.useraccess.fr01_authentication.repository.TrustedDeviceRepository;
import lk.timbertrack.useraccess.fr01_authentication.repository.UserMfaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

/**
 * FR-01.4 / FR-01.5 authenticator (TOTP) codes, single-use backup codes and trusted devices.
 * The TOTP secret is stored AES-GCM encrypted in auth.user_mfa.secret_enc; backup codes and device tokens are stored
 * only as SHA-256 hashes. The key comes from TT_MFA_ENCRYPTION_KEY (base64, 32 bytes). Without it, production switches
 * MFA off (enrolment answers 500) instead of failing to start; dev and test use a fixed development key.
 */
@Service
public class MfaService {

    public static final String TRUSTED_DEVICE_COOKIE = "tms_trusted_device";
    static final Duration TRUST_TIME = Duration.ofDays(30);
    static final int BACKUP_CODES = 10;
    private static final String ISSUER = "TimberTrack";
    private static final String BACKUP_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final String DEV_KEY_SEED = "timbertrack-dev-only-mfa-key";
    private static final int GCM_IV_BYTES = 12;
    private static final int GCM_TAG_BITS = 128;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Logger log = LoggerFactory.getLogger(MfaService.class);

    private final UserMfaRepository mfaRows;
    private final TrustedDeviceRepository devices;
    private final AppProperties props;
    private final SecretKeySpec key;
    private final CodeVerifier verifier;

    public MfaService(UserMfaRepository mfaRows, TrustedDeviceRepository devices, AppProperties props, Environment env,
            @Value("${timbertrack.auth.mfa-encryption-key:}") String encodedKey) {
        this.mfaRows = mfaRows;
        this.devices = devices;
        this.props = props;
        byte[] bytes = keyBytes(encodedKey, env);
        this.key = bytes == null ? null : new SecretKeySpec(bytes, "AES");
        DefaultCodeVerifier codeVerifier = new DefaultCodeVerifier(new DefaultCodeGenerator(), new SystemTimeProvider());
        codeVerifier.setAllowedTimePeriodDiscrepancy(1);
        this.verifier = codeVerifier;
    }

    /** What the user needs to add the account to an authenticator app. Shown once. */
    public record Enrolment(String secret, String otpauthUri, String qrCodeDataUri, List<String> backupCodes) {
    }

    /** True when the user finished enrolment (a code was confirmed) and MFA is on. */
    public boolean isEnrolled(Long userId) {
        return mfaRows.findByUserId(userId).map(m -> Boolean.TRUE.equals(m.getEnabled()) && m.getEnrolledAt() != null).orElse(false);
    }

    /** True while an enrolment was started but no code has been confirmed yet. */
    public boolean hasPendingEnrolment(Long userId) {
        return mfaRows.findByUserId(userId).map(m -> m.getEnrolledAt() == null && m.getSecretEnc() != null).orElse(false);
    }

    /** Starts (or restarts) enrolment: a new secret and new backup codes. MFA is on only after {@link #confirmEnrolment}. */
    public Enrolment startEnrolment(UserAccount user) {
        UserMfa row = mfaRows.findByUserId(user.getId()).orElseGet(UserMfa::new);
        if (Boolean.TRUE.equals(row.getEnabled()) && row.getEnrolledAt() != null) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "The authenticator app is already set up for this account");
        }
        String secret = new DefaultSecretGenerator().generate();
        List<String> codes = newBackupCodes();
        row.setUserId(user.getId());
        row.setSecretEnc(encrypt(secret));
        row.setEnabled(Boolean.FALSE);
        row.setEnrolledAt(null);
        row.setRecoveryHashes(hashes(codes));
        mfaRows.saveAndFlush(row);

        QrData data = new QrData.Builder().label(user.getEmail()).secret(secret).issuer(ISSUER)
                .algorithm(HashingAlgorithm.SHA1).digits(6).period(30).build();
        String qr = null;
        try {
            ZxingPngQrGenerator generator = new ZxingPngQrGenerator();
            qr = Utils.getDataUriForImage(generator.generate(data), generator.getImageMimeType());
        } catch (QrGenerationException ex) {
            log.warn("Could not draw the MFA QR code; the user can type the secret instead", ex);
        }
        return new Enrolment(secret, data.getUri(), qr, codes);
    }

    /** Confirms enrolment with the first code from the app. */
    public void confirmEnrolment(Long userId, String code) {
        UserMfa row = mfaRows.findByUserId(userId)
                .orElseThrow(() -> new ApiException(PlatformErrorCode.INVALID_STATUS, "Start the authenticator set-up first"));
        if (!verifyTotp(row, code)) {
            throw new ApiException(AuthErrorCode.INVALID_CODE, "The code is not correct. Check the time on your phone and try again.");
        }
        row.setEnabled(Boolean.TRUE);
        row.setEnrolledAt(Instant.now());
        mfaRows.saveAndFlush(row);
    }

    /** Checks an authenticator code, or a backup code (which is then used up). */
    public boolean verify(Long userId, String code, boolean backupCode) {
        UserMfa row = mfaRows.findByUserId(userId).orElse(null);
        if (row == null || !Boolean.TRUE.equals(row.getEnabled()) || row.getEnrolledAt() == null || code == null) {
            return false;
        }
        if (!backupCode) {
            return verifyTotp(row, code);
        }
        String wanted = sha256(normaliseBackupCode(code));
        JsonNode stored = row.getRecoveryHashes();
        if (stored == null || !stored.isArray()) {
            return false;
        }
        ArrayNode left = JsonNodeFactory.instance.arrayNode();
        boolean found = false;
        for (JsonNode hash : stored) {
            if (!found && MessageDigest.isEqual(hash.asText().getBytes(StandardCharsets.US_ASCII), wanted.getBytes(StandardCharsets.US_ASCII))) {
                found = true;
            } else {
                left.add(hash.asText());
            }
        }
        if (found) {
            row.setRecoveryHashes(left);
            mfaRows.saveAndFlush(row);
        }
        return found;
    }

    /** FR-01.5: true when this browser carries a valid "trust this device" cookie for the user. */
    public boolean isTrustedDevice(Long userId, HttpServletRequest request) {
        String token = cookie(request, TRUSTED_DEVICE_COOKIE);
        if (token == null) {
            return false;
        }
        return devices.findFirstByUserIdAndDeviceHashAndRevokedFalse(userId, sha256(token))
                .map(d -> d.getExpiresAt() != null && d.getExpiresAt().isAfter(Instant.now()))
                .orElse(false);
    }

    /** FR-01.5: remembers this browser for 30 days (httpOnly cookie, only the hash is stored). */
    public void trustDevice(Long userId, HttpServletRequest request, HttpServletResponse response) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        TrustedDevice device = new TrustedDevice();
        device.setUserId(userId);
        device.setDeviceHash(sha256(token));
        String agent = request.getHeader("User-Agent");
        device.setLabel(agent == null ? null : agent.substring(0, Math.min(agent.length(), 200)));
        device.setExpiresAt(Instant.now().plus(TRUST_TIME));
        devices.save(device);
        ResponseCookie cookie = ResponseCookie.from(TRUSTED_DEVICE_COOKIE, token)
                .httpOnly(true)
                .secure(props.security().cookieSecure())
                .sameSite(props.security().cookieSameSite())
                .path("/api/v1/auth")
                .maxAge(TRUST_TIME)
                .build();
        response.addHeader("Set-Cookie", cookie.toString());
    }

    private boolean verifyTotp(UserMfa row, String code) {
        if (row.getSecretEnc() == null || code == null) {
            return false;
        }
        String digits = code.replaceAll("\\s", "");
        return digits.matches("\\d{6}") && verifier.isValidCode(decrypt(row.getSecretEnc()), digits);
    }

    private static List<String> newBackupCodes() {
        List<String> codes = new ArrayList<>();
        for (int i = 0; i < BACKUP_CODES; i++) {
            StringBuilder sb = new StringBuilder();
            for (int c = 0; c < 10; c++) {
                if (c == 5) {
                    sb.append('-');
                }
                sb.append(BACKUP_ALPHABET.charAt(RANDOM.nextInt(BACKUP_ALPHABET.length())));
            }
            codes.add(sb.toString());
        }
        return codes;
    }

    private static ArrayNode hashes(List<String> codes) {
        ArrayNode out = JsonNodeFactory.instance.arrayNode();
        codes.forEach(c -> out.add(sha256(normaliseBackupCode(c))));
        return out;
    }

    static String normaliseBackupCode(String code) {
        return code.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }

    static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    static String cookie(HttpServletRequest request, String name) {
        if (request.getCookies() == null) {
            return null;
        }
        for (Cookie c : request.getCookies()) {
            if (name.equals(c.getName()) && c.getValue() != null && !c.getValue().isBlank()) {
                return c.getValue();
            }
        }
        return null;
    }

    private SecretKeySpec requireKey() {
        if (key == null) {
            throw new ApiException(PlatformErrorCode.INTERNAL_ERROR, "Authenticator codes are not set up on this server. Ask an admin.");
        }
        return key;
    }

    private byte[] encrypt(String secret) {
        SecretKeySpec aes = requireKey();
        try {
            byte[] iv = new byte[GCM_IV_BYTES];
            RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, aes, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(secret.getBytes(StandardCharsets.UTF_8));
            return ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Cannot encrypt the MFA secret", ex);
        }
    }

    private String decrypt(byte[] stored) {
        SecretKeySpec aes = requireKey();
        try {
            ByteBuffer buffer = ByteBuffer.wrap(stored);
            byte[] iv = new byte[GCM_IV_BYTES];
            buffer.get(iv);
            byte[] encrypted = new byte[buffer.remaining()];
            buffer.get(encrypted);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, aes, new GCMParameterSpec(GCM_TAG_BITS, iv));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Cannot decrypt the MFA secret: was TT_MFA_ENCRYPTION_KEY changed?", ex);
        }
    }

    private static byte[] keyBytes(String encodedKey, Environment env) {
        if (encodedKey != null && !encodedKey.isBlank()) {
            byte[] bytes = Base64.getDecoder().decode(encodedKey.trim());
            if (bytes.length != 32) {
                throw new IllegalStateException("TT_MFA_ENCRYPTION_KEY must be 32 bytes, base64 encoded (openssl rand -base64 32)");
            }
            return bytes;
        }
        if (env.acceptsProfiles(Profiles.of("prod"))) {
            log.error("TT_MFA_ENCRYPTION_KEY is not set: authenticator (MFA) set-up and sign-in codes are switched off");
            return null;
        }
        log.warn("TT_MFA_ENCRYPTION_KEY is not set: using the development key. Never do this in production.");
        try {
            return MessageDigest.getInstance("SHA-256").digest(DEV_KEY_SEED.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
