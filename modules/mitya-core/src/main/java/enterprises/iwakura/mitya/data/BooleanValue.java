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
public class BooleanValue extends Value<Boolean> {

    private Boolean value = null;

    @Override
    public ValueType getValueType() {
        return ValueType.BOOLEAN;
    }
}
