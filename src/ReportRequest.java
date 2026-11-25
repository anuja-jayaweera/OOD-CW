import java.util.List;

public record ReportRequest(String animalType, int count, Condition condition, String location, boolean immediateDanger, List<String> specialRequirements,String contact){
    public ReportRequest{
        if(specialRequirements==null){
            specialRequirements=List.of();
        }
    }
}

