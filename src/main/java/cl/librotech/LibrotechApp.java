package cl.librotech;

import cl.librotech.data.ConexionBD;
import cl.librotech.data.LibreriaJdbcDAO;
import cl.librotech.data.LibreriaRepository;
import cl.librotech.ui.MainController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

public final class LibrotechApp extends Application {
    @Override
    public void start(Stage stage) throws Exception {
        LibreriaRepository repository = new LibreriaRepository(new LibreriaJdbcDAO(new ConexionBD()));
        FXMLLoader loader = new FXMLLoader(getClass().getResource("main.fxml"));
        loader.setController(new MainController(repository));
        BorderPane vista = loader.load();
        stage.setTitle("LIBROTECH Online");
        stage.setScene(new Scene(vista, 1050, 700));
        stage.setMinWidth(850);
        stage.setMinHeight(580);
        stage.show();
    }
}
