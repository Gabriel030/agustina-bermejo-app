package com.red_escuela.backend.chat.repository;

import com.red_escuela.backend.chat.entity.ChatSetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatSettingRepository extends JpaRepository<ChatSetting, Short> {
}
