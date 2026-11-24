public class Mammal extends Animal {
    public Mammal(int count) {
        super(count);
    }
    @Override public String getCategory(){
        return "BIRD";
    }
    @Override public int getRiskWeight(){
        return 3;
    }
    @Override public String getRequiredSkill(){
        return "bird-handling";
    }
}
