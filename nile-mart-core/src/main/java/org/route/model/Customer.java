package org.route.model;

import org.route.common.StoreException;

import java.util.regex.Pattern;

public record Customer(String fullName, String phone, String email) {

    private static final Pattern PHONE = Pattern.compile("01[0125][0-9]{8}");

    public Customer {
        if (fullName == null || fullName.isBlank()) {
            throw new StoreException("The customer name is required.");
        }
        fullName = fullName.strip();
        if (phone == null || !PHONE.matcher(phone.strip()).matches()) {
            throw new StoreException("The phone must have 11 digits and start with 010, 011, 012 or 015.");
        }
        phone = phone.strip();
        if (email == null || email.isBlank()) {
            email = null;
        } else {
            email = email.strip();
            if (!email.contains("@")) {
                throw new StoreException("The email must contain @.");
            }
        }
    }
}
