package com.almis.awe.service;

import com.almis.awe.exception.AWException;
import com.almis.awe.model.dto.CellData;
import com.almis.awe.model.dto.DataList;
import com.almis.awe.model.dto.Favourite;
import com.almis.awe.model.dto.ServiceData;
import com.almis.awe.model.util.data.DataListUtil;
import com.almis.awe.model.util.data.QueryUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FavouriteServiceTest {

  @InjectMocks
  FavouriteService favouriteService;
  @Mock
  QueryUtil queryUtil;
  @Mock
  QueryService queryService;
  @Mock
  MaintainService maintainService;


  @Test
  void clickFavourite() throws AWException {
    // Prepare
    when(queryUtil.getParameters(any(), anyString(), anyString())).thenReturn(JsonNodeFactory.instance.objectNode());
    when(queryService.launchPrivateQuery(anyString(), any(ObjectNode.class))).thenReturn(new ServiceData().setDataList(new DataList()));
    when(maintainService.launchPrivateMaintain(anyString(), any(ObjectNode.class))).thenReturn(new ServiceData());

    // Do
    ServiceData serviceData = favouriteService.clickFavourite("user", "option");

    // Check
    verify(maintainService, times(1)).launchPrivateMaintain(anyString(), any(ObjectNode.class));
    // The option was not a favourite, so the star shows the state after the insert (#1061)
    assertEquals("add-class", serviceData.getClientActionList().get(1).getType());
    // A favourite shows the Lucide star filled
    assertEquals("star awe-icon-solid",
      ((CellData) serviceData.getClientActionList().get(0).getParameters().get("value")).getStringValue());
  }

  @Test
  void checkFavouritesNoFav() throws AWException {
    // Prepare
    when(queryUtil.getParameters(any(), anyString(), anyString())).thenReturn(JsonNodeFactory.instance.objectNode());
    when(queryService.launchPrivateQuery(anyString(), any(ObjectNode.class))).thenReturn(new ServiceData().setDataList(new DataList()));

    // Do
    ServiceData serviceData = favouriteService.checkFavourites("user", "option");

    // Check
    assertEquals("update-controller", serviceData.getClientActionList().get(0).getType());
    assertEquals("remove-class", serviceData.getClientActionList().get(1).getType());
  }

  @Test
  void checkFavouritesWithFav() throws AWException {
    // Prepare
    when(queryUtil.getParameters(any(), anyString(), anyString())).thenReturn(JsonNodeFactory.instance.objectNode());
    when(queryService.launchPrivateQuery(anyString(), any(ObjectNode.class))).thenReturn(new ServiceData().setDataList(
      DataListUtil.fromBeanList(List.of(new Favourite().setOption("test")))
    ));

    // Do
    ServiceData serviceData = favouriteService.checkFavourites("user", "test");

    // Check
    assertEquals("update-controller", serviceData.getClientActionList().get(0).getType());
    assertEquals("add-class", serviceData.getClientActionList().get(1).getType());
  }

  @Test
  void getFavourites() throws AWException {
    // Prepare
    when(queryUtil.getParameters(any(), anyString(), anyString())).thenReturn(JsonNodeFactory.instance.objectNode());
    when(queryService.launchPrivateQuery(anyString(), any(ObjectNode.class))).thenReturn(new ServiceData().setDataList(
      DataListUtil.fromBeanList(List.of(
        new Favourite().setOption("test"),
        new Favourite().setOption("test2")))
    ));

    // Do
    List<Favourite> favourites = favouriteService.getFavourites("user");

    // Check
    assertEquals(2, favourites.size());
  }
}
