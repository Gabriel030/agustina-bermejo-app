package com.red_escuela.backend.billing.payment.domain;

import com.red_escuela.backend.billing.payment.exception.InvalidBankAliasException;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public record BankAlias(String value) {

    private static final Pattern FORMAT = Pattern.compile("^[A-Z0-9.\\-]{6,20}$");

    public BankAlias {
        Objects.requireNonNull(value, "value");
        value = value.strip().toUpperCase(Locale.ROOT);
        if (!FORMAT.matcher(value).matches()) {
            throw new InvalidBankAliasException();
        }
    }

    public static BankAlias of(String value) {
        return new BankAlias(value);
    }
}
