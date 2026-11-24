public class Mammal extends Animal {
    public Mammal(int count) {
        super(count);
    }

    @Override
    public String getCategory() {
        return "MAMMAL";
    }

    @Override
    public int getRiskWeight() {
        return 8;
    }

    @Override
    public String getRequiredSkill() {
        return "mammal-handling";
    }
}