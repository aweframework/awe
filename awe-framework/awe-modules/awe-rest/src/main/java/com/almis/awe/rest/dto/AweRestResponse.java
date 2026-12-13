package com.almis.awe.rest.dto;

import com.almis.awe.model.details.MaintainResultDetails;
import com.almis.awe.model.dto.DataList;
import com.almis.awe.model.dto.ServiceData;
import com.almis.awe.model.type.AnswerType;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

/**
 * AWE response Rest DTO class.
 * Map ServiceData objects {@link com.almis.awe.model.dto.ServiceData}
 */
@Data
@NoArgsConstructor
@Schema(title = "AWE rest response model")
public class AweRestResponse {
  private AnswerType type;
  private String title;
  private String message;
  @JsonInclude(NON_NULL)
  @Schema(description = "Error code that tells apart the cause of an authentication error (for example PASSWORD_EXPIRED)")
  private String code;
  @JsonInclude(NON_NULL)
  private DataList dataList;
  @JsonInclude(NON_NULL)
  private List<MaintainResultDetails> resultDetails;

  /**
   * Build the REST response of a service answer: its type, title, message, data list and result details (in a new
   * list). The variables and client actions of the answer stay out of the response, and the code stays empty.
   *
   * @param serviceData Service answer
   * @return REST response
   */
  public static AweRestResponse from(ServiceData serviceData) {
    AweRestResponse response = new AweRestResponse();
    response.setType(serviceData.getType());
    response.setTitle(serviceData.getTitle());
    response.setMessage(serviceData.getMessage());
    response.setDataList(serviceData.getDataList());
    response.setResultDetails(serviceData.getResultDetails() == null ? null
      : new ArrayList<>(serviceData.getResultDetails()));
    return response;
  }
}
