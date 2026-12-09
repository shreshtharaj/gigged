package com.gigged.feed.repository;

import com.gigged.feed.model.FeedPost;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.UUID;

public interface FeedPostRepository extends JpaRepository<FeedPost, UUID> {
    Page<FeedPost> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<FeedPost> findByAuthorIdInOrderByCreatedAtDesc(Collection<UUID> authorIds, Pageable pageable);
}
