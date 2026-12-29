package com.smartfurniture.service;

import com.smartfurniture.config.AppProperties;
import com.smartfurniture.dto.apartmentpackage.ResponseApartmentPackageDetail;
import com.smartfurniture.dto.product.ResponseProductDetail;
import com.smartfurniture.dto.review.ResponseReview;
import com.smartfurniture.dto.review.ResponseReviewSummary;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.ApartmentPackageRepository;
import com.smartfurniture.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Trả về trang HTML của frontend có gắn sẵn tiêu đề, mô tả, ảnh chia sẻ và dữ liệu JSON-LD.
 * Công cụ tìm kiếm và Facebook đọc được ngay mà không cần chạy JavaScript.
 */
@Service
@RequiredArgsConstructor
public class PageService {

    private static final int MAX_DESCRIPTION = 160;
    private static final MediaType HTML = new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8);

    // Các thẻ trang tự viết sẵn, bỏ đi để không bị trùng với thẻ được gắn vào
    private static final Pattern OLD_TAGS = Pattern.compile(
            "(?is)<title>.*?</title>|<meta\\s+(?:name=\"(?:description|robots)\"|property=\"og:[^\"]*\")[^>]*>"
                    + "|<link\\s+rel=\"canonical\"[^>]*>");
    private static final Pattern HEAD = Pattern.compile("(?i)<head(?:\\s[^>]*)?>");
    private static final Pattern BASE = Pattern.compile("(?i)<base\\s");

    // Các trang tĩnh nên có trên công cụ tìm kiếm
    private static final List<String> PUBLIC_PAGES = List.of("shop.html", "packages.html", "about.html", "contact.html");

    private final ProductService productService;
    private final ApartmentPackageService apartmentPackageService;
    private final ReviewService reviewService;
    private final ProductRepository productRepository;
    private final ApartmentPackageRepository packageRepository;
    private final ObjectMapper objectMapper;
    private final AppProperties properties;

    public ResponseEntity<String> openProduct(String slug) {
        ResponseProductDetail product;
        try {
            product = productService.getDetail(slug);
        } catch (ApiException exception) {
            return notFound("product-details.html", "Không tìm thấy sản phẩm");
        }
        String path = "/products/" + product.slug();
        String image = product.imageUrls().isEmpty() ? null : product.imageUrls().getFirst();
        Map<String, Object> data = productData(product.name(), product.description(), product.imageUrls(), path,
                product.salePrice(), product.inStock());
        data.put("sku", String.valueOf(product.id()));
        data.put("color", product.color());
        data.put("material", product.material());
        addReviews(data, product);
        return found("product-details.html", head(product.name(), product.description(), path, image)
                + jsonLd(data) + jsonLd(breadcrumb("Sản phẩm", "/shop.html", product.name(), path)));
    }

    public ResponseEntity<String> openPackage(String slug) {
        // Chưa có trang chi tiết gói thì mở trang danh sách gói
        String file = Files.exists(frontendFile("package-details.html")) ? "package-details.html" : "packages.html";
        ResponseApartmentPackageDetail item;
        try {
            item = apartmentPackageService.getDetail(slug);
        } catch (ApiException exception) {
            return notFound(file, "Không tìm thấy gói căn hộ");
        }
        String path = "/packages/" + item.slug();
        return found(file, head(item.name(), item.description(), path, item.imageUrl())
                + jsonLd(productData(item.name(), item.description(), List.of(item.imageUrl()), path,
                item.salePrice(), item.inStock()))
                + jsonLd(breadcrumb("Gói căn hộ", "/packages.html", item.name(), path)));
    }

    /** Trang kiểm tra hóa đơn, không đưa lên công cụ tìm kiếm. */
    public ResponseEntity<String> openInvoiceCheck() {
        return found("invoice-check.html", title("Kiểm tra hóa đơn") + noIndex());
    }

    public String createRobots() {
        return """
                User-agent: *
                Disallow: /api/auth/
                Disallow: /api/customer/
                Disallow: /api/staff/
                Disallow: /api/admin/
                Disallow: /staff/
                Disallow: /admin/

                Sitemap: %s
                """.formatted(url("/sitemap.xml"));
    }

    public String createSitemap() {
        List<String> paths = new ArrayList<>();
        paths.add("/");
        PUBLIC_PAGES.forEach(page -> paths.add("/" + page));
        productRepository.findActiveSlugs().forEach(slug -> paths.add("/products/" + slug));
        packageRepository.findActiveSlugs().forEach(slug -> paths.add("/packages/" + slug));
        StringBuilder xml = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                + "<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");
        paths.forEach(path -> xml.append("<url><loc>").append(escape(url(path))).append("</loc></url>\n"));
        return xml.append("</urlset>\n").toString();
    }

    private ResponseEntity<String> found(String file, String tags) {
        return ResponseEntity.ok().contentType(HTML).body(render(file, tags));
    }

    // Vẫn mở trang bình thường để khách thấy menu, nhưng trả mã 404 để công cụ tìm kiếm không lưu lại
    private ResponseEntity<String> notFound(String file, String title) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).contentType(HTML).body(render(file, title(title) + noIndex()));
    }

    private String render(String file, String tags) {
        String html;
        try {
            html = Files.readString(frontendFile(file));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        // Trang nằm ở đường dẫn hai cấp nên phải có thẻ base để css, js và ảnh trỏ về thư mục gốc
        String base = BASE.matcher(html).find() ? "" : "<base href=\"/\"/>\n";
        return HEAD.matcher(OLD_TAGS.matcher(html).replaceAll(""))
                .replaceFirst(match -> Matcher.quoteReplacement(match.group() + "\n" + base))
                .replaceFirst("(?i)</head>", Matcher.quoteReplacement(tags + "</head>"));
    }

    private Path frontendFile(String file) {
        return Path.of(properties.frontendDir(), file);
    }

    private String head(String name, String description, String path, String image) {
        String text = shorten(description);
        StringBuilder tags = new StringBuilder(title(name))
                .append("<meta name=\"description\" content=\"").append(escape(text)).append("\"/>\n")
                .append("<link rel=\"canonical\" href=\"").append(escape(url(path))).append("\"/>\n")
                .append(openGraph("type", "product"))
                .append(openGraph("site_name", properties.store().name()))
                .append(openGraph("title", name))
                .append(openGraph("description", text))
                .append(openGraph("url", url(path)));
        if (image != null) {
            tags.append(openGraph("image", url(image)));
        }
        return tags.toString();
    }

    private String title(String name) {
        return "<title>" + escape(name + " | " + properties.store().name()) + "</title>\n";
    }

    private String noIndex() {
        return "<meta name=\"robots\" content=\"noindex\"/>\n";
    }

    private String openGraph(String property, String content) {
        return "<meta property=\"og:" + property + "\" content=\"" + escape(content) + "\"/>\n";
    }

    private Map<String, Object> productData(String name, String description, List<String> images, String path,
                                            BigDecimal price, boolean inStock) {
        Map<String, Object> data = schema("Product");
        data.put("name", name);
        data.put("description", description);
        data.put("image", images.stream().map(this::url).toList());
        data.put("url", url(path));
        data.put("offers", Map.of("@type", "Offer", "priceCurrency", "VND", "price", price, "url", url(path),
                "availability", "https://schema.org/" + (inStock ? "InStock" : "OutOfStock")));
        return data;
    }

    // Đánh giá chỉ có tốt hoặc không tốt, nên điểm chung là phần trăm số lượt tốt, thang từ 0 đến 100
    private void addReviews(Map<String, Object> data, ResponseProductDetail product) {
        ResponseReviewSummary summary = product.reviewSummary();
        long total = summary.positiveCount() + summary.negativeCount();
        if (total == 0) {
            return;
        }
        Map<String, Object> rating = rating(Math.round(summary.positiveCount() * 100.0 / total));
        rating.put("@type", "AggregateRating");
        rating.put("ratingCount", total);
        data.put("aggregateRating", rating);
        data.put("review", reviewService.getReviews(product.id(), 0).content().stream().map(this::review).toList());
    }

    private Map<String, Object> review(ResponseReview review) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("@type", "Review");
        data.put("author", Map.of("@type", "Person", "name", review.reviewerName()));
        data.put("datePublished", review.createdAt().toLocalDate().toString());
        data.put("reviewRating", rating(review.positive() ? 100 : 0));
        if (review.comment() != null) {
            data.put("reviewBody", review.comment());
        }
        return data;
    }

    private Map<String, Object> rating(long value) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("@type", "Rating");
        data.put("ratingValue", value);
        data.put("bestRating", 100);
        data.put("worstRating", 0);
        return data;
    }

    private Map<String, Object> breadcrumb(String groupName, String groupPath, String name, String path) {
        Map<String, Object> data = schema("BreadcrumbList");
        data.put("itemListElement", List.of(breadcrumbItem(1, "Trang chủ", "/"),
                breadcrumbItem(2, groupName, groupPath), breadcrumbItem(3, name, path)));
        return data;
    }

    private Map<String, Object> breadcrumbItem(int position, String name, String path) {
        return Map.of("@type", "ListItem", "position", position, "name", name, "item", url(path));
    }

    private Map<String, Object> schema(String type) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("@context", "https://schema.org");
        data.put("@type", type);
        return data;
    }

    // Đổi dấu < để nội dung khách viết trong đánh giá không đóng được thẻ script
    private String jsonLd(Map<String, Object> data) {
        return "<script type=\"application/ld+json\">"
                + objectMapper.writeValueAsString(data).replace("<", "\\u003c") + "</script>\n";
    }

    private String url(String path) {
        return properties.frontendUrl() + path;
    }

    private String escape(String text) {
        return HtmlUtils.htmlEscape(text, "UTF-8");
    }

    private String shorten(String text) {
        String line = text.strip().replaceAll("\\s+", " ");
        if (line.length() <= MAX_DESCRIPTION) {
            return line;
        }
        int end = line.lastIndexOf(' ', MAX_DESCRIPTION);
        return line.substring(0, end < 0 ? MAX_DESCRIPTION : end) + "...";
    }
}
