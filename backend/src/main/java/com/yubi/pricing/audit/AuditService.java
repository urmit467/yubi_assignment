package com.yubi.pricing.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;

/**
 * Deterministic input hashing: canonical JSON (map entries sorted by key) ->
 * SHA-256 -> hex. Every pricing response carries this input hash so the same
 * inputs are bit-replayable.
 */
public final class AuditService {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    static {
        MAPPER.findAndRegisterModules(); // JSR-310 date/time
        MAPPER.configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
        MAPPER.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
    }

    private AuditService() {
    }

    public static String inputHash(Map<String, ?> inputs) throws Exception {
        return hash(MAPPER.writeValueAsString(inputs));
    }

    public static String snapshotHash(List<?> samples) throws Exception {
        return hash(MAPPER.writeValueAsString(samples));
    }

    private static String hash(String json) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(json.getBytes(StandardCharsets.UTF_8));
        return hex(digest);
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
