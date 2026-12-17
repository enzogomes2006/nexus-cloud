package io.github.enzogomes2006.nexuscloud.validation;

import io.github.enzogomes2006.nexuscloud.account.Account;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CanonicalEmailValidator implements ConstraintValidator<CanonicalEmail, String> {
    private static final String MAILBOX = "^[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+"
            + "(?:\\.[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+)*@"
            + "[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?"
            + "(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)+$";

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        try {
            return Account.canonicalizeEmail(value).matches(MAILBOX);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
