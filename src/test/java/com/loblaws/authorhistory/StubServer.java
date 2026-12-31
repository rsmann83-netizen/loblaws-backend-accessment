package com.loblaws.authorhistory;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** In-process HTTP server on a random port that returns a fixed response and records request URIs. */
final class StubServer implements AutoCloseable {

    private final HttpServer server;
    private final List<URI> requests = new ArrayList<>();
    private volatile int status = 200;
    private volatile String body = "";

    StubServer() {
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        server.createContext("/", exchange -> {
            synchronized (requests) {
                requests.add(exchange.getRequestURI());
            }
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();
    }

    StubServer respond(int status, String body) {
        this.status = status;
        this.body = body;
        return this;
    }

    URI baseUri() {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/api/");
    }

    URI lastRequest() {
        synchronized (requests) {
            return requests.getLast();
        }
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
