package com.afrotherapy.screen;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.Arrays;

final class ScreenBytes {

    private ScreenBytes() {
    }

    static ResponseEntity<byte[]> send(byte[] body, String contentType, String rangeHeader) {
        MediaType type = MediaType.parseMediaType(contentType);
        if (rangeHeader == null || !rangeHeader.startsWith("bytes=")) {
            return ResponseEntity.ok()
                    .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                    .contentType(type)
                    .contentLength(body.length)
                    .body(body);
        }
        String span = rangeHeader.substring(6).split(",")[0].trim();
        int dash = span.indexOf('-');
        if (dash < 0) {
            return unsatisfiable(body.length);
        }
        int start;
        int end;
        try {
            start = dash == 0 ? -1 : Integer.parseInt(span.substring(0, dash));
            end = dash == span.length() - 1 ? body.length - 1 : Integer.parseInt(span.substring(dash + 1));
        } catch (NumberFormatException ex) {
            return unsatisfiable(body.length);
        }
        if (start < 0) {
            int suffix = end;
            if (suffix <= 0) {
                return unsatisfiable(body.length);
            }
            start = Math.max(0, body.length - suffix);
            end = body.length - 1;
        }
        if (start > end || start >= body.length) {
            return unsatisfiable(body.length);
        }
        end = Math.min(end, body.length - 1);
        byte[] slice = Arrays.copyOfRange(body, start, end + 1);
        return ResponseEntity.status(206)
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .header(HttpHeaders.CONTENT_RANGE, "bytes " + start + "-" + end + "/" + body.length)
                .contentType(type)
                .contentLength(slice.length)
                .body(slice);
    }

    private static ResponseEntity<byte[]> unsatisfiable(int length) {
        return ResponseEntity.status(416)
                .header(HttpHeaders.CONTENT_RANGE, "bytes */" + length)
                .build();
    }
}
