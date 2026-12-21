package com.atelier.faq;

public record FaqItem(long id, String title, String content) {

    public static FaqItem from(Faq f) {
        return new FaqItem(f.getId(), f.getTitle(), f.getContent());
    }
}
