package org.example.posinventorysystem.app;

import javafx.application.Application;
import org.example.posinventorysystem.model.Category;
import org.example.posinventorysystem.model.Product;
import org.example.posinventorysystem.repo.UserRepository;
import org.example.posinventorysystem.service.*;
import org.example.posinventorysystem.model.User;

import java.math.BigDecimal;


public class Launcher {
    public static void main(String[] args) {
        Application.launch(MainApplication.class, args);
    }
}
