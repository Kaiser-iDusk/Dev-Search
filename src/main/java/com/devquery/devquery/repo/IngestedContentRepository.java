package com.devquery.devquery.repo;

import com.devquery.devquery.models.IngestedContent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IngestedContentRepository extends JpaRepository<IngestedContent, Long> {

    Optional<IngestedContent> findByExternalId(String externalId);

    boolean existsByExternalId(String externalId);

    List<IngestedContent> findByEmbeddedFalse();

    List<IngestedContent> findBySourceType(String sourceType);

    long countBySourceType(String sourceType);

    long countByEmbeddedTrue();
}