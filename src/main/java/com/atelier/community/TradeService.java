package com.atelier.community;

import com.atelier.common.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
class TradeService {
    private final JdbcTemplate db;
    private final UploadStore uploads;

    record Listing(long id, long sellerId, String kind, String status, String title, String description,
                   int price, int minimumStep, Integer buyNow, LocalDateTime startsAt, LocalDateTime endsAt,
                   Long highestBidId, Integer highestAmount, Long activeOrderId,
                   LocalDateTime createdAt, LocalDateTime updatedAt) {}
    record Draft(String kind, String title, String description, int price, Integer minimumStep,
                 Integer buyNow, LocalDateTime startsAt, LocalDateTime endsAt, List<Long> imageIds) {}
    record Bid(long id, long listingId, long bidderId, int amount, LocalDateTime createdAt) {}
    record Order(long id, long listingId, long buyerId, String source, String status, int amount,
                 LocalDateTime dueAt, LocalDateTime createdAt) {}
    record Photo(long id) {}
    record View(Listing listing, List<String> images, List<Long> imageIds, LocalDateTime serverTime, Long minimumBid) {}
    record Payment(long orderId, String requestKey, String outcome, int amount) {}

    private <T> List<T> rows(Class<T> type, String sql, Object... args) {
        return db.query(sql, new DataClassRowMapper<>(type), args);
    }

