package com.atelier.community;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;

import static org.springframework.http.HttpStatus.*;

@Component
@RequiredArgsConstructor
public class RequestMember {
    private final CommunityAccess access;

    public Long viewer(Principal principal) {
        if (principal == null) return null;
        try {
            return access.activeMember(Long.valueOf(principal.getName())).id();
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(UNAUTHORIZED);
        }
    }

    public long require(Principal principal) {
        Long id = viewer(principal);
        if (id == null) throw new ResponseStatusException(UNAUTHORIZED);
        return id;
    }

    public long admin(Principal principal) {
        var actor = access.activeMember(viewer(principal));
        if (!actor.admin()) throw new ResponseStatusException(FORBIDDEN);
        return actor.id();
    }
}
