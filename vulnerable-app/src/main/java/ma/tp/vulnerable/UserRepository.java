package ma.tp.vulnerable;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** VULNERABLE VOLONTAIREMENT (TP SAST) : ne pas reutiliser. */
public class UserRepository {

    // Mot de passe en dur (valeur fictive)
    private static final String PASSWORD = "motdepasse-fictif";

    // Injection SQL : la saisie est concatenee dans la requete.
    // Connexion et ResultSet jamais fermes.
    public String findEmail(String name) throws SQLException {
        Connection connection = DriverManager.getConnection("jdbc:h2:mem:tp", "tp", PASSWORD);
        Statement statement = connection.createStatement();
        ResultSet result = statement.executeQuery(
                "SELECT email FROM users WHERE name = '" + name + "'");
        return result.next() ? result.getString("email") : null;
    }
}
