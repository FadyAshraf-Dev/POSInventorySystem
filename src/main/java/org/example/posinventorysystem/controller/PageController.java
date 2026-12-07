package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.scene.Node;
import org.example.posinventorysystem.navigation.View;

/**
 * Base class of every page controller. Each page FXML includes Sidebar.fxml and Topbar.fxml with
 * fx:include fx:id="sidebar" / fx:id="topbar", so JavaFX injects the two shared controllers here.
 */
public abstract class PageController {
    @FXML protected Node sidebar;
    @FXML protected SidebarController sidebarController;
    @FXML protected TopbarController topbarController;

    /** Call first thing in initialize(): highlights the menu item and sets the title in the top bar. */
    protected void setupChrome(View view) {
        if (sidebarController != null) sidebarController.setActive(view);
        if (topbarController != null) topbarController.setup(view.title(), sidebar);
    }
}