    private long insert(String sql, Object... args) {
        var holder = new GeneratedKeyHolder();
        db.update(connection -> {
            var statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < args.length; i++) statement.setObject(i + 1, args[i]);
            return statement;
        }, holder);
        return holder.getKey().longValue();
    }

    private Listing listing(long id, boolean lock) {
        return rows(Listing.class, "SELECT * FROM trade_listing WHERE id=?" + (lock ? " FOR UPDATE" : ""), id)
                .stream().findFirst().orElseThrow(() -> ApiException.notFound("Artwork listing not found"));
    }

    private Order order(long id, boolean lock) {
        return rows(Order.class, "SELECT * FROM trade_order WHERE id=?" + (lock ? " FOR UPDATE" : ""), id)
                .stream().findFirst().orElseThrow(() -> ApiException.notFound("Order not found"));
    }

    @Transactional(readOnly = true)
    View detail(long id) {
        return view(listing(id, false));
    }

    private View view(Listing listing) {
        var photos = rows(Photo.class, """
                SELECT id FROM upload_file WHERE target_type='MARKET_IMAGE' AND target_id=? ORDER BY sort_order,id
                """, listing.id()).stream().map(Photo::id).toList();
        return new View(listing, photos.stream().map(id -> ScreenResponse.url("/market/trades/" + listing.id() + "/images/" + id)).toList(),
                photos, PostService.now(), auction(listing) ? minimum(listing) : null);
    }

    @Transactional(readOnly = true)
    List<View> list(int page) {
        if (page < 0) throw ApiException.badRequest("Invalid page");
        return rows(Listing.class, "SELECT * FROM trade_listing WHERE status<>'CANCELLED' ORDER BY created_at DESC,id DESC LIMIT 24 OFFSET ?",
                (long) page * 24).stream().map(this::view).toList();
    }

    private static int validate(Draft d, LocalDateTime now) {
        int step = d.minimumStep() == null ? 1000 : d.minimumStep();
        if (!("SALE".equals(d.kind()) || "AUCTION".equals(d.kind())) || d.title() == null || d.title().isBlank()
                || d.title().length() > 100 || d.description() == null || d.description().length() > 2000
                || d.price() < 1000 || d.price() > 1_000_000_000 || step < 1 || step > 1_000_000_000
                || d.imageIds() == null || d.imageIds().isEmpty() || d.imageIds().size() > 10) {
            throw ApiException.badRequest("Invalid listing");
        }
        if ("AUCTION".equals(d.kind())) {
            if (d.startsAt() == null || d.endsAt() == null || !d.endsAt().isAfter(now)
                    || !d.endsAt().isAfter(d.startsAt())
                    || (d.buyNow() != null && (d.buyNow() <= d.price() || d.buyNow() > 1_000_000_000))) {
                throw ApiException.badRequest("Invalid auction terms");
            }
        } else if (d.startsAt() != null || d.endsAt() != null || d.buyNow() != null) {
            throw ApiException.badRequest("Sale cannot contain auction terms");
        }
        return step;
    }

    View write(long actor, Long id, Draft draft) {
        Listing previous = id == null ? null : listing(id, true);
        LocalDateTime now = PostService.now();
        if (previous != null) {
            requireEditable(previous, actor, now);
            if (!previous.kind().equals(draft.kind())) throw ApiException.conflict("Listing type cannot change");
        }
        int step = validate(draft, now);
        String status = draft.kind().equals("SALE") ? "AVAILABLE" : draft.startsAt().isAfter(now) ? "SCHEDULED" : "ACTIVE";
        long target;
        if (id == null) {
            target = insert("""
                    INSERT INTO trade_listing(seller_id,kind,status,title,description,price,minimum_step,buy_now,starts_at,ends_at,created_at,updated_at)
                    VALUES (?,?,?,?,?,?,?,?,?,?,?,?)
                    """, actor, draft.kind(), status, draft.title().strip(), draft.description(), draft.price(),
                    step, draft.buyNow(), draft.startsAt(), draft.endsAt(), now, now);
        } else {
            target = id;
            db.update("""
                    UPDATE trade_listing SET status=?,title=?,description=?,price=?,minimum_step=?,buy_now=?,starts_at=?,ends_at=?,updated_at=? WHERE id=?
                    """, status, draft.title().strip(), draft.description(), draft.price(), step,
                    draft.buyNow(), draft.startsAt(), draft.endsAt(), now, id);
        }
        uploads.link(actor, UploadStore.Kind.MARKET_IMAGE, target, draft.imageIds());
        return view(listing(target, false));
    }

    void cancel(long actor, long id) {
        requireEditable(listing(id, true), actor, PostService.now());
        updateState(id, "CANCELLED", null);
    }

    private static void requireEditable(Listing listing, long actor, LocalDateTime now) {
        if (listing.sellerId() != actor) throw ApiException.forbidden("Only the seller can change the listing");
        if (!listing.status().equals("AVAILABLE")
                && !(listing.status().equals("SCHEDULED") && now.isBefore(listing.startsAt()))) {
            throw ApiException.conflict("Listing can no longer be changed");
        }
    }

    private static boolean auction(Listing listing) { return listing.kind().equals("AUCTION"); }

    private static long minimum(Listing listing) {
        return listing.highestAmount() == null ? listing.price() : (long) listing.highestAmount() + listing.minimumStep();
    }

    private static boolean live(Listing listing, LocalDateTime now) {
        return auction(listing) && List.of("SCHEDULED", "ACTIVE").contains(listing.status())
                && !now.isBefore(listing.startsAt()) && now.isBefore(listing.endsAt());
    }

    private static String key(String raw) {
        if (raw == null || !raw.matches("[A-Za-z0-9._-]{1,93}")) throw ApiException.badRequest("Invalid Idempotency-Key");
        return "client-" + raw;
    }

    private static void buyer(Listing listing, long actor) {
        if (listing.sellerId() == actor) throw ApiException.forbidden("Seller cannot trade on own listing");
    }

    Bid bid(long actor, long id, int amount, String rawKey) {
        String request = key(rawKey);
        Listing locked = listing(id, true);
        buyer(locked, actor);
        var existing = rows(Bid.class, "SELECT * FROM trade_bid WHERE listing_id=? AND bidder_id=? AND request_key=?",
                id, actor, request);
        if (!existing.isEmpty()) {
            if (existing.getFirst().amount() != amount) throw ApiException.conflict("Idempotency key already used");
            return existing.getFirst();
        }
        LocalDateTime now = PostService.now();
        if (!live(locked, now)) throw ApiException.conflict("Auction is not active");
        if (amount < minimum(locked) || amount > 1_000_000_000
                || (locked.highestBidId() == null && locked.buyNow() != null && amount >= locked.buyNow())) {
            throw ApiException.conflict("Bid amount no longer accepted");
        }
        long bidId = insert("INSERT INTO trade_bid(listing_id,bidder_id,amount,request_key,created_at) VALUES (?,?,?,?,?)",
                id, actor, amount, request, now);
        db.update("UPDATE trade_listing SET highest_bid_id=?,highest_amount=?,status='ACTIVE',updated_at=? WHERE id=?",
                bidId, amount, now, id);
        return new Bid(bidId, id, actor, amount, now);
    }

    @Transactional(readOnly = true)
    List<Bid> bids(long id, long before) {
        if (!auction(listing(id, false))) throw ApiException.notFound("Auction not found");
        return rows(Bid.class, "SELECT * FROM trade_bid WHERE listing_id=? AND id<? ORDER BY id DESC LIMIT 30", id, before);
    }

    Order reserve(long actor, long id, String rawKey) {
        String request = key(rawKey);
        Listing locked = listing(id, true);
        buyer(locked, actor);
        var existing = rows(Order.class, "SELECT * FROM trade_order WHERE listing_id=? AND buyer_id=? AND request_key=?",
                id, actor, request);
        if (!existing.isEmpty()) return existing.getFirst();
        LocalDateTime now = PostService.now();
        if (auction(locked)) {
            if (!live(locked, now) || locked.buyNow() == null || locked.highestBidId() != null) {
                throw ApiException.conflict("Buy now is unavailable");
            }
        } else if (!locked.status().equals("AVAILABLE")) throw ApiException.conflict("Artwork is not available");
        long orderId = createOrder(locked, actor, auction(locked) ? "BUY_NOW" : "SALE",
                auction(locked) ? locked.buyNow() : locked.price(), request, now, now.plusMinutes(15));
        updateState(id, "RESERVED", orderId);
        return order(orderId, false);
    }

    private long createOrder(Listing listing, long actor, String source, int amount, String key,
                             LocalDateTime now, LocalDateTime due) {
        return insert("""
                INSERT INTO trade_order(listing_id,buyer_id,source,status,amount,due_at,created_at,request_key)
                VALUES (?,?,?,'PENDING',?,?,?,?)
                """, listing.id(), actor, source, amount, due, now, key);
    }

    private void updateState(long id, String status, Long orderId) {
        db.update("UPDATE trade_listing SET status=?,active_order_id=?,updated_at=? WHERE id=?",
                status, orderId, PostService.now(), id);
    }

    @Transactional(readOnly = true)
    Order visibleOrder(long actor, long id) {
        Order order = order(id, false);
        if (order.buyerId() != actor && listing(order.listingId(), false).sellerId() != actor) {
            throw ApiException.forbidden("Order belongs to another member");
        }
        return order;
    }

    void settleAuction(long id) {
        Listing locked = listing(id, true);
        LocalDateTime now = PostService.now();
        if (!auction(locked) || !List.of("ACTIVE", "SCHEDULED").contains(locked.status())
                || now.isBefore(locked.endsAt())) return;
        if (locked.highestBidId() == null) {
            updateState(id, "UNSOLD", null);
            return;
        }
        var highest = rows(Bid.class, "SELECT * FROM trade_bid WHERE id=? AND listing_id=?", locked.highestBidId(), id).getFirst();
        long order = createOrder(locked, highest.bidderId(), "AWARD", highest.amount(),
                "system-award", now, now.plusHours(24));
        updateState(id, "AWARDED", order);
    }

    void expire(long orderId) {
        Order candidate = order(orderId, false);
        Listing locked = listing(candidate.listingId(), true);
        Order current = order(orderId, true);
        LocalDateTime now = PostService.now();
        if (!"PENDING".equals(current.status()) || now.isBefore(current.dueAt())) return;
        release(locked, current, "EXPIRED", now);
    }

    private void release(Listing listing, Order order, String status, LocalDateTime now) {
        if (!Long.valueOf(order.id()).equals(listing.activeOrderId())) throw ApiException.conflict("Order is inactive");
        db.update("UPDATE trade_order SET status=? WHERE id=?", status, order.id());
        String next = switch (order.source()) {
            case "AWARD" -> "DEFAULTED";
            case "BUY_NOW" -> now.isBefore(listing.endsAt()) ? "ACTIVE" : "UNSOLD";
            default -> "AVAILABLE";
        };
        updateState(listing.id(), next, null);
    }

    Order demoPayment(long actor, long id, String rawKey, boolean approve) {
        String request = key(rawKey);
        Order candidate = order(id, false);
        Listing locked = listing(candidate.listingId(), true);
        Order current = order(id, true);
        if (current.buyerId() != actor) throw ApiException.forbidden("Only the buyer can pay");
        String outcome = approve ? "APPROVED" : "FAILED";
        var payment = rows(Payment.class, "SELECT * FROM trade_demo_payment WHERE order_id=?", id);
        if (!payment.isEmpty()) {
            var saved = payment.getFirst();
            if (!saved.requestKey().equals(request) || !saved.outcome().equals(outcome)) {
                throw ApiException.conflict("Payment already recorded");
            }
            return current;
        }
        LocalDateTime now = PostService.now();
        if (!"PENDING".equals(current.status()) || !now.isBefore(current.dueAt())
                || !Long.valueOf(id).equals(locked.activeOrderId())) throw ApiException.conflict("Order is inactive");
        db.update("INSERT INTO trade_demo_payment VALUES (?,?,?,?,?)", id, request, outcome, current.amount(), now);
        if (approve) {
            db.update("UPDATE trade_order SET status='PAID' WHERE id=?", id);
            updateState(locked.id(), auction(locked) ? "COMPLETED" : "SOLD", id);

        } else {
            release(locked, current, "FAILED", now);
        }
        return order(id, false);
    }

    Order demoRefund(long seller, long orderId, String rawKey) {
        String request = key(rawKey);
        Order candidate = order(orderId, false);
        Listing locked = listing(candidate.listingId(), true);
        Order current = order(orderId, true);
        if (locked.sellerId() != seller) throw ApiException.forbidden("Only the seller can refund");
        var prior = db.queryForList("SELECT request_key FROM trade_demo_refund WHERE order_id=?", String.class, orderId);
        if (!prior.isEmpty()) {
            if (!prior.getFirst().equals(request)) throw ApiException.conflict("Refund already recorded");
            return current;
        }
        if (!"PAID".equals(current.status())) throw ApiException.conflict("Order has no approved payment");
        db.update("INSERT INTO trade_demo_refund VALUES (?,?,?,?)", orderId, request, current.amount(), PostService.now());
        db.update("UPDATE trade_order SET status='REFUNDED' WHERE id=?", orderId);
        return order(orderId, false);
    }

    @Transactional(readOnly = true)
    List<Order> myOrders(long actor, long before) {
        return rows(Order.class, """
                SELECT o.* FROM trade_order o JOIN trade_listing l ON l.id=o.listing_id
                WHERE (o.buyer_id=? OR l.seller_id=?) AND o.id<? ORDER BY o.id DESC LIMIT 30
                """, actor, actor, before);
    }
}
