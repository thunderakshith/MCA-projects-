import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import com.smartpark.model.ParkingSlot;
import com.smartpark.service.ParkingLot;

public class ParkServlet extends HttpServlet {

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("loggedInUser") == null) {
            response.sendRedirect("index.html");
            return;
        }

        String user = (String) session.getAttribute("loggedInUser");
        String type = request.getParameter("vehicleType");
        String number = request.getParameter("vehicleNumber");

        if (number != null) {
            number = number.trim().toUpperCase();
        }

        if (!ParkingLot.isValidType(type)) {
            session.setAttribute("message", "Please select a valid vehicle type.");
        } else if (number == null || !number.matches("[A-Z0-9-]{4,12}")) {
            session.setAttribute("message", "Vehicle number must be 4-12 characters (letters, digits, hyphen).");
        } else if (ParkingLot.isVehicleParked(number)) {
            session.setAttribute("message", "Vehicle " + number + " is already parked.");
        } else {
            ParkingSlot slot = ParkingLot.parkVehicle(type, number, user);
            if (slot == null) {
                session.setAttribute("message", "Sorry, no free " + type + " slots available.");
            } else {
                session.setAttribute("message", number + " parked in slot " + slot.getSlotId() + " (" + type + ").");
            }
        }

        response.sendRedirect("dashboard.jsp");
    }
}