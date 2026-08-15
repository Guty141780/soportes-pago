package com.soportespagos.security;

import java.io.Console;
import java.util.Arrays;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

public final class PasswordHashGenerator {

    private PasswordHashGenerator() {
    }

    public static void main(String[] args) {
        if (args.length > 0) {
            System.err.println("No envies la password como argumento. Usa el prompt interactivo.");
            System.exit(1);
        }

        Console console = System.console();
        if (console == null) {
            System.err.println("No hay una consola interactiva disponible para leer la password de forma segura.");
            System.err.println("Ejecuta este comando desde una terminal interactiva.");
            System.exit(1);
        }

        char[] password = console.readPassword("Password del administrador: ");
        char[] confirmation = console.readPassword("Confirma la password: ");

        try {
            if (password.length == 0) {
                System.err.println("La password no puede estar vacia.");
                System.exit(1);
            }

            if (!Arrays.equals(password, confirmation)) {
                System.err.println("Las passwords no coinciden.");
                System.exit(1);
            }

            PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
            System.out.println(passwordEncoder.encode(new String(password)));
        } finally {
            Arrays.fill(password, '\0');
            Arrays.fill(confirmation, '\0');
        }
    }
}
