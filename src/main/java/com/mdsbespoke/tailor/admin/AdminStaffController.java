package com.mdsbespoke.tailor.admin;

import com.mdsbespoke.tailor.admin.StaffService.NewStaff;
import com.mdsbespoke.tailor.admin.StaffService.PasswordReset;
import com.mdsbespoke.tailor.admin.StaffService.StaffUpdate;
import com.mdsbespoke.tailor.admin.StaffService.StaffView;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The team: admins add staff, set their role and switch accounts on or off. ADMIN role only (see SecurityConfig). */
@RestController
@RequestMapping("/api/v1/admin/staff")
public class AdminStaffController {

    private final StaffService service;
    private final CurrentStaff current;

    public AdminStaffController(StaffService service, CurrentStaff current) {
        this.service = service;
        this.current = current;
    }

    @GetMapping
    List<StaffView> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    StaffView create(@Valid @RequestBody NewStaff in) {
        return service.create(in);
    }

    @PutMapping("/{id}")
    StaffView update(@PathVariable UUID id, @Valid @RequestBody StaffUpdate in, Authentication authentication) {
        return service.update(current.require(authentication), id, in);
    }

    @PutMapping("/{id}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void resetPassword(@PathVariable UUID id, @Valid @RequestBody PasswordReset in) {
        service.resetPassword(id, in);
    }
}
