package com.bkseducate.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.bkseducate.service.RentalService;
import com.bkseducate.web.dto.Dtos.DamageRequest;
import com.bkseducate.web.dto.Dtos.DamageResponse;
import com.bkseducate.web.dto.Dtos.PaymentRequest;
import com.bkseducate.web.dto.Dtos.PaymentResponse;
import com.bkseducate.web.dto.Dtos.RentalRequest;
import com.bkseducate.web.dto.Dtos.RentalResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/rentals")
public class RentalController {

    private final RentalService rentals;

    public RentalController(RentalService rentals) {
        this.rentals = rentals;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RentalResponse rent(Authentication auth, @Valid @RequestBody RentalRequest req) {
        return rentals.rent(auth.getName(), req);
    }

    @GetMapping
    public List<RentalResponse> list(Authentication auth) {
        return rentals.list(auth.getName());
    }

    @GetMapping("/{id}")
    public RentalResponse get(Authentication auth, @PathVariable String id) {
        return rentals.get(auth.getName(), id);
    }

    @PostMapping("/{id}/return")
    public RentalResponse giveBack(@PathVariable String id) {
        return rentals.giveBack(id);
    }

    @PostMapping("/{id}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse pay(Authentication auth, @PathVariable String id, @Valid @RequestBody PaymentRequest req) {
        return rentals.pay(auth.getName(), id, req);
    }

    @PostMapping("/{id}/damages")
    @ResponseStatus(HttpStatus.CREATED)
    public DamageResponse reportDamage(@PathVariable String id, @Valid @RequestBody DamageRequest req) {
        return rentals.reportDamage(id, req);
    }
}
