package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.api.PlatformMessageHandler;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformMessageTypeRegistry {

    private final Map<String, PlatformMessageHandler> handlersByType = new LinkedHashMap<>();

    @Autowired
    public PlatformMessageTypeRegistry(ObjectProvider<PlatformMessageHandler> handlers) {
        this(handlers.orderedStream().toList());
    }

    public PlatformMessageTypeRegistry(List<PlatformMessageHandler> handlers) {
        for (PlatformMessageHandler handler : handlers) {
            PlatformMessageHandler previous = handlersByType.put(handler.type(), handler);
            if (previous != null) {
                throw new IllegalStateException("El tipo de mensaje " + handler.type() + " tiene más de un handler registrado");
            }
        }
    }

    public Optional<PlatformMessageHandler> handlerFor(String type) {
        return Optional.ofNullable(handlersByType.get(type));
    }
}
