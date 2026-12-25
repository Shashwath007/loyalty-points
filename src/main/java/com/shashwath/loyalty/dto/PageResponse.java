package com.shashwath.loyalty.dto;

import java.util.List;
import org.springframework.data.domain.Page;

/**
 * One page of a longer list, together with the numbers a client needs to show page buttons.
 *
 * <p>{@code <T>} makes this record generic: T stands for a type that is chosen later. It works like
 * {@code list[T]} in Python type hints. A {@code PageResponse<TransactionResponse>} has a content list
 * that only holds TransactionResponse objects. WHY: the same record works for any kind of list, and
 * the compiler still checks the types, which Python only does with a tool such as mypy.
 *
 * <p>WHY we do not return Spring's own Page object: its JSON shape is not guaranteed to stay the same,
 * so an update of Spring could break our clients. This record only changes when we change it.
 *
 * @param content the entries on this page
 * @param page the number of this page, where the first page is 0
 * @param size the largest number of entries on a page
 * @param totalElements the number of entries on all pages together
 * @param totalPages the number of pages
 */
public record PageResponse<T>(
        List<T> content, int page, int size, long totalElements, int totalPages) {

    // Builds our record from Spring's page. The <T> before the return type says that this static
    // method has a type placeholder of its own.
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}
