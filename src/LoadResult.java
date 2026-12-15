import java.util.ArrayList;
import java.util.List;

public class LoadResult<T> {
    private List<T> items = new ArrayList<>();
    private List<String> errors = new ArrayList<>();

    public void addItem(T item){
        items.add( item);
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
