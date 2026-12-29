package com.almis.awe.model.dto;

import com.almis.awe.model.util.data.DataListUtil;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataListTest {

  /**
   * The mark of the generated ids is kept by the copies and by the cache, which serializes the datalist (#1081)
   */
  @Test
  void theMarkOfGeneratedIdsIsKeptByCopiesAndSerialization() throws Exception {
    DataList dataList = new DataList().setGeneratedIds(true);

    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ObjectOutputStream output = new ObjectOutputStream(bytes)) {
      output.writeObject(dataList);
    }
    try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
      assertTrue(((DataList) input.readObject()).isGeneratedIds());
    }
    assertTrue(new DataList(dataList).isGeneratedIds());
    assertTrue(dataList.copy().isGeneratedIds());
  }

  /**
   * The mark is sent only when it is true, so a datalist with its own ids has the same JSON as before (#1081)
   */
  @Test
  void theMarkOfGeneratedIdsIsSentOnlyWhenTrue() {
    assertEquals("{\"total\":1,\"page\":1,\"records\":0,\"rows\":[]}",
      DataListUtil.getMapper().writeValueAsString(new DataList()));
    assertEquals("{\"total\":1,\"page\":1,\"records\":0,\"rows\":[],\"generatedIds\":true}",
      DataListUtil.getMapper().writeValueAsString(new DataList().setGeneratedIds(true)));
  }
}
