package com.mdsbespoke.tailor.media;

import com.mdsbespoke.tailor.config.AppProperties;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.json.JsonParserFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * The only class that talks to Cloudinary, where the shop's photos are kept. It uses Cloudinary's HTTPS
 * upload API directly with the account's name, key and secret from the environment (CLOUDINARY_CLOUD_NAME,
 * CLOUDINARY_API_KEY, CLOUDINARY_API_SECRET). The secret only ever signs requests: it is never logged
 * and never sent to the browser. With none of them set, photos are kept in the uploads folder instead.
 */
@Component
public class CloudinaryClient {

    private static final Logger log = LoggerFactory.getLogger(CloudinaryClient.class);
    /** Lets Cloudinary send each browser the lightest format and quality it can show well. */
    private static final String FULL = "f_auto,q_auto";
    private static final String THUMB = "c_limit,w_480,h_480,f_auto,q_auto";

    /** Where one photo is kept: its Cloudinary name and the version Cloudinary gave this upload. */
    public record Stored(String publicId, long version) {
    }

    private final String cloudName;
    private final String apiKey;
    private final String apiSecret;
    private final String folder;
    private final RestClient http;

    public CloudinaryClient(AppProperties properties) {
        AppProperties.Cloudinary c = properties.cloudinary();
        this.cloudName = c == null ? null : trim(c.cloudName());
        this.apiKey = c == null ? null : trim(c.apiKey());
        this.apiSecret = c == null ? null : trim(c.apiSecret());
        String f = c == null ? null : trim(c.folder());
        this.folder = StringUtils.hasText(f) ? f.replaceAll("^/+|/+$", "") : "mds-bespoke";
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(60));
        this.http = RestClient.builder().baseUrl("https://api.cloudinary.com").requestFactory(factory).build();
    }

    /** The Cloudinary folder this server keeps its photos in: one for testing, another for the live site. */
    public String folder() {
        return folder;
    }

    /** False until all three Cloudinary values are set. */
    public boolean configured() {
        return StringUtils.hasText(cloudName) && StringUtils.hasText(apiKey) && StringUtils.hasText(apiSecret);
    }

    /** Sends one JPEG to Cloudinary under the shop's folder. {@code name} is the photo's own id, never a user's file name. */
    public Stored upload(String name, byte[] jpeg) {
        // "folder" puts the photo in that folder of the Media Library and in front of its name, on old
        // (fixed folders) and new (dynamic folders) Cloudinary accounts alike.
        Map<String, String> signed = new TreeMap<>();
        signed.put("folder", folder);
        signed.put("overwrite", "true");
        signed.put("public_id", name);
        signed.put("timestamp", Long.toString(Instant.now().getEpochSecond()));

        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        signed.forEach(form::add);
        form.add("api_key", apiKey);
        form.add("signature", sign(signed, apiSecret));
        form.add("file", new ByteArrayResource(jpeg) {
            @Override
            public String getFilename() {
                return name + ".jpg";
            }
        });
        Map<String, Object> reply = post("upload", form, MediaType.MULTIPART_FORM_DATA);
        // Cloudinary says what it called the photo; that name, not a guess, is what gets stored.
        if (!(reply.get("version") instanceof Number n) || !(reply.get("public_id") instanceof String publicId)
                || !publicId.matches("[A-Za-z0-9_./-]{1,200}")) {
            throw new MediaStoreException("Cloudinary's reply was not understood.", null);
        }
        return new Stored(publicId, n.longValue());
    }

    /** Removes a photo from Cloudinary. A photo that is already gone is not an error. */
    public void destroy(String publicId) {
        Map<String, String> signed = new TreeMap<>();
        signed.put("invalidate", "true");
        signed.put("public_id", publicId);
        signed.put("timestamp", Long.toString(Instant.now().getEpochSecond()));
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        signed.forEach(form::add);
        form.add("api_key", apiKey);
        form.add("signature", sign(signed, apiSecret));
        post("destroy", form, MediaType.APPLICATION_FORM_URLENCODED);
    }

    /** The public address of a stored photo, full size or the small version for lists. */
    public String url(Stored stored, boolean thumb) {
        return "https://res.cloudinary.com/" + cloudName + "/image/upload/" + (thumb ? THUMB : FULL)
                + "/v" + stored.version() + "/" + stored.publicId() + ".jpg";
    }

    /**
     * Cloudinary's request signature: the signed values in alphabetical order as name=value joined by "&",
     * followed by the secret, hashed with SHA-1.
     */
    static String sign(Map<String, String> values, String secret) {
        String joined = new TreeMap<>(values).entrySet().stream()
                .map(e -> e.getKey() + "=" + e.getValue()).collect(Collectors.joining("&"));
        try {
            byte[] hash = MessageDigest.getInstance("SHA-1").digest((joined + secret).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private Map<String, Object> post(String action, MultiValueMap<String, Object> form, MediaType type) {
        if (!configured()) {
            throw new MediaStoreException("Cloudinary is not set up.", null);
        }
        try {
            String body = http.post().uri("/v1_1/{cloud}/image/{action}", cloudName, action)
                    .contentType(type).body(form).retrieve().body(String.class);
            if (!StringUtils.hasText(body)) {
                throw new MediaStoreException("Cloudinary sent an empty reply.", null);
            }
            return JsonParserFactory.getJsonParser().parseMap(body);
        } catch (RestClientResponseException e) {
            // Cloudinary's own explanation goes to the server log for staff; the secret is never part of it.
            log.error("Cloudinary refused to {} a photo: HTTP {} {}", action, e.getStatusCode().value(), e.getResponseBodyAsString());
            throw new MediaStoreException("Cloudinary refused the photo.", e);
        } catch (RestClientException e) {
            log.error("Could not reach Cloudinary to {} a photo: {}", action, e.getMessage());
            throw new MediaStoreException("Cloudinary could not be reached.", e);
        }
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
