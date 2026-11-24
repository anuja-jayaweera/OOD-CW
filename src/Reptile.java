public class Reptile extends Animal {
    public Reptile(int count) {
        super(count);
    }

    @Override
    public String getCategory() {
        return "REPTILE";
    }

    @Override
    public int getRiskWeight() {
        return 6;
    }

    @Override
    public String getRequiredSkill() {
        return "reptile-handling";
    }
}