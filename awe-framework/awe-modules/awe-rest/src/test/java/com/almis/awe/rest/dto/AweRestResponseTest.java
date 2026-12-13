package com.almis.awe.rest.dto;

import com.almis.awe.model.details.MaintainResultDetails;
import com.almis.awe.model.dto.DataList;
import com.almis.awe.model.dto.ServiceData;
import com.almis.awe.model.entities.actions.ClientAction;
import com.almis.awe.model.type.AnswerType;
import com.almis.awe.model.type.MaintainType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AweRestResponseTest {

  @Test
  void theResponseCopiesTheAnswerAndItsDataButNotTheClientSideState() {
    DataList dataList = new DataList();
    MaintainResultDetails details = new MaintainResultDetails(MaintainType.INSERT, 2L);
    ServiceData serviceData = new ServiceData().setType(AnswerType.WARNING).setTitle("Title").setMessage("Message")
      .setDataList(dataList).addResultDetails(details).addVariable("variable", "value")
      .addClientAction(new ClientAction("message"));

    AweRestResponse response = AweRestResponse.from(serviceData);

    AweRestResponse expected = new AweRestResponse();
    expected.setType(AnswerType.WARNING);
    expected.setTitle("Title");
    expected.setMessage("Message");
    expected.setDataList(dataList);
    expected.setResultDetails(serviceData.getResultDetails());
    assertThat(response).isEqualTo(expected);
    assertThat(response.getDataList()).isSameAs(dataList);
    assertThat(response.getResultDetails()).isNotSameAs(serviceData.getResultDetails()).containsExactly(details);
    assertThat(AweRestResponse.from(new ServiceData().setResultDetails(null)).getResultDetails()).isNull();
  }
}
