import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import com.smartpark.service.ParkingLot;

public class ReleaseServlet extends HttpServlet {

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("loggedInUser") == null) {
            response.sendRedirect("index.html");
            return;
        }

        String user = (String) session.getAttribute("loggedInUser");

        try {
            int slotId = Integer.parseInt(request.getParameter("slotId"));
            String result = ParkingLot.release(slotId, user);

            if (result == null) {
                session.setAttribute("message", "You cannot release that slot.");
            } else {
                session.setAttribute("message", result);
            }
        } catch (NumberFormatException e) {
            session.setAttribute("message", "Invalid slot.");
        }

        response.sendRedirect("dashboard.jsp");
    }
}