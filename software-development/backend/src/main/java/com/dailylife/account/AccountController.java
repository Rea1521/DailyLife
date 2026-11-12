package com.dailylife.account;

import com.dailylife.account.dto.DeleteAccountRequest;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me")
public class AccountController {

    private final AccountService account;

    public AccountController(AccountService account) {
        this.account = account;
    }

    /** FR-AUTH-09: downloads as dailylife-export-YYYY-MM-DD.json. */
    @GetMapping("/export")
    public ResponseEntity<Map<String, Object>> export(@AuthenticationPrincipal UUID userId) {
        String name = "dailylife-export-" + LocalDate.now(ZoneOffset.UTC) + ".json";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + name + "\"")
                .body(account.export(userId));
    }

    /** FR-AUTH-10: requires the current password; the account can be restored for 30 days. */
    @DeleteMapping
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UUID userId,
                                       @Valid @RequestBody DeleteAccountRequest req) {
        account.requestDeletion(userId, req.password());
        return ResponseEntity.noContent().build();
    }
}
