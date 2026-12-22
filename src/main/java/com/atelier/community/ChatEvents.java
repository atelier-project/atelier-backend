package com.atelier.community;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Component
class ChatEvents {
    record Changed(long first, long second, boolean market) {}
    record Listener(long user, SseEmitter stream) {}
    private final Set<Listener> clients = ConcurrentHashMap.newKeySet();

    SseEmitter subscribe(long user) {
        var stream = new SseEmitter(120000L);
        var client = new Listener(user, stream);
        clients.add(client);
        stream.onCompletion(() -> clients.remove(client));
        stream.onTimeout(stream::complete);
        stream.onError(error -> clients.remove(client));
        notifyClient(client, false);
        return stream;
    }

    // Only invalidate caches. Actual data always requires an authenticated REST request.
    @TransactionalEventListener
    void changed(Changed event) {
        for (var client : clients) {
            if (client.user == event.first || client.user == event.second) notifyClient(client, event.market);
        }
    }

    private void notifyClient(Listener client, boolean market) {
        try {
            client.stream.send(market ? "market" : "refresh");
        } catch (Exception disconnected) {
            clients.remove(client);
        }
    }
}
