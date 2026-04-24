package org.chumachou.taskmanager.dto.response

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "Paginated response wrapper")
data class PageResponse<T>(
    @Schema(description = "List of items on the current page")
    val content: List<T>,

    @Schema(description = "Current page number (zero-based)", example = "0")
    val page: Int,

    @Schema(description = "Page size", example = "20")
    val size: Int,

    @Schema(description = "Total number of elements across all pages", example = "42")
    val totalElements: Long,

    @Schema(description = "Total number of pages", example = "3")
    val totalPages: Int,
)
