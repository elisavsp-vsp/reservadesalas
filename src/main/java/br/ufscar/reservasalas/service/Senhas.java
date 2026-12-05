package br.ufscar.reservasalas.service;

import java.nio.charset.StandardCharsets;

public final class Senhas {

    private Senhas() {
    }

    public static boolean dentroDoLimite(String senha) {
        return senha == null || senha.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
