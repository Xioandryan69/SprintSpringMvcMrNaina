package com.example.sante.messaging;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

public class ApiSecurityUtil {

    private static final String EXPECTED_API_KEY =
            System.getenv("QR_API_KEY") != null && !System.getenv("QR_API_KEY").isBlank()
                    ? System.getenv("QR_API_KEY").trim()
                    : "DEV_QR_SECRET_KEY_2026";

    public static void checkApiAccess(HttpServletRequest request) {
        String apiKey = request.getHeader("X-API-Key");
        if (apiKey != null && EXPECTED_API_KEY.equals(apiKey.trim())) {
            return;
        }

        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute("userConnected") != null) {
            return;
        }

        throw new SecurityException("Accès API refusé : fournissez un en-tête X-API-Key valide ou connectez-vous.");
    }
}