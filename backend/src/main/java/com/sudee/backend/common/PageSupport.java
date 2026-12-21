package com.sudee.backend.common;

import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * 统一分页参数校验与响应组装：page 从 1 开始，size 最大 50。
 */
public final class PageSupport {

    private PageSupport() {
    }

    public static Pageable pageable(int page, int size, Sort sort) {
        if (page < 1) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "参数校验失败：page 必须大于等于 1");
        }
        if (size < 1 || size > 50) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "参数校验失败：size 必须在 1-50 之间");
        }
        return PageRequest.of(page - 1, size, sort);
    }

    public static <S, T> PageData<T> toPageData(Page<S> page, Function<S, T> mapper) {
        return new PageData<>(
                page.getContent().stream().map(mapper).toList(),
                page.getTotalElements(),
                page.getNumber() + 1,
                page.getSize());
    }
}
