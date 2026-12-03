import enums.SlotType;
import enums.VehicleType;
import exceptions.NoSlotAvailableException;
import factory.ParkingLotFactory;
import models.EntryGate;
import models.Level;
import models.Slot;
import models.Ticket;
import models.Vehicle;
import services.ParkingLotService;
import services.PricingService;

import java.util.List;
import java.util.Map;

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

        // Cars cannot downgrade into SMALL slots
        boolean threwSmallCar = false;
        try {
            lot.park(Vehicle.create("KA02CD9999", VehicleType.CAR, "Bob"),
                     "2026-06-11 10:00", SlotType.SMALL, 1);
        } catch (IllegalArgumentException expected) {
            threwSmallCar = true;
        }
        assert threwSmallCar : "Expected IllegalArgumentException when car requests SMALL slot";

        boolean threwLevelMismatch = false;
        Level lvl = Level.create(1, List.of(Slot.create(1, SlotType.SMALL)), Map.of());
        try {
            lvl.parkVehicle(VehicleType.CAR, SlotType.SMALL, 1);
        } catch (NoSlotAvailableException expected) {
            threwLevelMismatch = true;
        }
        assert threwLevelMismatch : "Expected NoSlotAvailableException on direct Level.parkVehicle mismatch";

        // Factory rejects zero-level config
        boolean threwZeroLevels = false;
        try {
            ParkingLotFactory.create(ParkingLotFactory.Config.builder().numLevels(0).build());
        } catch (IllegalArgumentException expected) {
            threwZeroLevels = true;
        }
        assert threwZeroLevels : "Expected IllegalArgumentException for zero-level lot config";

        // Minimum 1-hour charge and EntryGate validation
        assert PricingService.create().calculateCharge(SlotType.MEDIUM, 0, 0) == 40;
        boolean threwNullRate = false;
        try {
            PricingService.create().getHourlyRate(null);
        } catch (IllegalArgumentException expected) {
            threwNullRate = true;
        }
        assert threwNullRate : "Expected IllegalArgumentException for null SlotType";

        boolean threwGate = false;
        try {
            EntryGate.create(0, "Gate");
        } catch (IllegalArgumentException expected) {
            threwGate = true;
        }
        assert threwGate : "Expected IllegalArgumentException for invalid gateId";

        assert lot.getAvailableCount(SlotType.SMALL) == 1;
        assert lot.getAvailableCount(SlotType.LARGE) == 1;
        assert lot.getActiveTicketCount() == 0;

        Ticket tBike = lot.park(Vehicle.create("KA03XY1111", VehicleType.BIKE, "Eve"), "2026-08-01 09:00", SlotType.SMALL, 1);
        assert lot.hasActivePlate("ka03xy1111") && lot.getActiveTicket(tBike.getTicketId()) != null;
        boolean threwDupPlate = false;
        try { lot.park(Vehicle.create("KA03XY1111", VehicleType.BIKE, "Eve"), "2026-08-01 09:05", SlotType.LARGE, 1); } catch (IllegalStateException e) { threwDupPlate = true; }
        assert threwDupPlate : "Expected IllegalStateException for duplicate active plate";

        assert lot.estimateCharge(tBike, "2026-08-01 10:30") == 40;
        assert lot.getActiveTicketCount() == 1;
        lot.exit(tBike, "2026-08-01 10:30");
        assert lot.getActiveTicketCount() == 0;

        assert PricingService.create().calculateLostTicketFee(SlotType.LARGE) == 1920;
        boolean threwBusMedium = false;
        try { lot.park(Vehicle.create("KA04BB0001", VehicleType.BUS, "BusCo"), "2026-09-01 08:00", SlotType.MEDIUM, 1); } catch (IllegalArgumentException e) { threwBusMedium = true; }
        assert threwBusMedium : "Expected IllegalArgumentException for BUS in MEDIUM slot";

        assert lot.getOccupancySnapshot().get(SlotType.SMALL) == 1;
        assert Level.create(1, List.of(), Map.of()).releaseSlot(-1) == false;

        System.out.println("ParkingLotTest passed.");
    }
}
