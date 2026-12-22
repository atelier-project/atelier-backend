package com.atelier.community;

import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/market")
@RequiredArgsConstructor
public class TradeController {
    private final RequestMember members;
    private final TradeService trades;
    private final UploadStore uploads;

    record Offer(int amount) {}
    record PublicBid(long id, int amount, java.time.LocalDateTime createdAt) {}

    @GetMapping("/trades")
    List<TradeService.View> list(@RequestParam(defaultValue = "0") int page) { return trades.list(page); }

    @GetMapping("/trades/{id}")
    TradeService.View detail(@PathVariable long id) { return trades.detail(id); }

    @PostMapping("/trades")
    @ResponseStatus(HttpStatus.CREATED)
    TradeService.View create(Principal principal, @RequestBody TradeService.Draft draft) {
        return trades.write(members.require(principal), null, draft);
    }

    @PutMapping("/trades/{id}")
    TradeService.View update(Principal principal, @PathVariable long id, @RequestBody TradeService.Draft draft) {
        return trades.write(members.require(principal), id, draft);
    }

    @PostMapping("/trades/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancel(Principal principal, @PathVariable long id) { trades.cancel(members.require(principal), id); }

    @PostMapping("/trades/images")
    @ResponseStatus(HttpStatus.CREATED)
    UploadStore.Uploaded upload(Principal principal, @RequestParam MultipartFile file) throws IOException {
        return uploads.upload(members.require(principal), UploadStore.Kind.MARKET_IMAGE, file);
    }

    @GetMapping("/trades/{id}/images/{fileId}")
    ResponseEntity<Resource> image(@PathVariable long id, @PathVariable long fileId) {
        return uploads.marketDownload(id, fileId);
    }

    @PostMapping("/trades/{id}/bids")
    @ResponseStatus(HttpStatus.CREATED)
    TradeService.Bid bid(Principal principal, @PathVariable long id, @RequestHeader("Idempotency-Key") String key,
                         @RequestBody Offer offer) {
        return trades.bid(members.require(principal), id, offer.amount(), key);
    }

    @GetMapping("/trades/{id}/bids")
    List<PublicBid> bids(@PathVariable long id, @RequestParam(defaultValue = "9223372036854775807") long before) {
        return trades.bids(id, before).stream().map(b -> new PublicBid(b.id(), b.amount(), b.createdAt())).toList();
    }

    @PostMapping("/trades/{id}/orders")
    @ResponseStatus(HttpStatus.CREATED)
    TradeService.Order reserve(Principal principal, @PathVariable long id, @RequestHeader("Idempotency-Key") String key) {
        return trades.reserve(members.require(principal), id, key);
    }

    @GetMapping("/orders/{id}")
    TradeService.Order order(Principal principal, @PathVariable long id) {
        return trades.visibleOrder(members.require(principal), id);
    }

    @GetMapping("/orders/me")
    List<TradeService.Order> myOrders(Principal principal,
                                    @RequestParam(defaultValue = "9223372036854775807") long before) {
        return trades.myOrders(members.require(principal), before);
    }
}
