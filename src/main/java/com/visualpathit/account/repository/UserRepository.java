package com.visualpathit.account.repository;

import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.visualpathit.account.model.User;

public interface UserRepository extends JpaRepository<User, Long> {

    User findByUsername(String username);

    User findById(long id);

    /** Free-text search on username, display name, job title, location and skills. */
    @Query("select u from User u where lower(u.username) like lower(concat('%', :q, '%'))"
            + " or lower(u.displayName) like lower(concat('%', :q, '%'))"
            + " or lower(u.jobTitle) like lower(concat('%', :q, '%'))"
            + " or lower(u.location) like lower(concat('%', :q, '%'))"
            + " or lower(u.skills) like lower(concat('%', :q, '%'))"
            + " order by u.id")
    List<User> search(@Param("q") String query, Limit limit);

    /** "Who to follow": people the user does not follow yet, most-followed first. */
    @Query(value = "select u.* from user u"
            + " where u.id <> :me"
            + " and u.id not in (select f.followee_id from user_follow f where f.follower_id = :me)"
            + " order by (select count(*) from user_follow c where c.followee_id = u.id) desc, u.id"
            + " limit :max", nativeQuery = true)
    List<User> suggestions(@Param("me") Long me, @Param("max") int max);

    @Query("select u from User u where u.id in (select f.followerId from Follow f where f.followeeId = :userId)"
            + " order by u.id")
    List<User> followersOf(@Param("userId") Long userId);

    @Query("select u from User u where u.id in (select f.followeeId from Follow f where f.followerId = :userId)"
            + " order by u.id")
    List<User> followedBy(@Param("userId") Long userId);
}
