package com.smartfurniture.controller.staff;

import com.smartfurniture.dto.installslot.ResponseInstallSchedule;
import com.smartfurniture.service.InstallSlotService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Nhân viên xem lịch của các đội lắp. */
@RestController
@RequestMapping("/api/staff/install-schedule")
@RequiredArgsConstructor
public class InstallScheduleController {

    private final InstallSlotService installSlotService;

    @GetMapping
    List<ResponseInstallSchedule> getSchedule(@RequestParam LocalDate fromDate, @RequestParam LocalDate toDate) {
        return installSlotService.getSchedule(fromDate, toDate);
    }
}
