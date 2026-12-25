package com.red_escuela.backend.billing.payment.domain;

import com.red_escuela.backend.billing.payment.exception.InvalidBankCbuException;

import java.util.Objects;
import java.util.regex.Pattern;

public record BankCbu(String value) {

    private static final Pattern DIGITS = Pattern.compile("^\\d{22}$");
    private static final int[] BANK_WEIGHTS = {7, 1, 3, 9, 7, 1, 3};
    private static final int[] ACCOUNT_WEIGHTS = {3, 9, 7, 1, 3, 9, 7, 1, 3, 9, 7, 1, 3};
    private static final int BANK_BLOCK_LENGTH = 8;

    public BankCbu {
        Objects.requireNonNull(value, "value");
        value = value.strip();
        if (!DIGITS.matcher(value).matches() || !hasValidCheckDigits(value)) {
            throw new InvalidBankCbuException();
        }
    }

    public static BankCbu of(String value) {
        return new BankCbu(value);
    }

    private static boolean hasValidCheckDigits(String digits) {
        String bankBlock = digits.substring(0, BANK_BLOCK_LENGTH);
        String accountBlock = digits.substring(BANK_BLOCK_LENGTH);
        return blockIsValid(bankBlock, BANK_WEIGHTS) && blockIsValid(accountBlock, ACCOUNT_WEIGHTS);
    }

    private static boolean blockIsValid(String block, int[] weights) {
        int checkDigitIndex = block.length() - 1;
        int sum = 0;
        for (int index = 0; index < checkDigitIndex; index++) {
            sum += Character.digit(block.charAt(index), 10) * weights[index];
        }
        int expected = (10 - sum % 10) % 10;
        return expected == Character.digit(block.charAt(checkDigitIndex), 10);
    }
}
