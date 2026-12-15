package com.visualpathit.account.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.visualpathit.account.model.Comment;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    @Query("select c from Comment c join fetch c.author where c.post.id in :postIds order by c.id")
    List<Comment> forPosts(@Param("postIds") Collection<Long> postIds);

    @Query("select c from Comment c join fetch c.author where c.id = :id")
    Comment findWithAuthor(@Param("id") Long id);
}
