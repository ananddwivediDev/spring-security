package com.interview.spring.web.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * TOPIC: custom Bean Validation constraint.
 * An annotation marked with @Constraint + a ConstraintValidator implementation ({@link EmployeeCodeValidator}).
 * Valid codes look like EMP-001.
 */
@Documented
@Constraint(validatedBy = EmployeeCodeValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidEmployeeCode {

    String message() default "must match the pattern EMP-<3 digits>, e.g. EMP-042";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
