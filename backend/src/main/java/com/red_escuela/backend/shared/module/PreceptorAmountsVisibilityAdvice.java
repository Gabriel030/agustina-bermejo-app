package com.red_escuela.backend.shared.module;

import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

@RestControllerAdvice(annotations = HidesAmountsFromPreceptor.class)
public class PreceptorAmountsVisibilityAdvice implements ResponseBodyAdvice<Object> {

    private final PreceptorAmountsVisibilityPolicy policy;

    public PreceptorAmountsVisibilityAdvice(PreceptorAmountsVisibilityPolicy policy) {
        this.policy = policy;
    }

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
            Class<? extends HttpMessageConverter<?>> selectedConverterType, ServerHttpRequest request,
            ServerHttpResponse response) {
        if (!policy.hidesAmounts(request.getMethod(), SecurityContextHolder.getContext().getAuthentication())) {
            return body;
        }
        return CatalogPricedBodies.withoutPrices(body);
    }
}
