package com.project.delivery.core.model;

import lombok.*;

import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PagedData<T> {

    @Builder.Default
    private int page = 0;

    @Builder.Default
    private int size = 10;

    private long totalElements;
    private long totalPages;
    private List<T> content;
}

