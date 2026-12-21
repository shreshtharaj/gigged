package com.gigged.feed.repository;

import com.gigged.feed.model.FeedPostLike;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface FeedPostLikeRepository extends JpaRepository<FeedPostLike, UUID> {
    boolean existsByPostIdAndUserId(UUID postId, UUID userId);
    long countByPostId(UUID postId);
    void deleteByPostIdAndUserId(UUID postId, UUID userId);
}
