package enterprises.iwakura.mitya.data;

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
public class ObjectValue extends Value<DataHolder> {

    private DataHolder value = null;

    @Override
    public ValueType getValueType() {
        return ValueType.OBJECT;
    }
}
