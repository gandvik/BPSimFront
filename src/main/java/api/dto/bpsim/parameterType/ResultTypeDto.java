package api.dto.bpsim.parameterType;

import api.dto.bpsim.enums.ResultTypeEnum;
import jakarta.validation.constraints.*;
import jakarta.xml.bind.annotation.*;

import java.util.List;

@XmlAccessorType(XmlAccessType.FIELD)
public class ResultTypeDto {
    @NotEmpty(message = "At least one result type request is required")
    private List<ResultTypeEnum> resultRequests;

    public ResultTypeDto() {
    }

    public ResultTypeDto(List<ResultTypeEnum> resultRequests) {
        this.resultRequests = resultRequests;
    }

    public List<ResultTypeEnum> getResultRequests() {
        return resultRequests;
    }

    public void setResultRequests(List<ResultTypeEnum> resultRequests) {
        this.resultRequests = resultRequests;
    }
}
