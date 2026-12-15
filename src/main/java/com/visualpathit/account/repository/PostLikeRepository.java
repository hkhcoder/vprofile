package com.visualpathit.account.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.visualpathit.account.model.PostLike;

public interface PostLikeRepository extends JpaRepository<PostLike, Long> {

    boolean existsByUserIdAndPostId(Long userId, Long postId);

    /** Adds the like; returns 0 instead of failing when it already exists. */
    @Modifying
    @Query(value = "insert ignore into post_like (user_id, post_id, created_at) values (:userId, :postId, now())",
            nativeQuery = true)
    int like(@Param("userId") Long userId, @Param("postId") Long postId);

    @Modifying
    @Query("delete from PostLike l where l.userId = :userId and l.postId = :postId")
    int unlike(@Param("userId") Long userId, @Param("postId") Long postId);

    /** Which of these posts has the user liked? */
    @Query("select l.postId from PostLike l where l.userId = :userId and l.postId in :postIds")
    List<Long> likedAmong(@Param("userId") Long userId, @Param("postIds") Collection<Long> postIds);
}
