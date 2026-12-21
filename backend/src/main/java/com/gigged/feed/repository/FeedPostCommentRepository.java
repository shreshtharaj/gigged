package com.gigged.feed.repository;

import com.gigged.feed.model.FeedPostComment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface FeedPostCommentRepository extends JpaRepository<FeedPostComment, UUID> {
    long countByPostId(UUID postId);
    Page<FeedPostComment> findByPostIdOrderByCreatedAtAsc(UUID postId, Pageable pageable);
}
