package com.dailylife.planner;

import com.dailylife.calendar.dto.EventResponse;
import com.dailylife.planner.dto.AcceptPlanRequest;
import com.dailylife.planner.dto.PlanResponse;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/planner")
public class PlannerController {

    private final PlannerService planner;

    public PlannerController(PlannerService planner) {
        this.planner = planner;
    }

    /** A suggested schedule for the day (default: today in the user's timezone). Saves nothing. */
    @GetMapping("/day")
    public PlanResponse suggest(@AuthenticationPrincipal UUID userId,
                                @RequestParam(required = false)
                                @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return planner.suggest(userId, date);
    }

    @PostMapping("/day/accept")
    public List<EventResponse> accept(@AuthenticationPrincipal UUID userId,
                                      @Valid @RequestBody AcceptPlanRequest req) {
        return planner.accept(userId, req);
    }
}
