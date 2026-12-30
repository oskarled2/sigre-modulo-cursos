package com.ecm.sigre.usuarios.service;

import java.security.SecureRandom;

/** Claves temporales al azar, sin letras y numeros que se confunden al dictarlos (0 y O, 1 y l). */
final class GeneradorClave {

    private static final String LETRAS = "ABCDEFGHJKMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789";
    private static final int GRUPOS = 3;
    private static final int LARGO_GRUPO = 4;
    private static final SecureRandom AZAR = new SecureRandom();

    private GeneradorClave() {
    }

    /** Tres grupos de cuatro, por ejemplo {@code hT7k-Qw3m-9RpX}. */
    static String nueva() {
        StringBuilder clave = new StringBuilder();
        for (int i = 0; i < GRUPOS * LARGO_GRUPO; i++) {
            if (i > 0 && i % LARGO_GRUPO == 0) {
                clave.append('-');
            }
            clave.append(LETRAS.charAt(AZAR.nextInt(LETRAS.length())));
        }
        return clave.toString();
    }
}
