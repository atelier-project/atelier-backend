package com.atelier.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ValidatorsTest {

    @Test
    void 닉네임은_영문소문자_숫자_밑줄_점만_3에서_26자() {
        assertThatCode(() -> Validators.nickname("artist_a.01")).doesNotThrowAnyException();
        assertThatThrownBy(() -> Validators.nickname("ab")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Validators.nickname("Artist")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Validators.nickname(".artist")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Validators.nickname("artist.")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Validators.nickname("art..ist")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Validators.nickname("a".repeat(27))).isInstanceOf(ApiException.class);
    }

    @Test
    void 탈퇴_계정_익명화에_쓰는_닉네임은_사용할_수_없다() {
        assertThatThrownBy(() -> Validators.nickname("deleted_1")).isInstanceOf(ApiException.class);
    }

    @Test
    void 비밀번호는_영문과_숫자를_포함한_8에서_64자() {
        assertThatCode(() -> Validators.password("password1")).doesNotThrowAnyException();
        assertThatThrownBy(() -> Validators.password("password")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Validators.password("12345678")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Validators.password("pass1")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Validators.password("a1".repeat(33))).isInstanceOf(ApiException.class);
    }

    @Test
    void 휴대폰_번호는_숫자만_남겨_정규화한다() {
        assertThat(Validators.normalizePhone("010-1234-5678")).isEqualTo("01012345678");
        assertThatThrownBy(() -> Validators.normalizePhone("02-123-4567")).isInstanceOf(ApiException.class);
    }

    @Test
    void 이메일은_소문자로_정규화한다() {
        assertThat(Validators.normalizeEmail(" A@Test.com ")).isEqualTo("a@test.com");
        assertThatThrownBy(() -> Validators.normalizeEmail("no-at-sign")).isInstanceOf(ApiException.class);
    }

    @Test
    void 필수_텍스트는_공백만_있으면_안_되고_길이_제한이_있다() {
        assertThat(Validators.requiredText("제목", "제목", 100)).isEqualTo("제목");
        assertThatThrownBy(() -> Validators.requiredText("   ", "제목", 100)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Validators.requiredText("a".repeat(101), "제목", 100)).isInstanceOf(ApiException.class);
        assertThat(Validators.optionalText("  ", "내용", 2000)).isNull();
    }
}
