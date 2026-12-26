package com.shashwath.loyalty.dto;

import java.util.List;
import org.springframework.data.domain.Page;

/**
 * One page of a list. Used instead of Spring's Page, because the JSON of Page is not guaranteed to
 * stay the same.
 *
 * @param page the page number, starting at 0
 */
public record PageResponse<T>(
        List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}
