package com.atelier.faq;

import com.atelier.common.ApiException;
import com.atelier.common.Validators;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FaqService {

    private final FaqMapper faqMapper;

    @Transactional
    public long create(long adminId, FaqRequest request) {
        Faq faq = new Faq();
        faq.setMemberId(adminId);
        faq.setTitle(Validators.requiredText(request.title(), "제목", 100).strip());
        faq.setContent(Validators.requiredText(request.content(), "내용", 1000));
        faqMapper.insert(faq);
        return faq.getId();
    }

    public List<FaqItem> list() {
        return faqMapper.selectAll().stream().map(FaqItem::from).toList();
    }

    @Transactional
    public void update(long id, FaqRequest request) {
        requireAlive(id);
        faqMapper.update(id, Validators.requiredText(request.title(), "제목", 100).strip(),
                Validators.requiredText(request.content(), "내용", 1000));
    }

    @Transactional
    public void delete(long id) {
        requireAlive(id);
        faqMapper.softDelete(id);
    }

    private void requireAlive(long id) {
        if (faqMapper.countAlive(id) == 0) {
            throw ApiException.invalidPage();
        }
    }
}
