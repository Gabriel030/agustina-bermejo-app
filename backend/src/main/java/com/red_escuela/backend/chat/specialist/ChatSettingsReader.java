package com.red_escuela.backend.chat.specialist;

import com.red_escuela.backend.chat.entity.ChatSetting;
import com.red_escuela.backend.chat.repository.ChatSettingRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ChatSettingsReader {

    private final ChatSettingRepository chatSettingRepository;

    public ChatSettingsReader(ChatSettingRepository chatSettingRepository) {
        this.chatSettingRepository = chatSettingRepository;
    }

    @Transactional(readOnly = true)
    public boolean studentsMayStartConversations() {
        return chatSettingRepository.findById(ChatSetting.SINGLETON_ID)
                .map(ChatSetting::isStudentsCanStartConversations)
                .orElse(true);
    }
}
