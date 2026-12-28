package com.smartfurniture.controller.customer;

import com.smartfurniture.dto.eventlog.RequestTrackEvent;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.service.EventLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Nhận hành vi của người xem do giao diện gửi về. */
@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventLogService eventLogService;

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void track(@AuthenticationPrincipal CurrentUser user, @Valid @RequestBody RequestTrackEvent form,
               @RequestHeader(name = "User-Agent", required = false) String userAgent, HttpServletRequest request) {
        eventLogService.track(form, user, userAgent, request.getRemoteAddr());
    }
}
