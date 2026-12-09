package com.gigged.feed.repository;

import com.gigged.feed.model.UserFollow;
import com.gigged.identity.model.UserAccount;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface UserFollowRepository extends JpaRepository<UserFollow, UUID> {
    boolean existsByFollowerIdAndFollowedId(UUID followerId, UUID followedId);

    @Modifying
    @Query(value = """
            insert into user_follows (id, follower_id, followed_id, created_at)
            values (:id, :followerId, :followedId, CURRENT_TIMESTAMP)
            on conflict (follower_id, followed_id) do nothing
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("id") UUID id,
            @Param("followerId") UUID followerId,
            @Param("followedId") UUID followedId
    );

    @Query("select follow.followed.id from UserFollow follow where follow.follower.id = :followerId")
    List<UUID> findFollowedIds(@Param("followerId") UUID followerId);

    @Query("select follow.followed.id from UserFollow follow "
            + "where follow.follower.id = :followerId and follow.followed.id in :followedIds")
    List<UUID> findFollowedIds(@Param("followerId") UUID followerId, @Param("followedIds") Collection<UUID> followedIds);

    @Query(value = "select follow.follower from UserFollow follow "
            + "where follow.followed.id = :userId order by follow.createdAt desc",
            countQuery = "select count(follow) from UserFollow follow where follow.followed.id = :userId")
    Page<UserAccount> findFollowers(@Param("userId") UUID userId, Pageable pageable);

    @Query(value = "select follow.followed from UserFollow follow "
            + "where follow.follower.id = :userId order by follow.createdAt desc",
            countQuery = "select count(follow) from UserFollow follow where follow.follower.id = :userId")
    Page<UserAccount> findFollowing(@Param("userId") UUID userId, Pageable pageable);

    @Query("select count(follow) from UserFollow follow where follow.followed.id = :userId")
    long countFollowers(@Param("userId") UUID userId);

    @Query("select count(follow) from UserFollow follow where follow.follower.id = :userId")
    long countFollowing(@Param("userId") UUID userId);

    void deleteByFollowerIdAndFollowedId(UUID followerId, UUID followedId);
}
