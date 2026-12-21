package com.gigged.feed.repository;

import com.gigged.feed.model.FeedPostShare;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface FeedPostShareRepository extends JpaRepository<FeedPostShare, UUID> {
    long countByPostId(UUID postId);
}
