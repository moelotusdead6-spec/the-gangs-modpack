package com.elysium.goldclaim;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.Semaphore;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class KitsHttpServer {
    private static final Logger LOGGER = LoggerFactory.getLogger("GoldClaim/KitsHttp");
    private static final int MAX_CONNECTIONS = 8;
    private static final int MAX_IPS = 4096;
    private static final int REQUESTS_PER_MINUTE = 60;
    private static final int REQUEST_TIMEOUT_MS = 2000;
    private static final String[] NAMES = {"Weekly Kit 1", "Weekly Kit 2", "Weekly Kit 3", "Monthly Kit"};

    private final String address;
    private final int port;
    private final Executor serverExecutor;
    private final Function<UUID, KitService.KitStatus[]> lookup;
    private final Semaphore connections = new Semaphore(MAX_CONNECTIONS);
    private final Semaphore pendingLookups = new Semaphore(MAX_CONNECTIONS);
    private final Set<Socket> sockets = ConcurrentHashMap.newKeySet();
    private final Map<InetAddress, Rate> rates = new HashMap<>();
    private final ThreadPoolExecutor workers = new ThreadPoolExecutor(0, MAX_CONNECTIONS, 10, TimeUnit.SECONDS,
        new SynchronousQueue<>(), task -> daemon(task, "GoldClaim kits HTTP worker"));
    private volatile boolean stopped;
    private volatile ServerSocket listener;

    private record Rate(long start, int count) {}

    KitsHttpServer(String address, int port, Executor serverExecutor, Function<UUID, KitService.KitStatus[]> lookup) {
        this.address = address;
        this.port = port;
        this.serverExecutor = serverExecutor;
        this.lookup = lookup;
    }

    private static Thread daemon(Runnable task, String name) {
        Thread thread = new Thread(task, name);
        thread.setDaemon(true);
        return thread;
    }

    void start() {
        daemon(this::listen, "GoldClaim kits HTTP listener").start();
    }

    int localPort() {
        ServerSocket socket = this.listener;
        return socket == null ? -1 : socket.getLocalPort();
    }

    private void listen() {
        try (ServerSocket socket = new ServerSocket()) {
            socket.bind(new InetSocketAddress(this.address, this.port), MAX_CONNECTIONS);
            this.listener = socket;
            if (this.stopped) {
                return;
            }
            LOGGER.info("Kits HTTP server listening on {}:{}", this.address, socket.getLocalPort());
            while (!this.stopped) {
                Socket client = socket.accept();
                if (!this.allow(client.getInetAddress()) || !this.connections.tryAcquire()) {
                    client.close();
                    continue;
                }
                this.sockets.add(client);
                try {
                    this.workers.execute(() -> this.handle(client));
                } catch (RejectedExecutionException rejected) {
                    this.sockets.remove(client);
                    this.connections.release();
                    client.close();
                }
            }
        } catch (IOException | RuntimeException failure) {
            if (!this.stopped) {
                LOGGER.error("Kits HTTP server stopped due to an error.", failure);
            }
        } finally {
            this.listener = null;
            this.workers.shutdownNow();
            LOGGER.info("Kits HTTP server stopped.");
        }
    }

    private boolean allow(InetAddress address) {
        long now = System.nanoTime();
        long minute = TimeUnit.MINUTES.toNanos(1);
        Rate rate = this.rates.get(address);
        if (rate == null || now - rate.start() >= minute) {
            if (this.rates.size() >= MAX_IPS && rate == null) {
                this.rates.entrySet().removeIf(entry -> now - entry.getValue().start() >= minute);
                if (this.rates.size() >= MAX_IPS) {
                    return false;
                }
            }
            this.rates.put(address, new Rate(now, 1));
            return true;
        }
        if (rate.count() >= REQUESTS_PER_MINUTE) {
            return false;
        }
        this.rates.put(address, new Rate(rate.start(), rate.count() + 1));
        return true;
    }

    private void handle(Socket client) {
        try (client) {
            String request = readHeaders(client);
            String[] lines = request.split("\r\n");
            String[] first = lines[0].split(" ", -1);
            if (first.length != 3 || !(first[2].equals("HTTP/1.1") || first[2].equals("HTTP/1.0"))) {
                respond(client, 400, "Bad Request", "");
                return;
            }
            if (!first[0].equals("GET")) {
                respond(client, 405, "Method Not Allowed", "");
                return;
            }
            if (!first[1].startsWith("/kits?")) {
                respond(client, 404, "Not Found", "");
                return;
            }
            String query = first[1].substring(6);
            UUID uuid;
            try {
                if (!query.startsWith("uuid=")) {
                    throw new IllegalArgumentException("Missing uuid");
                }
                String value = query.substring(5);
                if (value.matches("[0-9a-fA-F]{32}")) {
                    value = value.substring(0, 8) + "-" + value.substring(8, 12) + "-"
                        + value.substring(12, 16) + "-" + value.substring(16, 20) + "-" + value.substring(20);
                }
                uuid = UUID.fromString(value);
                if (!uuid.toString().equalsIgnoreCase(value)) {
                    throw new IllegalArgumentException("Non-canonical uuid");
                }
            } catch (IllegalArgumentException invalid) {
                respond(client, 400, "Bad Request", "");
                return;
            }
            if (!this.pendingLookups.tryAcquire()) {
                respond(client, 503, "Service Unavailable", "");
                return;
            }
            CompletableFuture<KitService.KitStatus[]> result = new CompletableFuture<>();
            try {
                this.serverExecutor.execute(() -> {
                    try {
                        result.complete(this.lookup.apply(uuid));
                    } catch (RuntimeException failure) {
                        result.completeExceptionally(failure);
                    } finally {
                        this.pendingLookups.release();
                    }
                });
            } catch (RuntimeException failure) {
                this.pendingLookups.release();
                throw failure;
            }
            try {
                KitService.KitStatus[] statuses = result.get(1, TimeUnit.SECONDS);
                if (statuses == null) {
                    respond(client, 404, "Not Found", "");
                } else {
                    respond(client, 200, "OK", json(statuses));
                }
            } catch (TimeoutException failure) {
                respond(client, 503, "Service Unavailable", "");
            } catch (ExecutionException failure) {
                LOGGER.error("Kits HTTP availability lookup failed.", failure.getCause());
                respond(client, 500, "Internal Server Error", "");
            } catch (InterruptedException failure) {
                Thread.currentThread().interrupt();
            }
        } catch (IOException failure) {
            if (!this.stopped && !(failure instanceof SocketException)) {
                LOGGER.warn("Kits HTTP connection failed: {}", failure.toString());
            }
        } catch (RuntimeException failure) {
            LOGGER.error("Kits HTTP request failed.", failure);
        } finally {
            this.sockets.remove(client);
            this.connections.release();
        }
    }

    private static String readHeaders(Socket client) throws IOException {
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(REQUEST_TIMEOUT_MS);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        int match = 0;
        byte[] end = {'\r', '\n', '\r', '\n'};
        while (bytes.size() < 8192) {
            long remaining = deadline - System.nanoTime();
            if (remaining <= 0) {
                throw new IOException("Request header timeout");
            }
            client.setSoTimeout((int)Math.max(1, TimeUnit.NANOSECONDS.toMillis(remaining)));
            int next = client.getInputStream().read();
            if (next < 0) {
                throw new IOException("Incomplete request headers");
            }
            bytes.write(next);
            match = next == end[match] ? match + 1 : next == '\r' ? 1 : 0;
            if (match == end.length) {
                return bytes.toString(StandardCharsets.US_ASCII);
            }
        }
        throw new IOException("Request headers too large");
    }

    private static String json(KitService.KitStatus[] statuses) {
        if (statuses.length != NAMES.length) {
            throw new IllegalArgumentException("Invalid kit availability result");
        }
        StringBuilder json = new StringBuilder("{\"kits\":[");
        for (int i = 0; i < NAMES.length; i++) {
            if (i > 0) {
                json.append(',');
            }
            json.append("{\"name\":\"").append(NAMES[i]).append("\",\"available\":")
                .append(statuses[i].available()).append(",\"remainingSeconds\":").append(statuses[i].remainingSeconds()).append('}');
        }
        return json.append("]}").toString();
    }

    private static void respond(Socket socket, int code, String message, String body) throws IOException {
        byte[] content = body.getBytes(StandardCharsets.UTF_8);
        String headers = "HTTP/1.1 " + code + " " + message + "\r\nContent-Type: application/json\r\n"
            + "Content-Length: " + content.length + "\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n";
        socket.getOutputStream().write(headers.getBytes(StandardCharsets.US_ASCII));
        socket.getOutputStream().write(content);
    }

    void stop() {
        this.stopped = true;
        daemon(() -> {
            ServerSocket socket = this.listener;
            try {
                if (socket != null) {
                    socket.close();
                }
            } catch (IOException failure) {
                LOGGER.error("Could not close kits HTTP listener.", failure);
            } finally {
                for (Socket client : this.sockets) {
                    try {
                        client.close();
                    } catch (IOException failure) {
                        LOGGER.warn("Could not close kits HTTP connection.", failure);
                    }
                }
                this.workers.shutdownNow();
            }
        }, "GoldClaim kits HTTP shutdown").start();
    }
}
