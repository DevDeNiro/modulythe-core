package com.modulythe.framework.infrastructure.common.pagination;

import com.modulythe.framework.domain.common.pagination.PageModel;
import com.modulythe.framework.domain.common.pagination.PageableModel;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Builds a {@link PageModel} from reactive sources.
 */
public final class ReactivePageBuilder {

    private ReactivePageBuilder() {
    }

    /**
     * Collects the page content and combines it with the total count.
     */
    public static <T> Mono<PageModel<T>> buildPage(Flux<T> content, Mono<Long> totalElements, PageableModel pageable) {
        return Mono.zip(content.collectList(), totalElements)
                .map(tuple -> PageModel.of(tuple.getT1(), pageable, tuple.getT2()));
    }
}
