package com.interview.spring.web.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

/** Validator behind {@link ValidEmployeeCode}. Spring can inject beans into validators if needed. */
public class EmployeeCodeValidator implements ConstraintValidator<ValidEmployeeCode, String> {

    private static final Pattern CODE = Pattern.compile("EMP-\\d{3}");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || CODE.matcher(value).matches();   // null is handled by @NotBlank
    }
}
