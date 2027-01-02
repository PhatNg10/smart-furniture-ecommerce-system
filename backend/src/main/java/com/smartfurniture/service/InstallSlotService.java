package com.smartfurniture.service;

import com.smartfurniture.dto.installslot.ResponseAvailableDate;
import com.smartfurniture.dto.installslot.ResponseInstallSchedule;
import com.smartfurniture.entity.InstallSlot;
import com.smartfurniture.entity.InstallTeam;
import com.smartfurniture.entity.Order;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.InstallSlotRepository;
import com.smartfurniture.repository.InstallTeamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/** Lịch của các đội lắp. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InstallSlotService {

    // Khách đặt lịch từ ngày mai đến 60 ngày sau
    private static final int OPEN_DAYS = 60;
    private static final int MAX_SCHEDULE_DAYS = 93;

    private final InstallSlotRepository installSlotRepository;
    private final InstallTeamRepository installTeamRepository;

    public List<ResponseAvailableDate> getAvailableDates() {
        LocalDate today = LocalDate.now();
        return installSlotRepository.findAvailableDates(today.plusDays(1), today.plusDays(OPEN_DAYS));
    }

    public List<ResponseInstallSchedule> getSchedule(LocalDate fromDate, LocalDate toDate) {
        if (toDate.isBefore(fromDate) || ChronoUnit.DAYS.between(fromDate, toDate) >= MAX_SCHEDULE_DAYS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "toDate",
                    "Chọn khoảng thời gian từ 1 đến " + MAX_SCHEDULE_DAYS + " ngày");
        }
        return installSlotRepository.findByWorkDateBetweenOrderByWorkDateAscTeamIdAsc(fromDate, toDate).stream()
                .map(this::toResponse).toList();
    }

    /** Tạo lịch trống cho các ngày chưa có. Các đội nghỉ thứ hai. */
    @Transactional
    public void createMissingSlots() {
        List<InstallTeam> teams = installTeamRepository.findByActiveTrueOrderById();
        LocalDate today = LocalDate.now();
        for (LocalDate date = today.plusDays(1); !date.isAfter(today.plusDays(OPEN_DAYS)); date = date.plusDays(1)) {
            if (date.getDayOfWeek() == DayOfWeek.MONDAY) {
                continue;
            }
            for (InstallTeam team : teams) {
                if (!installSlotRepository.existsByWorkDateAndTeamId(date, team.getId())) {
                    InstallSlot slot = new InstallSlot();
                    slot.setWorkDate(date);
                    slot.setTeam(team);
                    installSlotRepository.save(slot);
                }
            }
        }
    }

    /** Giữ một đội còn trống trong ngày cho đơn. Trả về trống nếu ngày đó đã kín. */
    @Transactional
    public Optional<InstallSlot> hold(Order order, LocalDate date) {
        LocalDate today = LocalDate.now();
        if (!date.isAfter(today) || date.isAfter(today.plusDays(OPEN_DAYS))) {
            return Optional.empty();
        }
        Optional<InstallSlot> slot =
                installSlotRepository.findFirstByWorkDateAndOrderIsNullAndTeamActiveTrueOrderByTeamId(date);
        slot.ifPresent(item -> item.setOrder(order));
        return slot;
    }

    @Transactional
    public void release(Long orderId) {
        installSlotRepository.findByOrderId(orderId).ifPresent(slot -> {
            slot.setOrder(null);
            slot.setRemindedAt(null);
        });
    }

    private ResponseInstallSchedule toResponse(InstallSlot slot) {
        InstallTeam team = slot.getTeam();
        Order order = slot.getOrder();
        if (order == null) {
            return new ResponseInstallSchedule(slot.getWorkDate(), team.getId(), team.getName(),
                    null, null, null, null, null, null, null, null, null);
        }
        return new ResponseInstallSchedule(slot.getWorkDate(), team.getId(), team.getName(), order.getId(),
                order.getOrderCode(), order.getStatus(), OrderDetailService.receiverName(order),
                OrderDetailService.receiverPhone(order), OrderDetailService.fullAddress(order),
                order.getWard().getName() + ", " + order.getWard().getProvince().getName(), order.getNote(),
                order.getEstimatedArrivalAt());
    }
}
