package com.sudee.backend.common;

import java.util.List;

public record PageData<T>(List<T> items, long total, int page, int size) {
}
