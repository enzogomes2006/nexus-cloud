package io.github.enzogomes2006.nexuscloud.registration;

public class DuplicateEmailException extends RuntimeException {
    public DuplicateEmailException() {
        super("Email is already registered");
    }
}
