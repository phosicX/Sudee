package com.sudee.backend.admin;

import com.sudee.backend.common.ApiException;
import com.sudee.backend.common.ErrorCode;
import com.sudee.backend.common.PageData;
import com.sudee.backend.common.PageSupport;
import com.sudee.backend.common.TimeFormat;
import com.sudee.backend.user.RiderStatus;
import com.sudee.backend.user.Role;
import com.sudee.backend.user.User;
import com.sudee.backend.user.UserDto;
import com.sudee.backend.user.UserRepository;
import com.sudee.backend.user.UserStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminUserService {

    private static final int KEYWORD_MAX_LENGTH = 50;

    private final UserRepository userRepository;

    public AdminUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public PageData<UserDto> list(
            Role role,
            UserStatus status,
            RiderStatus riderStatus,
            String keyword,
            int page,
            int size) {
        String normalizedKeyword = normalizeKeyword(keyword);
        Pageable pageable = PageSupport.pageable(page, size,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        return PageSupport.toPageData(
                userRepository.search(role, status, riderStatus, normalizedKeyword, pageable),
                UserDto::from);
    }

    @Transactional
    public UserDto updateStatus(Long id, UserStatus status) {
        if (status == null) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "参数校验失败：账号状态不能为空");
        }
        User user = findUser(id);
        if (user.getRole() == Role.ADMIN && status == UserStatus.DISABLED) {
            throw new ApiException(ErrorCode.CANNOT_DISABLE_ADMIN);
        }
        int updated = userRepository.updateStatus(id, status, TimeFormat.now());
        if (updated == 0) {
            throw new ApiException(ErrorCode.USER_NOT_FOUND);
        }
        return UserDto.from(findUser(id));
    }

    @Transactional
    public UserDto reviewRider(Long id, RiderStatus decision) {
        if (decision != RiderStatus.APPROVED && decision != RiderStatus.REJECTED) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "参数校验失败：审核决定只能是 APPROVED 或 REJECTED");
        }
        User user = findUser(id);
        if (user.getRole() != Role.RIDER || user.getRiderStatus() != RiderStatus.PENDING) {
            throw new ApiException(ErrorCode.RIDER_NOT_PENDING);
        }
        int updated = userRepository.reviewRider(
                id, decision, TimeFormat.now(), Role.RIDER, RiderStatus.PENDING);
        if (updated == 0) {
            throw new ApiException(ErrorCode.RIDER_NOT_PENDING);
        }
        return UserDto.from(findUser(id));
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
    }

    private String normalizeKeyword(String keyword) {
        if (keyword == null) {
            return null;
        }
        if (keyword.length() > KEYWORD_MAX_LENGTH) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "参数校验失败：keyword 最多 50 个字符");
        }
        String trimmed = keyword.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
