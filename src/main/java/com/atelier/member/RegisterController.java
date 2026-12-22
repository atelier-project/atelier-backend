package com.atelier.member;

import com.atelier.common.Validators;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class RegisterController {
    private final MemberService memberService;
    private final MemberMapper memberMapper;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> register(@RequestBody SignupRequest body) {
        return Map.of("id", memberService.signup(body));
    }

    @GetMapping("/nicknames/{nickname}/availability")
    public Map<String, Boolean> nicknameAvailability(@PathVariable String nickname) {
        Validators.nickname(nickname);
        return Map.of("available", memberMapper.countByNickname(nickname, null) == 0);
    }
}
