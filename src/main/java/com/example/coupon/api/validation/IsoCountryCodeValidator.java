package com.example.coupon.api.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Locale;
import java.util.Set;

public class IsoCountryCodeValidator implements ConstraintValidator<IsoCountryCode, String> {

  private static final Set<String> ISO_COUNTRIES = Set.of(Locale.getISOCountries());

  @Override
  public boolean isValid(String value, ConstraintValidatorContext context) {
    // @NotBlank handles null/blank; an absent value is not this constraint's concern.
    if (value == null) {
      return true;
    }
    return ISO_COUNTRIES.contains(value.trim().toUpperCase(Locale.ROOT));
  }
}
