package api.mapper;

import api.dto.bpsim.distribution.UniformDistributionDto;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class FrontendToBPSimMapperTest {

    private final FrontendToBPSimMapper mapper = Mappers.getMapper(FrontendToBPSimMapper.class);

    @Test
    public void rejectsUnsupportedDistributionDtos() {
        UniformDistributionDto dto = new UniformDistributionDto();
        dto.setMin(1.0f);
        dto.setMax(2.0f);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> mapper.mapParameterValue(dto));
        assertTrue(exception.getMessage().contains("Only fixed, normal, and exponential are supported"));
        assertTrue(exception.getMessage().contains("UniformDistributionDto"));
    }
}
