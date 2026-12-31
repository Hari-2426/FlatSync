package com.flatsync.admin.announcement.repository;

import com.flatsync.admin.announcement.entity.Announcement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AnnouncementRepository extends JpaRepository<Announcement, UUID> {
    Page<Announcement> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<Announcement> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);
}
