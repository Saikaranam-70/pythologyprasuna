package com.kqm.publishing.common.security;

import java.util.Collection;

public record AuthenticatedPrincipal(
    String userId,
    String email,
    String realm,
    String deviceId,
    Collection<String> authorities
) {
    public boolean isAdmin() {
        return "ADMIN".equals(realm);
    }

    public boolean isCustomer() {
        return "CUSTOMER".equals(realm);
    }
}
