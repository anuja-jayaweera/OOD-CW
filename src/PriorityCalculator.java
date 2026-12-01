import Exceptions.InvalidPriorityException;

    public class PriorityCalculator {
        private static final String[] RISKY_PLACES =
                {"highway", "road", "rail", "river", "canal", "roof", "drain", "bridge", "construction"};
        private static final int LOCATION_RISK_POINTS = 10;

        public int calculate(RescueIncident incident) throws InvalidPriorityException {
            if (incident.getAnimal().getCount() < 1) {
                throw new InvalidPriorityException(
                        "Number of animals must be at least 1 (incident " + incident.getIncidentId() + ")");
            }
            int score = incident.getCondition().getScore();
            if (incident.isImmediateDanger()) score += 30;
            score += Math.min(incident.getAnimal().getCount() * 2, 15);
            score += incident.getAnimal().getRiskWeight();
            score += locationRisk(incident.getLocation());
            return Math.min(score, 100);
        }

        public PriorityLevel classify(int score) {
            if (score >= 75) return PriorityLevel.CRITICAL;
            if (score >= 55) return PriorityLevel.HIGH;
            if (score >= 35) return PriorityLevel.MEDIUM;
            return PriorityLevel.LOW;
        }

        public void assess(RescueIncident incident) throws InvalidPriorityException {
            int score = calculate(incident);
            incident.setPriority(score, classify(score));
        }

        private int locationRisk(String location) {
            String text = location.toLowerCase();
            for (String word : RISKY_PLACES) {
                if (text.contains(word)) return LOCATION_RISK_POINTS;
            }
            return 0;
        }
    }

