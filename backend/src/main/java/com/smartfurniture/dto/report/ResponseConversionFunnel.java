package com.smartfurniture.dto.report;

/** Số khách qua từng bước, từ lúc mở chat tư vấn đến khi mua hàng xong. */
public record ResponseConversionFunnel(
        long openedChat,
        long consulted,
        long deposited,
        long completed
) {
}
