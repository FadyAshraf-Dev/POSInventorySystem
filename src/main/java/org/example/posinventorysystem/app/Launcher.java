package org.example.posinventorysystem.app;

import org.example.posinventorysystem.service.PasswordHasher;

public class Launcher {
    public static void main(String[] args) {
        String[] usernames = { "fady.admin", "hana.m", "youssef.t" };

        for (String username : usernames) {
            String hash = PasswordHasher.hash(username);
            System.out.println(username + " -> " + hash);
        }
    }
}