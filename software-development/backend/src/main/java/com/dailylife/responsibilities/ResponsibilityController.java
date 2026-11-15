package com.dailylife.responsibilities;

import com.dailylife.responsibilities.dto.ResponsibilityRequest;
import com.dailylife.responsibilities.dto.ResponsibilityResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/responsibilities")
public class ResponsibilityController {

    private final ResponsibilityService responsibilities;

    public ResponsibilityController(ResponsibilityService responsibilities) {
        this.responsibilities = responsibilities;
    }

    @GetMapping
    public List<ResponsibilityResponse> list(@AuthenticationPrincipal UUID userId) {
        return responsibilities.list(userId);
    }

    @PostMapping
    public ResponseEntity<ResponsibilityResponse> create(@AuthenticationPrincipal UUID userId,
                                                         @Valid @RequestBody ResponsibilityRequest req) {
        ResponsibilityResponse r = responsibilities.create(userId, req);
        return ResponseEntity.created(URI.create("/api/v1/responsibilities/" + r.id())).body(r);
    }

    @GetMapping("/{id}")
    public ResponsibilityResponse get(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return responsibilities.get(userId, id);
    }

    @PatchMapping("/{id}")
    public ResponsibilityResponse update(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                         @Valid @RequestBody ResponsibilityRequest req) {
        return responsibilities.update(userId, id, req);
    }

    @PostMapping("/{id}/done")
    public ResponsibilityResponse done(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return responsibilities.markDone(userId, id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        responsibilities.delete(userId, id);
        return ResponseEntity.noContent().build();
    }
}
