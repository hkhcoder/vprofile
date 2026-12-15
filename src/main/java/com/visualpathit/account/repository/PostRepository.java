package com.visualpathit.account.repository;

import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.visualpathit.account.model.Post;

public interface PostRepository extends JpaRepository<Post, Long> {

    /** Home feed: my posts plus posts of everyone I follow, newest first, older than {@code before}. */
    @Query("select p from Post p join fetch p.author a"
            + " where (a.id = :me or a.id in (select f.followeeId from Follow f where f.followerId = :me))"
            + " and p.id < :before order by p.id desc")
    List<Post> feed(@Param("me") Long me, @Param("before") Long before, Limit limit);

    /** Everyone's posts, newest first. Used when a new user follows nobody yet. */
    @Query("select p from Post p join fetch p.author where p.id < :before order by p.id desc")
    List<Post> latest(@Param("before") Long before, Limit limit);

    @Query("select p from Post p join fetch p.author a where a.id = :userId and p.id < :before order by p.id desc")
    List<Post> byAuthor(@Param("userId") Long userId, @Param("before") Long before, Limit limit);

    @Query("select p from Post p join fetch p.author where p.id = :id")
    Post findWithAuthor(@Param("id") Long id);

    @Query("select p.imageId from Post p where p.author.id = :userId and p.imageId is not null order by p.id desc")
    List<Long> photoIds(@Param("userId") Long userId, Limit limit);

    long countByAuthorId(Long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Post p set p.likeCount = p.likeCount + :delta where p.id = :id")
    int addLikes(@Param("id") Long id, @Param("delta") int delta);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Post p set p.commentCount = p.commentCount + :delta where p.id = :id")
    int addComments(@Param("id") Long id, @Param("delta") int delta);
}
