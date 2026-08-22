package com.cinemax.booking_service.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.apache.kafka.common.errors.ResourceNotFoundException;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cinemax.booking_service.dto.RazorpayWebhookEvent;
import com.cinemax.booking_service.dto.request.VerifyPaymentRequest;
import com.cinemax.booking_service.dto.response.InitiatePaymentResponse;
import com.cinemax.booking_service.dto.response.RefundResponse;
import com.cinemax.booking_service.entity.Booking;
import com.cinemax.booking_service.entity.Payment;
import com.cinemax.booking_service.entity.enums.BookingStatus;
import com.cinemax.booking_service.entity.enums.PaymentStatus;
import com.cinemax.booking_service.exception.PaymentException;
import com.cinemax.booking_service.repository.BookingRepository;
import com.cinemax.booking_service.repository.PaymentRepository;
import com.razorpay.Order;

import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class PaymentService {

    private final BookingRepository  bookingRepository;
    private final PaymentRepository  paymentRepository;
    private final KafkaEventPublisher eventPublisher;
    private final SeatLockService    seatLockService;
    private final QrCodeService      qrCodeService;

    private final RazorpayClient razorpayClient;

    @Value("${razorpay.key-id}")       private String keyId;
    @Value("${razorpay.key-secret}")   private String keySecret;
    @Value("${razorpay.webhook-secret}") private String webhookSecret;
    @Value("${razorpay.currency}")     private String currency;

    // Convenience fee: 2% of total, max ₹50
    private static final BigDecimal CONVENIENCE_FEE_RATE = new BigDecimal("0.02");
    private static final BigDecimal CONVENIENCE_FEE_CAP  = new BigDecimal("50.00");

    public PaymentService(BookingRepository bookingRepository,
                          PaymentRepository paymentRepository,
                          KafkaEventPublisher eventPublisher,
                          SeatLockService seatLockService,
                          QrCodeService qrCodeService,
                          @Value("${razorpay.key-id}")     String keyId,
                          @Value("${razorpay.key-secret}") String keySecret) throws RazorpayException {
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.eventPublisher    = eventPublisher;
        this.seatLockService   = seatLockService;
        this.qrCodeService     = qrCodeService;
        this.keyId             = keyId;
        this.keySecret         = keySecret;
        this.razorpayClient    = new RazorpayClient(keyId, keySecret);
    }

    // ------------------------------------------------------------------ //
    //  Initiate payment — create Razorpay order
    // ------------------------------------------------------------------ //

    @Transactional
    public InitiatePaymentResponse initiatePayment(UUID bookingId, UUID userId) {
        Booking booking = findBookingForUser(bookingId, userId);

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new PaymentException("Booking is not in PENDING state: " + booking.getStatus());
        }

        BigDecimal grandTotal = calculateGrandTotal(booking.getTotalAmount());

        try {
            // Razorpay expects amount in paise (smallest currency unit)
            int amountInPaise = grandTotal
                .multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .intValue();

            JSONObject orderRequest = new JSONObject();
            orderRequest.put("amount",   amountInPaise);
            orderRequest.put("currency", currency);
            orderRequest.put("receipt",  booking.getBookingRef());
            orderRequest.put("notes",    new JSONObject()
                .put("booking_id", bookingId.toString())
                .put("user_id",    userId.toString())
            );

            Order order = razorpayClient.orders.create(orderRequest);
            String gatewayOrderId = order.get("id");

            // Persist the payment record
            Payment payment = Payment.builder()
                .bookingId(bookingId)
                .userId(userId)
                .amount(grandTotal)
                .currency(currency)
                .gatewayOrderId(gatewayOrderId)
                .status(PaymentStatus.CREATED)
                .build();
            paymentRepository.save(payment);

            log.info("Payment initiated — bookingId={}, orderId={}", bookingId, gatewayOrderId);

            return new InitiatePaymentResponse(
                gatewayOrderId, currency, grandTotal,
                booking.getBookingRef(), keyId
            );

        } catch (RazorpayException e) {
            throw new PaymentException("Failed to create Razorpay order: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ //
    //  Verify payment — HMAC signature verification + confirm booking
    // ------------------------------------------------------------------ //

    @Transactional
    public void verifyAndCapture(VerifyPaymentRequest req, UUID userId, String userEmail) {
        // 1. Verify HMAC signature — protects against tampered responses
        verifySignature(req.gatewayOrderId(), req.gatewayPaymentId(), req.gatewaySignature());

        // 2. Find payment record
        Payment payment = paymentRepository
            .findByGatewayOrderId(req.gatewayOrderId())
            .orElseThrow(() -> new PaymentException("Payment not found: " + req.gatewayOrderId()));

        payment.setGatewayPaymentId(req.gatewayPaymentId());
        payment.setGatewaySignature(req.gatewaySignature());
        payment.setStatus(PaymentStatus.CAPTURED);
        paymentRepository.save(payment);  

        // 3. Confirm booking
        Booking booking = findBookingForUser(payment.getBookingId(), userId);
        booking.setStatus(BookingStatus.CONFIRMED);

        // 4. Generate QR code
        String seatIds = booking.getSeats().stream()
            .map(s -> s.getSeatId()).toList().toString();
        String qrDataUrl = qrCodeService.generateQrDataUrl(
            booking.getBookingRef(),
            booking.getShowId().toString(),
            booking.getSeats().stream().map(s -> s.getSeatId()).toList(),
            userId.toString()
        );
        booking.setQrCodeUrl(qrDataUrl);
        bookingRepository.save(booking);

        // 5. Publish confirmed event (consumed by Notification Service)
        eventPublisher.publishBookingConfirmed(new KafkaEventPublisher.BookingConfirmedEvent(
            booking.getId(),
            booking.getBookingRef(),
            userId,
            userEmail,     // email resolved by Notification Service via user-id lookup
            booking.getShowId(),
            booking.getShowSnapshot().getMovieTitle(),
            booking.getShowSnapshot().getTheaterName(),
            booking.getShowSnapshot().getTheaterCity(),
            booking.getShowSnapshot().getStartTime(),
            booking.getSeats().stream().map(s -> s.getSeatId()).toList(),
            booking.getTotalAmount(),
            qrDataUrl,
            Instant.now()
        ));

        log.info("Payment captured — bookingId={}, paymentId={}",
                 booking.getId(), req.gatewayPaymentId());
    }

    // ------------------------------------------------------------------ //
    //  Webhook — Razorpay pushes payment.captured / payment.failed
    // ------------------------------------------------------------------ //

    @Transactional
    public void handleWebhook(RazorpayWebhookEvent event, String webhookSignature, String rawBody) {
        verifyWebhookSignature(rawBody, webhookSignature);

        String eventType = event.event();
        var paymentItem  = event.payload().payment().entity();

        log.info("Razorpay webhook received — event={}, orderId={}",
                 eventType, paymentItem.order_id());

        switch (eventType) {
            case "payment.captured" -> handlePaymentCaptured(paymentItem.order_id());
            case "payment.failed"   -> handlePaymentFailed(paymentItem.order_id(),
                                                            paymentItem.error_description());
            default -> log.debug("Unhandled webhook event: {}", eventType);
        }
    }

    // ------------------------------------------------------------------ //
    //  Refund
    // ------------------------------------------------------------------ //

    @Transactional
    public RefundResponse refund(UUID bookingId, String userEmail, UUID userId, String reason) {
        Booking booking = findBookingForUser(bookingId, userId);

        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new PaymentException("Only CONFIRMED bookings can be refunded");
        }

        Payment payment = paymentRepository
            .findByBookingIdAndStatus(bookingId, PaymentStatus.CAPTURED)
            .orElseThrow(() -> new PaymentException("No captured payment found for booking"));

        try {
            int refundPaise = payment.getAmount()
                .multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .intValue();

            JSONObject refundRequest = new JSONObject();
            refundRequest.put("amount", refundPaise);
            refundRequest.put("notes", new JSONObject().put("reason", reason));

            razorpayClient.payments.refund(payment.getGatewayPaymentId(), refundRequest);

            payment.setStatus(PaymentStatus.REFUNDED);
            paymentRepository.save(payment);

            booking.setStatus(BookingStatus.CANCELLED);
            bookingRepository.save(booking);

            // Release seats back to available
            List<String> seatIds = booking.getSeats().stream()
                .map(s -> s.getSeatId()).toList();
            seatLockService.releaseSeats(booking.getShowId(), seatIds);

            eventPublisher.publishBookingCancelled(new KafkaEventPublisher.BookingCancelledEvent(
                booking.getId(), booking.getBookingRef(), userId, userEmail ,reason, Instant.now()
            ));
            eventPublisher.publishSeatReleased(new KafkaEventPublisher.SeatReleasedEvent(
                booking.getShowId(), seatIds, "USER_CANCELLED", Instant.now()
            ));

            log.info("Refund processed — bookingId={}, amount={}", bookingId, payment.getAmount());
            return new RefundResponse(bookingId, booking.getBookingRef(),
                payment.getAmount(), "REFUNDED", "Refund processed successfully");

        } catch (RazorpayException e) {
            throw new PaymentException("Razorpay refund failed: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ //
    //  Internals
    // ------------------------------------------------------------------ //

    private void handlePaymentCaptured(String orderId) {
        paymentRepository.findByGatewayOrderId(orderId).ifPresent(payment -> {
            if (payment.getStatus() != PaymentStatus.CAPTURED) {
                payment.setStatus(PaymentStatus.CAPTURED);
                paymentRepository.save(payment);
                log.info("Payment captured via webhook — orderId={}", orderId);
            }
        });
    }

    private void handlePaymentFailed(String orderId, String reason) {
        paymentRepository.findByGatewayOrderId(orderId).ifPresent(payment -> {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(reason);
            payment.setAttemptCount(payment.getAttemptCount() + 1);
            paymentRepository.save(payment);

            Booking booking = bookingRepository.findById(payment.getBookingId())
                .orElse(null);
            if (booking != null && payment.getAttemptCount() >= 3) {
                // 3 failed attempts — cancel and release seats
                booking.setStatus(BookingStatus.CANCELLED);
                bookingRepository.save(booking);

                List<String> seatIds = booking.getSeats().stream()
                    .map(s -> s.getSeatId()).toList();
                seatLockService.releaseSeats(booking.getShowId(), seatIds);

                eventPublisher.publishPaymentFailed(new KafkaEventPublisher.PaymentFailedEvent(
                    booking.getId(), booking.getBookingRef(), booking.getUserId(),
                    reason, payment.getAttemptCount(), Instant.now()
                ));
            }
        });
    }

    private void verifySignature(String orderId, String paymentId, String signature) {
        try {
            String data = orderId + "|" + paymentId;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(keySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String computed = HexFormat.of().formatHex(
                mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));

            if (!computed.equals(signature)) {
                throw new PaymentException("Payment signature verification failed");
            }
        } catch (Exception e) {
            if (e instanceof PaymentException pe) throw pe;
            throw new PaymentException("Signature verification error: " + e.getMessage());
        }
    }

    private void verifyWebhookSignature(String rawBody, String signature) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String computed = HexFormat.of().formatHex(
                mac.doFinal(rawBody.getBytes(StandardCharsets.UTF_8)));
            if (!computed.equals(signature)) {
                throw new PaymentException("Webhook signature verification failed");
            }
        } catch (Exception e) {
            if (e instanceof PaymentException pe) throw pe;
            throw new PaymentException("Webhook signature error: " + e.getMessage());
        }
    }

    private BigDecimal calculateGrandTotal(BigDecimal seatTotal) {
        BigDecimal fee = seatTotal.multiply(CONVENIENCE_FEE_RATE)
            .setScale(2, RoundingMode.HALF_UP)
            .min(CONVENIENCE_FEE_CAP);
        return seatTotal.add(fee);
    }

    private Booking findBookingForUser(UUID bookingId, UUID userId) {
        return bookingRepository.findByIdAndUserId(bookingId, userId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Booking not found or access denied: " + bookingId));
    }

    // Re-import for compiler
    private java.util.List<String> List(java.util.stream.Stream<String> s) {
        return s.toList();
    }
}
