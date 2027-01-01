package com.echo.community.web.dto;

import java.util.List;

public record PageResponse<T>(List<T> items, int pageNo, int pageSize, boolean hasMore) {
}
