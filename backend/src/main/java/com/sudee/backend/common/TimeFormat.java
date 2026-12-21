package com.sudee.backend.common;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * 全项目统一的业务时间格式：yyyy-MM-dd HH:mm:ss，时区 Asia/Shanghai。
 */
public final class TimeFormat {

    public static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");
    public static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private TimeFormat() {
    }

    public static LocalDateTime now() {
        return LocalDateTime.now(SHANGHAI);
    }

    public static String format(LocalDateTime value) {
        return value == null ? null : FORMATTER.format(value);
    }

    public static LocalDateTime parse(String value) {
        if (value == null) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "参数校验失败：时间不能为空");
        }
        try {
            return LocalDateTime.parse(value, FORMATTER);
        } catch (DateTimeParseException exception) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "参数校验失败：时间格式必须为 yyyy-MM-dd HH:mm:ss");
        }
    }
}
