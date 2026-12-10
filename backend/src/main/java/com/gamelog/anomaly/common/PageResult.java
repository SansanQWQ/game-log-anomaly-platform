package com.gamelog.anomaly.common;

import java.util.List;

/**
 * 通用分页结果。
 */
public record PageResult<T>(List<T> list, long total, int page, int size, int totalPages) {

    public static <T> PageResult<T> of(List<T> list, long total, int page, int size) {
        int totalPages = size > 0 ? (int) Math.ceil((double) total / size) : 0;
        return new PageResult<>(list, total, page, size, totalPages);
    }
}
