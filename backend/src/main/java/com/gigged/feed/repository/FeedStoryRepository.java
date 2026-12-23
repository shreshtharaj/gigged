package com.gigged.feed.repository;

import com.gigged.feed.model.FeedStory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface FeedStoryRepository extends JpaRepository<FeedStory, UUID> {
    @Query("""
            select story from FeedStory story
            join fetch story.author
            where story.expiresAt > :now
              and (
                story.author.id = :userId
                or story.author.id in (
                    select follow.followed.id from UserFollow follow
                    where follow.follower.id = :userId
                )
              )
            order by story.createdAt asc
            """)
    List<FeedStory> findActiveForUserAndFollowing(
            @Param("userId") UUID userId,
            @Param("now") Instant now
    );

    List<FeedStory> findAllByExpiresAtLessThanEqual(Instant now);
}
