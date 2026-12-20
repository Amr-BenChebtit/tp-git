package ma.tp.vulnerable;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Random;

/** VULNERABLE VOLONTAIREMENT (TP SAST) : ne pas reutiliser. */
public class SystemTools {

    // Injection de commande : la saisie est passee au shell.
    public Process ping(String host) throws IOException {
        return Runtime.getRuntime().exec(new String[] {"sh", "-c", "ping -c 1 " + host});
    }

    // Hachage faible : MD5
    public byte[] hashPassword(String password) throws NoSuchAlgorithmException {
        return MessageDigest.getInstance("MD5").digest(password.getBytes());
    }

    // Aleatoire previsible pour un jeton de session
    public String sessionToken() {
        return Long.toHexString(new Random().nextLong());
    }

    // Mauvaise pratique : comparaison de chaines avec ==
    public boolean isAdmin(String role) {
        return role == "admin";
    }
}
