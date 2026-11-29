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
public class StringValue extends Value<String> {

    private String value = null;

    @Override
    public ValueType getValueType() {
        return ValueType.STRING;
    }
}
