import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Maneja la conexion a la base SQLite y la creacion del esquema minimo.
 *
 * La base se guarda en el archivo unico "fastdelivery.db" (serverless).
 * Se usan solo las dos tablas relacionadas que necesita la app:
 *   Comercio (1) -> Producto (n)   via  Producto.Cod_Co_Ofrece -> Comercio.Cod_Co
 */
public class Conexion {

    /** URL JDBC: archivo unico en la carpeta del proyecto. */
    private static final String URL = "jdbc:sqlite:fastdelivery.db";

    /**
     * Abre una conexion y activa la integridad referencial.
     * SQLite exige ejecutar PRAGMA foreign_keys = ON en CADA conexion.
     */
    public static Connection conectar() throws SQLException {
        Connection con = DriverManager.getConnection(URL);
        try (Statement st = con.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON;");
        }
        return con;
    }

    /**
     * Crea las dos tablas con CREATE TABLE IF NOT EXISTS.
     * Se llama una sola vez al iniciar la app.
     */
    public static void inicializarBD() {
        final String ddlComercio =
            "CREATE TABLE IF NOT EXISTS Comercio ("
          + "  Cod_Co     VARCHAR(15)  NOT NULL,"
          + "  NomCom_Co  VARCHAR(80)  NOT NULL,"
          + "  Dir_Co     VARCHAR(100) NOT NULL,"
          + "  Horario_Co VARCHAR(60),"
          + "  Tipo_Co    VARCHAR(15)  NOT NULL"
          + "             CHECK (Tipo_Co IN ('restaurante','farmacia','supermercado')),"
          + "  PRIMARY KEY (Cod_Co)"
          + ")";

        final String ddlProducto =
            "CREATE TABLE IF NOT EXISTS Producto ("
          + "  Cod_Pr        VARCHAR(15)  NOT NULL,"
          + "  Nom_Pr        VARCHAR(80)  NOT NULL,"
          + "  Desc_Pr       VARCHAR(200),"
          + "  Precio_Pr     REAL         NOT NULL,"
          + "  Disp_Pr       VARCHAR(15)  NOT NULL"
          + "                CHECK (Disp_Pr IN ('disponible','no disponible')),"
          + "  Cod_Co_Ofrece VARCHAR(15)  NOT NULL,"
          + "  PRIMARY KEY (Cod_Pr),"
          + "  FOREIGN KEY (Cod_Co_Ofrece) REFERENCES Comercio(Cod_Co)"
          + ")";

        try (Connection con = conectar();
             Statement st = con.createStatement()) {
            st.execute(ddlComercio);
            st.execute(ddlProducto);
        } catch (SQLException e) {
            throw new RuntimeException("No se pudo inicializar la base de datos: "
                                       + e.getMessage(), e);
        }
    }
}
