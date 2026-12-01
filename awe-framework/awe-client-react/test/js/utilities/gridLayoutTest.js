import {
  applyColumnLayout,
  buildHeader,
  getColumnGroups,
  isActionColumn,
  mergeColumnLayout,
  moveColumn,
  moveColumnTo,
  setColumnVisible
} from "../../../src/utilities/gridLayout";

const cols = (...names) => names.map(name => ({ name, label: name.toUpperCase() }));

describe("awe-react-client/test/js/utilities/gridLayoutTest.js", () => {
  describe("getColumnGroups", () => {
    it("uses the column names of each group header", () => {
      const headerModel = [{ startColumnName: "b", numberOfColumns: 2, columnNames: ["b", "c"] }];
      expect(getColumnGroups(headerModel, cols("a", "b", "c", "d"))).toEqual({ b: 0, c: 0 });
    });

    it("skips the columns the screen hides when a header has no column names", () => {
      const headerModel = [{ startColumnName: "b", numberOfColumns: 2 }];
      const model = [...cols("a", "b"), { name: "key", hidden: true }, ...cols("c", "d")];
      expect(getColumnGroups(headerModel, model)).toEqual({ b: 0, c: 0 });
    });

    it("derives the members of a group header without column names from its position in the visible columns", () => {
      const headerModel = [{ startColumnName: "b", numberOfColumns: 2 }];
      expect(getColumnGroups(headerModel, cols("a", "b", "c", "d"))).toEqual({ b: 0, c: 0 });
    });
  });

  describe("buildHeader", () => {
    const headerModel = [{ startColumnName: "b", numberOfColumns: 3, label: "G", columnNames: ["b", "c", "d"] }];

    it("spans the group over its visible columns", () => {
      const header = buildHeader(cols("a", "b", "c", "d", "e"), headerModel, cols("a", "b", "c", "d", "e"));

      expect(header.columns.map(col => col.name ?? `group:${col.startColumnName}:${col.numberOfColumns}`))
        .toEqual(["a", "group:b:3", "e"]);
      expect(header.grouped.map(col => col.name)).toEqual(["b", "c", "d"]);
    });

    it("keeps the headers aligned when the first column of a group is hidden", () => {
      const header = buildHeader(cols("a", "c", "d", "e"), headerModel, cols("a", "b", "c", "d", "e"));

      expect(header.columns.map(col => col.name ?? `group:${col.startColumnName}:${col.numberOfColumns}`))
        .toEqual(["a", "group:c:2", "e"]);
      expect(header.grouped.map(col => col.name)).toEqual(["c", "d"]);
    });

    it("keeps the headers aligned when a column inside the group is hidden", () => {
      const header = buildHeader(cols("a", "b", "d", "e"), headerModel, cols("a", "b", "c", "d", "e"));

      expect(header.columns.find(col => col.startColumnName).numberOfColumns).toBe(2);
      expect(header.grouped.map(col => col.name)).toEqual(["b", "d"]);
    });

    it("does not render a group without visible columns", () => {
      const header = buildHeader(cols("a", "e"), headerModel, cols("a", "b", "c", "d", "e"));

      expect(header.columns.map(col => col.name)).toEqual(["a", "e"]);
      expect(header.grouped).toEqual([]);
    });

    it("works with group headers that only know their start column and count", () => {
      const legacy = [{ startColumnName: "b", numberOfColumns: 2, label: "G" }];
      const header = buildHeader(cols("a", "c", "d"), legacy, cols("a", "b", "c", "d"));

      expect(header.columns.find(col => col.startColumnName).numberOfColumns).toBe(1);
      expect(header.grouped.map(col => col.name)).toEqual(["c"]);
    });
  });

  describe("mergeColumnLayout", () => {
    const model = cols("a", "b", "c", "d");

    it("keeps the XML order without a stored layout", () => {
      expect(mergeColumnLayout(model, [], null)).toEqual({ order: ["a", "b", "c", "d"], hidden: [] });
    });

    it("applies the stored order and hidden columns, ignoring unknown ids", () => {
      const layout = { order: ["d", "gone", "a", "b", "c"], hidden: ["b", "gone"] };
      expect(mergeColumnLayout(model, [], layout)).toEqual({ order: ["d", "a", "b", "c"], hidden: ["b"] });
    });

    it("places a column added to the XML at its position", () => {
      expect(mergeColumnLayout(cols("n", "a", "b"), [], { order: ["b", "a"], hidden: [] }).order).toEqual(["n", "b", "a"]);
    });

    it("never moves a column out of its group", () => {
      const headerModel = [{ startColumnName: "b", numberOfColumns: 2, columnNames: ["b", "c"] }];
      const layout = { order: ["c", "a", "d", "b"], hidden: [] };
      expect(mergeColumnLayout(model, headerModel, layout).order).toEqual(["a", "c", "b", "d"]);
    });

    it("leaves out the columns hidden by the screen", () => {
      const withHidden = [...model, { name: "key", hidden: true }];
      expect(mergeColumnLayout(withHidden, [], { order: ["key", "b", "a"], hidden: ["key"] })).toEqual({ order: ["b", "a", "c", "d"], hidden: [] });
    });

    it("never hides every column", () => {
      expect(mergeColumnLayout(cols("a", "b"), [], { order: ["a", "b"], hidden: ["a", "b"] }).hidden).toEqual([]);
    });
  });

  describe("applyColumnLayout", () => {
    it("returns the visible columns in the layout order, keeping the columns hidden by the screen out", () => {
      const model = [...cols("a", "b", "c"), { name: "key", hidden: true }];
      const visible = applyColumnLayout(model, [], { order: ["c", "a", "b"], hidden: ["a"] });

      expect(visible.map(col => col.name)).toEqual(["c", "b"]);
    });

    it("returns the columns of the screen when there is no layout", () => {
      const model = [...cols("a", "b"), { name: "key", hidden: true }];

      expect(applyColumnLayout(model, [], undefined).map(col => col.name)).toEqual(["a", "b"]);
    });
  });

  describe("moveColumn", () => {
    const headerModel = [{ startColumnName: "b", numberOfColumns: 2, columnNames: ["b", "c"] }];
    const model = cols("a", "b", "c", "d", "e");
    const layout = { order: ["a", "b", "c", "d", "e"], hidden: [] };

    it("moves a column among the columns of its group", () => {
      expect(moveColumn(model, headerModel, layout, "c", -1).order).toEqual(["a", "c", "b", "d", "e"]);
    });

    it("does not move a column out of its group", () => {
      expect(moveColumn(model, headerModel, layout, "b", -1)).toEqual(layout);
      expect(moveColumn(model, headerModel, layout, "c", 1)).toEqual(layout);
    });

    it("moves ungrouped columns among the ungrouped ones, jumping over a group", () => {
      expect(moveColumn(model, headerModel, layout, "d", -1).order).toEqual(["d", "b", "c", "a", "e"]);
    });

    it("ignores columns that do not exist", () => {
      expect(moveColumn(model, headerModel, layout, "zzz", 1)).toEqual(layout);
    });
  });

  describe("moveColumnTo", () => {
    const headerModel = [{ startColumnName: "b", numberOfColumns: 2, columnNames: ["b", "c"] }];
    const model = cols("a", "b", "c", "d", "e");
    const layout = { order: ["a", "b", "c", "d", "e"], hidden: [] };

    it("puts a column where a sibling is", () => {
      expect(moveColumnTo(model, headerModel, layout, "e", "a").order).toEqual(["e", "b", "c", "a", "d"]);
      expect(moveColumnTo(model, headerModel, layout, "b", "c").order).toEqual(["a", "c", "b", "d", "e"]);
    });

    it("ignores a target that is not a sibling", () => {
      expect(moveColumnTo(model, headerModel, layout, "b", "d")).toEqual(layout);
      expect(moveColumnTo(model, headerModel, layout, "a", "c")).toEqual(layout);
    });

    it("ignores a column dropped on itself", () => {
      expect(moveColumnTo(model, headerModel, layout, "d", "d")).toEqual(layout);
    });
  });

  describe("setColumnVisible", () => {
    const model = cols("a", "b", "c");

    it("hides and shows a column", () => {
      const hidden = setColumnVisible(model, [], { order: ["a", "b", "c"], hidden: [] }, "b", false);
      expect(hidden.hidden).toEqual(["b"]);
      expect(setColumnVisible(model, [], hidden, "b", true).hidden).toEqual([]);
    });

    it("keeps at least one column visible", () => {
      const layout = { order: ["a", "b", "c"], hidden: ["a", "b"] };
      expect(setColumnVisible(model, [], layout, "c", false)).toEqual(layout);
    });
  });

  describe("action columns (#793)", () => {
    const button = name => ({ name, label: name.toUpperCase(), component: "button" });

    it("tells a button column is an action column, and no other one", () => {
      expect(isActionColumn(button("edit"))).toBe(true);
      expect(isActionColumn({ name: "a" })).toBe(false);
      expect(isActionColumn({ name: "a", component: "icon" })).toBe(false);
      expect(isActionColumn(undefined)).toBe(false);
    });

    it("leaves the button columns out of the layout, whatever its stored entries say", () => {
      const model = [...cols("a", "b"), button("edit"), ...cols("c")];
      expect(mergeColumnLayout(model, [], null)).toEqual({ order: ["a", "b", "c"], hidden: [] });
      expect(mergeColumnLayout(model, [], { order: ["edit", "c", "b", "a"], hidden: ["edit", "b"] }))
        .toEqual({ order: ["c", "b", "a"], hidden: ["b"] });
    });

    it("does not let the user hide or move a button column", () => {
      const model = [...cols("a", "b"), button("edit")];
      const layout = { order: ["a", "b"], hidden: [] };
      expect(setColumnVisible(model, [], layout, "edit", false)).toEqual(layout);
      expect(moveColumn(model, [], layout, "edit", -1)).toEqual(layout);
      expect(moveColumnTo(model, [], layout, "edit", "a")).toEqual(layout);
    });

    it("keeps the button columns visible at their position of the screen", () => {
      const model = [...cols("a", "b"), button("edit"), ...cols("c"), button("more"), { name: "key", hidden: true }];
      expect(applyColumnLayout(model, [], { order: ["c", "b", "a"], hidden: ["b"] }).map(col => col.name))
        .toEqual(["c", "edit", "a", "more"]);
      expect(applyColumnLayout(model, [], null).map(col => col.name)).toEqual(["a", "b", "edit", "c", "more"]);
    });
  });

  describe("initial-hidden and locked columns (#1017)", () => {
    const model = [{ name: "a" }, { name: "b", initialHidden: true }, { name: "c" }, { name: "d", initialHidden: true }];
    const names = columns => columns.map(col => col.name);

    it("hides the initial-hidden columns while there is no stored layout, and keeps them in the layout", () => {
      expect(mergeColumnLayout(model, [], null)).toEqual({ order: ["a", "b", "c", "d"], hidden: ["b", "d"] });
      expect(names(applyColumnLayout(model, [], null))).toEqual(["a", "c"]);
    });

    it("lets the stored layout win, hiding only the new initial-hidden columns", () => {
      const stored = { order: ["c", "b", "a"], hidden: ["a"] };
      expect(mergeColumnLayout(model, [], stored)).toEqual({ order: ["c", "b", "a", "d"], hidden: ["a", "d"] });
      expect(names(applyColumnLayout(model, [], { order: ["a", "b", "c", "d"], hidden: [] }))).toEqual(["a", "b", "c", "d"]);
    });

    it("shows the default again when the stored layout is removed, and a user can show the column", () => {
      const shown = setColumnVisible(model, [], mergeColumnLayout(model, [], null), "b", true);
      expect(shown.hidden).toEqual(["d"]);
      expect(mergeColumnLayout(model, [], null).hidden).toEqual(["b", "d"]);
    });

    it("keeps at least one column visible when all of them start hidden", () => {
      expect(mergeColumnLayout([{ name: "a", initialHidden: true }, { name: "b", initialHidden: true }], [], null).hidden).toEqual([]);
    });

    it("lets hidden win: the column is not listed", () => {
      expect(mergeColumnLayout([...model, { name: "k", hidden: true, initialHidden: true }], [], null).order).toEqual(["a", "b", "c", "d"]);
    });

    const locked = [{ name: "a" }, { name: "b", locked: true }, { name: "c" }, { name: "d", locked: true, initialHidden: true }];

    it("never hides a locked column, even when initial-hidden or when the stored layout hides it", () => {
      expect(mergeColumnLayout(locked, [], null).hidden).toEqual([]);
      expect(mergeColumnLayout(locked, [], { order: ["a", "b", "c", "d"], hidden: ["b", "d", "a"] }).hidden).toEqual(["a"]);
    });

    it("keeps a locked column in its screen position and orders the others in the remaining slots", () => {
      const merged = mergeColumnLayout(locked, [], { order: ["b", "c", "d", "a"], hidden: [] });
      expect(merged.order).toEqual(["c", "b", "a", "d"]);
      expect(names(applyColumnLayout(locked, [], { order: ["b", "c", "d", "a"], hidden: [] }))).toEqual(["c", "b", "a", "d"]);
    });

    it("does not let the user hide or move a locked column, nor displace it", () => {
      const layout = { order: ["a", "b", "c", "d"], hidden: [] };
      expect(setColumnVisible(locked, [], layout, "b", false)).toBe(layout);
      expect(moveColumn(locked, [], layout, "b", 1)).toBe(layout);
      expect(moveColumnTo(locked, [], layout, "b", "c")).toBe(layout);
      expect(moveColumnTo(locked, [], layout, "a", "b")).toBe(layout);
      expect(moveColumn(locked, [], layout, "a", 1).order).toEqual(["c", "b", "a", "d"]);
    });
  });
});
