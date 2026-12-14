import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReportRequestTest {

    @Test
    void recordExposesAllComponents() {
        ReportRequest request = new ReportRequest("bird", 3, Condition.TRAPPED, "Galle Road",
                true, List.of("net", "ladder"), "0771234567");

        assertEquals("bird", request.animalType());
        assertEquals(3, request.count());
        assertEquals(Condition.TRAPPED, request.condition());
        assertEquals("Galle Road", request.location());
        assertTrue(request.immediateDanger());
        assertEquals(List.of("net", "ladder"), request.specialRequirements());
        assertEquals("0771234567", request.contact());
    }

    @Test
    void nullSpecialRequirementsBecomeAnEmptyList() {
        ReportRequest request = new ReportRequest("bird", 1, Condition.INJURED, "Park", false, null, "");

        assertNotNull(request.specialRequirements());
        assertTrue(request.specialRequirements().isEmpty());
    }

    @Test
    void equalRequestsAreEqualAndHaveTheSameHashCode() {
        ReportRequest a = new ReportRequest("bird", 1, Condition.INJURED, "Park", false, List.of("net"), "077");
        ReportRequest b = new ReportRequest("bird", 1, Condition.INJURED, "Park", false, List.of("net"), "077");
        ReportRequest different = new ReportRequest("bird", 2, Condition.INJURED, "Park", false, List.of("net"), "077");

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, different);
    }
}
