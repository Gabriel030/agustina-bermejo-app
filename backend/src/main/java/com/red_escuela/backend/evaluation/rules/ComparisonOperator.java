package com.red_escuela.backend.evaluation.rules;

import com.red_escuela.backend.shared.domain.Grade;

public enum ComparisonOperator {
    GREATER_OR_EQUAL {
        @Override
        public boolean holds(Grade value, Grade threshold) {
            return value.compareTo(threshold) >= 0;
        }
    },
    GREATER {
        @Override
        public boolean holds(Grade value, Grade threshold) {
            return value.compareTo(threshold) > 0;
        }
    },
    LESS_OR_EQUAL {
        @Override
        public boolean holds(Grade value, Grade threshold) {
            return value.compareTo(threshold) <= 0;
        }
    },
    LESS {
        @Override
        public boolean holds(Grade value, Grade threshold) {
            return value.compareTo(threshold) < 0;
        }
    },
    EQUAL {
        @Override
        public boolean holds(Grade value, Grade threshold) {
            return value.compareTo(threshold) == 0;
        }
    };

    public abstract boolean holds(Grade value, Grade threshold);
}
