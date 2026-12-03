package com.achal.jobportal.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Page;

import java.io.Serializable;
import java.util.List;

// One page of results. Example:
// { "content": [ ...up to 5 items... ], "page": 0, "totalPages": 4, "totalElements": 18 }
// "page" starts at 0. Used instead of Spring's Page so the JSON shape stays ours and stable.
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class PageResponse<T> implements Serializable {
    // Redis stores cached objects as bytes, which needs Serializable.
    private static final long serialVersionUID = 1L;

    private List<T> content;
    private int page;
    private int totalPages;
    private long totalElements;

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getTotalPages(), page.getTotalElements());
    }
}
