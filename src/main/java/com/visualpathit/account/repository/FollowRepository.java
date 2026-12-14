package com.visualpathit.account.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.visualpathit.account.model.Follow;

public interface FollowRepository extends JpaRepository<Follow, Long> {

    boolean existsByFollowerIdAndFolloweeId(Long followerId, Long followeeId);

    long countByFolloweeId(Long userId);

    /** Adds the follow; returns 0 instead of failing when it already exists. */
    @Modifying
    @Query(value = "insert ignore into user_follow (follower_id, followee_id, created_at)"
            + " values (:followerId, :followeeId, now())", nativeQuery = true)
    int follow(@Param("followerId") Long followerId, @Param("followeeId") Long followeeId);

    long countByFollowerId(Long userId);

    @Modifying
    @Query("delete from Follow f where f.followerId = :followerId and f.followeeId = :followeeId")
    int unfollow(@Param("followerId") Long followerId, @Param("followeeId") Long followeeId);

    /** Which of these users does {@code followerId} follow? */
    @Query("select f.followeeId from Follow f where f.followerId = :followerId and f.followeeId in :userIds")
    List<Long> followedAmong(@Param("followerId") Long followerId, @Param("userIds") Collection<Long> userIds);
}
