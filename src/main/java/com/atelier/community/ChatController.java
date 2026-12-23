package com.atelier.community;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
class ChatController {
    private final ChatMapper db;
    private final RequestMember members;
    private final CommunityAccess access;
    private final PostService posts;
    private final ChatEvents events;
    private final ApplicationEventPublisher publisher;

    @GetMapping(value="/events", produces="text/event-stream")
    SseEmitter events(Principal principal) {
        return events.subscribe(members.require(principal));
    }

    @GetMapping("/history")
    List<ChatMapper.Activity> history(Principal principal) {
        return db.history(members.require(principal));
    }

    @GetMapping("/rooms")
    List<ChatMapper.Summary> rooms(Principal principal) {
        return db.rooms(members.require(principal)).stream().map(r -> new ChatMapper.Summary(
            r.id(), r.peer(), r.name(), ScreenResponse.avatar(r.peer(), r.avatar()), r.postId(), r.title(),
            r.kind(), r.preview(), r.sentAt(), r.unread(), r.peerRead(), r.selected())).toList();
    }

    record Target(long peer, Long postId) {}
    record Text(String body) {}

    private long create(long me, long peer, Long post) {
        if (me == peer) throw new ResponseStatusException(BAD_REQUEST);
        access.activeMember(peer);
        long low = Math.min(me, peer), high = Math.max(me, peer);
        db.create(low, high, post, me);
        return db.find(low, high, post);
    }

    @PostMapping("/rooms")
    @Transactional
    long open(Principal principal, @RequestBody Target target) {
        long me = members.require(principal);
        if (target.postId != null && listing(target.postId).seller() != target.peer)
            throw new ResponseStatusException(BAD_REQUEST);
        return create(me, target.peer, target.postId);
    }

    private ChatMapper.Room room(long id, long me) {
        var room = db.lock(id, me);
        if (room == null) throw new ResponseStatusException(NOT_FOUND);
        access.activeMember(room.peer(me));
        if (room.postId() != null) access.visiblePost(room.postId());
        return room;
    }

    @GetMapping("/rooms/{id}")
    @Transactional
    List<ChatMapper.Message> messages(Principal principal, @PathVariable long id,
                                      @RequestParam(defaultValue="9223372036854775807") long before) {
        room(id, members.require(principal));
        return db.messages(id, before).reversed();
    }

    @PostMapping("/rooms/{id}")
    @Transactional
    @ResponseStatus(NO_CONTENT)
    void send(Principal principal, @PathVariable long id, @RequestBody Text text) {
        long me = members.require(principal);
        var room = room(id, me);
        if (text.body == null || text.body.isBlank() || text.body.length() > 1000)
            throw new ResponseStatusException(BAD_REQUEST);
        db.send(id, me, text.body.strip());
        publisher.publishEvent(new ChatEvents.Changed(me, room.peer(me), false));
    }

    @PutMapping("/rooms/{id}/read")
    @Transactional
    @ResponseStatus(NO_CONTENT)
    void read(Principal principal, @PathVariable long id, @RequestParam long through) {
        long me = members.require(principal);
        var room = room(id, me);
        db.read(id, me, through);
        publisher.publishEvent(new ChatEvents.Changed(me, room.peer(me), false));
    }

    private ChatMapper.Listing listing(long post) {
        var item = db.listing(post);
        if (item == null) throw new ResponseStatusException(NOT_FOUND);
        access.activeMember(item.seller());
        return item;
    }

    @PutMapping("/rooms/{id}/deal")
    @Transactional
    @ResponseStatus(NO_CONTENT)
    void deal(Principal principal, @PathVariable long id, @RequestParam String action) {
        long me = members.require(principal);
        var room = room(id, me);
        if (room.postId() == null) throw new ResponseStatusException(BAD_REQUEST);
        long post = room.postId(), buyer = room.peer(me);
        var item = listing(post);
        if (item.seller() != me) throw new ResponseStatusException(FORBIDDEN);
        boolean auction = item.kind().equals("auction");
        if (item.done() || (auction && item.endsAt().isAfter(PostService.now())
                && !java.util.Objects.equals(item.amount(),item.buyNow()))) throw new ResponseStatusException(CONFLICT);
        String notice;
        if ("reserve".equals(action) && !auction && item.buyer() == null) {
            db.deal(post, buyer, item.price(), false);
            notice = "작품을 예약했습니다.";
        } else if (item.buyer() != null && item.buyer() == buyer && "complete".equals(action)) {
            db.deal(post, buyer, item.amount(), true);
            notice = "거래를 완료했습니다.";
        } else if (!auction && item.buyer() != null && item.buyer() == buyer && "cancel".equals(action)) {
            db.deal(post, null, null, false);
            notice = "예약을 취소했습니다.";
        } else throw new ResponseStatusException(CONFLICT);
        db.send(id, me, notice);
        publisher.publishEvent(new ChatEvents.Changed(me, buyer, true));
    }

    @GetMapping("/listings/{post}/bids")
    List<ChatMapper.Offer> bids(Principal principal, @PathVariable long post) {
        access.visiblePost(post);
        return db.offers(post, members.viewer(principal));
    }

    @PostMapping("/listings/{post}/bids")
    @Transactional
    long bid(Principal principal, @PathVariable long post, @RequestParam int amount) {
        long me = members.require(principal);
        var item = listing(post);
        int current = item.amount() == null ? item.price() : item.amount();
        boolean instant = item.buyNow() != null && amount == item.buyNow();
        if (!"auction".equals(item.kind()) || !item.endsAt().isAfter(PostService.now())
                || amount <= current || (!instant && amount < current + 1000L)
                || (item.buyNow() != null && amount > item.buyNow())) throw new ResponseStatusException(CONFLICT);
        long id = create(me, item.seller(), post);
        db.bid(post, me, amount);
        db.deal(post, me, amount, false);
        if (instant) db.send(id, me, "즉시 구매를 신청했습니다.");
        publisher.publishEvent(new ChatEvents.Changed(me, item.seller(), true));
        return id;
    }

    record Draft(String title, String description, List<Long> imageIds, String kind, int price,
                 Integer buyNow, LocalDateTime endsAt, String dimensions, String condition, String delivery, String place) {}

    @PostMapping("/listings")
    @Transactional
    long publish(Principal principal, @RequestBody Draft draft) {
        long me = members.require(principal);
        boolean auction = "auction".equals(draft.kind);
        if ((!auction && !"sale".equals(draft.kind)) || draft.price < 1000 || draft.price > 1000000000 || draft.imageIds == null
                || draft.imageIds.isEmpty() || (auction && (draft.endsAt == null || !draft.endsAt.isAfter(PostService.now())))
                || (!auction && (draft.endsAt != null || draft.buyNow != null))
                || (draft.buyNow != null && draft.buyNow <= draft.price)) throw new ResponseStatusException(BAD_REQUEST);
        long id = posts.save(me, null, draft.title, draft.description, draft.imageIds);
        db.publish(id, draft);
        db.specs(id, draft);
        return id;
    }
}
