package com.dailylife.inbox;

import com.dailylife.inbox.dto.ConvertRequest;
import com.dailylife.inbox.dto.InboxItemResponse;
import com.dailylife.inbox.dto.InboxRequest;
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
@RequestMapping("/api/v1/inbox")
public class InboxController {

    private final InboxService inbox;

    public InboxController(InboxService inbox) {
        this.inbox = inbox;
    }

    @GetMapping
    public List<InboxItemResponse> waiting(@AuthenticationPrincipal UUID userId) {
        return inbox.waiting(userId);
    }

    @PostMapping
    public ResponseEntity<InboxItemResponse> capture(@AuthenticationPrincipal UUID userId,
                                                     @Valid @RequestBody InboxRequest req) {
        InboxItemResponse item = inbox.capture(userId, req.text());
        return ResponseEntity.created(URI.create("/api/v1/inbox/" + item.id())).body(item);
    }

    @PatchMapping("/{id}")
    public InboxItemResponse edit(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                  @Valid @RequestBody InboxRequest req) {
        return inbox.edit(userId, id, req.text());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        inbox.delete(userId, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/convert")
    public InboxItemResponse convert(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
                                     @Valid @RequestBody ConvertRequest req) {
        return inbox.convert(userId, id, req);
    }
}
