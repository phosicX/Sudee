package com.sudee.backend.auth;

import com.sudee.backend.user.UserDto;

public record AuthData(String token, UserDto user) {
}
