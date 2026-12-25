package com.red_escuela.backend.billing.payment.domain;

public final class BankCbuFixtures {

    private static final int[] BANK_WEIGHTS = {7, 1, 3, 9, 7, 1, 3};
    private static final int[] ACCOUNT_WEIGHTS = {3, 9, 7, 1, 3, 9, 7, 1, 3, 9, 7, 1, 3};

    private BankCbuFixtures() {
    }

    public static String valid(int accountNumber) {
        String bankBase = "0110001";
        String accountBase = "%013d".formatted(accountNumber);
        return bankBase + checkDigit(bankBase, BANK_WEIGHTS) + accountBase + checkDigit(accountBase, ACCOUNT_WEIGHTS);
    }

    private static int checkDigit(String base, int[] weights) {
        int sum = 0;
        for (int index = 0; index < base.length(); index++) {
            sum += Character.digit(base.charAt(index), 10) * weights[index];
        }
        return (10 - sum % 10) % 10;
    }
}
