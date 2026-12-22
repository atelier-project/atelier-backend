package com.atelier.community;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@Profile("local")
@ConditionalOnProperty(name = "atelier.demo.enabled", havingValue = "true")
@RequiredArgsConstructor
class DemoTradePaymentController {
    private final RequestMember members;
    private final TradeService trades;
    record Result(boolean approved) {}

    @PostMapping("/market/orders/{id}/demo-payment")
    TradeService.Order pay(Principal principal, @PathVariable long id,
                           @RequestHeader("Idempotency-Key") String key, @RequestBody Result result) {
        return trades.demoPayment(members.require(principal), id, key, result.approved());
    }

    @PostMapping("/market/orders/{id}/demo-refund")
    TradeService.Order refund(Principal principal, @PathVariable long id,
                              @RequestHeader("Idempotency-Key") String key) {
        return trades.demoRefund(members.require(principal), id, key);
    }
}
