import com.smartpark.model.User;
import com.smartpark.service.UserService;
import com.smartpark.service.UserServiceImpl;
import com.smartpark.exception.InvalidUserException;

public class Main {
    public static void main(String[] args) {

        User storedUser = new User("admin", "admin123");
        UserService service = new UserServiceImpl();

        // Test 1: correct login
        try {
            boolean result = service.authenticate(storedUser, "admin", "admin123");
            System.out.println("Login attempt 1 success? " + result);
        } catch (InvalidUserException e) {
            System.out.println("Login attempt 1 failed: " + e.getMessage());
        }

        // Test 2: wrong password
        try {
            boolean result = service.authenticate(storedUser, "admin", "wrongpass");
            System.out.println("Login attempt 2 success? " + result);
        } catch (InvalidUserException e) {
            System.out.println("Login attempt 2 failed: " + e.getMessage());
        }

        // Test 3: null input triggers exception
        try {
            boolean result = service.authenticate(storedUser, null, null);
            System.out.println("Login attempt 3 success? " + result);
        } catch (InvalidUserException e) {
            System.out.println("Login attempt 3 failed: " + e.getMessage());
            System.out.println("--- Parking Slots ---");
            for (com.smartpark.model.ParkingSlot slot : com.smartpark.service.ParkingLot.getAllSlots()) {
            System.out.println("Slot " + slot.getSlotId() + " (" + slot.getSlotType() + ") - " +
            (slot.isOccupied() ? "Occupied" : "Free"));
            }
        }
    }
}
