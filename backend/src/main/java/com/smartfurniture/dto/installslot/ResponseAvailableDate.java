package com.smartfurniture.dto.installslot;

import java.time.LocalDate;

/** Một ngày còn nhận lắp và số đội còn trống trong ngày đó. */
public record ResponseAvailableDate(
        LocalDate workDate,
        long freeTeams
) {
}
