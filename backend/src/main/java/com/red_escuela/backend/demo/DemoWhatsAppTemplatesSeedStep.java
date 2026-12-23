package com.red_escuela.backend.demo;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@Profile("demo")
public class DemoWhatsAppTemplatesSeedStep implements DemoSeedStep {
    public static final int STEP_ORDER = 130;

    static final List<TemplateSpec> TEMPLATES = List.of(
            new TemplateSpec("Aviso de cuota por vencer", "aviso_cuota_por_vencer", "COLLECTIONS", "APPROVED",
                    "Hola {{nombre}}, te recordamos que tu cuota de {{carrera}} está por vencer.", List.of("nombre", "carrera")),
            new TemplateSpec("Aviso de nota publicada", "aviso_nota_publicada", "ACADEMIC", "APPROVED",
                    "Hola {{nombre}}, ya está publicada tu nota de {{materia}}.", List.of("nombre", "materia")),
            new TemplateSpec("Bienvenida a ingresantes", "bienvenida_ingresantes", "ADMISSION", "PENDING",
                    "Hola {{nombre}}, te damos la bienvenida a {{institucion}}. Completá tu inscripción a {{carrera}}.",
                    List.of("nombre", "institucion", "carrera")),
            new TemplateSpec("Aviso institucional general", "aviso_institucional", "INSTITUTIONAL", "REJECTED",
                    "Hola {{nombre}}, tenés un aviso nuevo de {{institucion}}.", List.of("nombre", "institucion")));

    private final DemoSeedSession session;

    public DemoWhatsAppTemplatesSeedStep(DemoSeedSession session) {
        this.session = session;
    }

    @Override
    public int order() {
        return STEP_ORDER;
    }

    @Override
    public String label() {
        return "plantillas de WhatsApp";
    }

    @Override
    public void seed(DemoDataset dataset) {
        TEMPLATES.forEach(this::seedTemplate);
    }

    private void seedTemplate(TemplateSpec spec) {
        long messageTemplateId = createMessageTemplate(spec);
        linkProviderTemplate(messageTemplateId, spec);
    }

    private long createMessageTemplate(TemplateSpec spec) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("name", spec.name());
        request.put("category", "INSTITUTIONAL");
        request.put("channel", "WHATSAPP_API");
        request.put("bodyText", spec.bodyText());
        return session.api().post(DemoPersona.DIRECTOR, "/message-templates", request).get("id").asLong();
    }

    private void linkProviderTemplate(long messageTemplateId, TemplateSpec spec) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("messageTemplateId", messageTemplateId);
        request.put("providerTemplateName", spec.providerName());
        request.put("languageCode", "es_AR");
        request.put("status", spec.status());
        request.put("usage", spec.usage());
        request.put("variableOrder", spec.variableOrder());
        session.api().post(DemoPersona.DIRECTOR, "/institute-settings/notifications/whatsapp/templates", request);
    }

    record TemplateSpec(String name, String providerName, String usage, String status, String bodyText, List<String> variableOrder) {
    }
}
