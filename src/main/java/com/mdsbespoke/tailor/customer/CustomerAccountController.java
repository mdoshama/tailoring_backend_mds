package com.mdsbespoke.tailor.customer;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in customer's own profile. Needs the CUSTOMER role (see SecurityConfig). */
@RestController
@RequestMapping("/api/v1/me")
public class CustomerAccountController {

    public record ProfileUpdate(
            @Size(max = 120) String fullName,
            @Size(max = 32) @Pattern(regexp = "^$|^[+0-9 ()-]{6,32}$", message = "Enter a valid phone number.") String phone) {
    }

    private final CurrentCustomer current;

    public CustomerAccountController(CurrentCustomer current) {
        this.current = current;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public CustomerProfile me(Authentication authentication) {
        return CustomerProfile.of(current.require(authentication));
    }

    @PutMapping
    @Transactional
    public CustomerProfile update(@Valid @RequestBody ProfileUpdate body, Authentication authentication) {
        Customer customer = current.require(authentication);
        customer.setFullName(StringUtils.hasText(body.fullName()) ? body.fullName().trim() : null);
        customer.setPhone(StringUtils.hasText(body.phone()) ? body.phone().trim() : null);
        return CustomerProfile.of(customer);
    }
}
