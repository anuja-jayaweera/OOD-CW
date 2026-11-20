public enum Condition {
    INJURED(40), TRAPPED(30), ABANDONED(20), DISPLACED(15);

    private final int score;

    Condition(int score) { this.score = score; }

    public int getScore() { return score; }
}