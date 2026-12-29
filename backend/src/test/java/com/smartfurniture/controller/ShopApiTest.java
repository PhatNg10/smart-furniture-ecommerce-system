package com.smartfurniture.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Test API sản phẩm, gói căn hộ, giảm giá, voucher, giỏ hàng, yêu thích và file tải lên. */
class ShopApiTest extends ApiTest {

    @Test
    @DisplayName("Quản trị viên tạo, sửa, đổi kho, ngừng bán; khách xem không cần đăng nhập")
    void manageProduct() throws Exception {
        long id = createProduct("Bàn ăn tròn Đức", "DINING_TABLE", 5_000_000, 3, true);
        long second = createProduct("Bàn ăn tròn Đức", "DINING_TABLE", 6_000_000, 0, false);

        read("/api/products/ban-an-tron-duc", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.inStock").value(true))
                .andExpect(jsonPath("$.imageUrls.length()").value(1));
        read("/api/products/ban-an-tron-duc-2", null).andExpect(jsonPath("$.id").value(second))
                .andExpect(jsonPath("$.inStock").value(false));
        read("/api/products?keyword=ban an&minPrice=5500000&maxLengthCm=100&sort=PRICE_ASC", null)
                .andExpect(jsonPath("$.totalElements").value(1));
        read("/api/products?keyword=&type=SOFA", null).andExpect(jsonPath("$.totalElements").value(0));
        read("/api/products?type=KHONGCO", null).andExpect(status().isBadRequest());

        post("/api/admin/products/" + id + "/stock", admin, "{\"change\": -2}")
                .andExpect(jsonPath("$.stockQty").value(1));
        post("/api/admin/products/" + id + "/stock", admin, "{\"change\": -2}").andExpect(status().isConflict());

        String url = json(read("/api/admin/products/" + id, admin), "$.imageUrls[0]");
        send(HttpMethod.PUT, "/api/admin/products/" + id, admin, """
                {"name": "Tên mới", "type": "DESK", "price": 1000, "lengthCm": 100, "widthCm": 50, "heightCm": 80,
                 "material": "Gỗ", "color": "Nâu", "description": "Mô tả", "imageUrls": ["%s"], "requiresDeposit": false}
                """.formatted(url)).andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("ban-an-tron-duc"))
                .andExpect(jsonPath("$.imageUrls[0]").value(url))
                .andExpect(jsonPath("$.stockQty").value(1));

        send(HttpMethod.PATCH, "/api/admin/products/" + id + "/active", admin, "{\"active\": false}")
                .andExpect(status().isOk());
        read("/api/products/ban-an-tron-duc", null).andExpect(status().isNotFound());
        read("/api/admin/products?active=false", admin).andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @DisplayName("Chỉ nhận đúng loại file, không mở được file ngoài folder tải lên")
    void uploadFiles() throws Exception {
        MockMultipartFile fake = new MockMultipartFile("file", "anh.png", "image/png", "<script>".getBytes());
        upload("/api/admin/files/images", admin, fake).andExpect(status().isBadRequest());
        upload("/api/admin/files/images", customer, image("file")).andExpect(status().isForbidden());
        MockMultipartFile model = new MockMultipartFile("file", "a.glb", "model/gltf-binary", "glTF1234".getBytes());
        String url = json(upload("/api/admin/files/models", admin, model).andExpect(status().isCreated()), "$.url");
        read(url, null).andExpect(status().isOk());
        send(HttpMethod.HEAD, url, null, null).andExpect(status().isOk());

        read("/uploads/returns/khong-co.png", null).andExpect(status().isUnauthorized());
        post("/api/admin/products", admin, """
                {"name": "A", "type": "DESK", "price": 1000, "lengthCm": 100, "widthCm": 50, "heightCm": 80,
                 "material": "Gỗ", "color": "Nâu", "description": "Mô tả", "imageUrls": ["/uploads/../pom.xml"],
                 "stockQty": 1, "requiresDeposit": false}
                """).andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.imageUrls").exists());
    }

    @Test
    @DisplayName("Gói căn hộ: xem chi tiết, còn hàng theo từng sản phẩm, sửa phòng")
    void managePackage() throws Exception {
        long product = createProduct("Sofa", "SOFA", 1_000_000, 2, false);
        long id = createPackage("Gói 1PN", 9_000_000, product, 2);
        read("/api/packages/goi-1pn", null).andExpect(jsonPath("$.inStock").value(true))
                .andExpect(jsonPath("$.rooms[0].items[0].quantity").value(2));
        read("/api/packages?type=STUDIO", null).andExpect(jsonPath("$.totalElements").value(0));

        String url = json(read("/api/admin/packages", admin), "$.content[0].imageUrl");
        send(HttpMethod.PUT, "/api/admin/packages/" + id, admin, packageForm("Gói mới", 8_000_000, url, product, 3))
                .andExpect(status().isOk()).andExpect(jsonPath("$.slug").value("goi-1pn"));
        read("/api/packages/goi-1pn", null).andExpect(jsonPath("$.inStock").value(false))
                .andExpect(jsonPath("$.rooms.length()").value(1));
    }

    @Test
    @DisplayName("Đợt giảm giá đổi giá bán, không cho trùng thời gian, dừng được giữa chừng")
    void manageSale() throws Exception {
        long product = createProduct("Sofa", "SOFA", 999_999, 2, false);
        LocalDateTime now = LocalDateTime.now().withNano(0);
        jdbc.update("insert into sale_product (product_id, discount_percent, start_at, end_at) values (?, 15, ?, ?)",
                product, now.minusHours(1), now.plusDays(2));
        read("/api/products/sofa", null).andExpect(jsonPath("$.discountPercent").value(15))
                .andExpect(jsonPath("$.salePrice").value(849_999));

        String form = "{\"productId\": %d, \"discountPercent\": 20, \"startAt\": \"%s\", \"endAt\": \"%s\"}";
        post("/api/admin/product-sales", admin, form.formatted(product, now.plusDays(1), now.plusDays(3)))
                .andExpect(status().isConflict());
        post("/api/admin/product-sales", admin, form.formatted(product, now.plusDays(3), now.plusDays(4)))
                .andExpect(status().isCreated());
        int running = json(read("/api/admin/product-sales", admin), "$.content[1].id");
        post("/api/admin/product-sales/" + running + "/stop", admin, null).andExpect(status().isNoContent());
        read("/api/products/sofa", null).andExpect(jsonPath("$.discountPercent").value(0));
    }

    @Test
    @DisplayName("Giỏ hàng cộng dồn số lượng, không vượt tồn kho, xếp phòng thì lấy đúng số trong phòng, không sửa được giỏ của người khác")
    void cart() throws Exception {
        long sofa = createProduct("Sofa", "SOFA", 1_000_000, 5, false);
        long lamp = createProduct("Đèn", "LAMP", 200_000, 5, false);
        read("/api/customer/cart", customer).andExpect(jsonPath("$.items.length()").value(0));
        addToCart(customer, sofa, 1);
        addToCart(customer, sofa, 2);
        post("/api/customer/room-plan/cart", customer, """
                {"items": [{"productId": %d, "quantity": 1}, {"productId": %d, "quantity": 2}]}
                """.formatted(sofa, lamp)).andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].id").isNumber())
                .andExpect(jsonPath("$.items[0].quantity").value(1))
                .andExpect(jsonPath("$.items[0].stockQty").value(5))
                .andExpect(jsonPath("$.totalAmount").value(1_400_000));
        read("/api/customer/room-plan/products?type=LAMP", customer)
                .andExpect(jsonPath("$.content[0].widthCm").value(50.5))
                .andExpect(jsonPath("$.content[0].slug").value("den"))
                .andExpect(jsonPath("$.content[0].stockQty").value(5));

        int itemId = json(read("/api/customer/cart", customer), "$.items[0].id");
        insertCustomer("khach2", null, null);
        var other = login("/api/auth/login", "khach2");
        send(HttpMethod.DELETE, "/api/customer/cart/items/" + itemId, other, null).andExpect(status().isNotFound());
        send(HttpMethod.PATCH, "/api/customer/cart/items/" + itemId, customer, "{\"quantity\": 6}")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.fieldErrors.quantity").exists());
        post("/api/customer/cart/items", customer, "{\"productId\": " + sofa + ", \"quantity\": 5}")
                .andExpect(status().isConflict());
        long pack = createPackage("Gói", 5_000_000, sofa, 2);
        read("/api/packages/goi", null).andExpect(jsonPath("$.stockQty").value(2));
        post("/api/customer/cart/items", customer, "{\"packageId\": " + pack + ", \"quantity\": 3}")
                .andExpect(status().isConflict());
        // Kho giảm sau khi đã bỏ vào giỏ thì món đó không mua được nữa
        jdbc.update("update product set stock_qty = 0 where id = ?", sofa);
        read("/api/customer/cart", customer).andExpect(jsonPath("$.items[0].available").value(false))
                .andExpect(jsonPath("$.items[0].stockQty").value(0));
        send(HttpMethod.PATCH, "/api/customer/cart/items/" + itemId, customer, "{\"quantity\": 0}")
                .andExpect(status().isBadRequest());
        send(HttpMethod.DELETE, "/api/customer/cart/items/" + itemId, customer, null)
                .andExpect(jsonPath("$.items.length()").value(1));
        post("/api/customer/cart/items", customer, "{\"productId\": 999999, \"quantity\": 1}")
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Danh sách yêu thích thêm hai lần vẫn một dòng")
    void wishlist() throws Exception {
        long sofa = createProduct("Sofa", "SOFA", 1_000_000, 5, false);
        for (int i = 0; i < 2; i++) {
            send(HttpMethod.PUT, "/api/customer/wishlist/" + sofa, customer, null).andExpect(status().isNoContent());
        }
        read("/api/customer/wishlist", customer).andExpect(jsonPath("$.length()").value(1));
        send(HttpMethod.DELETE, "/api/customer/wishlist/" + sofa, customer, null).andExpect(status().isNoContent());
        send(HttpMethod.DELETE, "/api/customer/wishlist/" + sofa, customer, null).andExpect(status().isNoContent());
        assertEquals(0, jdbc.queryForObject("select count(*) from wishlist", Integer.class));
    }

    @Test
    @DisplayName("Danh mục địa chỉ, ngày lắp và lý do xem được khi chưa đăng nhập")
    void checkoutInfo() throws Exception {
        read("/api/provinces", null).andExpect(jsonPath("$.length()").value(34));
        read("/api/provinces/01/wards", null).andExpect(jsonPath("$[0].code").exists());
        read("/api/install-dates", null).andExpect(jsonPath("$[0].freeTeams").value(5));
        read("/api/cancel-reasons", null).andExpect(jsonPath("$.length()").value(5));
        read("/api/cancel-reasons", staff).andExpect(jsonPath("$.length()").value(6));
        read("/api/return-reasons", null).andExpect(jsonPath("$.length()").value(6));
    }

    @Test
    void openFrontendPages() throws Exception {
        for (String url : List.of("/shop.html", "/js/api.js", "/css/style.css")) {
            read(url, null).andExpect(status().isOk());
        }
        createProduct("Sofa <b>\\\"A\\\"</b>", "SOFA", 1_000_000, 5, false);
        createPackage("Gói Mây", 5_000_000, createProduct("Ghế", "CHAIR", 100_000, 5, false), 1);
        String slug = json(read("/api/products", null), "$.content[1].slug");
        String html = text(read("/products/" + slug, null).andExpect(status().isOk()));
        assertTrue(html.contains("<title>Sofa &lt;b&gt;&quot;A&quot;"), html.substring(0, 2000));
        assertTrue(html.contains("property=\"og:image\" content=\"http"));
        assertTrue(html.contains("\"@type\":\"Product\"") && html.contains("\"@type\":\"BreadcrumbList\""));
        assertTrue(html.contains("Sofa \\u003cb>"));
        assertEquals(1, html.split("<title>", -1).length - 1);
        assertEquals(1, html.split("<base ", -1).length - 1);
        assertTrue(text(read("/packages/goi-may", null).andExpect(status().isOk())).contains("<title>Gói Mây"));
        read("/products/khong-co", null).andExpect(status().isNotFound());
        read("/packages/khong-co", null).andExpect(status().isNotFound());
        html = text(read("/invoices/abc", null).andExpect(status().isOk()));
        assertTrue(html.contains("noindex") && html.contains("<base "));
        assertTrue(text(read("/robots.txt", null).andExpect(status().isOk())).contains("Sitemap: http"));
        String sitemap = text(read("/sitemap.xml", null).andExpect(status().isOk()));
        assertTrue(sitemap.contains("/products/" + slug) && sitemap.contains("/packages/goi-may"));
        // Chưa có trang nhân viên, quản trị thì báo không tìm thấy, không đòi đăng nhập
        send(HttpMethod.HEAD, "/products/" + slug, null, null).andExpect(status().isOk());
        read("/staff/chua-co.html", null).andExpect(status().isNotFound());
        read("/admin/chua-co.html", null).andExpect(status().isNotFound());
        // File nằm ngoài các folder được mở thì không xem được
        read("/READ-ME.txt", null).andExpect(status().isUnauthorized());
    }

    private static String text(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
