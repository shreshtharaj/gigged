package com.gigged.gig.repository;

import com.gigged.gig.model.Gig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface GigRepository extends JpaRepository<Gig, UUID>, JpaSpecificationExecutor<Gig> {
}
