package cl.librotech.data;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class ConexionBD {
    private final String url = System.getenv().getOrDefault("LIBROTECH_DB_URL",
            "jdbc:mysql://127.0.0.1:3306/librotech_eft?connectTimeout=3000&socketTimeout=5000");
    private final String usuario = System.getenv().getOrDefault("LIBROTECH_DB_USUARIO", "root");
    private final String clave = System.getenv().getOrDefault("LIBROTECH_DB_CLAVE", "");

    public Connection abrir() throws SQLException {
        return DriverManager.getConnection(url, usuario, clave);
    }

    public void cerrar(Connection conexion) throws SQLException {
        conexion.close();
    }
}
