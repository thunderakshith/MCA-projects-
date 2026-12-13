import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.smartpark.model.User;
import com.smartpark.service.UserStore;

public class RegisterServlet extends HttpServlet {

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String username = request.getParameter("username");
        String email = request.getParameter("email");
        String password = request.getParameter("password");
        String userJson = request.getParameter("userJson");

        if (username != null) username = username.trim();
        if (email != null) email = email.trim();

        User newUser = new User(username, password, email);

        if (!newUser.isValid()) {
            response.sendRedirect("register.html?error=invalid");
            return;
        }

        if (!newUser.isValidEmail()) {
            response.sendRedirect("register.html?error=email");
            return;
        }

        if (UserStore.exists(username)) {
            response.sendRedirect("register.html?error=exists");
            return;
        }

        UserStore.addUser(newUser);
        System.out.println("New user registered. JSON received: " + userJson);

        response.sendRedirect("index.html?registered=true");
    }
}