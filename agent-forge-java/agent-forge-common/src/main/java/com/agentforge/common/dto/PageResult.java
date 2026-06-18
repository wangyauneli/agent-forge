package com.agentforge.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * Paginated query result.
 *
 * @param <T> the type of records in the page
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * Total number of records.
     */
    private long total;

    /**
     * Records for the current page.
     */
    private List<T> records;

    /**
     * Current page number (1-based).
     */
    private long page;

    /**
     * Page size.
     */
    private long size;

    public static <T> PageResult<T> of(long total, List<T> records, long page, long size) {
        return new PageResult<>(total, records, page, size);
    }

    public static <T> PageResult<T> empty(long page, long size) {
        return new PageResult<>(0, Collections.emptyList(), page, size);
    }
}
