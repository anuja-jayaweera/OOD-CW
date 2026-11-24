public class Reptile extends Animal {
    public Reptile (int count) { super(count); }

    @Override public String getCategory() { return "BIRD"; }
    @Override public int getRiskWeight() { return 3; }
    @Override public String getRequiredSkill() { return "bird-handling"; }
}
