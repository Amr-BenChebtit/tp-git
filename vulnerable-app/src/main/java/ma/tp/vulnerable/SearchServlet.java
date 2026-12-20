package ma.tp.vulnerable;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** VULNERABLE VOLONTAIREMENT (TP SAST) : ne pas reutiliser. */
public class SearchServlet extends HttpServlet {

    private final UserRepository users = new UserRepository();

    // XSS : le parametre est renvoye dans la page sans echappement.
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String name = request.getParameter("name");
        response.setContentType("text/html");
        response.getWriter().println("<h1>Resultat pour " + name + "</h1>");
        try {
            response.getWriter().println("<p>" + users.findEmail(name) + "</p>");
        } catch (Exception e) {
            // Mauvaise pratique : exception ignoree
        }
    }
}
