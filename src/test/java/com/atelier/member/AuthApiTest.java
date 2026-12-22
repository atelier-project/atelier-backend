package com.atelier.member;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import com.atelier.common.SessionPrincipalFilter;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class AuthApiTest {
    @Autowired WebApplicationContext context;
    @MockitoBean NotificationSender sender;

    @Test
    void 가입하고_로그인한_세션으로_게시글을_쓴다() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(new SessionPrincipalFilter()).build();
        verifyContact(mvc, "phone", "01099998888", VerificationType.PHONE);
        verifyContact(mvc, "email", "auth-test@example.invalid", VerificationType.EMAIL);
        mvc.perform(get("/nicknames/auth_tester/availability")).andExpect(jsonPath("$.available").value(true));
        mvc.perform(post("/register").contentType("application/json").content("""
                {"phone":"01099998888","email":"auth-test@example.invalid","password":"password1",
                 "nickname":"auth_tester","name":"tester","birthDate":"2000-01-01","agreedToTerms":true}
                """)).andExpect(status().isCreated());

        var result = mvc.perform(post("/login").contentType("application/json")
                        .content("{\"identifier\":\"auth_tester\",\"password\":\"password1\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.member.name").value("auth_tester")).andReturn();
        var session = (MockHttpSession) result.getRequest().getSession(false);

        mvc.perform(get("/me").session(session)).andExpect(jsonPath("$.member.id").isString());
        mvc.perform(post("/posts").session(session).contentType("application/json")
                .content("{\"title\":\"t\",\"description\":\"d\"}")).andExpect(status().isCreated());
        mvc.perform(post("/logout").session(session)).andExpect(status().isNoContent());
        mvc.perform(get("/me")).andExpect(status().isUnauthorized());
    }

    private void verifyContact(MockMvc mvc, String channel, String value, VerificationType type) throws Exception {
        mvc.perform(post("/verifications/" + channel).contentType("application/json")
                .content("{\"value\":\"" + value + "\"}")).andExpect(status().isNoContent());
        var code = ArgumentCaptor.forClass(String.class);
        verify(sender).sendCode(eq(type), anyString(), code.capture());
        mvc.perform(post("/verifications/" + channel + "/verify").contentType("application/json")
                        .content("{\"value\":\"" + value + "\",\"code\":\"" + code.getValue() + "\"}"))
                .andExpect(status().isNoContent());
    }
}
