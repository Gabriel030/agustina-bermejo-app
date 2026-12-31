package com.red_escuela.backend.website.repository;

import com.red_escuela.backend.website.entity.WebsiteSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WebsiteSettingsRepository extends JpaRepository<WebsiteSettings, Short> {
}
