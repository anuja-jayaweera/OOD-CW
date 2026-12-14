import Exceptions.InvalidTeamException;
import Exceptions.RescueException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * small helper used by the test classes to build incidents and teams quickly.
 * it contains no tests itself.
 */
final class TestFixtures {

    private TestFixtures() {
    }

    static Set<String> setOf(String semicolonSeparated) {
        Set<String> out = new HashSet<>();
        if (semicolonSeparated == null) return out;
        for (String s : semicolonSeparated.split(";")) {
            if (!s.isBlank()) out.add(s.trim());
        }
        return out;
    }

    static Set<Equipment> equipmentSet(String semicolonSeparated) {
        Set<Equipment> out = new HashSet<>();
        for (String s : setOf(semicolonSeparated)) out.add(new Equipment(s));
        return out;
    }

    static RescueIncident incident(String id, String animalType, int count, Condition condition,
                                   String location, boolean danger, String... equipmentNames)
            throws RescueException {
        List<Equipment> equipment = new ArrayList<>();
        for (String name : equipmentNames) equipment.add(new Equipment(name));
        return new RescueIncident(id, Animal.create(animalType, count), condition, location,
                danger, equipment, "0771234567");
    }

    /**
     * @param categories semicolon separated, e.g. "BIRD;MAMMAL"
     * @param skills     semicolon separated, e.g. "bird-handling;first-aid"
     * @param equipment  semicolon separated, e.g. "net;animal carrier"
     */
    static RescueTeam team(String id, TeamStatus status, int maxIncidents,
                           String categories, String skills, String equipment)
            throws InvalidTeamException {
        return new RescueTeam(id, List.of("Alice", "Bob"), setOf(categories), setOf(skills),
                equipmentSet(equipment), status, maxIncidents);
    }

    /** A team that can handle a BIRD that is INJURED and needs a net. */
    static RescueTeam birdTeam(String id, int maxIncidents) throws InvalidTeamException {
        return team(id, TeamStatus.AVAILABLE, maxIncidents,
                "BIRD", "bird-handling;first-aid;trapped-rescue", "net;animal carrier");
    }

    static ReportRequest report(String type, int count, Condition condition, String location,
                                boolean danger, String... equipmentNames) {
        return new ReportRequest(type, count, condition, location, danger,
                List.of(equipmentNames), "0771234567");
    }
}
