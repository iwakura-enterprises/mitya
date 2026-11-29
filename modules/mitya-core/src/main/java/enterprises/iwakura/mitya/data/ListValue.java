package enterprises.iwakura.mitya.data;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ListValue extends Value<List<Value<?>>> {

    private List<Value<?>> value = null;

    @Override
    public ValueType getValueType() {
        return ValueType.LIST;
    }
}
