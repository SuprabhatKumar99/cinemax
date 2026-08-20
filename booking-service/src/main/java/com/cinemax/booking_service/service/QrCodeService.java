package com.cinemax.booking_service.service;

import com.google.zxing.*;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.Map;

/**
 * Generates QR codes encoded with booking data.
 * The QR payload is a compact JSON string — the scanner app decodes it offline.
 *
 * QR payload format:
 * {
 *   "ref": "CX-A3F9K2",
 *   "show": "<showId>",
 *   "seats": ["A1","A2"],
 *   "user": "<userId>",
 *   "ts": 1720000000
 * }
 */
@Service
@Slf4j
public class QrCodeService {

    private static final int QR_SIZE = 400;      // pixels
    private static final String QR_FORMAT = "PNG";

    /**
     * Generate a QR code as a Base64-encoded PNG string.
     * Stored as a data URL: "data:image/png;base64,{data}"
     */
    public String generateQrDataUrl(String bookingRef, String showId,
                                    java.util.List<String> seatIds, String userId) {
        String payload = buildPayload(bookingRef, showId, seatIds, userId);
        byte[] qrBytes = encode(payload);
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(qrBytes);
    }

    /**
     * Generate raw PNG bytes — use this when uploading to S3.
     */
    public byte[] generateQrPngBytes(String bookingRef, String showId,
                                     java.util.List<String> seatIds, String userId) {
        return encode(buildPayload(bookingRef, showId, seatIds, userId));
    }

    // ------------------------------------------------------------------ //
    //  Internals
    // ------------------------------------------------------------------ //

    private byte[] encode(String content) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(
                content,
                BarcodeFormat.QR_CODE,
                QR_SIZE, QR_SIZE,
                Map.of(
                    EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M,
                    EncodeHintType.MARGIN, 1
                )
            );
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, QR_FORMAT, out);
            return out.toByteArray();

        } catch (Exception e) {
            log.error("QR code generation failed for content: {}", content, e);
            throw new RuntimeException("QR code generation failed", e);
        }
    }

    private String buildPayload(String bookingRef, String showId,
                                java.util.List<String> seatIds, String userId) {
        // Compact JSON without Jackson dependency — payload is simple enough
        String seatsJson = "[\"" + String.join("\",\"", seatIds) + "\"]";
        long ts = System.currentTimeMillis() / 1000;
        return "{\"ref\":\"%s\",\"show\":\"%s\",\"seats\":%s,\"user\":\"%s\",\"ts\":%d}"
            .formatted(bookingRef, showId, seatsJson, userId, ts);
    }
}
