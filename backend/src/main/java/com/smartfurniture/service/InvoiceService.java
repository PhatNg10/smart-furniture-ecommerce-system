package com.smartfurniture.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import com.smartfurniture.config.AppProperties;
import com.smartfurniture.entity.Order;
import com.smartfurniture.entity.Payment;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.OrderRepository;
import com.smartfurniture.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/** Tạo hóa đơn PDF của đơn hàng mỗi khi có người tải, không lưu file. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InvoiceService {

    private static final int QR_SIZE = 300;

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final OrderMoneyService orderMoneyService;
    private final ITemplateEngine templateEngine;
    private final AppProperties properties;

    public InvoiceFile createForCustomer(Long orderId, Long customerId) {
        return create(orderRepository.findByIdAndCustomerId(orderId, customerId)
                .orElseThrow(OrderDetailService::notFound));
    }

    public InvoiceFile createForStaff(Long orderId) {
        return create(orderRepository.findById(orderId).orElseThrow(OrderDetailService::notFound));
    }

    private InvoiceFile create(Order order) {
        List<Payment> payments = paymentRepository.findByOrderIdOrderById(order.getId());
        if (!orderMoneyService.isInvoiceAvailable(order, payments)) {
            throw new ApiException(HttpStatus.CONFLICT, "Đơn chưa được thanh toán trước nên chưa có hóa đơn");
        }
        BigDecimal total = orderMoneyService.total(order);
        BigDecimal paid = orderMoneyService.paid(payments);

        Context context = new Context();
        context.setVariable("store", properties.store());
        context.setVariable("order", order);
        context.setVariable("items", OrderDetailService.toItems(order));
        context.setVariable("customerName", OrderDetailService.displayName(order.getCustomer()));
        context.setVariable("receiverName", OrderDetailService.receiverName(order));
        context.setVariable("receiverPhone", OrderDetailService.receiverPhone(order));
        context.setVariable("address", OrderDetailService.fullAddress(order));
        context.setVariable("voucherDiscount", orderMoneyService.voucherDiscount(order));
        context.setVariable("total", total);
        context.setVariable("paid", paid);
        context.setVariable("remaining", total.subtract(paid).max(BigDecimal.ZERO));
        // Quét mã sẽ mở trang kiểm tra hóa đơn trên website
        context.setVariable("qrImage", createQrImage(
                properties.frontendUrl() + "/invoices/" + order.getVerifyCode()));
        String html = templateEngine.process("invoice", context);
        return new InvoiceFile("hoa-don-" + order.getOrderCode() + ".pdf", toPdf(html));
    }

    private byte[] toPdf(String html) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            // Phông chữ đi kèm vì phông mặc định của PDF không có chữ tiếng Việt
            builder.useFont(() -> getClass().getResourceAsStream("/fonts/DejaVuSans.ttf"), "DejaVu Sans", 400,
                    PdfRendererBuilder.FontStyle.NORMAL, true);
            builder.useFont(() -> getClass().getResourceAsStream("/fonts/DejaVuSans-Bold.ttf"), "DejaVu Sans", 700,
                    PdfRendererBuilder.FontStyle.NORMAL, true);
            builder.withHtmlContent(html, null);
            builder.toStream(output);
            builder.run();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return output.toByteArray();
    }

    private String createQrImage(String content) {
        try {
            BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, QR_SIZE, QR_SIZE,
                    Map.of(EncodeHintType.MARGIN, 1));
            BufferedImage image = new BufferedImage(QR_SIZE, QR_SIZE, BufferedImage.TYPE_INT_RGB);
            for (int x = 0; x < QR_SIZE; x++) {
                for (int y = 0; y < QR_SIZE; y++) {
                    image.setRGB(x, y, matrix.get(x, y) ? 0x000000 : 0xFFFFFF);
                }
            }
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            ImageIO.write(image, "png", output);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(output.toByteArray());
        } catch (WriterException exception) {
            throw new IllegalStateException(exception);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** File hóa đơn để tải về. */
    public record InvoiceFile(String fileName, byte[] content) {

        public ResponseEntity<byte[]> toResponse() {
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            ContentDisposition.attachment().filename(fileName).build().toString())
                    .body(content);
        }
    }
}
