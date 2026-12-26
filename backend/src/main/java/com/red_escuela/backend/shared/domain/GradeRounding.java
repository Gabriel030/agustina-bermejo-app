package com.red_escuela.backend.shared.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public enum GradeRounding {
    NONE {
        @Override
        BigDecimal round(BigDecimal raw, int decimals) {
            return raw.setScale(decimals, RoundingMode.HALF_UP);
        }
    },
    HALF_POINT {
        @Override
        BigDecimal round(BigDecimal raw, int decimals) {
            BigDecimal halves = raw.multiply(TWO).setScale(0, RoundingMode.HALF_UP);
            return halves.divide(TWO, 1, RoundingMode.UNNECESSARY);
        }
    },
    NEAREST_INTEGER {
        @Override
        BigDecimal round(BigDecimal raw, int decimals) {
            return raw.setScale(0, RoundingMode.HALF_UP);
        }
    },
    UP_TO_INTEGER {
        @Override
        BigDecimal round(BigDecimal raw, int decimals) {
            return raw.setScale(0, RoundingMode.CEILING);
        }
    };

    private static final BigDecimal TWO = BigDecimal.valueOf(2);

    abstract BigDecimal round(BigDecimal raw, int decimals);

    public Grade apply(BigDecimal raw, int decimals) {
        Objects.requireNonNull(raw, "raw");
        return Grade.of(round(raw, decimals));
    }
}
