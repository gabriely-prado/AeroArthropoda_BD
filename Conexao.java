import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Conexao {
    // Ajuste o nome do banco, usuário e senha conforme o seu ambiente
    private static final String URL = "jdbc:postgresql://localhost:5432/aeroformiga";
    private static final String USER = "postgres";
    private static final String PASS = "sua_senha";

    public static Connection conectar() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }
}