package com.smartfurniture.scheduler;

import com.smartfurniture.service.ChatService;
import com.smartfurniture.service.InstallSlotService;
import com.smartfurniture.service.OrderExpiryService;
import com.smartfurniture.service.SaleEmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Các việc hệ thống tự làm theo giờ. */
@Component
@RequiredArgsConstructor
@ConditionalOnBooleanProperty("app.jobs-enabled")
public class ScheduledJobs {

    private final InstallSlotService installSlotService;
    private final OrderExpiryService orderExpiryService;
    private final SaleEmailService saleEmailService;
    private final ChatService chatService;

    @EventListener(ApplicationReadyEvent.class)
    public void prepare() {
        installSlotService.createMissingSlots();
        chatService.setAllStaffOffline();
    }

    /** Mỗi đêm mở thêm lịch lắp của một ngày mới. */
    @Scheduled(cron = "0 5 0 * * *")
    public void createInstallSlots() {
        installSlotService.createMissingSlots();
    }

    @Scheduled(fixedDelay = 30_000, initialDelay = 10_000)
    public void expireOrders() {
        orderExpiryService.expireOverdueOrders();
    }

    @Scheduled(fixedDelay = 300_000, initialDelay = 60_000)
    public void sendSaleEmails() {
        saleEmailService.sendAll();
    }

    /** Chuyển yêu cầu chat quá hạn sang nhân viên khác. */
    @Scheduled(fixedDelay = 1_000, initialDelay = 5_000)
    public void dispatchChats() {
        chatService.dispatch();
    }
}
