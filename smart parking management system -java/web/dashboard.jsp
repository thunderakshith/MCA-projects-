<%@ page contentType="text/html;charset=UTF-8" %>
<%@ page import="javax.servlet.http.HttpSession" %>
<%@ page import="com.smartpark.model.ParkingSlot" %>
<%@ page import="com.smartpark.service.ParkingLot" %>
<%@ page import="java.util.List" %>
<%
    HttpSession existingSession = request.getSession(false);
    if (existingSession == null || existingSession.getAttribute("loggedInUser") == null) {
        response.sendRedirect("index.html");
        return;
    }
    String username = (String) existingSession.getAttribute("loggedInUser");

    String message = (String) existingSession.getAttribute("message");
    existingSession.removeAttribute("message");

    List<ParkingSlot> slots = ParkingLot.getAllSlots();
%>
<!DOCTYPE html>
<html>
<head>
    <title>Dashboard - Smart Parking</title>
    <style>
        body { font-family: Arial, sans-serif; background: #eef2f7; padding: 30px; }
        .box { background: white; padding: 30px; border-radius: 8px; max-width: 760px; margin: auto; text-align: center; }
        .msg { background: #e8f1fb; color: #1b4f8a; padding: 10px; border-radius: 5px; margin: 15px 0; }
        .summary { display: flex; gap: 10px; margin: 20px 0; }
        .stat { flex: 1; background: #f5f7fa; padding: 12px; border-radius: 6px; font-size: 14px; }
        select, input[type=text] { padding: 8px; margin: 0 5px; }
        button { padding: 8px 14px; border: none; border-radius: 5px; background: #2e86de; color: white; cursor: pointer; }
        .slots { display: flex; flex-wrap: wrap; gap: 10px; justify-content: center; margin-top: 20px; }
        .slot { width: 110px; padding: 10px; border-radius: 6px; font-size: 13px; }
        .free { background: #d4edda; color: #155724; }
        .occupied { background: #f8d7da; color: #721c24; }
        .slot button { background: #e4572e; margin-top: 6px; padding: 4px 8px; font-size: 12px; }
        a.logout { display: inline-block; margin-top: 25px; color: white; background: #e4572e; padding: 10px 16px; border-radius: 5px; text-decoration: none; }
    </style>
</head>
<body>
    <div class="box">
        <h1>Welcome, <%= username %>!</h1>
        <h3>Smart Parking Dashboard</h3>

        <% if (message != null) { %>
            <div class="msg"><%= message %></div>
        <% } %>

        <div class="summary">
            <% for (String type : ParkingLot.TYPES) { %>
                <div class="stat">
                    <strong><%= type %></strong><br>
                    Free: <%= ParkingLot.countFree(type) %> / <%= ParkingLot.countTotal(type) %><br>
                    Rs. <%= ParkingLot.getRate(type) %>/hr
                </div>
            <% } %>
        </div>

        <form action="ParkServlet" method="post">
            <select name="vehicleType">
                <% for (String type : ParkingLot.TYPES) { %>
                    <option value="<%= type %>"><%= type %></option>
                <% } %>
            </select>
            <input type="text" name="vehicleNumber" placeholder="Vehicle number">
            <button type="submit">Park Vehicle</button>
        </form>

        <div class="slots">
            <% for (ParkingSlot slot : slots) { %>
                <div class="slot <%= slot.isOccupied() ? "occupied" : "free" %>">
                    <strong>Slot <%= slot.getSlotId() %></strong><br>
                    <%= slot.getSlotType() %><br>
                    <% if (slot.isOccupied()) { %>
                        <%= slot.getVehicleNumber() %><br>
                        <% if (slot.getParkedBy().equals(username) || "admin".equals(username)) { %>
                            <form action="ReleaseServlet" method="post">
                                <input type="hidden" name="slotId" value="<%= slot.getSlotId() %>">
                                <button type="submit">Release</button>
                            </form>
                        <% } %>
                    <% } else { %>
                        Free
                    <% } %>
                </div>
            <% } %>
        </div>

        <a class="logout" href="LogoutServlet">Logout</a>
    </div>
</body>
</html>