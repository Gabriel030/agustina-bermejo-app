package com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.policy.IntermediateTitleCertificateRequestPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class IntermediateTitleCertificatePolicyConfiguration {

    @Bean
    public IntermediateTitleCertificateRequestPolicy intermediateTitleCertificateRequestPolicy() {
        return new IntermediateTitleCertificateRequestPolicy();
    }
}
