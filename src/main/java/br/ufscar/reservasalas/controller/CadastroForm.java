package br.ufscar.reservasalas.controller;

import br.ufscar.reservasalas.service.Senhas;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CadastroForm {

    @NotBlank(message = "{validation.nome.required}")
    @Size(max = 255, message = "{validation.nome.size}")
    private String nome;

    @NotBlank(message = "{validation.email.required}")
    @Email(message = "{validation.email.invalid}")
    @Size(max = 255, message = "{validation.email.size}")
    private String email;

    @NotBlank(message = "{validation.ra.required}")
    @Size(max = 30, message = "{validation.ra.size}")
    private String ra;

    @NotBlank(message = "{validation.senha.required}")
    @Size(min = 6, message = "{validation.senha.size}")
    private String senha;

    @AssertTrue(message = "{validation.senha.bytes}")
    public boolean isSenhaDentroDoLimite() {
        return Senhas.dentroDoLimite(senha);
    }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getRa() { return ra; }
    public void setRa(String ra) { this.ra = ra; }
    public String getSenha() { return senha; }
    public void setSenha(String senha) { this.senha = senha; }
}
