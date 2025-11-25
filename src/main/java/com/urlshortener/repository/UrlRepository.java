package com.urlshortener.repository;

import com.urlshortener.model.UrlMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UrlRepository extends JpaRepository<UrlMapping, Long> {

    /**
     * Find URL mapping by short code
     */
    Optional<UrlMapping> findByShortCode(String shortCode);

    /**
     * Check if short code exists
     */
    boolean existsByShortCode(String shortCode);

    /**
     * Find active URL mapping by short code
     */
    @Query("SELECT u FROM UrlMapping u WHERE u.shortCode = :shortCode AND u.isActive = true")
    Optional<UrlMapping> findActiveByShortCode(@Param("shortCode") String shortCode);

    /**
     * Increment click count atomically
     */
    @Modifying
    @Query("UPDATE UrlMapping u SET u.clickCount = u.clickCount + 1 WHERE u.shortCode = :shortCode")
    void incrementClickCount(@Param("shortCode") String shortCode);
}
