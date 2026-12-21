package com.red_escuela.backend.shared.persistence;

import com.red_escuela.backend.shared.domain.Percentage;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.math.BigDecimal;

@Converter
public class PercentagePointsConverter implements AttributeConverter<Percentage, BigDecimal> {

    @Override
    public BigDecimal convertToDatabaseColumn(Percentage percentage) {
        return percentage == null ? null : percentage.points();
    }

    @Override
    public Percentage convertToEntityAttribute(BigDecimal points) {
        return points == null ? null : Percentage.ofPoints(points);
    }
}
