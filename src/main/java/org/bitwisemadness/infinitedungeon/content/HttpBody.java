package org.bitwisemadness.infinitedungeon.content;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;

/**
 * Decodes a response body, decompressing it when the serving sent
 * {@code Content-Encoding: gzip}. The game's clients ask for gzip and share
 * this, so the wire carries the compressed layouts and catalogs instead of the
 * raw JSON, and a plain response decodes unchanged.
 */
public final class HttpBody {

    private HttpBody() {
    }

    /** The body as UTF-8 text, gunzipped when the headers say so. */
    public static String decode(HttpResponse<byte[]> response) throws IOException {
        byte[] bytes = response.body();
        if ("gzip".equalsIgnoreCase(response.headers().firstValue("Content-Encoding").orElse(""))) {
            try (GZIPInputStream zip = new GZIPInputStream(new ByteArrayInputStream(bytes))) {
                bytes = zip.readAllBytes();
            }
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
