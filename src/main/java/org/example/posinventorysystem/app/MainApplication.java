package org.example.posinventorysystem.app;

import javafx.application.Application;
import javafx.stage.Stage;
import org.example.posinventorysystem.data.HikariDatabaseConfig;
import org.example.posinventorysystem.navigation.Navigator;

public class MainApplication extends Application {
    @Override
    public void start(Stage stage) {
        Navigator.init(stage);
        Navigator.start();
    }

    @Override
    public void stop() {
        HikariDatabaseConfig.shutdown();
    }
}