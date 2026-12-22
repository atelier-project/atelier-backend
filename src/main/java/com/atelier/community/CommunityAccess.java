package com.atelier.community;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.*;

@Component
@RequiredArgsConstructor
class CommunityAccess {
    private final AccessMapper mapper;

    record Actor(long id, boolean admin) {
        void requireOwner(long owner, boolean deleting) {
            if (id != owner && !(deleting && admin)) throw new ResponseStatusException(FORBIDDEN);
        }
    }

    Actor activeMember(Long authenticatedId) {
        if (authenticatedId == null) throw new ResponseStatusException(UNAUTHORIZED);
        var role = mapper.findActiveRole(authenticatedId);
        if (role == null) throw new ResponseStatusException(UNAUTHORIZED);
        return new Actor(authenticatedId, "ADMIN".equals(role));
    }

    GeneralPost visiblePost(long id) {
        return findPost(id, false);
    }

    GeneralPost lockVisiblePost(long id) {
        return findPost(id, true);
    }

    long activeMemberId(String nickname) {
        Long id = mapper.findActiveMemberIdByNickname(nickname);
        if (id == null) throw new ResponseStatusException(NOT_FOUND);
        return id;
    }

    private GeneralPost findPost(long id, boolean lock) {
        var post = mapper.findVisiblePost(id, lock);
        if (post == null) throw new ResponseStatusException(NOT_FOUND);
        return post;
    }
}
