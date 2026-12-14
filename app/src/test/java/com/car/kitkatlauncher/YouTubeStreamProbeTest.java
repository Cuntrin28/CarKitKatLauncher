package com.car.kitkatlauncher;

import org.junit.Assert;
import org.junit.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import okhttp3.OkHttpClient;

public class YouTubeStreamProbeTest {

    private interface RangeResponder {
        void handle(String path, String rangeHeader, OutputStream out) throws Exception;
    }

    private static void writeHttpResponse(OutputStream out, int code, String status, String extraHeaders, byte[] body) throws Exception {
        String hdr = "HTTP/1.1 " + code + " " + status + "\r\n"
                + "Content-Length: " + body.length + "\r\n"
                + "Connection: close\r\n"
                + (extraHeaders != null ? extraHeaders : "")
                + "\r\n";
        out.write(hdr.getBytes(StandardCharsets.US_ASCII));
        out.write(body);
        out.flush();
    }

    private String withLocalHttpServer(final int expectedRequests, final RangeResponder responder, CheckedTask task) throws Exception {
        try (ServerSocket server = new ServerSocket(0, 8, InetAddress.getByName("127.0.0.1"))) {
            Thread t = new Thread(() -> {
                for (int i = 0; i < expectedRequests; i++) {
                    try (Socket sock = server.accept()) {
                        BufferedReader br = new BufferedReader(new InputStreamReader(sock.getInputStream(), StandardCharsets.US_ASCII));
                        String reqLine = br.readLine();
                        String path = "/";
                        if (reqLine != null) {
                            String[] parts = reqLine.split(" ");
                            if (parts.length >= 2) path = parts[1];
                        }
                        String rangeHdr = "";
                        String line;
                        while ((line = br.readLine()) != null && !line.isEmpty()) {
                            if (line.toLowerCase(Locale.US).startsWith("range:")) {
                                rangeHdr = line.substring(6).trim().toLowerCase(Locale.US);
                            }
                        }
                        responder.handle(path, rangeHdr, sock.getOutputStream());
                    } catch (Exception ignored) {
                    }
                }
            });
            t.start();
            String baseUrl = "http://127.0.0.1:" + server.getLocalPort();
            task.run(baseUrl);
            t.join(3000L);
            return baseUrl;
        }
    }

    private interface CheckedTask {
        void run(String baseUrl) throws Exception;
    }

    @Test
    public void testRejectsShort403AndOpenRange403Streams() throws Exception {
        final OkHttpClient http = new OkHttpClient();

        // Case 1: Short clip (<262KB) allowing tiny bytes=0-1, blocking ExoPlayer bytes=0- with 403
        withLocalHttpServer(1, (path, rng, out) -> {
            if ("bytes=0-1".equals(rng)) {
                writeHttpResponse(out, 206, "Partial Content", "Content-Range: bytes 0-1/120000\r\n", new byte[]{1, 2});
            } else if ("bytes=0-".equals(rng)) {
                writeHttpResponse(out, 403, "Forbidden", "", new byte[0]);
            } else {
                writeHttpResponse(out, 416, "Range Not Satisfiable", "", new byte[0]);
            }
        }, baseUrl -> Assert.assertFalse("Short 403 open-range stream must be rejected",
                YouTubeResolver.probeStreamUrl(http, baseUrl + "/short403")));

        // Case 2: ANDROID_VR style stream allowing bytes=1048576-1048577, blocking bytes=0- with 403
        withLocalHttpServer(1, (path, rng, out) -> {
            if (rng.startsWith("bytes=1048576")) {
                writeHttpResponse(out, 206, "Partial Content", "Content-Range: bytes 1048576-1048577/5000000\r\n", new byte[]{1, 2});
            } else {
                writeHttpResponse(out, 403, "Forbidden", "", new byte[0]);
            }
        }, baseUrl -> Assert.assertFalse("Stream with 403 at bytes=0- must be rejected",
                YouTubeResolver.probeStreamUrl(http, baseUrl + "/vr403")));

        // Case 3: Stream allowing bytes=0- yet blocking mid-stream 1MB with 403
        withLocalHttpServer(2, (path, rng, out) -> {
            if ("bytes=0-".equals(rng)) {
                writeHttpResponse(out, 206, "Partial Content", "Content-Range: bytes 0-99/5000000\r\n", new byte[]{1, 2, 3, 4});
            } else {
                writeHttpResponse(out, 403, "Forbidden", "", new byte[0]);
            }
        }, baseUrl -> Assert.assertFalse("Stream with mid-file 403 must be rejected",
                YouTubeResolver.probeStreamUrl(http, baseUrl + "/mid403")));
    }

    @Test
    public void testAcceptsHealthyFullAndPlaylistStreams() throws Exception {
        final OkHttpClient http = new OkHttpClient();

        // Healthy VISIONOS AAC stream: 206 on bytes=0- AND 206 on bytes=1048576-1048577
        withLocalHttpServer(2, (path, rng, out) -> {
            if ("bytes=0-".equals(rng)) {
                writeHttpResponse(out, 206, "Partial Content", "Content-Range: bytes 0-63/3000000\r\n", new byte[]{1, 2, 3, 4});
            } else if (rng.startsWith("bytes=1048576")) {
                writeHttpResponse(out, 206, "Partial Content", "Content-Range: bytes 1048576-1048577/3000000\r\n", new byte[]{5, 6});
            } else {
                writeHttpResponse(out, 400, "Bad Request", "", new byte[0]);
            }
        }, baseUrl -> Assert.assertTrue("Healthy stream must pass probe",
                YouTubeResolver.probeStreamUrl(http, baseUrl + "/ok")));

        // Healthy HLS playlist (200 OK without Range header)
        withLocalHttpServer(1, (path, rng, out) ->
                writeHttpResponse(out, 200, "OK", "Content-Type: application/vnd.apple.mpegurl\r\n",
                        "#EXTM3U\n".getBytes(StandardCharsets.US_ASCII)),
                baseUrl -> Assert.assertTrue("Valid HLS playlist must pass probe",
                        YouTubeResolver.probePlaylistUrl(http, baseUrl + "/master.m3u8")));
    }
}
