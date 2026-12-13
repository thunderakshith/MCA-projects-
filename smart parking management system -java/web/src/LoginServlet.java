import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import com.smartpark.model.User;
import com.smartpark.service.UserService;
import com.smartpark.service.UserServiceImpl;
import com.smartpark.service.UserStore;
import com.smartpark.exception.InvalidUserException;

public class LoginServlet extends HttpServlet {

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String username = request.getParameter("username");
        String password = request.getParameter("password");

        User storedUser = UserStore.getUser(username);
        UserService userService = new UserServiceImpl();

        try {
            if (storedUser == null) {
                throw new InvalidUserException("No account found for that username.");
            }

            boolean success = userService.authenticate(storedUser, username, password);

            if (success) {
                // Create a session — this is what "remembers" the user is logged in
                HttpSession session = request.getSession();
                session.setAttribute("loggedInUser", username);

                response.sendRedirect("dashboard.jsp");
            } else {
                response.sendRedirect("index.html?error=invalid");
            }

        } catch (InvalidUserException e) {
            response.sendRedirect("index.html?error=invalid");
        }
    }
}