package com.atelier.common;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 컨트롤러 파라미터(LoginMember)에 붙여 세션의 로그인 회원을 주입한다.
 * required=true(기본)이면 비로그인 시 401, false이면 null을 주입한다.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Auth {
    boolean required() default true;
}
