package com.red_escuela.backend.platform.usecase.settings;

import com.red_escuela.backend.platform.domain.WhatsAppApiSetting;
import com.red_escuela.backend.platform.domain.WhatsAppDailyLimitChange;

public interface ChangeWhatsAppDailyLimitUseCase {
    WhatsAppApiSetting change(WhatsAppDailyLimitChange change);
}
