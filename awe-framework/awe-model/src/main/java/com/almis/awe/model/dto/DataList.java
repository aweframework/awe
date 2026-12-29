package com.almis.awe.model.dto;

import com.almis.awe.model.entities.Copyable;
import com.almis.awe.model.util.data.ListUtil;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * DataList Class
 * <p>
 * Data list formatted as an standard data output
 * </p>
 * @author Pablo GARCIA - 24/JUN/2010
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@Builder(toBuilder = true)
public class DataList implements Serializable, Copyable {
  // Total pages
  @Builder.Default
  private long total = 1;

  // Page number
  @Builder.Default
  private long page = 1;

  // Total records
  @Builder.Default
  private long records = 0;

  // Row list
  @Builder.Default
  private List<Map<String, CellData>> rows = new ArrayList<>();

  // The id of the rows is their position, as the query has none: it does not identify a record in another load.
  // It is sent only when true
  @JsonInclude(JsonInclude.Include.NON_DEFAULT)
  private boolean generatedIds;

  /**
   * Constructor of a datalist whose rows have their own identifiers, or none
   *
   * @param total   Total pages
   * @param page    Page number
   * @param records Total records
   * @param rows    Row list
   */
  public DataList(long total, long page, long records, List<Map<String, CellData>> rows) {
    this(total, page, records, rows, false);
  }

  /**
   * Copy constructor
   *
   * @param other Other datalist
   */
  public DataList(DataList other) {
    this.total = other.getTotal();
    this.page = other.getPage();
    this.records = other.getRecords();
    this.rows = ListUtil.copyDataListRows(other.getRows());
    this.generatedIds = other.isGeneratedIds();
  }

  @Override
  public DataList copy() {
    return this.toBuilder()
      .rows(ListUtil.copyDataListRows(rows))
      .build();
  }

  /**
   * Add a row
   *
   * @param row Row to add
   */
  public void addRow(Map<String, CellData> row) {
    getRows().add(row);
    setRecords(getRows().size());
  }

  /**
   * Update a row
   *
   * @param row       Row to update
   * @param rowNumber Row index
   */
  public void updateRow(Map<String, CellData> row, int rowNumber) {
    if (rowNumber < getRows().size()) {
      getRows().set(rowNumber, row);
    }
  }

  /**
   * Delete a row
   *
   * @param rowNumber Row index
   */
  public void deleteRow(int rowNumber) {
    if (rowNumber < getRows().size()) {
      getRows().remove(rowNumber);
      setRecords(getRows().size());
    }
  }

  private void writeObject(@NotNull ObjectOutputStream stream) throws IOException {
    stream.writeLong(total);
    stream.writeLong(page);
    stream.writeLong(records);
    stream.writeObject(new ArrayList<>(rows));
    stream.writeBoolean(generatedIds);
  }

  private void readObject(@NotNull ObjectInputStream stream) throws IOException, ClassNotFoundException {
    this.total = stream.readLong();
    this.page = stream.readLong();
    this.records = stream.readLong();
    this.rows = (List<Map<String, CellData>>) stream.readObject();
    this.generatedIds = stream.readBoolean();
  }
}
