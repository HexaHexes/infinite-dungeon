package org.bitwisemadness.infinitedungeon.content;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The catalog client reads the serving's catalog into the game's view. */
class ContentCatalogClientTest {

    @Test
    void fetchesAndParsesTheServingCatalog() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/content/catalog", exchange -> {
            byte[] body = ("{\"version\":\"v9\",\"records\":[{\"id\":\"dungeon-chamber/stone-2\","
                    + "\"kind\":\"dungeon-chamber\",\"version\":\"v9\",\"hash\":\"abc\",\"producer\":\"model\"}]}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            var catalog = ContentCatalogClient.fetch("http://127.0.0.1:" + server.getAddress().getPort());
            assertTrue(catalog.isPresent(), "the catalog must parse");
            assertEquals("v9", catalog.get().version());
            assertTrue(catalog.get().record("dungeon-chamber/stone-2").isPresent());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void anAbsentEndpointYieldsEmpty() {
        assertTrue(ContentCatalogClient.fetch("").isEmpty());
    }

    @Test
    void fetchesAGzippedCatalog() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/content/catalog", exchange -> {
            byte[] raw = "{\"version\":\"v9\",\"records\":[]}".getBytes(StandardCharsets.UTF_8);
            java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream();
            try (java.util.zip.GZIPOutputStream zip = new java.util.zip.GZIPOutputStream(buffer)) {
                zip.write(raw);
            }
            byte[] gz = buffer.toByteArray();
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.getResponseHeaders().set("Content-Encoding", "gzip");
            exchange.sendResponseHeaders(200, gz.length);
            exchange.getResponseBody().write(gz);
            exchange.close();
        });
        server.start();
        try {
            var catalog = ContentCatalogClient.fetch("http://127.0.0.1:" + server.getAddress().getPort());
            assertTrue(catalog.isPresent(), "the gzipped catalog must parse");
            assertEquals("v9", catalog.get().version());
        } finally {
            server.stop(0);
        }
    }
}
