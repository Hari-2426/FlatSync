package com.flatsync.listing.repository;

import com.flatsync.listing.entity.ListingStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ListingStatusHistoryRepository extends JpaRepository<ListingStatusHistory, UUID> {
}
