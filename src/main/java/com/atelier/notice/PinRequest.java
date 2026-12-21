package com.atelier.notice;

import java.util.List;

/** 고정할 공지 id 목록(최대 3개). 보낸 순서가 고정 순서. */
public record PinRequest(List<Long> noticeIds) {
}
