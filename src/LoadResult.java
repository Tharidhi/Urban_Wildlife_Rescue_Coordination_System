import java.util.ArrayList;

public class LoadResult {
    private List<T> items = new ArrayList<>();
    private List<String> errors = new ArrayList<>();

    public void addItem(){
        items.add(item);
    }
    public void addError(String message){
        errors.add(message);
    }
    public List<T> getItems(){
        return items;
    }
    public List<String> getErrors(){
        return errors;
    }
}
