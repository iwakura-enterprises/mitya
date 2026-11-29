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
public class NumberValue extends Value<Number> {

    private Number value = null;

    @Override
    public ValueType getValueType() {
        return ValueType.NUMBER;
    }
}
