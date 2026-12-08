package com.achal.jobportal.security;

// The logged-in user, read from the JWT. Services no longer have a users table,
// so everything they need about the user is inside the token.
public record CurrentUser(Long id, String name, String email, String role) {
}
