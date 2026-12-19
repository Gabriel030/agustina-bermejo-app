package com.red_escuela.backend.platform.usecase.settings;

import com.red_escuela.backend.platform.domain.WhatsAppApiSetting;
import com.red_escuela.backend.platform.domain.WhatsAppDailyLimitChange;
import com.red_escuela.backend.platform.specialist.WhatsAppApiSettingReader;
import com.red_escuela.backend.platform.specialist.WhatsAppDailyLimitChanger;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ChangeWhatsAppDailyLimitService implements ChangeWhatsAppDailyLimitUseCase {

    private final WhatsAppDailyLimitChanger limitChanger;
    private final WhatsAppApiSettingReader settingReader;

    public ChangeWhatsAppDailyLimitService(WhatsAppDailyLimitChanger limitChanger, WhatsAppApiSettingReader settingReader) {
        this.limitChanger = limitChanger;
        this.settingReader = settingReader;
    }

    @Override
    public WhatsAppApiSetting change(WhatsAppDailyLimitChange change) {
        limitChanger.change(change);
        return settingReader.read();
    }
}
