package com.incidenthub.incidenthub.auth;

import com.incidenthub.incidenthub.user.UserSummary;

public record LoginResponse(String accessToken, String tokenType, long expiresIn, UserSummary user) {
}
