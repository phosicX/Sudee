package com.sudee.backend.user;

import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByPhone(String phone);

    boolean existsByPhone(String phone);

    @Query("""
            select u from User u
            where (:role is null or u.role = :role)
              and (:status is null or u.status = :status)
              and (:riderStatus is null or u.riderStatus = :riderStatus)
              and (:keyword is null
                   or lower(u.phone) like lower(concat('%', :keyword, '%'))
                   or lower(u.nickname) like lower(concat('%', :keyword, '%')))
            """)
    Page<User> search(
            @Param("role") Role role,
            @Param("status") UserStatus status,
            @Param("riderStatus") RiderStatus riderStatus,
            @Param("keyword") String keyword,
            Pageable pageable);

    long countByRole(Role role);

    long countByRiderStatus(RiderStatus riderStatus);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update User u set u.status = :status, u.updatedAt = :now where u.id = :id")
    int updateStatus(@Param("id") Long id, @Param("status") UserStatus status, @Param("now") LocalDateTime now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update User u set u.riderStatus = :riderStatus, u.updatedAt = :now
            where u.id = :id and u.role = :riderRole and u.riderStatus = :expectedRiderStatus
            """)
    int reviewRider(
            @Param("id") Long id,
            @Param("riderStatus") RiderStatus riderStatus,
            @Param("now") LocalDateTime now,
            @Param("riderRole") Role riderRole,
            @Param("expectedRiderStatus") RiderStatus expectedRiderStatus);
}
