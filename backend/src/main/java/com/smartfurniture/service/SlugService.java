package com.smartfurniture.service;

import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;

/** Tạo phần cuối của đường dẫn từ tên, ví dụ "Bàn ăn tròn" thành "ban-an-tron". */
@Service
public class SlugService {

    /** Tạo đường dẫn chưa ai dùng. Nếu bị trùng thì thêm số ở cuối, ví dụ "ban-an-tron-2". */
    public String create(String name, Predicate<String> isUsed) {
        String slug = toSlug(name);
        String result = slug;
        for (int number = 2; isUsed.test(result); number++) {
            result = slug + "-" + number;
        }
        return result;
    }

    private String toSlug(String name) {
        String text = Normalizer.normalize(name, Normalizer.Form.NFD)
                // Bỏ các dấu thanh, dấu mũ đã được tách riêng ở bước trên
                .replaceAll("\\p{M}", "")
                .replace('đ', 'd').replace('Đ', 'D')
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        return text.isEmpty() ? "san-pham" : text;
    }
}
