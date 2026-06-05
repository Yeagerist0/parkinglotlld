import enums.SlotType;
import enums.VehicleType;
import factory.ParkingLotFactory;
import models.Ticket;
import models.Vehicle;
import services.ParkingLotService;
import services.PricingService;

public class ParkingLotTest {
    public static void main(String[] args) {
        ParkingLotFactory.Config cfg = ParkingLotFactory.Config.builder()
            .numLevels(1)
            .addSlot(1, 1, SlotType.SMALL)
            .addSlot(1, 2, SlotType.LARGE)
            .addGate(1, "Main Gate")
            .addDistance(1, 1, 1, 5)
            .addDistance(1, 1, 2, 10)
            .build();
        ParkingLotService lot = ParkingLotFactory.create(cfg);

        // Two-wheeler upgrades to LARGE when SMALL slot is taken? Actually two-wheeler fits SMALL first
        Vehicle bike = Vehicle.create("KA01AB1234", VehicleType.BIKE, "Alice");
        Ticket t1 = lot.park(bike, "2026-06-05 10:00", SlotType.SMALL, 1);
        assert t1.getSlotType() == SlotType.SMALL;

        // Inverted exit time rejected
        boolean threwTime = false;
        try {
            lot.exit(t1, "2026-06-05 09:30");
        } catch (IllegalArgumentException expected) {
            threwTime = true;
        }
        assert threwTime : "Expected IllegalArgumentException when exit precedes entry";

        // 1h 15m -> billed as 2 hours * 20 = 40
        int fee = lot.exit(t1, "2026-06-05 11:15");
        assert fee == 40 : "Expected fee 40, got " + fee;

        // Double exit rejected
        boolean threwDoubleExit = false;
        try {
            lot.exit(t1, "2026-06-05 11:20");
        } catch (IllegalArgumentException expected) {
            threwDoubleExit = true;
        }
        assert threwDoubleExit : "Expected IllegalArgumentException on double exit";

        // Negative pricing duration rejected
        boolean threwNeg = false;
        try {
            PricingService.create().calculateCharge(SlotType.MEDIUM, -1, 0);
        } catch (IllegalArgumentException expected) {
            threwNeg = true;
        }
        assert threwNeg : "Expected IllegalArgumentException on negative duration";

        System.out.println("ParkingLotTest passed.");
    }
}
